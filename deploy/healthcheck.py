#!/usr/bin/env python3
"""nanda-gis 部署健康巡检（只读）。

检查 Docker Compose 容器、Redis（PONG 与 AOF/RDB 状态）、后端
/actuator/health、Nginx 首页与 /prod-api 转发、DATA_ROOT 所在磁盘。退出码 0
表示通过，1 表示存在故障，2 表示配置或环境错误。
"""

from __future__ import annotations

import argparse
import base64
import json
import os
import shutil
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path
from typing import Dict, Iterable, Optional, Tuple

DEFAULT_DATA_ROOT = Path("/data/nanda-gis")
CONFIG_KEYS = {
    "APP_NAME",
    "DATA_ROOT",
    "WITH_INFRA",
    "REDIS_PASSWORD",
    "MONITOR_USERNAME",
    "MONITOR_PASSWORD",
    "SERVER_HTTP_PORT",
    "WEB_HTTP_PORT",
}
DEFAULT_VALUES = {
    "APP_NAME": "nanda-gis",
    "DATA_ROOT": str(DEFAULT_DATA_ROOT),
    "WITH_INFRA": "1",
    "SERVER_HTTP_PORT": "8080",
    "WEB_HTTP_PORT": "80",
}
INFRA_SERVICES = ["mysql", "redis", "minio", "tdengine", "geoserver", "mqtt"]
APP_SERVICES = ["server", "nginx"]
DISK_FAIL_PERCENT = 95.0
DISK_WARN_PERCENT = 85.0


class ConfigError(RuntimeError):
    """部署配置无法读取或解析。"""


class Checker:
    """记录检查结果并按行输出。"""

    def __init__(self) -> None:
        self.failures = []
        self.warnings = []

    def ok(self, message: str) -> None:
        print(f"[OK] {message}")

    def warn(self, message: str) -> None:
        self.warnings.append(message)
        print(f"[WARN] {message}")

    def fail(self, message: str) -> None:
        self.failures.append(message)
        print(f"[FAIL] {message}")

    @property
    def healthy(self) -> bool:
        return not self.failures


def load_env(path: Path) -> Dict[str, str]:
    """按 deploy.sh 的字面量规则读取 deploy.env，只取巡检需要的键。"""
    values = dict(DEFAULT_VALUES)
    try:
        lines = path.read_text(encoding="utf-8").splitlines()
    except OSError as exc:
        raise ConfigError(f"无法读取配置文件 {path}：{exc}") from exc
    for number, raw in enumerate(lines, 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if "=" not in line:
            raise ConfigError(f"配置第 {number} 行格式错误；仅支持 KEY=VALUE")
        key, value = line.split("=", 1)
        key = key.strip()
        if key not in CONFIG_KEYS:
            continue
        value = value.strip()
        if len(value) >= 2 and value[0] == value[-1] and value[0] in ("'", '"'):
            value = value[1:-1]
        values[key] = value
    return values


def resolve_env_file(explicit: Optional[str], data_root: Path) -> Path:
    """优先使用显式路径；否则根据 current-tag 定位当前成功版本的 deploy.env。"""
    if explicit:
        return Path(explicit)
    current_tag = data_root / ".nanda-gis-deploy" / "current-tag"
    try:
        tag = current_tag.read_text(encoding="utf-8").strip()
    except OSError as exc:
        raise ConfigError(f"未指定 --env-file，且无法读取 {current_tag}：{exc}") from exc
    if not tag:
        raise ConfigError(f"{current_tag} 为空，无法定位当前版本")
    return data_root / "releases" / tag / "deploy.env"


def run_command(
    args: Iterable[str], timeout: int = 10, env: Optional[Dict[str, str]] = None
) -> subprocess.CompletedProcess:
    return subprocess.run(
        list(args),
        check=False,
        capture_output=True,
        text=True,
        timeout=timeout,
        env=env,
    )


def http_get(
    url: str,
    username: str = "",
    password: str = "",
    timeout: int = 5,
) -> Tuple[int, bytes]:
    # 显式禁用代理，避免容器/主机上的 http_proxy 把 127.0.0.1 请求带偏。
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    request = urllib.request.Request(url, headers={"User-Agent": "nanda-gis-health/1.0"})
    if username:
        token = base64.b64encode(f"{username}:{password}".encode("utf-8")).decode("ascii")
        request.add_header("Authorization", f"Basic {token}")
    with opener.open(request, timeout=timeout) as response:
        return response.status, response.read()


def check_containers(values: Dict[str, str], checker: Checker) -> None:
    app_name = values["APP_NAME"]
    expected = list(APP_SERVICES)
    if values.get("WITH_INFRA", "1") == "1":
        expected = INFRA_SERVICES + expected
    try:
        result = run_command(
            [
                "docker",
                "ps",
                "-a",
                "--filter",
                f"label=com.docker.compose.project={app_name}",
                "--format",
                '{{.Label "com.docker.compose.service"}}|{{.Status}}',
            ]
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        checker.fail(f"无法执行 docker ps：{exc}")
        return
    if result.returncode != 0:
        checker.fail(f"docker ps 失败：{result.stderr.strip() or '退出码 ' + str(result.returncode)}")
        return
    statuses: Dict[str, str] = {}
    for line in result.stdout.splitlines():
        if "|" not in line:
            continue
        service, status = line.split("|", 1)
        statuses[service.strip()] = status.strip()
    for service in expected:
        status = statuses.get(service)
        if not status:
            checker.fail(f"容器缺失：{service}")
        elif not status.startswith("Up"):
            checker.fail(f"容器 {service} 未运行：{status}")
        elif "unhealthy" in status:
            checker.fail(f"容器 {service} 不健康：{status}")
        elif "health: starting" in status:
            checker.warn(f"容器 {service} 健康检查启动中：{status}")
        else:
            checker.ok(f"容器 {service}：{status}")


def _inspect_redis(values: Dict[str, str], checker: Checker) -> Optional[str]:
    app_name = values["APP_NAME"]
    try:
        result = run_command(
            [
                "docker",
                "ps",
                "-aq",
                "--filter",
                f"label=com.docker.compose.project={app_name}",
                "--filter",
                "label=com.docker.compose.service=redis",
            ]
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        checker.fail(f"无法查找 Redis 容器：{exc}")
        return None
    if result.returncode != 0:
        checker.fail(f"查找 Redis 容器失败：{result.stderr.strip() or '退出码 ' + str(result.returncode)}")
        return None
    container_ids = result.stdout.split()
    if len(container_ids) != 1:
        checker.fail(f"Redis 容器数量异常：期望 1 个，实际 {len(container_ids)} 个")
        return None
    return container_ids[0]


def check_redis(values: Dict[str, str], checker: Checker) -> None:
    container_id = _inspect_redis(values, checker)
    if container_id is None:
        return
    password = values.get("REDIS_PASSWORD", "")
    command_env = dict(os.environ)
    command_env["REDISCLI_AUTH"] = password
    base_command = [
        "docker",
        "exec",
        "-e",
        "REDISCLI_AUTH",
        container_id,
        "redis-cli",
        "--no-auth-warning",
    ]
    try:
        ping = run_command(base_command + ["ping"], env=command_env)
        if ping.returncode != 0 or ping.stdout.strip() != "PONG":
            checker.fail(f"Redis PING 失败：{ping.stderr.strip() or ping.stdout.strip() or '无响应'}")
            return
        persistence = run_command(base_command + ["info", "persistence"], env=command_env)
    except (OSError, subprocess.TimeoutExpired) as exc:
        checker.fail(f"Redis 命令执行失败：{exc}")
        return
    if persistence.returncode != 0:
        checker.fail(f"Redis INFO persistence 失败：{persistence.stderr.strip() or '退出码 ' + str(persistence.returncode)}")
        return
    info: Dict[str, str] = {}
    for line in persistence.stdout.splitlines():
        if ":" in line:
            key, value = line.split(":", 1)
            info[key.strip()] = value.strip()
    checker.ok("Redis PING：PONG")
    if info.get("loading") != "0":
        checker.fail(f"Redis 仍在加载数据：loading={info.get('loading', 'unknown')}")
    if info.get("aof_enabled") == "1":
        if info.get("aof_last_write_status") != "ok":
            checker.fail(f"Redis AOF 写入异常：aof_last_write_status={info.get('aof_last_write_status', 'unknown')}")
        elif info.get("aof_last_bgrewrite_status") not in (None, "", "ok"):
            checker.fail(f"Redis AOF 重写异常：aof_last_bgrewrite_status={info.get('aof_last_bgrewrite_status')}")
        else:
            checker.ok("Redis AOF 状态：ok")
    else:
        checker.warn("Redis 未开启 AOF；若生产要求持久化请检查配置")
    if info.get("rdb_last_bgsave_status") not in (None, "", "ok"):
        checker.fail(f"Redis RDB 保存异常：rdb_last_bgsave_status={info.get('rdb_last_bgsave_status')}")


def check_backend(values: Dict[str, str], checker: Checker) -> None:
    url = f"http://127.0.0.1:{values.get('SERVER_HTTP_PORT', '8080')}/actuator/health"
    try:
        status, body = http_get(
            url,
            values.get("MONITOR_USERNAME", ""),
            values.get("MONITOR_PASSWORD", ""),
        )
    except (OSError, urllib.error.URLError) as exc:
        checker.fail(f"后端健康检查请求失败：{exc}")
        return
    if status != 200:
        checker.fail(f"后端健康检查返回 HTTP {status}")
        return
    try:
        payload = json.loads(body)
    except (TypeError, ValueError):
        checker.fail("后端健康检查返回非 JSON 内容")
        return
    if payload.get("status") != "UP":
        checker.fail(f"后端健康检查状态异常：{payload.get('status', 'unknown')}")
        return
    checker.ok("后端 /actuator/health：UP")


def check_nginx(values: Dict[str, str], checker: Checker) -> None:
    url = f"http://127.0.0.1:{values.get('WEB_HTTP_PORT', '80')}/index.html"
    try:
        status, body = http_get(url)
    except (OSError, urllib.error.URLError) as exc:
        checker.fail(f"Nginx 首页请求失败：{exc}")
        return
    if status != 200 or not body:
        checker.fail(f"Nginx 首页异常：HTTP {status}，响应 {len(body)} 字节")
        return
    checker.ok(f"Nginx 首页：HTTP 200（{len(body)} 字节）")


def check_api_route(values: Dict[str, str], checker: Checker) -> None:
    """通过 Nginx 探测 /prod-api，避免 upstream DNS 缓存导致接口静默 404。"""
    url = f"http://127.0.0.1:{values.get('WEB_HTTP_PORT', '80')}/prod-api/system/user/getInfo"
    try:
        status, body = http_get(url)
    except (OSError, urllib.error.URLError) as exc:
        checker.fail(f"Nginx /prod-api 探测失败：{exc}")
        return
    if status in (404, 502, 503, 504):
        checker.fail(f"Nginx /prod-api 路由异常：HTTP {status}")
        return
    try:
        payload = json.loads(body)
    except (TypeError, ValueError):
        checker.fail("Nginx /prod-api 返回非 JSON，可能被前端静态页兜底")
        return
    if payload.get("code") == 404:
        checker.fail("Nginx /prod-api 到达后端但路由不存在（检查 proxy_pass 前缀与 upstream）")
        return
    checker.ok(f"Nginx /prod-api 路由：HTTP {status}（code={payload.get('code', 'unknown')}）")


def check_disk(values: Dict[str, str], checker: Checker) -> None:
    data_root = Path(values.get("DATA_ROOT", str(DEFAULT_DATA_ROOT)))
    try:
        usage = shutil.disk_usage(str(data_root))
    except OSError as exc:
        checker.fail(f"无法读取数据盘 {data_root}：{exc}")
        return
    percent = usage.used / usage.total * 100 if usage.total else 0.0
    message = f"数据盘 {data_root} 使用率：{percent:.1f}%（{usage.used}/{usage.total} 字节）"
    if percent >= DISK_FAIL_PERCENT:
        checker.fail(message)
    elif percent >= DISK_WARN_PERCENT:
        checker.warn(message)
    else:
        checker.ok(message)


def main(argv: Optional[Iterable[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="nanda-gis 部署健康巡检（只读）")
    parser.add_argument("--env-file", help="deploy.env 路径；缺省按 DATA_ROOT 的 current-tag 自动定位")
    parser.add_argument("--data-root", default=str(DEFAULT_DATA_ROOT), help="数据根目录，默认 /data/nanda-gis")
    args = parser.parse_args(list(argv) if argv is not None else None)
    try:
        env_file = resolve_env_file(args.env_file, Path(args.data_root))
        values = load_env(env_file)
    except ConfigError as exc:
        print(f"[FAIL] {exc}")
        return 2
    print(f"nanda-gis 健康巡检（配置：{env_file}）")
    checker = Checker()
    check_containers(values, checker)
    check_redis(values, checker)
    check_backend(values, checker)
    check_nginx(values, checker)
    check_api_route(values, checker)
    check_disk(values, checker)
    if not checker.healthy:
        print(f"健康巡检失败：{len(checker.failures)} 项故障，{len(checker.warnings)} 项告警")
        return 1
    suffix = f"，{len(checker.warnings)} 项告警" if checker.warnings else ""
    print(f"健康巡检通过：全部检查正常{suffix}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

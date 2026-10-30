#!/usr/bin/env python3
"""deploy/healthcheck.py 的单元测试。"""

import io
import shutil
import tempfile
import unittest
from collections import namedtuple
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import healthcheck

DiskUsage = namedtuple("DiskUsage", "total used free")


def completed(returncode=0, stdout="", stderr=""):
    return subprocess_completed(returncode, stdout, stderr)


class _Completed:
    def __init__(self, returncode, stdout, stderr):
        self.returncode = returncode
        self.stdout = stdout
        self.stderr = stderr


def subprocess_completed(returncode=0, stdout="", stderr=""):
    return _Completed(returncode, stdout, stderr)


class HealthcheckTest(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory()
        self.root = Path(self.tempdir.name)
        self.env_file = self.root / "deploy.env"
        self.env_file.write_text(
            "APP_NAME=demo-gis\n"
            "DATA_ROOT=%s\n"
            "WITH_INFRA=1\n"
            "REDIS_PASSWORD=redis-secret-123\n"
            "MONITOR_USERNAME=healthcheck\n"
            "MONITOR_PASSWORD=monitor-secret-123\n"
            "SERVER_HTTP_PORT=8080\n"
            "WEB_HTTP_PORT=80\n" % self.root,
            encoding="utf-8",
        )

    def tearDown(self):
        self.tempdir.cleanup()

    def test_load_env_reads_literal_values_only(self):
        values = healthcheck.load_env(self.env_file)
        self.assertEqual(values["APP_NAME"], "demo-gis")
        self.assertEqual(values["REDIS_PASSWORD"], "redis-secret-123")
        self.assertEqual(values["WITH_INFRA"], "1")

    def test_resolve_env_file_uses_current_tag(self):
        state = self.root / ".nanda-gis-deploy"
        state.mkdir()
        (state / "current-tag").write_text("prod-20261023\n", encoding="utf-8")
        release = self.root / "releases" / "prod-20261023"
        release.mkdir(parents=True)
        (release / "deploy.env").write_text("APP_NAME=demo-gis\n", encoding="utf-8")
        self.assertEqual(
            healthcheck.resolve_env_file(None, self.root),
            release / "deploy.env",
        )

    def _fake_run(self, args, timeout=10, env=None):
        args = list(args)
        if args[:3] == ["docker", "ps", "-a"]:
            lines = [
                "%s|Up 2 hours (healthy)" % service
                for service in healthcheck.INFRA_SERVICES + healthcheck.APP_SERVICES
            ]
            return completed(stdout="\n".join(lines) + "\n")
        if args[:3] == ["docker", "ps", "-aq"]:
            return completed(stdout="redis-container-id\n")
        if args[-1] == "ping":
            return completed(stdout="PONG\n")
        if args[-2:] == ["info", "persistence"]:
            return completed(
                stdout=(
                    "loading:0\n"
                    "aof_enabled:1\n"
                    "aof_last_write_status:ok\n"
                    "aof_last_bgrewrite_status:ok\n"
                    "rdb_last_bgsave_status:ok\n"
                )
            )
        return completed(stdout="")

    def _fake_http(self, url, username="", password="", timeout=5):
        if "actuator/health" in url:
            return 200, b'{"status":"UP"}'
        if "/prod-api/system/user/getInfo" in url:
            return 200, b'{"code":401,"data":null,"msg":"login required"}'
        return 200, b"<html>ok</html>"

    def _run_main(self, fake_run=None, fake_http=None):
        output = io.StringIO()
        with mock.patch.object(healthcheck, "run_command", side_effect=fake_run or self._fake_run), \
             mock.patch.object(healthcheck, "http_get", side_effect=fake_http or self._fake_http), \
             mock.patch.object(
                 healthcheck.shutil,
                 "disk_usage",
                 return_value=DiskUsage(100 * 1024 ** 3, 10 * 1024 ** 3, 90 * 1024 ** 3),
             ), redirect_stdout(output):
            code = healthcheck.main(["--env-file", str(self.env_file)])
        return code, output.getvalue()

    def test_healthy_stack_returns_zero(self):
        code, output = self._run_main()
        self.assertEqual(code, 0, output)
        self.assertIn("健康巡检通过", output)

    def test_redis_aof_error_returns_one(self):
        def fake_run(args, timeout=10, env=None):
            result = self._fake_run(args, timeout, env)
            if list(args)[-2:] == ["info", "persistence"]:
                result.stdout = result.stdout.replace("aof_last_write_status:ok", "aof_last_write_status:err")
            return result

        code, output = self._run_main(fake_run)
        self.assertEqual(code, 1, output)
        self.assertIn("Redis AOF 写入异常", output)

    def test_missing_container_returns_one(self):
        def fake_run(args, timeout=10, env=None):
            result = self._fake_run(args, timeout, env)
            if list(args)[:3] == ["docker", "ps", "-a"]:
                result.stdout = "\n".join(
                    "%s|Up 2 hours (healthy)" % service
                    for service in healthcheck.INFRA_SERVICES + healthcheck.APP_SERVICES
                    if service != "nginx"
                ) + "\n"
            return result

        code, output = self._run_main(fake_run)
        self.assertEqual(code, 1, output)
        self.assertIn("容器缺失：nginx", output)

    def test_api_route_404_returns_one(self):
        def fake_http(url, username="", password="", timeout=5):
            if "/prod-api/system/user/getInfo" in url:
                return 404, b"<html>404</html>"
            return self._fake_http(url, username, password, timeout)

        code, output = self._run_main(fake_http=fake_http)
        self.assertEqual(code, 1, output)
        self.assertIn("Nginx /prod-api 路由异常", output)


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""采集全椒县污染源在线监测平台的污水实时数据并持久化。

「实时数据」视图每行是**该站点最新的一条读数**，不是历史快照，
因此要积累历史只能靠按固定间隔轮询。本脚本负责：

1. 轮询「监控数据实时监测」的实时数据视图；
2. 按 ``(企业编码, 排放口, 采样时间)`` 去重，重复的轮询不会写入重复行；
3. 追加到 JSONL 或 SQLite 存储；
4. 输出本次采集的新增条数、覆盖站点数与数据延迟。

用法::

    # 采集一次
    python3 tools/monitor_collector.py --once

    # 每 60 秒采集一次，持续运行
    python3 tools/monitor_collector.py --watch --interval 60

    # 用 SQLite 存储（长时间采集推荐）
    python3 tools/monitor_collector.py --store tools/out/monitor.db --once
"""

from __future__ import annotations

import argparse
import json
import logging
import signal
import sqlite3
import sys
import time
from dataclasses import dataclass
from datetime import datetime
from pathlib import Path
from typing import Any, Iterable

try:  # 作为包的一部分导入（例如被测试引用），复用同一模块实例
    from .monitor_data_crawler import MonitorClient, MonitorError, MonitorRow  # noqa: E402
except ImportError:  # 直接以脚本方式运行
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    from monitor_data_crawler import MonitorClient, MonitorError, MonitorRow  # noqa: E402

LOGGER = logging.getLogger("monitor-collector")

DEFAULT_STORE = Path(__file__).resolve().parent / "out" / "wastewater_realtime.db"

# 页面上无数据的占位符，落库前归一化，便于下游判断「无数据」而非「值为 0」。
EMPTY_MARKERS = {"/", "-", "--", ""}


@dataclass
class Record:
    """一条采集记录。"""

    snapshot_at: str
    corp_code: str
    corp_name: str
    outlet: str
    sampled_at: str
    sampled_at_iso: str
    values: dict[str, str]
    detail_url: str = ""

    @property
    def key(self) -> str:
        """去重键：同一站点同一采样时刻只保留一条。"""
        return f"{self.corp_code}|{self.outlet}|{self.sampled_at}"

    def as_dict(self) -> dict[str, Any]:
        return {
            "snapshot_at": self.snapshot_at,
            "corp_code": self.corp_code,
            "corp_name": self.corp_name,
            "outlet": self.outlet,
            "sampled_at": self.sampled_at,
            "sampled_at_iso": self.sampled_at_iso,
            "values": self.values,
            "detail_url": self.detail_url,
        }


def parse_sampled_at(raw: str) -> str:
    """把页面上的 ``2026/9/15 10:54:00`` 转成 ISO 8601。

    个别站点会带毫秒或用 24:xx 之类的脏值，解析失败就原样返回，
    不能因为一个格式异常丢掉整条记录。
    """
    for fmt in ("%Y/%m/%d %H:%M:%S", "%Y/%m/%d %H:%M", "%Y-%m-%d %H:%M:%S"):
        try:
            return datetime.strptime(raw.strip(), fmt).isoformat(sep=" ")
        except ValueError:
            continue
    return raw


def to_records(rows: Iterable[MonitorRow], snapshot_at: datetime) -> list[Record]:
    stamp = snapshot_at.isoformat(sep=" ", timespec="seconds")
    records: list[Record] = []
    for row in rows:
        corp_name = row.values.get("污染企业", "")
        outlet = row.values.get("排放口", "")
        sampled = row.sampled_at or ""
        if not sampled:
            LOGGER.warning("跳过无采样时间的行：%s / %s", corp_name, outlet)
            continue
        if not row.corp_code:
            # 极少数行没有下钻链接，退化成名称+排口做键，避免把数据整条丢掉。
            LOGGER.debug("行缺少企业编码，用名称兜底：%s", corp_name)
        records.append(
            Record(
                snapshot_at=stamp,
                corp_code=row.corp_code or corp_name,
                corp_name=corp_name,
                outlet=outlet,
                sampled_at=sampled,
                sampled_at_iso=parse_sampled_at(sampled),
                values={
                    k: ("/" if v in EMPTY_MARKERS else v)
                    for k, v in row.values.items()
                },
                detail_url=row.detail_url,
            )
        )
    return records


# ---------------------------------------------------------------------- 存储


class Store:
    """采集结果存储接口。"""

    def existing_keys(self) -> set[str]:
        raise NotImplementedError

    def append(self, records: list[Record]) -> None:
        raise NotImplementedError

    def count(self) -> int:
        raise NotImplementedError

    def close(self) -> None:
        pass


class JsonlStore(Store):
    """按行追加的 JSONL，便于流式消费与 diff。

    每次写入前要把已有键读进内存，条数很大时（数月量级）建议换 SQLite。
    """

    def __init__(self, path: Path) -> None:
        self.path = path
        self.path.parent.mkdir(parents=True, exist_ok=True)

    def existing_keys(self) -> set[str]:
        keys: set[str] = set()
        if not self.path.exists():
            return keys
        with self.path.open(encoding="utf-8") as fh:
            for line in fh:
                line = line.strip()
                if not line:
                    continue
                try:
                    obj = json.loads(line)
                except json.JSONDecodeError:
                    continue
                keys.add(
                    f"{obj.get('corp_code','')}|{obj.get('outlet','')}|{obj.get('sampled_at','')}"
                )
        return keys

    def append(self, records: list[Record]) -> None:
        with self.path.open("a", encoding="utf-8") as fh:
            for rec in records:
                fh.write(json.dumps(rec.as_dict(), ensure_ascii=False) + "\n")

    def count(self) -> int:
        if not self.path.exists():
            return 0
        with self.path.open(encoding="utf-8") as fh:
            return sum(1 for line in fh if line.strip())


class SqliteStore(Store):
    """SQLite 存储，主键天然去重，适合长期采集。"""

    SCHEMA = """
    CREATE TABLE IF NOT EXISTS wastewater_reading (
        corp_code   TEXT NOT NULL,
        outlet      TEXT NOT NULL,
        sampled_at  TEXT NOT NULL,
        snapshot_at TEXT NOT NULL,
        corp_name   TEXT NOT NULL,
        sampled_iso TEXT NOT NULL,
        values_json TEXT NOT NULL,
        detail_url  TEXT,
        PRIMARY KEY (corp_code, outlet, sampled_at)
    ) WITHOUT ROWID;
    CREATE INDEX IF NOT EXISTS idx_reading_sampled ON wastewater_reading(sampled_at);
    CREATE INDEX IF NOT EXISTS idx_reading_snapshot ON wastewater_reading(snapshot_at);
    """

    def __init__(self, path: Path) -> None:
        self.path = path
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self.conn = sqlite3.connect(self.path)
        self.conn.executescript(self.SCHEMA)
        self.conn.commit()

    def existing_keys(self) -> set[str]:
        return set()

    def append(self, records: list[Record]) -> None:
        self.conn.executemany(
            "INSERT OR IGNORE INTO wastewater_reading "
            "(corp_code, outlet, sampled_at, snapshot_at, corp_name, "
            " sampled_iso, values_json, detail_url) "
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            [
                (
                    r.corp_code,
                    r.outlet,
                    r.sampled_at,
                    r.snapshot_at,
                    r.corp_name,
                    r.sampled_at_iso,
                    json.dumps(r.values, ensure_ascii=False),
                    r.detail_url,
                )
                for r in records
            ],
        )
        self.conn.commit()

    def count(self) -> int:
        cur = self.conn.execute("SELECT COUNT(*) FROM wastewater_reading")
        return int(cur.fetchone()[0])

    def close(self) -> None:
        self.conn.close()


def open_store(path: Path) -> Store:
    suffix = path.suffix.lower()
    if suffix in (".db", ".sqlite", ".sqlite3"):
        return SqliteStore(path)
    if suffix in (".jsonl", ".ndjson"):
        return JsonlStore(path)
    raise MonitorError(f"无法识别的存储扩展名 {suffix!r}；请用 .db / .sqlite / .jsonl")


# ---------------------------------------------------------------------- 采集


@dataclass
class CollectResult:
    fetched: int
    inserted: int
    skipped: int
    latest_sample: str
    lag_seconds: float | None
    total: int


def collect_once(
    client: MonitorClient,
    store: Store,
    tab: str,
    period: str,
    now: datetime | None = None,
) -> CollectResult:
    rows, _ = client.query(tab=tab, period=period)
    # 平台服务器时钟可能与本机有分钟级偏差，优先用响应头 Date 校准，
    # 否则「数据延迟」会算出负数。
    reference = now or client.server_time or datetime.now()
    records = to_records(rows, reference)

    if isinstance(store, SqliteStore):
        # 主键去重交给数据库，用写入前后的计数差算真实新增数。
        before = store.count()
        store.append(records)
        total = store.count()
        inserted = total - before
    else:
        # JSONL 逐行比对：已读进内存的键集合大小即历史条数，无需再扫一遍文件。
        known = store.existing_keys()
        fresh = [r for r in records if r.key not in known]
        store.append(fresh)
        inserted = len(fresh)
        total = len(known) + inserted

    latest = max((r.sampled_at_iso for r in records), default="")
    lag: float | None = None
    if latest:
        try:
            # 即使校准过，秒级抖动仍可能让差值微负；负数没有意义，归零。
            lag = max(0.0, (reference - datetime.fromisoformat(latest)).total_seconds())
        except ValueError:
            lag = None

    return CollectResult(
        fetched=len(records),
        inserted=inserted,
        skipped=len(records) - inserted,
        latest_sample=latest,
        lag_seconds=lag,
        total=total,
    )


def format_status(res: CollectResult, store_path: Path) -> str:
    lag = f"{res.lag_seconds:.0f}s" if res.lag_seconds is not None else "未知"
    return (
        f"抓取 {res.fetched} 条 | 新增 {res.inserted} | 重复 {res.skipped} | "
        f"累计 {res.total} | 最新采样 {res.latest_sample}（延迟 {lag}）| {store_path}"
    )


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="采集污水实时监测数据")
    p.add_argument("--store", type=Path, default=DEFAULT_STORE, help="存储路径")
    p.add_argument("--tab", default="污水", help="类型，默认污水")
    p.add_argument("--period", default="实时数据", help="时间类型，默认实时数据")
    p.add_argument("--once", action="store_true", help="只采集一次（默认行为）")
    p.add_argument("--watch", action="store_true", help="持续采集，配合 --interval")
    p.add_argument("--interval", type=float, default=60.0, help="轮询间隔秒数，默认 60")
    p.add_argument("--username", default="jkq", help="登录账号")
    p.add_argument("--password", default="qjjkq@2020", help="登录密码")
    p.add_argument("--base-url", default=None, help="站点根地址")
    p.add_argument("--keep-going", action="store_true", help="watch 模式下单次失败不退出")
    p.add_argument("--quiet", action="store_true", help="只输出状态行")
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    logging.basicConfig(
        level=logging.WARNING if args.quiet else logging.INFO,
        format="%(asctime)s %(levelname)s %(message)s",
    )

    store = open_store(args.store)
    kwargs: dict[str, Any] = {"username": args.username, "password": args.password}
    if args.base_url:
        kwargs["base_url"] = args.base_url
    client = MonitorClient(**kwargs)

    stop = {"flag": False}

    def _handle(signum, _frame):  # noqa: ANN001
        LOGGER.info("收到信号 %s，准备退出", signum)
        stop["flag"] = True

    signal.signal(signal.SIGINT, _handle)
    signal.signal(signal.SIGTERM, _handle)

    try:
        while True:
            try:
                res = collect_once(client, store, args.tab, args.period)
                print(format_status(res, args.store), flush=True)
            except (MonitorError, OSError) as exc:
                LOGGER.error("采集失败：%s", exc)
                if not args.watch or not args.keep_going:
                    return 1
            if not args.watch or stop["flag"]:
                return 0
            # 用可中断的等待，Ctrl-C 能立刻退出而不是等满一个周期。
            deadline = time.monotonic() + args.interval
            while time.monotonic() < deadline and not stop["flag"]:
                time.sleep(min(1.0, deadline - time.monotonic()))
    finally:
        store.close()


if __name__ == "__main__":
    sys.exit(main())

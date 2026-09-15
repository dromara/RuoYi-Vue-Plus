from datetime import datetime
from pathlib import Path

import pytest

from tools.monitor_collector import (
    CollectResult,
    JsonlStore,
    SqliteStore,
    collect_once,
    format_status,
    open_store,
    parse_sampled_at,
    to_records,
)
from tools.monitor_data_crawler import MonitorError, MonitorRow


def make_row(
    code: str = "341124007",
    name: str = "滁州温氏畜牧有限公司大苏猪场",
    outlet: str = "污水总排口",
    sampled: str = "2026/9/15 10:54:00",
    flow: str = "17.96",
) -> MonitorRow:
    return MonitorRow(
        corp_code=code,
        values={
            "污染企业": name,
            "排放口": outlet,
            "采样时间": sampled,
            "污水流量(l/s)": flow,
            "COD(mg/l)": "64.8",
        },
        sampled_at=sampled,
    )


class FakeClient:
    """替身客户端：不联网，按脚本返回不同批次的页面数据。"""

    def __init__(self, batches: list[list[MonitorRow]], server_time: datetime | None = None):
        self.batches = batches
        self.calls = 0
        self.server_time = server_time

    def query(self, tab: str = "", period: str = "", **_: object):
        batch = self.batches[min(self.calls, len(self.batches) - 1)]
        self.calls += 1
        return batch, []


# ------------------------------------------------------------------ 时间解析


def test_parse_sampled_at_returns_iso() -> None:
    assert parse_sampled_at("2026/9/15 10:54:00") == "2026-09-15 10:54:00"


def test_parse_sampled_at_tolerates_other_formats() -> None:
    # 个别站点秒位缺失或用了短横线。
    assert parse_sampled_at("2026/9/15 10:54") == "2026-09-15 10:54:00"
    assert parse_sampled_at("2026-09-15 10:54:00") == "2026-09-15 10:54:00"


def test_parse_sampled_at_keeps_dirty_value_instead_of_dropping() -> None:
    # 解析不了就原样返回：宁可保留脏值，也不能让整条记录消失。
    assert parse_sampled_at("2026/9/15 24:61:00") == "2026/9/15 24:61:00"


# ------------------------------------------------------------------ 记录构造


def test_to_records_builds_dedup_key() -> None:
    recs = to_records([make_row()], datetime(2026, 9, 15, 10, 55, 0))
    assert recs[0].key == "341124007|污水总排口|2026/9/15 10:54:00"
    assert recs[0].snapshot_at == "2026-09-15 10:55:00"


def test_to_records_normalizes_empty_markers() -> None:
    row = make_row()
    row.values["COD(mg/l)"] = "/"
    recs = to_records([row], datetime(2026, 9, 15, 10, 55, 0))
    assert recs[0].values["COD(mg/l)"] == "/"


def test_to_records_skips_rows_without_sampled_time() -> None:
    rows = [make_row(), make_row(code="X", sampled="")]
    recs = to_records(rows, datetime(2026, 9, 15, 10, 55, 0))
    assert len(recs) == 1


def test_to_records_falls_back_to_name_when_code_missing() -> None:
    # 少数行没有下钻链接，退化成企业名做键，不能整条丢弃。
    recs = to_records([make_row(code="")], datetime(2026, 9, 15, 10, 55, 0))
    assert recs[0].key.startswith("滁州温氏畜牧有限公司大苏猪场|")


# ------------------------------------------------------------------ 去重与存储


def test_jsonl_store_dedups_across_runs(tmp_path: Path) -> None:
    store = JsonlStore(tmp_path / "a.jsonl")
    client = FakeClient([[make_row()]])
    now = datetime(2026, 9, 15, 10, 55, 0)

    first = collect_once(client, store, "污水", "实时数据", now=now)
    second = collect_once(client, store, "污水", "实时数据", now=now)

    assert first.inserted == 1
    assert second.inserted == 0
    assert second.skipped == 1
    assert store.count() == 1


def test_jsonl_store_inserts_genuinely_new_sample(tmp_path: Path) -> None:
    store = JsonlStore(tmp_path / "a.jsonl")
    now = datetime(2026, 9, 15, 10, 55, 0)
    collect_once(FakeClient([[make_row()]]), store, "污水", "实时数据", now=now)
    # 下一分钟的新读数必须写入。
    later = FakeClient([[make_row(sampled="2026/9/15 10:55:00", flow="18.10")]])
    res = collect_once(later, store, "污水", "实时数据", now=now)

    assert res.inserted == 1
    assert store.count() == 2


def test_sqlite_store_dedups_via_primary_key(tmp_path: Path) -> None:
    path = tmp_path / "a.db"
    store = SqliteStore(path)
    now = datetime(2026, 9, 15, 10, 55, 0)

    first = collect_once(FakeClient([[make_row()]]), store, "污水", "实时数据", now=now)
    second = collect_once(FakeClient([[make_row()]]), store, "污水", "实时数据", now=now)

    assert first.inserted == 1
    assert second.inserted == 0
    assert store.count() == 1
    store.close()


def test_sqlite_and_jsonl_agree_on_dedup_count(tmp_path: Path) -> None:
    """两种存储的去重结果必须一致，否则统计口径会互相矛盾。"""
    rows_batch = [make_row(), make_row(code="341124025", name="全椒县化工集中区污水厂")]
    now = datetime(2026, 9, 15, 10, 55, 0)

    jsonl = JsonlStore(tmp_path / "a.jsonl")
    sqlite = SqliteStore(tmp_path / "a.db")
    for _ in range(2):
        j = collect_once(FakeClient([rows_batch]), jsonl, "污水", "实时数据", now=now)
        s = collect_once(FakeClient([rows_batch]), sqlite, "污水", "实时数据", now=now)
        assert j.inserted == s.inserted
    assert jsonl.count() == sqlite.count()
    sqlite.close()


def test_open_store_picks_backend_by_extension(tmp_path: Path) -> None:
    assert isinstance(open_store(tmp_path / "x.jsonl"), JsonlStore)
    assert isinstance(open_store(tmp_path / "x.db"), SqliteStore)
    with pytest.raises(MonitorError):
        open_store(tmp_path / "x.txt")


# ------------------------------------------------------------------ 延迟指标


def test_lag_uses_server_clock_to_avoid_negative_value(tmp_path: Path) -> None:
    """平台时钟比本机快时，用本机时间算延迟会得到负数。"""
    server_now = datetime(2026, 9, 15, 10, 57, 0)
    store = JsonlStore(tmp_path / "lag.jsonl")
    client = FakeClient([[make_row(sampled="2026/9/15 10:54:00")]], server_time=server_now)

    res = collect_once(client, store, "污水", "实时数据", now=server_now)
    assert res.lag_seconds == pytest.approx(180.0)


def test_lag_never_negative(tmp_path: Path) -> None:
    # 站点采样时间落在参考时刻之后（秒级抖动）时归零，而不是报负数。
    now = datetime(2026, 9, 15, 10, 54, 0)
    store = JsonlStore(tmp_path / "lag2.jsonl")
    res = collect_once(
        FakeClient([[make_row(sampled="2026/9/15 10:54:30")]]),
        store,
        "污水",
        "实时数据",
        now=now,
    )
    assert res.lag_seconds == 0.0


def test_status_line_reports_all_counters(tmp_path: Path) -> None:
    res = CollectResult(
        fetched=49,
        inserted=2,
        skipped=47,
        latest_sample="2026-09-15 10:54:00",
        lag_seconds=164.0,
        total=51,
    )
    line = format_status(res, tmp_path / "a.jsonl")
    for token in ("抓取 49", "新增 2", "重复 47", "累计 51", "延迟 164s"):
        assert token in line


def test_watch_interval_is_positive() -> None:
    from tools.monitor_collector import build_parser

    args = build_parser().parse_args(["--watch"])
    assert args.interval > 0
    assert args.tab == "污水"
    assert args.period == "实时数据"

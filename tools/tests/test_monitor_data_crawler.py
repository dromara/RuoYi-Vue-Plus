from pathlib import Path

import pytest
from bs4 import BeautifulSoup

from tools.monitor_data_crawler import (
    MonitorClient,
    MonitorError,
    SiteError,
    TAB_OPTIONS,
    PERIOD_OPTIONS,
)

FIXTURES = Path(__file__).parent / "fixtures"


def load(name: str) -> BeautifulSoup:
    return BeautifulSoup((FIXTURES / name).read_text(encoding="utf-8"), "lxml")


def test_wastewater_table_is_parsed_without_wrapper_row() -> None:
    """数据表被外层容器 table 包着，不能把容器整行当成表头。"""
    rows, header = MonitorClient.parse_table(load("monitor_pmc_wastewater.html"))

    assert header == [
        "污染企业",
        "排放口",
        "采样时间",
        "污水流量(t)",
        "COD(mg/l)",
        "氨氮(mg/l)",
        "TOC(mg/l)",
        "PH值(无量纲)",
        "总磷(mg/l)",
    ]
    # 表头不得混进数据行。
    assert len(rows) == 3
    assert all(r.values["污染企业"] != "污染企业" for r in rows)


def test_values_map_to_their_own_column() -> None:
    """列错位会让下游把氨氮读成 COD，必须逐列核对。"""
    rows, _ = MonitorClient.parse_table(load("monitor_pmc_wastewater.html"))
    first = rows[0]

    assert first.values["污染企业"] == "滁州温氏畜牧有限公司大苏猪场"
    assert first.values["排放口"] == "污水总排口"
    assert first.values["采样时间"] == "2026/9/15 9:00:00"
    assert first.values["污水流量(t)"] == "17.96"
    assert first.values["COD(mg/l)"] == "64.8"
    assert first.values["氨氮(mg/l)"] == "8.85"
    assert first.sampled_at == "2026/9/15 9:00:00"


def test_corp_code_read_from_href_not_onclick() -> None:
    """企业编码挂在 <a href="javascript:OpenDetail(...)">，不是 onclick。"""
    rows, _ = MonitorClient.parse_table(load("monitor_pmc_wastewater.html"))

    assert [r.corp_code for r in rows] == [
        "341124007",
        "341124025",
        "91341124MA2T8M0Y9M",
    ]
    assert all(r.corp_code for r in rows)


def test_detail_url_is_built_and_quoted() -> None:
    rows, _ = MonitorClient.parse_table(load("monitor_pmc_wastewater.html"))
    url = rows[0].detail_url

    assert url.startswith("/PMC/MonitorData/MonitorData.aspx?pollution_code=341124007")
    # 中文企业名必须 URL 编码，否则下钻会 404。
    assert "%" in url and "滁州温氏" not in url


def test_wastegas_columns_differ_from_wastewater() -> None:
    """同一页面切换类型后列会变，字段名必须跟着表头走。"""
    rows, header = MonitorClient.parse_table(load("monitor_pmc_wastegas.html"))

    assert header == [
        "污染企业",
        "排放口",
        "采样时间",
        "废气流量(m3)",
        "SO2(mg/m3)",
        "烟尘(mg/m3)",
        "氮氧化物(mg/m3)",
        "CO(mg/m3)",
    ]
    assert len(rows) == 2
    assert rows[0].values["废气流量(m3)"] == "141120.01"
    assert rows[0].values["氮氧化物(mg/m3)"] == "/"


def test_empty_cell_normalized_to_slash() -> None:
    rows, _ = MonitorClient.parse_table(load("monitor_pmc_wastewater.html"))
    # 页面用 &nbsp; 表示无数据，解析后统一成 "/"。
    assert rows[0].values["TOC(mg/l)"] == "/"
    assert rows[0].values["总磷(mg/l)"] == "/"


def test_parser_returns_empty_on_missing_table() -> None:
    rows, header = MonitorClient.parse_table(BeautifulSoup("<html></html>", "lxml"))
    assert rows == []
    assert header == []


def test_site_error_page_is_detected() -> None:
    """「废气 + 实时数据」服务端会直接吐错误页，重试无意义。"""
    soup = BeautifulSoup(
        "<html><body>您访问的页面不能正常显示，请联系系统管理员。 返回登录页</body></html>",
        "lxml",
    )
    with pytest.raises(SiteError):
        MonitorClient._assert_logged_in(soup, "/PMC/Report/pmc/PMCDefault.aspx")


def test_expired_session_is_detected() -> None:
    soup = BeautifulSoup(
        "<html><script>alert('您未登录或登录已超时！');top.location.href='/Login.aspx';</script></html>",
        "lxml",
    )
    with pytest.raises(MonitorError) as exc:
        MonitorClient._assert_logged_in(soup, "/PMC/Report/pmc/PMCDefault.aspx")
    # 会话失效是普通错误（可重试），不能当成 SiteError 直接放弃。
    assert not isinstance(exc.value, SiteError)


def test_unknown_filter_rejected_before_network_call() -> None:
    client = MonitorClient("u", "p")
    with pytest.raises(MonitorError):
        client.query(tab="废水", period="小时数据")
    with pytest.raises(MonitorError):
        client.query(tab="污水", period="秒数据")


def test_filter_option_maps_are_complete() -> None:
    assert set(TAB_OPTIONS) == {"污水", "废气"}
    assert set(PERIOD_OPTIONS) == {"实时数据", "分钟数据", "小时数据", "日数据"}
    # 控件 ID 是 __EVENTTARGET 的值，重复会导致回传打到错误的按钮。
    controls = [c for _, c in TAB_OPTIONS.values()] + [
        c for _, c in PERIOD_OPTIONS.values()
    ]
    assert len(controls) == len(set(controls))

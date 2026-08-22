from pathlib import Path

import openpyxl

from tools.enterprise_info_crawler import (
    PublicSearchClient,
    TARGET_FIELDS,
    _search_result_text,
    crawl_workbook,
    extract_fields_from_text,
    extract_fields_from_search_text,
    normalize_date,
    write_results,
)


def create_fixture_workbook(path: Path, names: list[str]) -> None:
    workbook = openpyxl.Workbook()
    sheet = workbook.active
    sheet.title = "企业基础信息"
    headers = ["企业名称", *TARGET_FIELDS]
    sheet.append(headers)
    for name in names:
        sheet.append([name, *([None] * len(TARGET_FIELDS))])
    workbook.save(path)


def read_company_names(path: Path) -> list[str]:
    workbook = openpyxl.load_workbook(path, read_only=True, data_only=True)
    sheet = workbook.active
    return [row[0] for row in sheet.iter_rows(min_row=2, values_only=True)]


def test_extracts_labeled_fields_and_normalizes_date() -> None:
    text = (
        "统一社会信用代码：91340100MA2ABC1234 法定代表人：张三 "
        "所属行业：食品制造业 经营范围：食品生产；销售。 "
        "排水许可编号：皖排水字2024-001 排水许可开始日期：2024年1月2日 "
        "排水许可结束日期：2027-01-01 联系人：李四 联系电话：13800138000 "
        "邮箱：contact@example.com"
    )

    fields = extract_fields_from_text(text)

    assert fields["统一社会信用代码"] == "91340100MA2ABC1234"
    assert fields["法定代表人"] == "张三"
    assert fields["所属行业"] == "食品制造业"
    assert fields["经营范围"] == "食品生产；销售。"
    assert fields["排水许可开始日期"] == "2024-01-02"
    assert fields["排水许可结束日期"] == "2027-01-01"
    assert fields["联系人"] == "李四"
    assert fields["联系电话"] == "13800138000"
    assert fields["邮箱"] == "contact@example.com"


def test_unknown_fields_are_empty() -> None:
    fields = extract_fields_from_text("企业名称：孤山林场")

    assert all(value == "" for value in fields.values())


def test_normalize_date_supports_chinese_and_iso_values() -> None:
    assert normalize_date("2024年1月2日") == "2024-01-02"
    assert normalize_date("2027/1/12") == "2027-01-12"
    assert normalize_date("2027-01-01") == "2027-01-01"
    assert normalize_date("无") == ""


def test_write_results_preserves_input_order_and_duplicate_rows(tmp_path: Path) -> None:
    source = tmp_path / "source.xlsx"
    output = tmp_path / "output.xlsx"
    create_fixture_workbook(source, ["甲公司", "乙公司", "甲公司"])

    write_results(
        source,
        output,
        {
            "甲公司": {"统一社会信用代码": "A"},
            "乙公司": {"统一社会信用代码": "B"},
        },
    )

    assert read_company_names(output) == ["甲公司", "乙公司", "甲公司"]
    workbook = openpyxl.load_workbook(output, read_only=True, data_only=True)
    rows = list(workbook.active.iter_rows(min_row=2, values_only=True))
    assert [row[1] for row in rows] == ["A", "B", "A"]


class FakeResponse:
    def __init__(self, status_code: int, text: str, url: str = "https://example.test/result") -> None:
        self.status_code = status_code
        self.text = text
        self.url = url
        self.apparent_encoding = "utf-8"


class FakeSession:
    def __init__(self, response: FakeResponse) -> None:
        self.response = response
        self.calls: list[str] = []

    def get(self, url: str, **kwargs):
        self.calls.append(url)
        return self.response


def test_search_returns_empty_text_for_non_200_response(tmp_path: Path) -> None:
    session = FakeSession(FakeResponse(503, "temporarily unavailable"))
    client = PublicSearchClient(
        cache_path=tmp_path / "cache.json",
        session=session,
        sources=("https://example.test/search?q={query}",),
        retries=1,
    )

    assert client.search("甲公司") == ""
    assert len(session.calls) == 1


def test_search_cache_avoids_second_request(tmp_path: Path) -> None:
    html = "<html><body><div class='b_algo'>甲公司 统一社会信用代码：91340100MA2ABC1234</div></body></html>"
    session = FakeSession(FakeResponse(200, html))
    client = PublicSearchClient(
        cache_path=tmp_path / "cache.json",
        session=session,
        sources=("https://example.test/search?q={query}",),
        retries=1,
    )

    first = client.search("甲公司")
    second = client.search("甲公司")

    assert first == second
    assert "统一社会信用代码" in first
    assert len(session.calls) == 1


def test_challenge_response_is_not_cached(tmp_path: Path) -> None:
    session = FakeSession(
        FakeResponse(
            200,
            "请输入验证码",
            url="https://www.sogou.com/antispider/?from=search",
        )
    )
    client = PublicSearchClient(
        cache_path=tmp_path / "cache.json",
        session=session,
        sources=("https://www.sogou.com/web?query={query}",),
        retries=1,
    )

    assert client.search("甲公司") == ""
    assert client.search("甲公司") == ""
    assert len(session.calls) == 2


def test_360_source_only_uses_credit_code_query(tmp_path: Path) -> None:
    html = "<div class='res-list'>甲公司 统一社会信用代码 91340100MA2ABC1234</div>"
    session = FakeSession(FakeResponse(200, html))
    client = PublicSearchClient(
        cache_path=tmp_path / "cache.json",
        session=session,
        sources=("https://www.so.com/s?q={query}",),
        retries=1,
    )

    client.search("甲公司")

    assert len(session.calls) == 1
    assert "%E7%BB%9F%E4%B8%80%E7%A4%BE%E4%BC%9A%E4%BF%A1%E7%94%A8%E4%BB%A3%E7%A0%81" in session.calls[0]


def test_crawl_queries_duplicate_company_once_and_keeps_rows(tmp_path: Path) -> None:
    source = tmp_path / "source.xlsx"
    output = tmp_path / "output.xlsx"
    cache = tmp_path / "cache.json"
    create_fixture_workbook(source, ["甲公司", "乙公司", "甲公司"])
    session = FakeSession(FakeResponse(200, "甲公司 统一社会信用代码：91340100MA2ABC1234"))
    client = PublicSearchClient(
        cache_path=cache,
        session=session,
        sources=("https://example.test/search?q={query}",),
        retries=1,
    )

    results = crawl_workbook(source, output, cache, delay_seconds=0, client=client)

    assert set(results) == {"甲公司", "乙公司"}
    assert len(session.calls) == 2
    assert read_company_names(output) == ["甲公司", "乙公司", "甲公司"]


def test_rejects_search_navigation_text_as_contact_fields() -> None:
    text = (
        "安徽国登管业科技有限公司 联系电话：、公司地址、公司邮箱网址、 公司经 ... "
        "邮箱：疑似实控人： 地址：安徽省滁州市全椒县经济开发区经五路 "
        "法定代表人：/股东/高管信息-企知道 李伟利在多家企业中"
    )

    fields = extract_fields_from_text(text)

    assert fields["法定代表人"] == ""
    assert fields["联系电话"] == ""
    assert fields["邮箱"] == ""


def test_contact_fields_require_expected_formats() -> None:
    fields = extract_fields_from_text(
        "企业名称：甲公司 联系人：李四 联系电话：13800138000 邮箱：contact@example.com"
    )

    assert fields["联系人"] == "李四"
    assert fields["联系电话"] == "13800138000"
    assert fields["邮箱"] == "contact@example.com"


def test_parses_sogou_enterprise_knowledge_card_boundaries() -> None:
    text = (
        "滁州国登管业科技有限公司 2014年07月07日成立 "
        "法定代表人：李伟利 登记状态：存续（在营、开业、在册） "
        "注册资本：2400万元人民币 企业地址：安徽省滁州市全椒县经济开发区经五路 "
        "经营范围：塑料管材、管件、钢带缠绕管材的研发、生产、销售;废旧物资回收、利用、销售)。 "
        "工商信息 股东信息 变更记录 财务信息 2位相关人员"
    )

    fields = extract_fields_from_text(text)

    assert fields["法定代表人"] == "李伟利"
    assert fields["经营范围"] == "塑料管材、管件、钢带缠绕管材的研发、生产、销售;废旧物资回收、利用、销售)。"


def test_parses_360_credit_code_card() -> None:
    text = (
        "滁州国登管业科技有限公司 - 爱企查 企业 名称 滁州国登管业科技有限公司 "
        "统一社会信用代码 913411243962033560 法定代表人 李伟利 "
        "经营状态 开业 成立日期 2014-07-07 行政区划 安徽省滁州市全椒县"
    )

    fields = extract_fields_from_text(text)

    assert fields["统一社会信用代码"] == "913411243962033560"
    assert fields["法定代表人"] == "李伟利"


def test_search_result_text_extracts_360_result_blocks() -> None:
    html = (
        "<html><body><div class='res-list'>其他企业统一社会信用代码 000000000000000000</div>"
        "<div class='res-list'>滁州国登管业科技有限公司 统一社会信用代码 913411243962033560</div></body></html>"
    )

    text = _search_result_text(html, "滁州国登管业科技有限公司")

    assert text == "滁州国登管业科技有限公司 统一社会信用代码 913411243962033560"


def test_search_result_text_extracts_mobile_sogou_result_blocks() -> None:
    html = (
        "<div id='sogou_vr_1'>其他企业 unrelated</div>"
        "<div id='sogou_vr_2'>甲公司 法定代表人：张三 经营范围：生产销售</div>"
    )

    text = _search_result_text(html, "甲公司")

    assert text == "甲公司 法定代表人：张三 经营范围：生产销售"


def test_search_uses_company_name_without_address_for_primary_query(tmp_path: Path) -> None:
    html = "<html><body><div class='b_algo'>甲公司 法定代表人：张三</div></body></html>"
    session = FakeSession(FakeResponse(200, html))
    client = PublicSearchClient(
        cache_path=tmp_path / "cache.json",
        session=session,
        sources=("https://example.test/search?q={query}",),
        retries=1,
    )

    client.search("甲公司", "安徽省滁州市全椒县很长的地址")

    assert "%E7%94%B2%E5%85%AC%E5%8F%B8" in session.calls[0]
    assert "%E5%AE%89%E5%BE%BD" not in session.calls[0]


def test_search_text_parses_each_result_block_independently() -> None:
    text = (
        "其他公司 统一社会信用代码 000000000000000000 法定代表人 王五\n"
        "甲公司 统一社会信用代码 91340100MA2ABC1234 法定代表人 张三"
    )

    fields = extract_fields_from_search_text(text, "甲公司")

    assert fields["统一社会信用代码"] == "91340100MA2ABC1234"
    assert fields["法定代表人"] == "张三"


def test_search_text_matches_company_name_ignoring_inserted_spaces() -> None:
    text = (
        "全椒县 腾跃工艺品 有限 公司怎么样 - 企查查，"
        "法定代表人为许道琴，统一 社会 信用 代码 为91341124MA2UJND15C，"
        "属于以从事制造业为主的企业。"
    )

    fields = extract_fields_from_search_text(text, "全椒县腾跃工艺品有限公司")

    assert fields["统一社会信用代码"] == "91341124MA2UJND15C"
    assert fields["法定代表人"] == "许道琴"
    assert fields["所属行业"] == "制造业"


def test_parses_business_scope_from_aiqicha_sentence() -> None:
    text = (
        "全椒县腾跃工艺品有限公司成立于2020年03月18日，目前处于开业状态，"
        "经营范围包括工艺品、玩具、宠物用品、服装生产、加工、销售。"
        "许道琴他投资的2家公司"
    )

    fields = extract_fields_from_search_text(text, "全椒县腾跃工艺品有限公司")

    assert fields["法定代表人"] == "许道琴"
    assert fields["经营范围"] == "工艺品、玩具、宠物用品、服装生产、加工、销售。"

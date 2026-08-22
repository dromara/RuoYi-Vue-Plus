# 企业公开信息抓取 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 保留一个可重复运行的 Python 脚本，从企业导入模板的公开网页信息中补齐企业字段，并按原 Excel 顺序输出结果。

**Architecture:** `tools/enterprise_info_crawler.py` 负责 Excel 读写、搜索请求、缓存、HTML 字段提取和批量编排。网络请求只访问无需登录的 Bing/Sogou 公开结果，字段提取是纯函数，未知字段写空字符串。`tools/tests/` 使用 pytest 覆盖解析和顺序保持，真实网络运行作为单独验收步骤。

**Tech Stack:** Python 3.9+, `openpyxl`, `requests`, `beautifulsoup4`（若未安装，脚本启动时给出明确提示），pytest。

## Global Constraints

- 输入固定为 `/Users/ahao/Downloads/企业导入模板.xlsx`，默认输出 `/Users/ahao/Downloads/企业导入模板_爬取结果.xlsx`。
- 保留工作表、原列和原行顺序；只填充目标字段的空单元格，不覆盖已有值。
- 目标字段查不到、页面受限或无法确认匹配时写入空字符串。
- 不绕过验证码、不提交表单、不访问需要登录的页面。
- 重复企业名称复用缓存结果，但每一行都单独写回。
- 不修改现有 GIS 业务代码和用户已有未提交文件。

### Task 1: 建立字段解析与 Excel 顺序测试

**Files:**
- Create: `tools/tests/test_enterprise_info_crawler.py`
- Create: `tools/tests/fixtures/company_snippet.html`

**Interfaces:**
- Tests will import `normalize_text`, `extract_fields_from_text`, `normalize_date`, and `write_results` from `tools.enterprise_info_crawler`.

- [ ] **Step 1: Write the failing tests**

```python
def test_extracts_labeled_fields_and_normalizes_date():
    fields = extract_fields_from_text("统一社会信用代码：91340100MA2ABC1234 法定代表人：张三 所属行业：食品制造业 经营范围：食品生产；销售。排水许可编号：皖排水字2024-001 许可开始日期：2024年1月2日 许可结束日期：2027-01-01")
    assert fields["统一社会信用代码"] == "91340100MA2ABC1234"
    assert fields["法定代表人"] == "张三"
    assert fields["所属行业"] == "食品制造业"
    assert fields["经营范围"] == "食品生产；销售。"
    assert fields["排水许可开始日期"] == "2024-01-02"

def test_unknown_fields_are_empty():
    fields = extract_fields_from_text("企业名称：孤山林场")
    assert all(value == "" for value in fields.values())

def test_write_results_preserves_input_order(tmp_path):
    source = tmp_path / "source.xlsx"
    output = tmp_path / "output.xlsx"
    create_fixture_workbook(source, ["甲公司", "乙公司", "甲公司"])
    write_results(source, output, {"甲公司": {"统一社会信用代码": "A"}, "乙公司": {"统一社会信用代码": "B"}})
    assert read_company_names(output) == ["甲公司", "乙公司", "甲公司"]
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `python3 -m pytest tools/tests/test_enterprise_info_crawler.py -q`

Expected: FAIL because `tools.enterprise_info_crawler` does not exist.

### Task 2: Implement pure parsing and Excel writer

**Files:**
- Create: `tools/enterprise_info_crawler.py`
- Modify: `tools/tests/test_enterprise_info_crawler.py`

**Interfaces:**
- `TARGET_FIELDS: tuple[str, ...]`
- `normalize_text(value: str) -> str`
- `normalize_date(value: str) -> str`
- `extract_fields_from_text(text: str) -> dict[str, str]`
- `write_results(input_path: Path, output_path: Path, results: dict[str, dict[str, str]]) -> None`

- [ ] **Step 1: Implement the minimal parser and writer**

Use label-aware regular expressions, validate 18-character unified social credit codes, normalize Chinese and ISO dates to `YYYY-MM-DD`, and stop field captures at the next known label. Use `openpyxl.load_workbook` and preserve the existing workbook while writing only blank target cells.

- [ ] **Step 2: Run focused tests**

Run: `python3 -m pytest tools/tests/test_enterprise_info_crawler.py -q`

Expected: all parser and order tests PASS.

### Task 3: Add public search, caching, and batch orchestration

**Files:**
- Modify: `tools/enterprise_info_crawler.py`
- Create: `tools/README-enterprise-info.md`

**Interfaces:**
- `PublicSearchClient.search(company_name: str, address: str = "") -> str`
- `crawl_workbook(input_path: Path, output_path: Path, cache_path: Path, delay_seconds: float = 1.2) -> dict[str, dict[str, str]]`
- CLI: `python3 tools/enterprise_info_crawler.py --input ... --output ... --cache ... --delay 1.2`

- [ ] **Step 1: Add request tests with a local fake response**

Test that a non-200/timeout returns empty text, cache hits avoid a second request, and duplicate company names are queried once.

- [ ] **Step 2: Verify the new tests fail**

Run: `python3 -m pytest tools/tests/test_enterprise_info_crawler.py -q`

Expected: FAIL for missing client/orchestration behavior.

- [ ] **Step 3: Implement bounded public search**

Request Bing and Sogou HTML with a browser user agent, timeout 15 seconds, at most two attempts per source, and a local JSON cache keyed by normalized company name plus address. Parse result titles/snippets only; do not follow login-gated pages. Catch request/HTML errors per company, log them, and continue.

- [ ] **Step 4: Implement batch writing and progress logging**

Read all non-empty company names in row order, reuse cached results for duplicates, merge parsed fields, write the output workbook, and report processed/failed/filled counts. Existing non-empty target cells remain unchanged.

- [ ] **Step 5: Run all tests**

Run: `python3 -m pytest tools/tests/test_enterprise_info_crawler.py -q`

Expected: all tests PASS.

### Task 4: Run the real 253-row crawl and verify output

**Files:**
- Modify: `/Users/ahao/Downloads/企业导入模板_爬取结果.xlsx` (generated output only)
- Create: `/Users/ahao/Downloads/企业导入模板_爬取缓存.json` (generated cache)

- [ ] **Step 1: Run the crawler**

Run: `python3 tools/enterprise_info_crawler.py --input /Users/ahao/Downloads/企业导入模板.xlsx --output /Users/ahao/Downloads/企业导入模板_爬取结果.xlsx --cache /Users/ahao/Downloads/企业导入模板_爬取缓存.json --delay 1.2`

- [ ] **Step 2: Verify workbook invariants**

Run a Python check that input/output sheet names, row/column counts, and the complete 企业名称 sequence are identical; reopen the output successfully and count non-empty target fields.

- [ ] **Step 3: Record actual coverage and limitations**

Report filled counts per field, request failures, and that empty cells represent fields not reliably available from public pages.

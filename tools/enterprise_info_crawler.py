#!/usr/bin/env python3
"""从公开网页结果中补充企业导入模板字段。"""

from __future__ import annotations

import argparse
import html
import json
import logging
import re
import time
from datetime import date
from pathlib import Path
from typing import Any
from urllib.parse import quote_plus

import openpyxl
import requests
from bs4 import BeautifulSoup


TARGET_FIELDS = (
    "统一社会信用代码",
    "所属行业",
    "法定代表人",
    "联系人",
    "联系电话",
    "邮箱",
    "排水许可编号",
    "排水许可开始日期",
    "排水许可结束日期",
    "经营范围",
)

FIELD_LABELS = {
    "统一社会信用代码": ("统一社会信用代码", "统一信用代码", "注册号"),
    "所属行业": ("所属行业",),
    "法定代表人": ("法定代表人", "法人代表", "法人"),
    "联系人": ("联系人", "联 系 人"),
    "联系电话": ("联系电话", "联系电话号码", "手机", "电话"),
    "邮箱": ("电子邮箱", "邮箱", "Email", "E-mail"),
    "排水许可编号": ("排水许可证编号", "排水许可编号", "许可证编号"),
    "排水许可开始日期": ("排水许可开始日期", "许可开始日期", "开始日期"),
    "排水许可结束日期": ("排水许可结束日期", "许可结束日期", "结束日期"),
    "经营范围": ("经营范围", "营业范围"),
}

_BOUNDARY_LABELS = {
    label
    for labels in FIELD_LABELS.values()
    for label in labels
} | {
    "企业名称",
    "名称",
    "登记状态",
    "经营状态",
    "注册资本",
    "企业地址",
    "公司地址",
    "地址",
    "成立日期",
    "成立时间",
    "行政区划",
    "工商信息",
    "股东信息",
    "变更记录",
    "财务信息",
    "相关人员",
    "推荐您搜索",
    "他投资的",
}
_ALL_LABELS = sorted(
    _BOUNDARY_LABELS,
    key=len,
    reverse=True,
)
_NEXT_LABEL = "|".join(re.escape(label) for label in _ALL_LABELS)


def normalize_text(value: str | None) -> str:
    """将 HTML 实体和连续空白规范化为单行文本。"""
    if value is None:
        return ""
    value = html.unescape(str(value)).replace("\xa0", " ")
    return re.sub(r"\s+", " ", value).strip()


def normalize_date(value: str | None) -> str:
    """将常见中英文日期转换为 ISO 日期，无法识别时返回空字符串。"""
    text = normalize_text(value)
    if not text or text in {"无", "暂无", "未提供", "-", "/"}:
        return ""
    match = re.search(r"(20\d{2})\s*[年/-]\s*(\d{1,2})\s*[月/-]\s*(\d{1,2})\s*日?", text)
    if not match:
        match = re.search(r"(19\d{2}|20\d{2})\s*[./-]\s*(\d{1,2})\s*[./-]\s*(\d{1,2})", text)
    if not match:
        return ""
    try:
        return date(int(match.group(1)), int(match.group(2)), int(match.group(3))).isoformat()
    except ValueError:
        return ""


def _capture_value(text: str, label: str) -> str:
    pattern = rf"{re.escape(label)}\s*[:：]?\s*(.*?)(?=\s+(?:{_NEXT_LABEL})(?:\s*[:：]|\s|$)|$)"
    match = re.search(pattern, text, flags=re.IGNORECASE)
    if not match:
        return ""
    return normalize_text(match.group(1)).strip(" :：")


def _merge_fields(target: dict[str, str], source: dict[str, str]) -> None:
    for field in TARGET_FIELDS:
        if not target[field] and source.get(field):
            target[field] = source[field]


def extract_fields_from_text(text: str) -> dict[str, str]:
    """从一段页面文本提取目标字段；不明确或缺失的字段为空。"""
    normalized = normalize_text(text)
    result = {field: "" for field in TARGET_FIELDS}
    for field, labels in FIELD_LABELS.items():
        for label in labels:
            value = _capture_value(normalized, label)
            if value:
                result[field] = value
                break

    code_source = result["统一社会信用代码"]
    code = re.search(r"(?<![0-9A-Z])[0-9A-Z]{18}(?![0-9A-Z])", code_source.upper())
    if not code:
        code_source = re.sub(r"(?<=[\u4e00-\u9fff])\s+(?=[\u4e00-\u9fff])", "", normalized)
        code = re.search(
            r"统一社会信用代码\s*(?:为|是)?\s*([0-9A-Z]{18})",
            code_source.upper(),
        )
    result["统一社会信用代码"] = (code.group(1) if code and code.lastindex else code.group(0)) if code else ""
    result["法定代表人"] = re.sub(r"^(?:为|是)\s*", "", result["法定代表人"])
    match = re.search(
        r"法定代表人\s*[:：]?\s*(?:为|是)?\s*([\u4e00-\u9fffA-Za-z·]{2,20}?)(?=[，,。；;\s]|$)",
        normalized,
    )
    if match:
        result["法定代表人"] = match.group(1)
    if not re.fullmatch(r"[\u4e00-\u9fffA-Za-z·]{2,20}", result["法定代表人"]):
        result["法定代表人"] = ""
    if not result["法定代表人"]:
        match = re.search(r"(?:[。.]|\s)([\u4e00-\u9fff·]{2,4})他投资的?\s*\d*\s*家", normalized)
        if match:
            result["法定代表人"] = match.group(1)
    result["经营范围"] = re.sub(r"^(?:包括|为)\s*", "", result["经营范围"])
    if not result["经营范围"] or re.search(r"经营范围(?:包括|为|是)", normalized):
        match = re.search(
            r"经营范围(?:包括|为|是)\s*[:：]?\s*(.*?)(?=(?:[\u4e00-\u9fff·]{2,4}他投资|企业信息|工商信息|股东信息|变更记录|财务信息|$))",
            normalized,
        )
        if match:
            result["经营范围"] = normalize_text(match.group(1)).strip(" ：:，,；;")
    if not result["所属行业"]:
        match = re.search(r"属于以从事\s*([^，。；;]+?)\s*为主的企业", normalized)
        if match:
            result["所属行业"] = normalize_text(match.group(1)).replace(" ", "")
    if not re.fullmatch(r"[\u4e00-\u9fffA-Za-z·]{2,20}", result["联系人"]):
        result["联系人"] = ""
    if result["所属行业"] in {"怎么查", "查询", "行业分类", "企业信息"}:
        result["所属行业"] = ""
    phone = result["联系电话"].replace(" ", "")
    if not re.fullmatch(r"(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})", phone):
        result["联系电话"] = ""
    email = result["邮箱"].strip(" ,，。;；")
    if not re.fullmatch(r"[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}", email):
        result["邮箱"] = ""
    else:
        result["邮箱"] = email
    result["排水许可开始日期"] = normalize_date(result["排水许可开始日期"])
    result["排水许可结束日期"] = normalize_date(result["排水许可结束日期"])
    return result


def extract_fields_from_search_text(text: str, company_name: str) -> dict[str, str]:
    """按搜索结果块独立解析，避免不同企业摘要之间相互串值。"""
    result = {field: "" for field in TARGET_FIELDS}
    compact_name = re.sub(r"\s+", "", normalize_text(company_name))
    blocks = [normalize_text(block) for block in re.split(r"\r?\n+", text) if normalize_text(block)]
    if not blocks:
        blocks = [normalize_text(text)]
    for block in blocks:
        compact_block = re.sub(r"\s+", "", block)
        if compact_name and compact_name not in compact_block:
            continue
        _merge_fields(result, extract_fields_from_text(block))
    return result


def write_results(
    input_path: Path,
    output_path: Path,
    results: dict[str, dict[str, str]],
) -> None:
    """按企业名称写回结果，保留原工作簿结构和原始行顺序。"""
    workbook = openpyxl.load_workbook(input_path)
    sheet = workbook.active
    headers = {str(cell.value).strip(): cell.column for cell in sheet[1] if cell.value is not None}
    if "企业名称" not in headers:
        raise ValueError("Excel 缺少企业名称列")
    missing = [field for field in TARGET_FIELDS if field not in headers]
    if missing:
        raise ValueError(f"Excel 缺少目标字段列: {', '.join(missing)}")

    name_column = headers["企业名称"]
    for row_index in range(2, sheet.max_row + 1):
        raw_name = sheet.cell(row_index, name_column).value
        name = normalize_text(raw_name)
        if not name:
            continue
        values = results.get(name, {})
        for field in TARGET_FIELDS:
            cell = sheet.cell(row_index, headers[field])
            if cell.value not in (None, ""):
                continue
            value = normalize_text(values.get(field))
            if value:
                cell.value = value

    output_path.parent.mkdir(parents=True, exist_ok=True)
    workbook.save(output_path)


def _search_result_text(page_html: str, company_name: str) -> str:
    soup = BeautifulSoup(page_html, "html.parser")
    nodes: list[Any] = []
    for selector in (
        ".vrwrap",
        ".res-list",
        "div[id^='sogou_vr_']",
        "li.b_algo",
        ".result",
        ".rb",
        ".results",
    ):
        candidates = soup.select(selector)
        if candidates:
            nodes = candidates
            break
    if nodes:
        compact_name = re.sub(r"\s+", "", normalize_text(company_name))
        matched = []
        for node in nodes:
            text = normalize_text(node.get_text(" ", strip=True))
            compact_text = re.sub(r"\s+", "", text)
            if compact_name and compact_name in compact_text:
                matched.append(text)
        return "\n".join(matched)
    body = soup.body or soup
    body_text = normalize_text(body.get_text(" ", strip=True))
    compact_name = re.sub(r"\s+", "", normalize_text(company_name))
    return body_text if compact_name and compact_name in re.sub(r"\s+", "", body_text) else ""


class PublicSearchClient:
    """访问公开搜索结果并缓存原始摘要文本。"""

    DEFAULT_SOURCES = (
        "https://m.sogou.com/web/searchList.jsp?keyword={query}",
        "https://sogou.com/web?query={query}",
        "https://www.sogou.com/web?query={query}",
        "https://www.so.com/s?q={query}",
    )

    def __init__(
        self,
        cache_path: Path,
        session: Any | None = None,
        sources: tuple[str, ...] | None = None,
        timeout: float = 12.0,
        retries: int = 1,
    ) -> None:
        self.cache_path = Path(cache_path)
        self.session = session or requests.Session()
        self.sources = sources or self.DEFAULT_SOURCES
        self.timeout = timeout
        self.retries = max(1, retries)
        self.headers = {"User-Agent": "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7)"}
        self.cache: dict[str, str] = self._load_cache()

    @staticmethod
    def _cache_key(company_name: str, address: str = "") -> str:
        return normalize_text(company_name)

    @staticmethod
    def _is_challenge(response: Any) -> bool:
        url = str(getattr(response, "url", "")).lower()
        sample = str(getattr(response, "text", ""))[:20000].lower()
        return any(token in url for token in ("antispider", "captcha", "verify")) or any(
            token in sample for token in ("请输入验证码", "安全验证", "人机验证", "qcaptcha")
        )

    def _load_cache(self) -> dict[str, str]:
        if not self.cache_path.exists():
            return {}
        try:
            data = json.loads(self.cache_path.read_text(encoding="utf-8"))
            return data if isinstance(data, dict) else {}
        except (OSError, json.JSONDecodeError):
            logging.warning("缓存文件无法读取，将重新请求: %s", self.cache_path)
            return {}

    def _save_cache(self) -> None:
        self.cache_path.parent.mkdir(parents=True, exist_ok=True)
        self.cache_path.write_text(
            json.dumps(self.cache, ensure_ascii=False, indent=2),
            encoding="utf-8",
        )

    def search(self, company_name: str, address: str = "") -> str:
        key = self._cache_key(company_name, address)
        if key in self.cache:
            return self.cache[key]

        chunks: list[str] = []
        for source in self.sources:
            queries = [normalize_text(company_name)] if "so.com" not in source else [
                f"{normalize_text(company_name)} 统一社会信用代码"
            ]
            for query_text in queries:
                source_key = f"{key}\n{source}\n{query_text}"
                if source_key in self.cache:
                    cached = self.cache[source_key]
                    if cached:
                        chunks.append(cached)
                    continue
                query = quote_plus(query_text)
                url = source.format(query=query)
                for attempt in range(1, self.retries + 1):
                    try:
                        response = self.session.get(url, headers=self.headers, timeout=self.timeout)
                        if response.status_code != 200:
                            logging.debug("搜索响应异常 status=%s url=%s", response.status_code, url)
                            continue
                        if self._is_challenge(response):
                            logging.info("搜索来源触发验证，暂不缓存: %s", url)
                            break
                        page_text = _search_result_text(response.text, company_name)
                        if page_text:
                            chunks.append(page_text)
                            self.cache[source_key] = page_text
                            try:
                                self._save_cache()
                            except OSError as exc:
                                logging.warning("缓存写入失败: %s", exc)
                        break
                    except Exception as exc:  # 单个来源失败不应中断批次
                        logging.debug("搜索请求失败 attempt=%s url=%s error=%s", attempt, url, exc)

        result = "\n".join(chunks)
        return result


def _workbook_companies(input_path: Path) -> list[tuple[str, str]]:
    workbook = openpyxl.load_workbook(input_path, read_only=True, data_only=True)
    sheet = workbook.active
    headers = {str(cell.value).strip(): cell.column for cell in sheet[1] if cell.value is not None}
    if "企业名称" not in headers:
        raise ValueError("Excel 缺少企业名称列")
    name_column = headers["企业名称"]
    address_column = headers.get("企业地址")
    companies: list[tuple[str, str]] = []
    for row_index in range(2, sheet.max_row + 1):
        name = normalize_text(sheet.cell(row_index, name_column).value)
        if not name:
            continue
        address = normalize_text(sheet.cell(row_index, address_column).value) if address_column else ""
        companies.append((name, address))
    return companies


def crawl_workbook(
    input_path: Path,
    output_path: Path,
    cache_path: Path,
    delay_seconds: float = 1.2,
    client: PublicSearchClient | None = None,
) -> dict[str, dict[str, str]]:
    """抓取企业字段并写回 Excel，返回按企业名称索引的解析结果。"""
    client = client or PublicSearchClient(cache_path)
    results: dict[str, dict[str, str]] = {}
    companies = _workbook_companies(input_path)
    failed = 0
    for index, (name, address) in enumerate(companies, start=1):
        if name in results:
            continue
        try:
            text = client.search(name, address)
            fields = extract_fields_from_search_text(text, name)
        except Exception as exc:  # 单个企业失败继续处理后续记录
            failed += 1
            logging.warning("企业处理失败 [%s]: %s", name, exc)
            fields = {field: "" for field in TARGET_FIELDS}
        results[name] = fields
        filled = sum(bool(value) for value in fields.values())
        logging.info("[%s/%s] %s: %s 个字段", index, len(companies), name, filled)
        if delay_seconds > 0 and index < len(companies):
            time.sleep(delay_seconds)

    write_results(input_path, output_path, results)
    logging.info("处理完成: 企业=%s, 唯一企业=%s, 失败=%s", len(companies), len(results), failed)
    return results


def _build_argument_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", type=Path, required=True, help="输入 Excel 文件")
    parser.add_argument("--output", type=Path, required=True, help="输出 Excel 文件")
    parser.add_argument("--cache", type=Path, required=True, help="查询缓存 JSON 文件")
    parser.add_argument("--delay", type=float, default=1.2, help="请求间隔秒数")
    return parser


def main() -> None:
    args = _build_argument_parser().parse_args()
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    crawl_workbook(args.input, args.output, args.cache, delay_seconds=max(0.0, args.delay))


if __name__ == "__main__":
    main()

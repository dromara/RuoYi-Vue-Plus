#!/usr/bin/env python3
"""抓取全椒县污染源在线监测平台「监控数据实时监测」数据。

站点为 IIS + ASP.NET WebForms，登录页验证码由前端 JS 生成
（checkCode 与 input1 同为明文字母串，服务端仅做前后端一致性校验），
因此无需浏览器即可通过纯 HTTP 会话完成登录与数据抓取。

用法::

    python3 tools/monitor_data_crawler.py --tab 污水 --period 小时数据
    python3 tools/monitor_data_crawler.py --tab 废气 --period 实时数据 --format json
    python3 tools/monitor_data_crawler.py --corp 全柴 --format csv --output out.csv
"""

from __future__ import annotations

import argparse
import base64
import csv
import json
import logging
import re
import sys
import time
from dataclasses import dataclass, field
from datetime import datetime
from email.utils import parsedate_to_datetime
from pathlib import Path
from typing import Any

import requests
from bs4 import BeautifulSoup

LOGGER = logging.getLogger("monitor-crawler")

DEFAULT_BASE = "http://112.26.9.236:32000"
DEFAULT_SYSCODE = "001"
LOGIN_PATH = "/Login.aspx"
PMC_PATH = "/PMC/Report/pmc/PMCDefault.aspx"

# 站点右上角 SysCode 对应不同业务系统；登录后先访问 Default.aspx 以写入会话上下文。
PRIME_PATH = "/Default.aspx?SysCode={syscode}"

# 界面单选项 -> (表单字段名, 控件 ID)，控件 ID 同时用作 __EVENTTARGET
TAB_OPTIONS: dict[str, tuple[str, str]] = {
    "污水": ("类型", "RadioButton1"),
    "废气": ("类型", "RadioButton2"),
}

PERIOD_OPTIONS: dict[str, tuple[str, str]] = {
    "实时数据": ("表类型", "RadioButton3"),
    "分钟数据": ("表类型", "RadioButton4"),
    "小时数据": ("表类型", "RadioButton5"),
    "日数据": ("表类型", "RadioButton6"),
}

UA = (
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
)


class MonitorError(RuntimeError):
    """抓取流程中的可预期错误。"""


class SiteError(MonitorError):
    """服务端自身返回了错误页，重试无意义。"""


# 部分筛选组合（实测「废气 + 实时数据」）服务端要跑约 30s 后直接吐错误页。
SITE_ERROR_MARKERS = ("不能正常显示", "请联系系统管理员")


@dataclass
class MonitorRow:
    """单条监测记录，字段随表头动态变化。"""

    corp_code: str = ""
    values: dict[str, str] = field(default_factory=dict)
    sampled_at: str = ""
    detail_url: str = ""

    def as_dict(self) -> dict[str, Any]:
        return {"corp_code": self.corp_code, **self.values}


@dataclass
class Section:
    """一次查询（类型 × 时间类型）的结果分组。"""

    tab: str
    period: str
    rows: list[MonitorRow] = field(default_factory=list)
    header: list[str] = field(default_factory=list)
    error: str = ""


class MonitorClient:
    """维护一个带认证 Cookie 的会话，负责登录、换页与解析。"""

    def __init__(
        self,
        username: str,
        password: str,
        base_url: str = DEFAULT_BASE,
        syscode: str = DEFAULT_SYSCODE,
        timeout: float = 60.0,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.syscode = syscode
        self._username = username
        self._password = password
        self.timeout = timeout
        self.session = requests.Session()
        self.session.headers.update({"User-Agent": UA})
        self._logged_in = False
        # 平台服务器时钟与本机可能有分钟级偏差（实测快约 2 分钟），
        # 用响应头 Date 校准，否则「数据延迟」会算出负数。
        self.server_time: datetime | None = None

    # ------------------------------------------------------------------ 内部工具

    def _note_server_time(self, resp: requests.Response) -> None:
        raw = resp.headers.get("Date")
        if not raw:
            return
        try:
            self.server_time = parsedate_to_datetime(raw).astimezone().replace(tzinfo=None)
        except (TypeError, ValueError):
            pass

    def _url(self, path: str) -> str:
        return f"{self.base_url}{path}"

    def _get(self, path: str) -> BeautifulSoup:
        resp = self.session.get(self._url(path), timeout=self.timeout)
        resp.raise_for_status()
        self._note_server_time(resp)
        resp.encoding = resp.apparent_encoding or "utf-8"
        soup = BeautifulSoup(resp.text, "lxml")
        self._assert_logged_in(soup, path)
        return soup

    @staticmethod
    def _assert_logged_in(soup: BeautifulSoup, where: str) -> None:
        """服务端未登录时会返回一段 alert + 跳转脚本。

        注意：未登录响应整页只有一个 ``<script>``，而 BeautifulSoup 的
        ``get_text()`` **不返回 script 内容**（lxml 与 html.parser 均是），
        所以必须把原始 HTML 一起纳入检查，否则会话过期的检测会静默失效。
        """
        haystack = f"{soup.get_text()}\n{soup}"
        if "您未登录或登录已超时" in haystack:
            raise MonitorError(f"会话失效，访问 {where} 被重定向到登录页")
        if any(marker in haystack for marker in SITE_ERROR_MARKERS):
            raise SiteError(
                f"服务端返回错误页（{where}）：该筛选组合不受支持或后端异常，重试无效"
            )

    @staticmethod
    def _hidden(soup: BeautifulSoup, name: str) -> str:
        node = soup.find("input", {"name": name})
        if node is None or not node.has_attr("value"):
            return ""
        return str(node["value"])

    @staticmethod
    def _checked_radio(soup: BeautifulSoup, group: str) -> str:
        for node in soup.find_all("input", {"type": "radio"}):
            if node.get("name") == group and node.has_attr("checked"):
                return str(node.get("value", ""))
        return ""

    def _form_state(self, soup: BeautifulSoup) -> dict[str, str]:
        """收集一次回传所需的全部表单字段。"""
        state = {
            "__VIEWSTATE": self._hidden(soup, "__VIEWSTATE"),
            "__VIEWSTATEGENERATOR": self._hidden(soup, "__VIEWSTATEGENERATOR"),
            "__EVENTVALIDATION": self._hidden(soup, "__EVENTVALIDATION"),
            "__EVENTTARGET": "",
            "__EVENTARGUMENT": "",
        }
        for group in {group for group, _ in TAB_OPTIONS.values()} | {
            group for group, _ in PERIOD_OPTIONS.values()
        }:
            chosen = self._checked_radio(soup, group)
            if chosen:
                state[group] = chosen
        box = soup.find("input", {"name": "TextBox1"})
        if box is not None:
            state["TextBox1"] = str(box.get("value", "") or "")
        return state

    def _post(self, path: str, payload: dict[str, str]) -> BeautifulSoup:
        resp = self.session.post(
            self._url(path),
            data=payload,
            timeout=self.timeout,
            headers={"Referer": self._url(path), "Origin": self.base_url},
        )
        resp.raise_for_status()
        self._note_server_time(resp)
        resp.encoding = resp.apparent_encoding or "utf-8"
        soup = BeautifulSoup(resp.text, "lxml")
        self._assert_logged_in(soup, path)
        return soup

    # ------------------------------------------------------------------ 登录

    def login(self) -> None:
        soup = self._get(LOGIN_PATH)
        # 验证码是前端 Math.random 生成的 4 位字母串，服务端只比对两侧是否一致。
        captcha = "ABCD"
        payload = {
            "__VIEWSTATE": self._hidden(soup, "__VIEWSTATE"),
            "__EVENTVALIDATION": self._hidden(soup, "__EVENTVALIDATION"),
            "txtUser": self._username,
            "txtPassword": base64.b64encode(self._password.encode("utf-8")).decode("ascii"),
            "input1": captcha,
            "checkCode": captcha,
            "btnLogin": "登录",
        }
        resp = self.session.post(
            self._url(LOGIN_PATH),
            data=payload,
            timeout=self.timeout,
            allow_redirects=False,
            headers={"Referer": self._url(LOGIN_PATH)},
        )
        if resp.status_code not in (301, 302) or "webindex" not in resp.headers.get("Location", ""):
            raise MonitorError(
                f"登录失败：HTTP {resp.status_code}, Location={resp.headers.get('Location')!r}"
            )
        self._logged_in = True
        LOGGER.info("登录成功，用户=%s", self._username)
        # 建立 SysCode 会话上下文。
        self._get(PRIME_PATH.format(syscode=self.syscode))

    def _ensure_login(self) -> None:
        if not self._logged_in:
            self.login()

    # ------------------------------------------------------------------ 查询

    def _open_pmc(self) -> BeautifulSoup:
        self._ensure_login()
        return self._get(PMC_PATH)

    def query(
        self,
        tab: str = "污水",
        period: str = "小时数据",
        corp: str = "",
        retries: int = 2,
    ) -> tuple[list[MonitorRow], list[str]]:
        """按筛选条件取回监测数据。

        返回 ``(数据行, 表头)``。切换筛选条件依赖 ASP.NET 回传，
        每次回传都会刷新 __VIEWSTATE / __EVENTVALIDATION，因此必须先取当前页状态。
        """
        if tab not in TAB_OPTIONS:
            raise MonitorError(f"未知类型 {tab!r}，可选：{'/'.join(TAB_OPTIONS)}")
        if period not in PERIOD_OPTIONS:
            raise MonitorError(f"未知时间类型 {period!r}，可选：{'/'.join(PERIOD_OPTIONS)}")

        last_err: Exception | None = None
        for attempt in range(retries + 1):
            try:
                soup = self._open_pmc()
                # 依次触发两个单选组的回传，服务端才切换到目标数据源。
                for group, control in (TAB_OPTIONS[tab], PERIOD_OPTIONS[period]):
                    state = self._form_state(soup)
                    if state.get(group) == control:
                        continue
                    state[group] = control
                    state["__EVENTTARGET"] = control
                    started = time.monotonic()
                    soup = self._post(PMC_PATH, state)
                    LOGGER.debug(
                        "%s 切换耗时 %.1fs", control, time.monotonic() - started
                    )
                if corp:
                    state = self._form_state(soup)
                    state["TextBox1"] = corp
                    state["Button2"] = " 查询 "
                    soup = self._post(PMC_PATH, state)
                return self.parse_table(soup)
            except SiteError:
                # 服务端错误页是确定性的，重试只会白等一轮。
                raise
            except (requests.RequestException, MonitorError) as exc:
                last_err = exc
                LOGGER.warning("第 %d 次查询失败：%s", attempt + 1, exc)
                # 会话过期时重置，下一轮重新登录。
                self._logged_in = False
                if attempt < retries:
                    time.sleep(1.5 * (attempt + 1))
        raise MonitorError(f"查询失败：{last_err}")

    # ------------------------------------------------------------------ 解析

    @staticmethod
    def _find_data_table(soup: BeautifulSoup) -> tuple[Any, Any]:
        """定位数据表与其表头行。

        页面里数据表被一层容器 table 包着（外层 table 只有 1 个单元格），
        直接取第一个含「污染企业」的 table 会把整张表当成一个单元格，
        因此要求表头行的**直接子单元格**数量足够且首列为「污染企业」。
        """
        for candidate in reversed(soup.find_all("table")):
            head = candidate.find("tr")
            if head is None:
                continue
            cells = head.find_all(["td", "th"], recursive=False)
            if len(cells) >= 5 and cells[0].get_text(strip=True).startswith("污染企业"):
                return candidate, head
        return None, None

    @classmethod
    def parse_table(cls, soup: BeautifulSoup) -> tuple[list[MonitorRow], list[str]]:
        """按表头映射列，返回数据行与表头。"""
        table, head_tr = cls._find_data_table(soup)
        if table is None:
            return [], []

        header = [
            cell.get_text(strip=True).replace("\xa0", " ")
            for cell in head_tr.find_all(["td", "th"], recursive=False)
        ]
        header = [h for h in header if h]

        # 排除嵌套 table 里的 tr，只保留本表的直接数据行。
        rows = [
            tr
            for tr in table.find_all("tr")
            if tr.find_parent("table") is table
        ]
        result: list[MonitorRow] = []
        for tr in rows:
            if tr is head_tr:
                continue
            cells = tr.find_all(["td", "th"], recursive=False)
            if len(cells) < 2:
                continue
            texts = [
                c.get_text(strip=True).replace("\xa0", " ") or "/" for c in cells
            ]
            if not any(t != "/" for t in texts):
                continue
            # 下钻链接形如 <a href="javascript:OpenDetail('企业编码','企业名称')">，
            # 少数行也可能把调用挂在 tr 的 onclick 上，两种都兼容。
            raw = ""
            link = tr.find("a", href=re.compile("OpenDetail")) if not tr.get("onclick") else None
            if tr.get("onclick"):
                raw = str(tr.get("onclick"))
            elif link is not None:
                raw = str(link.get("href") or "")
            else:
                node = tr.find(attrs={"onclick": re.compile("OpenDetail")})
                if node is not None:
                    raw = str(node.get("onclick"))
            code = ""
            m = re.search(r"OpenDetail\(\s*'([^']*)'", raw)
            if m:
                code = m.group(1)

            values: dict[str, str] = {}
            for idx, name in enumerate(header):
                if idx < len(texts):
                    values[name] = texts[idx]
            sampled = ""
            for key in ("采样时间", "时间", "数据时间"):
                if values.get(key):
                    sampled = values[key]
                    break
            row = MonitorRow(corp_code=code, values=values, sampled_at=sampled)
            if code:
                corp_name = values.get("污染企业", "")
                row.detail_url = (
                    f"/PMC/MonitorData/MonitorData.aspx?pollution_code={code}"
                    f"&pollution_name={requests.utils.quote(corp_name)}"
                )
            result.append(row)
        return result, header


# ---------------------------------------------------------------------- 输出


def render_table(rows: list[MonitorRow], header: list[str]) -> str:
    if not rows:
        return "（无数据）"
    widths: dict[str, int] = {}
    for col in header:
        widths[col] = max(
            [visual_width(col)] + [visual_width(r.values.get(col, "")) for r in rows]
        )
    sep = "-+-".join("-" * widths[c] for c in header)
    lines = [" | ".join(pad(c, widths[c]) for c in header), sep]
    for r in rows:
        lines.append(" | ".join(pad(r.values.get(c, ""), widths[c]) for c in header))
    return "\n".join(lines)


def visual_width(text: str) -> int:
    return sum(2 if ord(ch) > 0x2E80 else 1 for ch in text)


def pad(text: str, width: int) -> str:
    return text + " " * max(0, width - visual_width(text))


def _section_rows(section: "Section", fmt: str) -> str:
    if fmt == "json":
        return json.dumps(
            {
                "tab": section.tab,
                "period": section.period,
                "count": len(section.rows),
                "columns": section.header,
                "rows": [r.as_dict() for r in section.rows],
            },
            ensure_ascii=False,
            indent=2,
        )
    if fmt == "csv":
        import io

        buf = io.StringIO()
        writer = csv.DictWriter(
            buf, fieldnames=["corp_code", *section.header], lineterminator="\n"
        )
        writer.writeheader()
        for r in section.rows:
            writer.writerow({"corp_code": r.corp_code, **r.values})
        return buf.getvalue().rstrip("\n")
    head = f"### {section.tab} / {section.period}（{len(section.rows)} 条）"
    if section.error:
        return f"{head}\n[跳过] {section.error}"
    return f"{head}\n{render_table(section.rows, section.header)}"


def write_output(
    sections: list["Section"], fmt: str, output: Path | None
) -> None:
    if fmt == "json" and len(sections) > 1:
        payload = {
            "generated_at": datetime.now().isoformat(timespec="seconds"),
            "total": sum(len(s.rows) for s in sections),
            "sections": [
                {
                    "tab": s.tab,
                    "period": s.period,
                    "count": len(s.rows),
                    "columns": s.header,
                    "error": s.error,
                    "rows": [r.as_dict() for r in s.rows],
                }
                for s in sections
            ],
        }
        text = json.dumps(payload, ensure_ascii=False, indent=2)
    else:
        text = "\n\n".join(_section_rows(s, fmt) for s in sections)

    total = sum(len(s.rows) for s in sections)
    if output is None:
        print(text)
    else:
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(text, encoding="utf-8")
        print(f"已写入 {output}（共 {total} 行 / {len(sections)} 个分组）")


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="抓取污染源在线监测平台的实时监测数据")
    p.add_argument("--base-url", default=DEFAULT_BASE, help="站点根地址")
    p.add_argument("--syscode", default=DEFAULT_SYSCODE, help="业务系统编号，默认 001")
    p.add_argument("--username", default="jkq", help="登录账号")
    p.add_argument("--password", default="qjjkq@2020", help="登录密码")
    p.add_argument("--tab", default="污水", choices=list(TAB_OPTIONS), help="类型")
    p.add_argument(
        "--period", default="小时数据", choices=list(PERIOD_OPTIONS), help="时间类型"
    )
    p.add_argument(
        "--all",
        action="store_true",
        help="抓取全部类型×时间类型组合，忽略 --tab/--period",
    )
    p.add_argument("--corp", default="", help="企业名称模糊匹配")
    p.add_argument("--format", default="table", choices=["table", "json", "csv"], help="输出格式")
    p.add_argument("--output", type=Path, help="输出文件路径；缺省打印到标准输出")
    p.add_argument("--quiet", action="store_true", help="关闭进度日志")
    p.add_argument(
        "--strict",
        action="store_true",
        help="任一组合失败即整体失败并返回非零码；缺省跳过失败组合继续",
    )
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    logging.basicConfig(
        level=logging.WARNING if args.quiet else logging.INFO,
        format="%(asctime)s %(levelname)s %(message)s",
    )
    client = MonitorClient(
        username=args.username,
        password=args.password,
        base_url=args.base_url,
        syscode=args.syscode,
    )

    combos = (
        [(t, p) for t in TAB_OPTIONS for p in PERIOD_OPTIONS]
        if args.all
        else [(args.tab, args.period)]
    )

    sections: list[Section] = []
    failures = 0
    for tab, period in combos:
        try:
            rows, header = client.query(tab=tab, period=period, corp=args.corp)
        except MonitorError as exc:
            failures += 1
            LOGGER.error("%s / %s：%s", tab, period, exc)
            if args.strict:
                return 1
            sections.append(Section(tab=tab, period=period, error=str(exc)))
            continue
        LOGGER.info("%s / %s 共 %d 条", tab, period, len(rows))
        sections.append(Section(tab=tab, period=period, rows=rows, header=header))

    write_output(sections, args.format, args.output)
    return 1 if failures and not any(s.rows for s in sections) else 0


if __name__ == "__main__":
    sys.exit(main())

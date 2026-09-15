#!/usr/bin/env python3
"""由站点清单生成污水实时监测接入的幂等种子 SQL。

生成的脚本是**纯新增**语义：所有插入都带 `where not exists`，
重复执行不会改动既有行，也不会覆盖运维后续补录的经纬度等字段。

用法::

    python3 tools/gen_water_quality_seed_sql.py --stations /tmp/stations.json \\
        --output script/sql/update/2026-09-15-gis-water-quality-pull-acquisition.sql
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path

# ID 段（避开已用区间，最大已用 ID 为 1762550000000000227）
ACCESS_CONFIG_ID = 1762530000000000605
PROTOCOL_DICT_ID = 1762520000000000108
ACCESS_PROTOCOL_DICT_ID = 1762520000000000330
BRAND_DICT_ID = 1762520000000000565
MODEL_DICT_ID = 1762520000000000566
METRIC_ID_BASE = 1762560000000000101
DEVICE_ID_BASE = 1762560000000000201
TASK_ID_BASE = 1762560000000000301

CREATE_DEPT = 1761000000000000103
CREATE_BY = 1761100000000000001

# 设备所属园区（部门 ID）：本批 49 个站点全部落在十谭园区。
# 与 CREATE_DEPT 是两回事：create_dept 只用于数据权限，dept_id 才是「所属园区」。
PARK_DEPT_ID = 1761000000000000101

# 安装日期：用 curdate() 而非写死字面量，使「默认今天」在脚本实际执行的当天成立。
# 插入带 where not exists 判重，重跑不会改写运维后续补录的值。
INSTALL_DATE_EXPR = "curdate()"

CONFIG_CODE = "JKQ_PMC_WATER_REALTIME"
ENDPOINT_URL = "http://112.26.9.236:32000"
PROTOCOL = "PMC"
DEVICE_BRAND = "QUANJIAO_EPB"
DEVICE_MODEL = "PMC_PLATFORM"

# 指标定义：编码 / 名称 / 来源字段（平台表头原文）/ 单位 / 展示顺序
METRICS = [
    ("FLOW", "污水流量", "污水流量(l/s)", "l/s", 1),
    ("COD", "COD", "COD(mg/l)", "mg/l", 2),
    ("NH3N", "氨氮", "氨氮(mg/l)", "mg/l", 3),
    ("TOC", "TOC", "TOC(mg/l)", "mg/l", 4),
    ("PH", "PH值", "PH值(无量纲)", "无量纲", 5),
    ("TP", "总磷", "总磷(mg/l)", "mg/l", 6),
]


def q(value: str) -> str:
    """SQL 字符串字面量转义。"""
    return "'" + str(value).replace("\\", "\\\\").replace("'", "''") + "'"


def normalize_station(station: dict) -> dict:
    """归一化站点字段，去掉平台单元格里的尾随空白。

    平台数据表的单元格形如 ``<td>&nbsp;341124028  </td>``，尾随空白来自前导
    ``&nbsp;`` 之外的填充字符。若不剥离，``device_code`` 会变成 ``'341124028  '``，
    与采集时按 ``(企业编码, 排放口)`` 归一化出来的键永远对不上，
    表现为该站点长期 ``PARTIAL_SUCCESS`` 且页面上看不到它的数据。
    """
    normalized = dict(station)
    for field in ("device_code", "corp_code", "outlet", "name"):
        if field in normalized and isinstance(normalized[field], str):
            normalized[field] = normalized[field].strip()
    return normalized


def header() -> str:
    return """-- ----------------------------
-- 污水实时监测数据接入（污染源在线监测平台）
-- 适用数据库：MySQL 8
--
-- 配套代码：
--   GisDeviceProtocolTypeEnum#PMC
--   GisPmcPullAdapter（拉取适配器）
--   GisDevicePullExecutor（按接入配置单轮次单次抓取后扇出写入）
--
-- 说明：
--   1. 本脚本可重复执行：业务行插入一律带 `where not exists` 判重，
--      末尾的存量回填 update 一律带 `is null` 守卫，都不会覆盖运维补录的经纬度、
--      预警阈值等字段。
--   2. 【凭据不在本脚本中】auth_config 留空，部署后由管理员在「设备接入配置」页录入一次。
--      与既有 HTTP_GENERIC_JSON / HJ212_2017_TCP 两条配置保持一致：种子脚本只建配置骨架，
--      不携带口令，避免平台凭据进入版本库。
--   3. 49 个站点共用同一组指标配置（按 device_brand + device_model 匹配），
--      因此指标配置只需 6 条而非 49x6 条。
--   4. 经纬度本期留空，待运维补录；水质监测专题本期不含地图落点。
--   5. 指标配置的 min_value/max_value 留空，即不产生超标告警；
--      后续按排放限值补配即生效。
--   6. auth_config 为普通明文字段（与 gis.geoserver.password 等既有配置同级别），
--      不再做字段级加密。
--   7. 49 个站点全部归属十谭园区（dept_id = {park_dept}），安装日期取脚本执行当天
--      （curdate()）。两者都只在首次插入时生效，重跑不会改写。
-- ----------------------------

-- ----------------------------
-- 1. 字典数据
--
--    本节的四条字典缺一不可，否则管理端对应下拉框选不到本次接入用到的取值：
--
--    (1) 协议类型在本项目里是【两套字典】，常年容易踩：
--        · gis_device_protocol_type     —— 「监测设备」页的协议类型（gis_monitor_device.protocol_type）
--        · gis_device_access_protocol   —— 「设备接入配置」「设备原始数据」页的协议类型
--                                          （gis_device_access_config.protocol_type）
--        两处都要有 PMC，少一套就有一个页面选不到。
--    (2) 设备品牌 / 设备型号：站点与指标配置都引用了 QUANJIAO_EPB / PMC_PLATFORM，
--        而既有字典只有 SCJ、FLEXEM 与 RTU01、FBOX_*。
--
--    写法沿用「先 delete 再 insert」：与既有脚本保持一致，且可重复执行。
-- ----------------------------
delete from sys_dict_data
where dict_type = 'gis_device_protocol_type' and dict_value = 'PMC';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
({dict_id}, 8, '污染源在线监测平台', 'PMC', 'gis_device_protocol_type', '', 'primary', 'N',
 {dept}, {by}, sysdate(), null, null, '污染源在线监测平台（主动拉取）');

delete from sys_dict_data
where dict_type = 'gis_device_access_protocol' and dict_value = 'PMC';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
({access_protocol_dict_id}, 10, '污染源在线监测平台', 'PMC', 'gis_device_access_protocol', '', 'primary', 'N',
 {dept}, {by}, sysdate(), null, null, '污染源在线监测平台（主动拉取）');

delete from sys_dict_data
where dict_type = 'gis_device_brand' and dict_value = 'QUANJIAO_EPB';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
({brand_dict_id}, 3, '全椒县生态环境局', 'QUANJIAO_EPB', 'gis_device_brand', '', 'default', 'N',
 {dept}, {by}, sysdate(), null, null, '污染源在线监测平台站点所属品牌');

delete from sys_dict_data
where dict_type = 'gis_device_model' and dict_value = 'PMC_PLATFORM';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
({model_dict_id}, 5, '污染源在线监测平台', 'PMC_PLATFORM', 'gis_device_model', '', 'default', 'N',
 {dept}, {by}, sysdate(), null, null, '污染源在线监测平台统一型号，49 个站点共用同一组指标配置');

-- ----------------------------
-- 2. 接入配置
--    注意 auth_config 留空，凭据由管理员在接入配置页录入
-- ----------------------------
insert into gis_device_access_config
(config_id, config_code, config_name, access_mode, protocol_type, endpoint_url,
 auth_type, auth_config, collect_interval, timeout_seconds, retry_count,
 report_log_enabled, enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select {config_id}, {config_code}, '全椒县污染源在线监测平台-污水实时数据', 'PLATFORM', 'PMC', {endpoint},
       'PASSWORD', null, 60, 60, 1,
       '1', '0', '0', '按分钟轮询平台污水实时数据视图；auth_config 留空，凭据在接入配置页录入。',
       {dept}, {by}, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_access_config where config_code = {config_code}
);

-- ----------------------------
-- 3. 指标配置（6 条，覆盖全部站点）
-- ----------------------------
""".format(
        dict_id=PROTOCOL_DICT_ID,
        access_protocol_dict_id=ACCESS_PROTOCOL_DICT_ID,
        brand_dict_id=BRAND_DICT_ID,
        model_dict_id=MODEL_DICT_ID,
        park_dept=PARK_DEPT_ID,
        config_id=ACCESS_CONFIG_ID,
        config_code=q(CONFIG_CODE),
        endpoint=q(ENDPOINT_URL),
        dept=CREATE_DEPT,
        by=CREATE_BY,
    )


def metric_sql() -> str:
    lines = []
    for idx, (code, name, source, unit, order) in enumerate(METRICS):
        metric_id = METRIC_ID_BASE + idx
        lines.append(
            f"""insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select {metric_id}, {q(DEVICE_BRAND)}, {q(DEVICE_MODEL)}, {q(code)}, {q(name)}, {q(source)}, {q(unit)},
       'NUMBER', null, null, {order},
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       {CREATE_DEPT}, {CREATE_BY}, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = {q(DEVICE_BRAND)} and device_model = {q(DEVICE_MODEL)} and metric_code = {q(code)}
);"""
        )
    return "\n\n".join(lines) + "\n"


def station_sql(stations: list[dict]) -> str:
    device_lines, task_lines = [], []
    for idx, st in enumerate(stations):
        device_id = DEVICE_ID_BASE + idx
        task_id = TASK_ID_BASE + idx
        code = st["device_code"]
        name = st["name"] if not st["multi"] else f"{st['name']}-{st['outlet']}"
        device_lines.append(
            f"""insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select {device_id}, {PARK_DEPT_ID}, {q(code)}, {q(name)}, 'WATER_QUALITY', {q(DEVICE_BRAND)}, {q(DEVICE_MODEL)}, {q(PROTOCOL)},
       {ACCESS_CONFIG_ID}, '1', null, null, {INSTALL_DATE_EXPR}, {q(st['outlet'] + '；平台企业编码 ' + st['corp_code'])}, '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       {CREATE_DEPT}, {CREATE_BY}, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = {q(code)}
);"""
        )
        task_lines.append(
            f"""insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select {task_id}, {q('PULL_' + code)}, {q('污水实时-' + st['name'] + ('-' + st['outlet'] if st['multi'] else ''))},
       {device_id}, {ACCESS_CONFIG_ID}, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       {CREATE_DEPT}, {CREATE_BY}, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = {q('PULL_' + code)}
);"""
        )
    return "\n\n".join(device_lines), "\n\n".join(task_lines)


def backfill_sql() -> str:
    """存量站点的园区与安装日期回填。

    纯 `where not exists` 的新增语句对**已在库**的站点不生效，因此单独补一段回填。
    两条 update 都带 `is null` 守卫，只填空不覆盖，可重复执行。
    """
    return f"""-- ----------------------------
-- 4.1 存量站点的所属园区与安装日期回填（只补空值，可重复执行）
--
--     新增语句对已在库的站点不生效，本节用于把先前的存量行补齐。
--     守卫条件清一色是 `is null`：只填空、不覆盖，运维后续改过的值不会被改写。
-- ----------------------------
update gis_monitor_device
set dept_id = {PARK_DEPT_ID}
where device_brand = {q(DEVICE_BRAND)} and device_model = {q(DEVICE_MODEL)}
  and del_flag = '0' and dept_id is null;

update gis_monitor_device
set install_date = {INSTALL_DATE_EXPR}
where device_brand = {q(DEVICE_BRAND)} and device_model = {q(DEVICE_MODEL)}
  and del_flag = '0' and install_date is null;
"""


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--stations", type=Path, required=True, help="站点清单 JSON")
    parser.add_argument("--output", type=Path, required=True, help="输出 SQL 路径")
    args = parser.parse_args()

    stations = [
        normalize_station(s)
        for s in json.loads(args.stations.read_text(encoding="utf-8"))
    ]
    codes = [s["device_code"] for s in stations]
    if len(codes) != len(set(codes)):
        raise SystemExit("device_code 存在重复，已中止")
    if len(stations) != 49:
        raise SystemExit(f"站点数应为 49，实际 {len(stations)}，请确认清单是否为最新")

    device_sql, task_sql = station_sql(stations)
    body = (
        header()
        + metric_sql()
        + """
-- ----------------------------
-- 4. 监测站点（每站点一个采集设备）
-- ----------------------------
"""
        + device_sql
        + "\n\n"
        + backfill_sql()
        + """
-- ----------------------------
-- 5. 采集任务（一设备一任务，按 access_config_id 分组单轮次单次抓取）
-- ----------------------------
"""
        + task_sql
        + "\n"
    )
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(body, encoding="utf-8")
    print(f"已生成 {args.output}（站点 {len(stations)} 条，去重 device_code {len(set(codes))} 个）")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

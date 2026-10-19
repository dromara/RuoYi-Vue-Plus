-- ----------------------------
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
--   7. 49 个站点全部归属十谭园区（dept_id = 1761000000000000101），安装日期取脚本执行当天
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
(1762520000000000108, 8, '污染源在线监测平台', 'PMC', 'gis_device_protocol_type', '', 'primary', 'N',
 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污染源在线监测平台（主动拉取）');

delete from sys_dict_data
where dict_type = 'gis_device_access_protocol' and dict_value = 'PMC';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
(1762520000000000330, 10, '污染源在线监测平台', 'PMC', 'gis_device_access_protocol', '', 'primary', 'N',
 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污染源在线监测平台（主动拉取）');

delete from sys_dict_data
where dict_type = 'gis_device_brand' and dict_value = 'QUANJIAO_EPB';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
(1762520000000000565, 3, '全椒县生态环境局', 'QUANJIAO_EPB', 'gis_device_brand', '', 'default', 'N',
 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污染源在线监测平台站点所属品牌');

delete from sys_dict_data
where dict_type = 'gis_device_model' and dict_value = 'PMC_PLATFORM';

insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
values
(1762520000000000566, 5, '污染源在线监测平台', 'PMC_PLATFORM', 'gis_device_model', '', 'default', 'N',
 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污染源在线监测平台统一型号，49 个站点共用同一组指标配置');

-- ----------------------------
-- 2. 接入配置
--    注意 auth_config 留空，凭据由管理员在接入配置页录入
-- ----------------------------
insert into gis_device_access_config
(config_id, config_code, config_name, access_mode, protocol_type, endpoint_url,
 auth_type, auth_config, collect_interval, timeout_seconds, retry_count,
 report_log_enabled, enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762530000000000605, 'JKQ_PMC_WATER_REALTIME', '全椒县污染源在线监测平台-污水实时数据', 'PLATFORM', 'PMC', 'http://112.26.9.236:32000',
       'PASSWORD', null, 60, 60, 1,
       '1', '0', '0', '按分钟轮询平台污水实时数据视图；auth_config 留空，凭据在接入配置页录入。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_access_config where config_code = 'JKQ_PMC_WATER_REALTIME'
);

-- ----------------------------
-- 3. 指标配置（6 条，覆盖全部站点）
-- ----------------------------
insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000101, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'FLOW', '污水流量', '污水流量(t)', 't',
       'NUMBER', null, null, 1,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文（2026-10-19 平台已由 l/s 改为 t，见同名补丁脚本）；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'FLOW'
);

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000102, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'COD', 'COD', 'COD(mg/l)', 'mg/l',
       'NUMBER', null, null, 2,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'COD'
);

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000103, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'NH3N', '氨氮', '氨氮(mg/l)', 'mg/l',
       'NUMBER', null, null, 3,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'NH3N'
);

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000104, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'TOC', 'TOC', 'TOC(mg/l)', 'mg/l',
       'NUMBER', null, null, 4,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'TOC'
);

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000105, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PH', 'PH值', 'PH值(无量纲)', '无量纲',
       'NUMBER', null, null, 5,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'PH'
);

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, min_value, max_value, display_order,
 warning_enabled, popup_visible, dashboard_visible, history_enabled, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000106, 'QUANJIAO_EPB', 'PMC_PLATFORM', 'TP', '总磷', '总磷(mg/l)', 'mg/l',
       'NUMBER', null, null, 6,
       '1', '0', '0', '0', '0', '来源字段取自平台表头原文；min_value/max_value 留空表示暂不配置超标告警。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_metric_config
    where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'TP'
);

-- ----------------------------
-- 4. 监测站点（每站点一个采集设备）
-- ----------------------------
insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000201, 1761000000000000101, '341124001_污水总排口', '全椒县开源水务有限公司-污水总排口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水总排口；平台企业编码 341124001', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124001_污水总排口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000202, 1761000000000000101, '341124001_污水进口', '全椒县开源水务有限公司-污水进口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水进口；平台企业编码 341124001', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124001_污水进口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000203, 1761000000000000101, '341124002_污水总排口', '全椒县清源水务有限公司-污水总排口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水总排口；平台企业编码 341124002', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124002_污水总排口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000204, 1761000000000000101, '341124002_污水进口', '全椒县清源水务有限公司-污水进口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水进口；平台企业编码 341124002', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124002_污水进口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000205, 1761000000000000101, '341124003', '滁州金桥德克新材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 341124003', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124003'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000206, 1761000000000000101, '341124004', '安徽达诺乳业股份有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124004', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124004'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000207, 1761000000000000101, '341124005', '安徽全柴动力股份有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 341124005', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124005'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000208, 1761000000000000101, '341124007', '滁州温氏畜牧有限公司大苏猪场', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水总排口；平台企业编码 341124007', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124007'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000209, 1761000000000000101, '341124009', '安徽全柴动力股份有限公司天利厂区', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 341124009', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124009'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000210, 1761000000000000101, '341124010', '全椒南大光电材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 341124010', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124010'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000211, 1761000000000000101, '341124013', '安徽中益新材料科技股份有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 341124013', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124013'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000212, 1761000000000000101, '341124015', '全椒古河镇区污水站', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水出口；平台企业编码 341124015', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124015'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000213, 1761000000000000101, '341124016', '全椒大墅镇区污水站', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水出口；平台企业编码 341124016', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124016'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000214, 1761000000000000101, '341124017', '滁州佰世达木业有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排口；平台企业编码 341124017', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124017'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000215, 1761000000000000101, '341124018', '安徽秀朗新材料科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124018', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124018'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000216, 1761000000000000101, '341124019', '亚士创能科技（滁州）有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124019', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124019'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000217, 1761000000000000101, '341124020', '安徽柯仕达科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124020', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124020'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000218, 1761000000000000101, '341124021', '滁州华艺柔印环保科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124021', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124021'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000219, 1761000000000000101, '341124022', '安徽美东生物材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124022', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124022'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000220, 1761000000000000101, '341124025', '全椒县化工集中区污水厂', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水出口；平台企业编码 341124025', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124025'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000221, 1761000000000000101, '341124026', '南大光电半导体材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排口；平台企业编码 341124026', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124026'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000222, 1761000000000000101, '341124027', '滁州昶旭电子材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排放口；平台企业编码 341124027', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124027'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000223, 1761000000000000101, '341124028', '全椒亚格泰电子新材料科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水总排口；平台企业编码 341124028', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124028'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000224, 1761000000000000101, '341124029', '安徽沙丰新材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排口；平台企业编码 341124029', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124029'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000225, 1761000000000000101, '341124030', '全椒亮克威泽工业涂料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 341124030', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '341124030'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000226, 1761000000000000101, '34112432DSWS01_废水排放口', '全椒大墅镇工业园区污水站废水排放口-废水排放口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 34112432DSWS01', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '34112432DSWS01_废水排放口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000227, 1761000000000000101, '34112432DSWS01_污水进口', '全椒大墅镇工业园区污水站废水排放口-污水进口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水进口；平台企业编码 34112432DSWS01', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '34112432DSWS01_污水进口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000228, 1761000000000000101, '34112432KYGH04', '古河镇古河工业园区处理站', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 34112432KYGH04', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '34112432KYGH04'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000229, 1761000000000000101, '34112432RMYY01', '全椒县人民医院', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 34112432RMYY01', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '34112432RMYY01'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000230, 1761000000000000101, '34112432SWSD01', '全椒县水务有限公司（爱旭深度除氟站）', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 34112432SWSD01', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '34112432SWSD01'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000231, 1761000000000000101, '91341100397840330H', '安徽日牵物流装备有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '氟化物监测口；平台企业编码 91341100397840330H', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341100397840330H'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000232, 1761000000000000101, '9134110066623628XL', '滁州联华合成材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 9134110066623628XL', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '9134110066623628XL'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000233, 1761000000000000101, '91341100MA2TDM4L5K', '梅塞尔特种气体（滁州）有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 91341100MA2TDM4L5K', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341100MA2TDM4L5K'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000234, 1761000000000000101, '91341124093344135K', '安徽应友光电科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124093344135K', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124093344135K'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000235, 1761000000000000101, '91341124394547761F', '全椒县水务有限公司(亿晶深度除氟站)', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124394547761F', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124394547761F'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000236, 1761000000000000101, '91341124566378192R', '安徽嘉来顿活塞汽配有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '氟化物监测口；平台企业编码 91341124566378192R', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124566378192R'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000237, 1761000000000000101, '91341124MA2MW9P09G', '安徽博泰电子材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA2MW9P09G', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA2MW9P09G'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000238, 1761000000000000101, '91341124MA2RAW6G6F', '安徽光华表面技术有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA2RAW6G6F', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA2RAW6G6F'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000239, 1761000000000000101, '91341124MA2RBW3B1H', '全椒科利德电子材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA2RBW3B1H', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA2RBW3B1H'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000240, 1761000000000000101, '91341124MA2T8M0Y9M', '安徽华中半导体材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA2T8M0Y9M', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA2T8M0Y9M'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000241, 1761000000000000101, '91341124MA2UR6FE1B', '滁州温氏晶宝食品有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA2UR6FE1B', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA2UR6FE1B'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000242, 1761000000000000101, '91341124MA8N00A814', '滁州康华电子材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排口；平台企业编码 91341124MA8N00A814', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8N00A814'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000243, 1761000000000000101, '91341124MA8N42JP5T', '安徽瑞拜药业有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '废水排放口；平台企业编码 91341124MA8N42JP5T', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8N42JP5T'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000244, 1761000000000000101, '91341124MA8NCCXG1U', '安徽晶亿珠式科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '氟化物监测口；平台企业编码 91341124MA8NCCXG1U', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8NCCXG1U'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000245, 1761000000000000101, '91341124MA8NEEU917', '中汽新能(滁州)电池科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '氟化物监测口；平台企业编码 91341124MA8NEEU917', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8NEEU917'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000246, 1761000000000000101, '91341124MA8NFFJ812_污水排口', '安徽深港还清生态科技有限公司-污水排口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '污水排口；平台企业编码 91341124MA8NFFJ812', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8NFFJ812_污水排口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000247, 1761000000000000101, '91341124MA8NFFJ812_进水口', '安徽深港还清生态科技有限公司-进水口', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '进水口；平台企业编码 91341124MA8NFFJ812', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8NFFJ812_进水口'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000248, 1761000000000000101, '91341124MA8QFDKW13', '安徽韩拓新材料有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), 'DW001厂区污水总排口；平台企业编码 91341124MA8QFDKW13', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MA8QFDKW13'
);

insert into gis_monitor_device
(device_id, dept_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, report_log_enabled, longitude, latitude, install_date, address, status, remark,
 create_dept, create_by, create_time, del_flag)
select 1762560000000000249, 1761000000000000101, '91341124MADD5MJB0P', '滁州爱旭太阳能科技有限公司', 'WATER_QUALITY', 'QUANJIAO_EPB', 'PMC_PLATFORM', 'PMC',
       1762530000000000605, '1', null, null, curdate(), '含氟废水排放口；平台企业编码 91341124MADD5MJB0P', '0',
       '来源：污染源在线监测平台；所属园区十谭园区；经纬度待运维补录。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_monitor_device where device_code = '91341124MADD5MJB0P'
);

-- ----------------------------
-- 4.1 存量站点的所属园区与安装日期回填（只补空值，可重复执行）
--
--     新增语句对已在库的站点不生效，本节用于把先前的存量行补齐。
--     守卫条件清一色是 `is null`：只填空、不覆盖，运维后续改过的值不会被改写。
-- ----------------------------
update gis_monitor_device
set dept_id = 1761000000000000101
where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM'
  and del_flag = '0' and dept_id is null;

update gis_monitor_device
set install_date = curdate()
where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM'
  and del_flag = '0' and install_date is null;

-- ----------------------------
-- 5. 采集任务（一设备一任务，按 access_config_id 分组单轮次单次抓取）
-- ----------------------------
insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000301, 'PULL_341124001_污水总排口', '污水实时-全椒县开源水务有限公司-污水总排口',
       1762560000000000201, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124001_污水总排口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000302, 'PULL_341124001_污水进口', '污水实时-全椒县开源水务有限公司-污水进口',
       1762560000000000202, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124001_污水进口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000303, 'PULL_341124002_污水总排口', '污水实时-全椒县清源水务有限公司-污水总排口',
       1762560000000000203, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124002_污水总排口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000304, 'PULL_341124002_污水进口', '污水实时-全椒县清源水务有限公司-污水进口',
       1762560000000000204, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124002_污水进口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000305, 'PULL_341124003', '污水实时-滁州金桥德克新材料有限公司',
       1762560000000000205, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124003'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000306, 'PULL_341124004', '污水实时-安徽达诺乳业股份有限公司',
       1762560000000000206, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124004'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000307, 'PULL_341124005', '污水实时-安徽全柴动力股份有限公司',
       1762560000000000207, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124005'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000308, 'PULL_341124007', '污水实时-滁州温氏畜牧有限公司大苏猪场',
       1762560000000000208, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124007'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000309, 'PULL_341124009', '污水实时-安徽全柴动力股份有限公司天利厂区',
       1762560000000000209, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124009'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000310, 'PULL_341124010', '污水实时-全椒南大光电材料有限公司',
       1762560000000000210, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124010'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000311, 'PULL_341124013', '污水实时-安徽中益新材料科技股份有限公司',
       1762560000000000211, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124013'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000312, 'PULL_341124015', '污水实时-全椒古河镇区污水站',
       1762560000000000212, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124015'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000313, 'PULL_341124016', '污水实时-全椒大墅镇区污水站',
       1762560000000000213, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124016'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000314, 'PULL_341124017', '污水实时-滁州佰世达木业有限公司',
       1762560000000000214, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124017'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000315, 'PULL_341124018', '污水实时-安徽秀朗新材料科技有限公司',
       1762560000000000215, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124018'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000316, 'PULL_341124019', '污水实时-亚士创能科技（滁州）有限公司',
       1762560000000000216, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124019'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000317, 'PULL_341124020', '污水实时-安徽柯仕达科技有限公司',
       1762560000000000217, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124020'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000318, 'PULL_341124021', '污水实时-滁州华艺柔印环保科技有限公司',
       1762560000000000218, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124021'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000319, 'PULL_341124022', '污水实时-安徽美东生物材料有限公司',
       1762560000000000219, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124022'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000320, 'PULL_341124025', '污水实时-全椒县化工集中区污水厂',
       1762560000000000220, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124025'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000321, 'PULL_341124026', '污水实时-南大光电半导体材料有限公司',
       1762560000000000221, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124026'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000322, 'PULL_341124027', '污水实时-滁州昶旭电子材料有限公司',
       1762560000000000222, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124027'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000323, 'PULL_341124028', '污水实时-全椒亚格泰电子新材料科技有限公司',
       1762560000000000223, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124028'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000324, 'PULL_341124029', '污水实时-安徽沙丰新材料有限公司',
       1762560000000000224, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124029'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000325, 'PULL_341124030', '污水实时-全椒亮克威泽工业涂料有限公司',
       1762560000000000225, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_341124030'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000326, 'PULL_34112432DSWS01_废水排放口', '污水实时-全椒大墅镇工业园区污水站废水排放口-废水排放口',
       1762560000000000226, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_34112432DSWS01_废水排放口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000327, 'PULL_34112432DSWS01_污水进口', '污水实时-全椒大墅镇工业园区污水站废水排放口-污水进口',
       1762560000000000227, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_34112432DSWS01_污水进口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000328, 'PULL_34112432KYGH04', '污水实时-古河镇古河工业园区处理站',
       1762560000000000228, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_34112432KYGH04'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000329, 'PULL_34112432RMYY01', '污水实时-全椒县人民医院',
       1762560000000000229, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_34112432RMYY01'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000330, 'PULL_34112432SWSD01', '污水实时-全椒县水务有限公司（爱旭深度除氟站）',
       1762560000000000230, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_34112432SWSD01'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000331, 'PULL_91341100397840330H', '污水实时-安徽日牵物流装备有限公司',
       1762560000000000231, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341100397840330H'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000332, 'PULL_9134110066623628XL', '污水实时-滁州联华合成材料有限公司',
       1762560000000000232, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_9134110066623628XL'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000333, 'PULL_91341100MA2TDM4L5K', '污水实时-梅塞尔特种气体（滁州）有限公司',
       1762560000000000233, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341100MA2TDM4L5K'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000334, 'PULL_91341124093344135K', '污水实时-安徽应友光电科技有限公司',
       1762560000000000234, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124093344135K'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000335, 'PULL_91341124394547761F', '污水实时-全椒县水务有限公司(亿晶深度除氟站)',
       1762560000000000235, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124394547761F'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000336, 'PULL_91341124566378192R', '污水实时-安徽嘉来顿活塞汽配有限公司',
       1762560000000000236, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124566378192R'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000337, 'PULL_91341124MA2MW9P09G', '污水实时-安徽博泰电子材料有限公司',
       1762560000000000237, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA2MW9P09G'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000338, 'PULL_91341124MA2RAW6G6F', '污水实时-安徽光华表面技术有限公司',
       1762560000000000238, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA2RAW6G6F'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000339, 'PULL_91341124MA2RBW3B1H', '污水实时-全椒科利德电子材料有限公司',
       1762560000000000239, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA2RBW3B1H'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000340, 'PULL_91341124MA2T8M0Y9M', '污水实时-安徽华中半导体材料有限公司',
       1762560000000000240, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA2T8M0Y9M'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000341, 'PULL_91341124MA2UR6FE1B', '污水实时-滁州温氏晶宝食品有限公司',
       1762560000000000241, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA2UR6FE1B'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000342, 'PULL_91341124MA8N00A814', '污水实时-滁州康华电子材料有限公司',
       1762560000000000242, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8N00A814'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000343, 'PULL_91341124MA8N42JP5T', '污水实时-安徽瑞拜药业有限公司',
       1762560000000000243, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8N42JP5T'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000344, 'PULL_91341124MA8NCCXG1U', '污水实时-安徽晶亿珠式科技有限公司',
       1762560000000000244, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8NCCXG1U'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000345, 'PULL_91341124MA8NEEU917', '污水实时-中汽新能(滁州)电池科技有限公司',
       1762560000000000245, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8NEEU917'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000346, 'PULL_91341124MA8NFFJ812_污水排口', '污水实时-安徽深港还清生态科技有限公司-污水排口',
       1762560000000000246, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8NFFJ812_污水排口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000347, 'PULL_91341124MA8NFFJ812_进水口', '污水实时-安徽深港还清生态科技有限公司-进水口',
       1762560000000000247, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8NFFJ812_进水口'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000348, 'PULL_91341124MA8QFDKW13', '污水实时-安徽韩拓新材料有限公司',
       1762560000000000248, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MA8QFDKW13'
);

insert into gis_device_collect_task
(task_id, task_code, task_name, device_id, access_config_id, collect_mode, collect_interval,
 enabled, status, remark, create_dept, create_by, create_time, del_flag)
select 1762560000000000349, 'PULL_91341124MADD5MJB0P', '污水实时-滁州爱旭太阳能科技有限公司',
       1762560000000000249, 1762530000000000605, 'PULL', 60,
       '0', '0', '按分钟拉取平台污水实时数据。',
       1761000000000000103, 1761100000000000001, sysdate(), '0'
from dual
where not exists (
    select 1 from gis_device_collect_task where task_code = 'PULL_91341124MADD5MJB0P'
);

-- ----------------------------
-- 新增 GIS 设备类型「企业监测设备」，并把平台接入的企业设备改挂到该类型
-- 适用数据库：MySQL 8
--
-- 背景：污染源在线监测平台（协议 `PMC`）批量接入的 49 台企业排口/排放口设备，
-- 此前统一挂 `WATER_QUALITY`（水质仪），与自建的全椒河道点位水质仪混在同一个类型里，
-- 设备列表、原始数据、统计分析都无法按「企业接入」这一口径单独筛选。
--
-- 本脚本只做两件事：
--   1. 在 `gis_device_type` 字典里新增编码 `ENTERPRISE_MONITOR`（企业监测设备）；
--      同步维护了 `ruoyi-modules/ruoyi-gis` 的 `GisDeviceTypeEnum`，
--      两处缺一处就会出现「设备保存报「设备类型不合法」」或「下拉框选不到该值」。
--   2. 把平台接入的企业设备（`protocol_type = 'PMC'`）从 `WATER_QUALITY` 改挂到新类型。
--
-- ⚠️ 迁移判据用 `protocol_type` 而不是设备编号清单：PMC 即「污染源在线监测平台」，
-- 该协议下的设备按来源定义就是企业接入设备；用编号清单会在平台新增企业后漏迁移。
-- 条件里的 `<> 'ENTERPRISE_MONITOR'` 保证重复执行时第二次匹配 0 行（幂等）。
--
-- ⚠️ 影响面（已核实）：水质预警引擎的候选设备是按「存在水质指标最新数据」取的
-- （`GisWaterQualityWarningServiceImpl#loadCandidateDevices`），不按 `device_type` 过滤，
-- 因此改类型不会让这些设备掉出预警判定链。

-- 一、字典行（幂等）
insert into sys_dict_data
(dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
 create_dept, create_by, create_time, update_by, update_time, remark)
select 1762520000000000109, 11, '企业监测设备', 'ENTERPRISE_MONITOR', 'gis_device_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业监测设备'
from dual
where not exists (
    select 1
    from sys_dict_data
    where dict_type = 'gis_device_type'
      and dict_value = 'ENTERPRISE_MONITOR'
);

-- 二、企业设备类型迁移（幂等）
update gis_monitor_device
set device_type = 'ENTERPRISE_MONITOR'
where protocol_type = 'PMC'
  and (device_type is null or device_type <> 'ENTERPRISE_MONITOR');

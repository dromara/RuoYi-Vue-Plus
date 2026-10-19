-- ----------------------------
-- 污水流量指标来源字段修正（污染源在线监测平台）
-- 适用数据库：MySQL 8
--
-- 配套代码：
--   GisPmcPullAdapter（按平台表头原文匹配指标配置的 source_field）
--
-- 背景：
--   平台把「污水流量」表头从「污水流量(l/s)」改为「污水流量(t)」，
--   而指标配置的 source_field 仍为旧表头。执行器按来源字段取值，
--   匹配不上的指标会被静默跳过（不报错、不告警），
--   表现为「采集成功但流量指标长期无数据」。
--
-- 影响面：
--   只影响 FLOW 一项，COD / 氨氮 / TOC / PH值 / 总磷 表头未变，无需调整。
--
-- 说明：
--   1. 可重复执行：只在 source_field 仍是旧值时改写，改完再跑不会重复命中。
--   2. 同时把单位从 l/s 改为 t（平台口径为吨，不再是瞬时流量）。
--      若运维已在管理端手工改过该字段，本脚本不会覆盖。
--   3. 平台若再次调整表头，同样只需改这里一处：
--      select source_field from gis_device_metric_config
--       where device_brand = 'QUANJIAO_EPB' and device_model = 'PMC_PLATFORM' and metric_code = 'FLOW';
-- ----------------------------

update gis_device_metric_config
set source_field = '污水流量(t)',
    unit         = 't',
    update_time  = sysdate()
where device_brand = 'QUANJIAO_EPB'
  and device_model = 'PMC_PLATFORM'
  and metric_code = 'FLOW'
  and source_field = '污水流量(l/s)';

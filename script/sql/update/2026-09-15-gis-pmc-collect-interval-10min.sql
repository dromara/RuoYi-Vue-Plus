-- ----------------------------
-- 全椒县污染源在线监测平台采集任务间隔调整为 10 分钟
-- 适用数据库：MySQL 8
--
-- 背景：
--   污水实时监测接入（2026-09-15-gis-water-quality-pull-acquisition.sql）建的任务种子
--   采集间隔为 60 秒，即每分钟对县级政务平台发起一次轮询。本脚本把这批任务调整为
--   600 秒（10 分钟）。
--
-- 生效点（重要）：
--   **真正的节流依据是 gis_device_collect_task.collect_interval**：
--     GisDevicePullExecutor#finish 以 `now.plusSeconds(task.collect_interval)` 推进 next_collect_time；
--     GisDeviceCollectTaskMapper#selectDuePullTasks 只按 next_collect_time 判是否到期；
--     调度器 GisDevicePullScheduler 每 30 秒扫一轮，扫描频率高于采集频率是安全的。
--   gis_device_access_config.collect_interval 目前**没有任何服务读取**（GisDeviceAccessConfig
--   的 collectInterval 只落库并回显），此处一并改为 600 仅为了让「设备接入配置」页与任务口径
--   一致，避免界面显示 60 秒而实际按 10 分钟跑的假象。
--
-- 单位：秒。界面标签为「采集间隔(秒)」（device-collect-task/index.vue、device-access-config/index.vue）。
--
-- 幂等性：
--   两条 update 都以「当前值与目标值不同」为条件，重跑影响 0 行。
--   **不改 next_collect_time**：本轮已排定的下一次采集仍按旧时刻执行，该轮结束后自然按
--   600 秒重新排期，避免人为提前或推迟一次采集、也避免与正在运行的调度器抢写。
--
-- 影响范围：device_brand='QUANJIAO_EPB' 的 49 个 PULL 采集任务，
--   以及它们共用的接入配置 JKQ_PMC_WATER_REALTIME。
-- ----------------------------

-- ----------------------------
-- 1. 采集任务（真正生效的一处）
-- ----------------------------
update gis_device_collect_task t
    join gis_monitor_device d on d.device_id = t.device_id
set t.collect_interval = 600,
    t.update_time = sysdate()
where t.del_flag = '0'
  and t.collect_mode = 'PULL'
  and d.del_flag = '0'
  and d.device_brand = 'QUANJIAO_EPB'
  and (t.collect_interval is null or t.collect_interval <> 600);

-- ----------------------------
-- 2. 接入配置（对齐界面口径）
-- ----------------------------
update gis_device_access_config
set collect_interval = 600,
    update_time = sysdate()
where del_flag = '0'
  and config_code = 'JKQ_PMC_WATER_REALTIME'
  and (collect_interval is null or collect_interval <> 600);

-- ----------------------------
-- 3. 自检：应输出 任务数=49、接入配置间隔秒=600、非 600 的任务数=0
-- ----------------------------
select (select count(*)
        from gis_device_collect_task t
                 join gis_monitor_device d on d.device_id = t.device_id
        where t.del_flag = '0' and d.del_flag = '0'
          and d.device_brand = 'QUANJIAO_EPB'
          and t.collect_interval = 600) as 任务数,
       (select collect_interval
        from gis_device_access_config
        where config_code = 'JKQ_PMC_WATER_REALTIME') as 接入配置间隔秒,
       (select count(*)
        from gis_device_collect_task t
                 join gis_monitor_device d on d.device_id = t.device_id
        where t.del_flag = '0' and d.del_flag = '0'
          and d.device_brand = 'QUANJIAO_EPB'
          and (t.collect_interval is null or t.collect_interval <> 600)) as 非600的任务数;

-- GIS历史监测数据TDengine全量回填状态表
-- 本脚本仅在MySQL执行，用于记录全量迁移任务的源快照、进度游标和结果。

create table if not exists gis_monitor_history_migration
(
    migration_id          bigint        not null comment '迁移记录ID',
    migration_key         varchar(64)   not null comment '迁移任务唯一键',
    status                varchar(16)   not null comment '迁移状态',
    source_total          bigint        not null default 0 comment 'MySQL源数据总量',
    source_max_history_id bigint        not null default 0 comment 'MySQL源数据最大历史ID',
    migrated_count        bigint        not null default 0 comment '已迁移数量',
    last_history_id       bigint        not null default 0 comment '最后成功迁移历史ID',
    target_before_count   bigint        null comment '迁移前目标数据总量',
    target_after_count    bigint        null comment '迁移后目标数据总量',
    error_message         varchar(2000) null comment '迁移失败原因',
    started_at            datetime      null comment '迁移开始时间',
    finished_at           datetime      null comment '迁移完成时间',
    primary key (migration_id),
    unique key uk_gis_monitor_history_migration_key (migration_key)
) comment = 'GIS历史迁移状态表';

-- -----------------------------------------------------------------------------
-- MySQL迁移前后只读校验模板
-- -----------------------------------------------------------------------------

-- 1. 有效源数据总量、游标上限和采集时间范围。
select count(*) as source_total,
       coalesce(max(h.history_id), 0) as source_max_history_id,
       min(h.collect_time) as min_collect_time,
       max(h.collect_time) as max_collect_time
from gis_monitor_data_history h
where h.del_flag = '0';

-- 2. 无有效设备编号的源数据必须为0。
select count(*) as invalid_device_code_count
from gis_monitor_data_history h
left join gis_monitor_device d on d.device_id = h.device_id
where h.del_flag = '0'
  and (d.device_id is null or d.device_code is null or trim(d.device_code) = '');

-- 3. MySQL按设备编号和指标编码分组，用于与TDengine迁移增量逐组比对。
select d.device_code, h.metric_code, count(*) as source_total,
       min(h.collect_time) as min_collect_time,
       max(h.collect_time) as max_collect_time
from gis_monitor_data_history h
join gis_monitor_device d on d.device_id = h.device_id
where h.del_flag = '0'
group by d.device_code, h.metric_code
order by d.device_code, h.metric_code;

-- 4. MySQL按数据来源分组。
select h.source_type, count(*) as source_total
from gis_monitor_data_history h
where h.del_flag = '0'
group by h.source_type
order by h.source_type;

-- 5. 迁移状态和目标总量差值。
select migration_key, status, source_total, source_max_history_id,
       migrated_count, last_history_id,
       target_before_count, target_after_count,
       target_after_count - target_before_count as target_delta,
       error_message, started_at, finished_at
from gis_monitor_history_migration
where migration_key = 'gis-monitor-history-tdengine-backfill-v1';

-- -----------------------------------------------------------------------------
-- TDengine只读校验模板
-- 以下语句必须复制到TDengine客户端执行；在本MySQL脚本中仅作为注释，不会执行。
-- -----------------------------------------------------------------------------

-- select count(*) as target_after_count,
--        min(collect_time) as min_collect_time,
--        max(collect_time) as max_collect_time
-- from gis.gis_monitor_history;

-- select device_code, metric_code, count(*) as target_count,
--        min(collect_time) as min_collect_time,
--        max(collect_time) as max_collect_time
-- from gis.gis_monitor_history
-- group by device_code, metric_code
-- order by device_code, metric_code;

-- select source_type, count(*) as target_count
-- from gis.gis_monitor_history
-- group by source_type
-- order by source_type;

-- select collect_time, history_id, device_code, metric_code,
--        metric_value_raw, metric_value_num, source_type,
--        device_id, dept_id, enterprise_id, target_type, target_id, raw_data_id
-- from gis.gis_monitor_history
-- where history_id in (<sample-history-ids>)
-- order by history_id;

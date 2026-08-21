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

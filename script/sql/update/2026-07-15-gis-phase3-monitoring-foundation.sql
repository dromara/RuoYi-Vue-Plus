-- ----------------------------
-- GIS 三期监测预警业务底座
-- 适用数据库：MySQL 8
-- ----------------------------

create table if not exists gis_device_access_config
(
    config_id         bigint        not null comment '配置ID',
    config_code       varchar(64)   not null comment '配置编号',
    config_name       varchar(128)  not null comment '配置名称',
    access_mode       varchar(32)   not null comment '接入模式',
    protocol_type     varchar(32)   not null comment '协议类型',
    endpoint_url      varchar(500)  null comment '接口地址或连接地址',
    auth_type         varchar(32)   not null comment '认证方式',
    auth_config       varchar(2000) null comment '认证配置',
    collect_interval  int           null comment '采集间隔，单位秒',
    timeout_seconds   int           null comment '超时时间，单位秒',
    retry_count       int           null comment '重试次数',
    last_test_time    datetime      null comment '最近测试时间',
    last_test_result  varchar(32)   null comment '最近测试结果',
    enabled           char(1)       not null default '0' comment '是否启用，0启用，1停用',
    status            char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500)  null comment '备注',
    create_dept       bigint        null comment '创建部门',
    create_by         bigint        null comment '创建者',
    create_time       datetime      null comment '创建时间',
    update_by         bigint        null comment '更新者',
    update_time       datetime      null comment '更新时间',
    del_flag          char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (config_id),
    unique key uk_gis_device_access_config_code (config_code),
    key idx_gis_device_access_config_protocol (protocol_type),
    key idx_gis_device_access_config_enabled (enabled)
) comment = 'GIS设备接入配置表';

delete from gis_device_access_config where config_id = 1762530000000000601;
delete from gis_device_access_config where config_code = 'HTTP_GENERIC_JSON';

insert into gis_device_access_config values(1762530000000000602, 'HTTP_GENERIC_JSON', '通用HTTP JSON主动上报', 'DIRECT', 'HTTP', '/data/upload', 'NONE', null, null, 10, 0, null, null, '0', '0', '字段扁平的HTTP JSON设备可通过通用适配器写入监测数据。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');

create table if not exists gis_device_metric_config
(
    metric_config_id bigint       not null comment '指标配置ID',
    device_type      varchar(32)  not null comment '设备类型',
    device_id        bigint       null comment '设备ID',
    access_config_id bigint       null comment '接入配置ID',
    device_brand     varchar(64)  null comment '设备品牌',
    device_model     varchar(64)  null comment '设备型号',
    metric_code      varchar(64)  not null comment '指标编码',
    metric_name      varchar(128) not null comment '指标名称',
    source_field     varchar(128) null comment '来源字段',
    unit             varchar(32)  null comment '指标单位',
    data_type        varchar(32)  not null comment '数据类型',
    min_value        double       null comment '最小合法值',
    max_value        double       null comment '最大合法值',
    display_order    int          null comment '展示顺序',
    warning_enabled  char(1)      not null default '1' comment '是否参与预警，0是，1否',
    popup_visible    char(1)      not null default '1' comment '是否在弹窗展示，0是，1否',
    dashboard_visible char(1)     not null default '1' comment '是否在看板展示，0是，1否',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (metric_config_id),
    key idx_gis_device_metric_config_scope (device_type, device_id, access_config_id, device_brand, device_model),
    key idx_gis_device_metric_config_status (status)
) comment = 'GIS设备指标配置表';

set @gis_metric_config_has_device_id := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'device_id'
);
set @gis_metric_config_add_device_id := if(
    @gis_metric_config_has_device_id = 0,
    'alter table gis_device_metric_config add column device_id bigint null comment ''设备ID'' after device_type',
    'select 1'
);
prepare stmt from @gis_metric_config_add_device_id;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_access_config_id := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'access_config_id'
);
set @gis_metric_config_add_access_config_id := if(
    @gis_metric_config_has_access_config_id = 0,
    'alter table gis_device_metric_config add column access_config_id bigint null comment ''接入配置ID'' after device_id',
    'select 1'
);
prepare stmt from @gis_metric_config_add_access_config_id;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_device_brand := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'device_brand'
);
set @gis_metric_config_add_device_brand := if(
    @gis_metric_config_has_device_brand = 0,
    'alter table gis_device_metric_config add column device_brand varchar(64) null comment ''设备品牌'' after access_config_id',
    'select 1'
);
prepare stmt from @gis_metric_config_add_device_brand;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_device_model := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'device_model'
);
set @gis_metric_config_add_device_model := if(
    @gis_metric_config_has_device_model = 0,
    'alter table gis_device_metric_config add column device_model varchar(64) null comment ''设备型号'' after device_brand',
    'select 1'
);
prepare stmt from @gis_metric_config_add_device_model;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_old_unique := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'uk_gis_device_metric_config_type_metric'
);
set @gis_metric_config_drop_old_unique := if(
    @gis_metric_config_has_old_unique > 0,
    'alter table gis_device_metric_config drop index uk_gis_device_metric_config_type_metric',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_old_unique;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_scope_index := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'idx_gis_device_metric_config_scope'
);
set @gis_metric_config_add_scope_index := if(
    @gis_metric_config_has_scope_index = 0,
    'alter table gis_device_metric_config add key idx_gis_device_metric_config_scope (device_type, device_id, access_config_id, device_brand, device_model)',
    'select 1'
);
prepare stmt from @gis_metric_config_add_scope_index;
execute stmt;
deallocate prepare stmt;

create table if not exists gis_device_collect_task
(
    task_id            bigint       not null comment '任务ID',
    task_code          varchar(64)  not null comment '任务编号',
    task_name          varchar(128) not null comment '任务名称',
    device_id          bigint       not null comment '设备ID',
    access_config_id   bigint       null comment '接入配置ID',
    collect_mode       varchar(32)  not null comment '采集模式',
    collect_interval   int          null comment '采集间隔，单位秒',
    last_collect_time  datetime     null comment '最近采集时间',
    next_collect_time  datetime     null comment '下次采集时间',
    last_result_status varchar(32)  null comment '最近采集结果',
    enabled            char(1)      not null default '0' comment '是否启用，0启用，1停用',
    status             char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark             varchar(500) null comment '备注',
    create_dept        bigint       null comment '创建部门',
    create_by          bigint       null comment '创建者',
    create_time        datetime     null comment '创建时间',
    update_by          bigint       null comment '更新者',
    update_time        datetime     null comment '更新时间',
    del_flag           char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (task_id),
    unique key uk_gis_device_collect_task_code (task_code),
    key idx_gis_device_collect_task_device (device_id),
    key idx_gis_device_collect_task_enabled (enabled)
) comment = 'GIS设备采集任务表';

create table if not exists gis_device_raw_data
(
    raw_data_id      bigint        not null comment '原始数据ID',
    device_id        bigint        null comment '设备ID',
    access_config_id bigint        null comment '接入配置ID',
    protocol_type    varchar(32)   null comment '协议类型',
    raw_content      longtext      null comment '原始内容',
    receive_time     datetime      not null comment '接收时间',
    parse_status     varchar(32)   not null comment '解析状态',
    error_message    varchar(2000) null comment '错误信息',
    remark           varchar(500)  null comment '备注',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建者',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新者',
    update_time      datetime      null comment '更新时间',
    del_flag         char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (raw_data_id),
    key idx_gis_device_raw_data_device_time (device_id, receive_time),
    key idx_gis_device_raw_data_parse_status (parse_status)
) comment = 'GIS设备原始数据表';

create table if not exists gis_monitor_data_history
(
    history_id   bigint       not null comment '历史数据ID',
    device_id    bigint       not null comment '设备ID',
    dept_id      bigint       null comment '所属园区ID（部门ID）',
    enterprise_id bigint      null comment '所属企业ID',
    target_type  varchar(32)  null comment '绑定对象类型',
    target_id    bigint       null comment '绑定对象ID',
    metric_code  varchar(64)  not null comment '指标编码',
    metric_name  varchar(128) null comment '指标名称',
    metric_value varchar(128) not null comment '指标值',
    metric_unit  varchar(32)  null comment '指标单位',
    collect_time datetime     not null comment '采集时间',
    data_status  varchar(32)  not null comment '数据状态',
    source_type  varchar(32)  not null comment '数据来源',
    raw_data_id  bigint       null comment '原始数据ID',
    remark       varchar(500) null comment '备注',
    create_dept  bigint       null comment '创建部门',
    create_by    bigint       null comment '创建者',
    create_time  datetime     null comment '创建时间',
    update_by    bigint       null comment '更新者',
    update_time  datetime     null comment '更新时间',
    del_flag     char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (history_id),
    key idx_gis_monitor_data_history_device_metric_time (device_id, metric_code, collect_time),
    key idx_gis_monitor_data_history_target (target_type, target_id)
) comment = 'GIS历史监测数据表';

create table if not exists gis_monitor_data_latest
(
    latest_id    bigint       not null comment '最新数据ID',
    device_id    bigint       not null comment '设备ID',
    dept_id      bigint       null comment '所属园区ID（部门ID）',
    enterprise_id bigint      null comment '所属企业ID',
    target_type  varchar(32)  null comment '绑定对象类型',
    target_id    bigint       null comment '绑定对象ID',
    metric_code  varchar(64)  not null comment '指标编码',
    metric_name  varchar(128) null comment '指标名称',
    metric_value varchar(128) not null comment '指标值',
    metric_unit  varchar(32)  null comment '指标单位',
    collect_time datetime     not null comment '采集时间',
    data_status  varchar(32)  not null comment '数据状态',
    source_type  varchar(32)  not null comment '数据来源',
    raw_data_id  bigint       null comment '原始数据ID',
    remark       varchar(500) null comment '备注',
    create_dept  bigint       null comment '创建部门',
    create_by    bigint       null comment '创建者',
    create_time  datetime     null comment '创建时间',
    update_by    bigint       null comment '更新者',
    update_time  datetime     null comment '更新时间',
    del_flag     char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (latest_id),
    unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code),
    key idx_gis_monitor_data_latest_target (target_type, target_id),
    key idx_gis_monitor_data_latest_status (data_status)
) comment = 'GIS最新监测数据表';

create table if not exists gis_device_status_log
(
    status_log_id bigint        not null comment '状态日志ID',
    device_id     bigint        not null comment '设备ID',
    before_status varchar(32)   null comment '变化前状态',
    after_status  varchar(32)   not null comment '变化后状态',
    change_reason varchar(500)  null comment '变化原因',
    change_time   datetime      not null comment '变化时间',
    remark        varchar(500)  null comment '备注',
    create_dept   bigint        null comment '创建部门',
    create_by     bigint        null comment '创建者',
    create_time   datetime      null comment '创建时间',
    update_by     bigint        null comment '更新者',
    update_time   datetime      null comment '更新时间',
    del_flag      char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (status_log_id),
    key idx_gis_device_status_log_device_time (device_id, change_time),
    key idx_gis_device_status_log_after_status (after_status)
) comment = 'GIS设备状态日志表';

create table if not exists gis_warning_rule
(
    rule_id          bigint       not null comment '规则ID',
    rule_code        varchar(64)  not null comment '规则编号',
    rule_name        varchar(128) not null comment '规则名称',
    target_type      varchar(32)  null comment '规则对象类型',
    target_id        bigint       null comment '规则对象ID',
    device_type      varchar(32)  null comment '设备类型',
    metric_code      varchar(64)  null comment '指标编码',
    condition_type   varchar(32)  not null comment '条件类型',
    threshold_value  double       null comment '阈值',
    threshold_min    double       null comment '最小阈值',
    threshold_max    double       null comment '最大阈值',
    duration_minutes int          null comment '持续时间，单位分钟',
    warning_level    varchar(32)  not null comment '预警等级',
    warning_type     varchar(32)  not null comment '预警类型',
    enabled          char(1)      not null default '0' comment '是否启用，0启用，1停用',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (rule_id),
    unique key uk_gis_warning_rule_code (rule_code),
    key idx_gis_warning_rule_metric (device_type, metric_code),
    key idx_gis_warning_rule_enabled (enabled)
) comment = 'GIS预警规则表';

create table if not exists gis_warning_record
(
    warning_id       bigint        not null comment '预警ID',
    warning_code     varchar(64)   not null comment '预警编号',
    warning_title    varchar(255)  not null comment '预警标题',
    warning_level    varchar(32)   not null comment '预警等级',
    warning_type     varchar(32)   not null comment '预警类型',
    rule_id          bigint        null comment '预警规则ID',
    device_id        bigint        null comment '设备ID',
    target_type      varchar(32)   null comment '业务对象类型',
    target_id        bigint        null comment '业务对象ID',
    dept_id          bigint        null comment '所属园区ID（部门ID）',
    enterprise_id    bigint        null comment '所属企业ID',
    metric_code      varchar(64)   null comment '指标编码',
    metric_value     varchar(128)  null comment '触发值',
    threshold_desc   varchar(255)  null comment '阈值描述',
    trigger_time     datetime      not null comment '触发时间',
    latest_trigger_time datetime   null comment '最近触发时间',
    trigger_count    int           not null default 1 comment '触发次数',
    warning_status   varchar(32)   not null comment '处置状态',
    close_time       datetime      null comment '关闭时间',
    remark           varchar(500)  null comment '备注',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建者',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新者',
    update_time      datetime      null comment '更新时间',
    del_flag         char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (warning_id),
    unique key uk_gis_warning_record_code (warning_code),
    key idx_gis_warning_record_status (warning_status),
    key idx_gis_warning_record_device_metric (rule_id, device_id, metric_code),
    key idx_gis_warning_record_target (target_type, target_id)
) comment = 'GIS预警记录表';

create table if not exists gis_warning_process_record
(
    process_id      bigint        not null comment '处置记录ID',
    warning_id      bigint        not null comment '预警ID',
    process_user_id bigint        null comment '处置人ID',
    process_time    datetime      not null comment '处置时间',
    process_action  varchar(32)   not null comment '处置动作',
    process_content varchar(1000) null comment '处置内容',
    before_status   varchar(32)   null comment '处置前状态',
    after_status    varchar(32)   not null comment '处置后状态',
    attachment_ids  varchar(1000) null comment '附件ID集合',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (process_id),
    key idx_gis_warning_process_record_warning (warning_id, process_time)
) comment = 'GIS预警处置记录表';

create table if not exists gis_notification_log
(
    notification_id bigint        not null comment '通知日志ID',
    biz_type        varchar(64)   not null comment '业务类型',
    biz_id          bigint        null comment '业务ID',
    notify_channel  varchar(32)   not null comment '通知渠道',
    receiver        varchar(255)  null comment '接收人',
    content         varchar(2000) null comment '通知内容',
    send_status     varchar(32)   not null comment '发送状态',
    send_time       datetime      null comment '发送时间',
    error_message   varchar(2000) null comment '错误信息',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (notification_id),
    key idx_gis_notification_log_biz (biz_type, biz_id),
    key idx_gis_notification_log_status (send_status)
) comment = 'GIS通知日志表';

create table if not exists gis_video_channel
(
    channel_id       bigint       not null comment '通道ID',
    device_id        bigint       not null comment '设备ID',
    channel_code     varchar(64)  not null comment '通道编码',
    channel_name     varchar(128) not null comment '通道名称',
    platform_type    varchar(32)  not null comment '平台类型',
    stream_url       varchar(500) null comment '播放流地址',
    record_supported char(1)      not null default '1' comment '是否支持录像回放，0是，1否',
    ptz_supported    char(1)      not null default '1' comment '是否支持云台控制，0是，1否',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (channel_id),
    unique key uk_gis_video_channel_code (channel_code),
    key idx_gis_video_channel_device (device_id),
    key idx_gis_video_channel_status (status)
) comment = 'GIS视频通道表';

create table if not exists gis_control_command
(
    command_id      bigint        not null comment '指令ID',
    command_code    varchar(64)   not null comment '指令编号',
    device_id       bigint        not null comment '设备ID',
    target_type     varchar(32)   null comment '控制对象类型',
    target_id       bigint        null comment '控制对象ID',
    command_type    varchar(32)   not null comment '指令类型',
    command_payload varchar(2000) null comment '指令参数',
    request_user_id bigint        null comment '发起人ID',
    request_time    datetime      not null comment '发起时间',
    auth_status     varchar(32)   not null comment '二次认证状态',
    execute_status  varchar(32)   not null comment '执行状态',
    execute_result  varchar(2000) null comment '执行结果',
    feedback_time   datetime      null comment '反馈时间',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (command_id),
    unique key uk_gis_control_command_code (command_code),
    key idx_gis_control_command_device (device_id),
    key idx_gis_control_command_status (execute_status)
) comment = 'GIS远程控制指令表';

-- ----------------------------
-- GIS 三期菜单权限
-- ----------------------------
delete from sys_role_menu
where menu_id in (
    select menu_id
    from sys_menu
    where perms in (
        'gis:deviceAccessConfig:list',
        'gis:deviceAccessConfig:query',
        'gis:deviceAccessConfig:add',
        'gis:deviceAccessConfig:edit',
        'gis:deviceAccessConfig:remove',
        'gis:deviceAccessConfig:test',
        'gis:deviceRawData:list',
        'gis:deviceRawData:query',
        'gis:deviceMetricConfig:list',
        'gis:deviceMetricConfig:query',
        'gis:deviceMetricConfig:add',
        'gis:deviceMetricConfig:edit',
        'gis:deviceMetricConfig:remove',
        'gis:deviceCollectTask:list',
        'gis:deviceCollectTask:query',
        'gis:deviceCollectTask:add',
        'gis:deviceCollectTask:edit',
        'gis:deviceCollectTask:remove',
        'gis:deviceCollectTask:run',
        'gis:monitorData:latest',
        'gis:monitorData:history',
        'gis:monitorData:write',
        'gis:monitorData:simulate',
        'gis:deviceStatus:query',
        'gis:deviceStatus:refresh',
        'gis:deviceStatus:manual',
        'gis:warningRule:list',
        'gis:warningRule:query',
        'gis:warningRule:add',
        'gis:warningRule:edit',
        'gis:warningRule:status',
        'gis:warningRule:remove',
        'gis:warningRecord:list',
        'gis:warningRecord:query',
        'gis:warningRecord:process',
        'gis:videoChannel:list',
        'gis:videoChannel:add',
        'gis:videoChannel:edit',
        'gis:videoChannel:remove',
        'gis:videoChannel:query',
        'gis:videoChannel:ptz',
        'gis:controlCommand:list',
        'gis:controlCommand:add',
        'gis:controlCommand:edit',
        'gis:controlCommand:remove',
        'gis:controlCommand:query',
        'gis:controlCommand:send',
        'gis:controlCommand:auth',
        'gis:controlCommand:cancel',
        'gis:dashboard:query'
    )
);

delete from sys_menu
where perms in (
    'gis:deviceAccessConfig:list',
    'gis:deviceAccessConfig:query',
    'gis:deviceAccessConfig:add',
    'gis:deviceAccessConfig:edit',
    'gis:deviceAccessConfig:remove',
    'gis:deviceAccessConfig:test',
    'gis:deviceRawData:list',
    'gis:deviceRawData:query',
    'gis:deviceMetricConfig:list',
    'gis:deviceMetricConfig:query',
    'gis:deviceMetricConfig:add',
    'gis:deviceMetricConfig:edit',
    'gis:deviceMetricConfig:remove',
    'gis:deviceCollectTask:list',
    'gis:deviceCollectTask:query',
    'gis:deviceCollectTask:add',
    'gis:deviceCollectTask:edit',
    'gis:deviceCollectTask:remove',
    'gis:deviceCollectTask:run',
    'gis:monitorData:latest',
    'gis:monitorData:history',
    'gis:monitorData:write',
    'gis:monitorData:simulate',
    'gis:deviceStatus:query',
    'gis:deviceStatus:refresh',
    'gis:deviceStatus:manual',
    'gis:warningRule:list',
    'gis:warningRule:query',
    'gis:warningRule:add',
    'gis:warningRule:edit',
    'gis:warningRule:status',
    'gis:warningRule:remove',
    'gis:warningRecord:list',
    'gis:warningRecord:query',
    'gis:warningRecord:process',
    'gis:videoChannel:list',
    'gis:videoChannel:add',
    'gis:videoChannel:edit',
    'gis:videoChannel:remove',
    'gis:videoChannel:query',
    'gis:videoChannel:ptz',
    'gis:controlCommand:list',
    'gis:controlCommand:add',
    'gis:controlCommand:edit',
    'gis:controlCommand:remove',
    'gis:controlCommand:query',
    'gis:controlCommand:send',
    'gis:controlCommand:auth',
    'gis:controlCommand:cancel',
    'gis:dashboard:query'
);

insert into sys_menu values(1762500000000000330, '设备接入配置', 1762500000000000300, 3, 'device-access-config', 'gisControl/device-access-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceAccessConfig:list', 'link', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入配置菜单');
insert into sys_menu values(1762500000000000340, '设备指标配置', 1762500000000000300, 4, 'device-metric-config', 'gisControl/device-metric-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceMetricConfig:list', 'profile', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备指标配置菜单');
insert into sys_menu values(1762500000000000350, '设备采集任务', 1762500000000000300, 5, 'device-collect-task', 'gisControl/device-collect-task/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceCollectTask:list', 'clock-circle', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集任务菜单');
insert into sys_menu values(1762500000000000360, '监测数据', 1762500000000000300, 6, 'monitor-data', 'gisControl/monitor-data/index', '', 'N', 'Y', 'C', '0', '0', 'gis:monitorData:latest', 'dashboard', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据菜单');
insert into sys_menu values(1762500000000000380, '设备上报记录', 1762500000000000300, 7, 'device-raw-data', 'gisControl/device-raw-data/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceRawData:list', 'file-search', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备上报原始数据菜单');
insert into sys_menu values(1762500000000000331, '设备接入配置查询', 1762500000000000330, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000332, '设备接入配置新增', 1762500000000000330, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000333, '设备接入配置修改', 1762500000000000330, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000334, '设备接入配置删除', 1762500000000000330, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000335, '设备接入配置测试', 1762500000000000330, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:test', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000381, '设备上报记录查询', 1762500000000000380, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceRawData:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000341, '设备指标配置查询', 1762500000000000340, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000342, '设备指标配置新增', 1762500000000000340, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000343, '设备指标配置修改', 1762500000000000340, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000344, '设备指标配置删除', 1762500000000000340, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000351, '设备采集任务查询', 1762500000000000350, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000352, '设备采集任务新增', 1762500000000000350, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000353, '设备采集任务修改', 1762500000000000350, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000354, '设备采集任务删除', 1762500000000000350, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000355, '设备采集任务执行', 1762500000000000350, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:run', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000361, '最新监测数据', 1762500000000000360, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:latest', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000362, '历史监测数据', 1762500000000000360, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:history', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000363, '写入监测数据', 1762500000000000360, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:write', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000364, '模拟监测数据', 1762500000000000360, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:simulate', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000371, '设备状态日志查询', 1762500000000000310, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000372, '设备状态刷新', 1762500000000000310, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:refresh', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000373, '设备状态人工标记', 1762500000000000310, 10, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:manual', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000500, '监测预警', 2065264435655626754, 6, 'monitor-warning', null, '', 'N', 'Y', 'M', '0', '0', '', 'eos-icons:monitoring', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测预警目录');
insert into sys_menu values(1762500000000000510, '预警规则', 1762500000000000500, 1, 'warning-rule', 'gisControl/warning-rule/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warningRule:list', 'setting', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则菜单');
insert into sys_menu values(1762500000000000520, '预警记录', 1762500000000000500, 2, 'warning-record', 'gisControl/warning-record/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warningRecord:list', 'bell', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警记录菜单');
insert into sys_menu values(1762500000000000530, '视频通道', 1762500000000000500, 3, 'video-channel', 'gisControl/video-channel/index', '', 'N', 'Y', 'C', '0', '0', 'gis:videoChannel:list', 'video-camera', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS视频通道菜单');
insert into sys_menu values(1762500000000000540, '远程控制指令', 1762500000000000500, 4, 'control-command', 'gisControl/control-command/index', '', 'N', 'Y', 'C', '0', '0', 'gis:controlCommand:list', 'control', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制指令菜单');
insert into sys_menu values(1762500000000000550, '监测看板', 1762500000000000500, 5, 'dashboard', 'gisControl/dashboard/index', '', 'N', 'Y', 'C', '0', '0', 'gis:dashboard:query', 'chart-line', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测看板菜单');
insert into sys_menu values(1762500000000000511, '预警规则查询', 1762500000000000510, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000512, '预警规则新增', 1762500000000000510, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000513, '预警规则修改', 1762500000000000510, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000514, '预警规则状态', 1762500000000000510, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000515, '预警规则删除', 1762500000000000510, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000521, '预警记录查询', 1762500000000000520, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRecord:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000522, '预警记录处置', 1762500000000000520, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRecord:process', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000531, '视频通道查询', 1762500000000000530, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000532, '视频通道新增', 1762500000000000530, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000533, '视频通道修改', 1762500000000000530, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000534, '视频通道删除', 1762500000000000530, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000536, '视频云台控制', 1762500000000000530, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:ptz', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000541, '远程控制指令查询', 1762500000000000540, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000542, '远程控制指令新增', 1762500000000000540, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000543, '远程控制指令修改', 1762500000000000540, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000544, '远程控制指令删除', 1762500000000000540, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000546, '远程控制指令发送', 1762500000000000540, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:send', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000547, '远程控制指令认证', 1762500000000000540, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:auth', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000548, '远程控制指令撤销', 1762500000000000540, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:cancel', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000551, '监测看板查询', 1762500000000000550, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:dashboard:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- GIS 三期字典
-- ----------------------------
delete from sys_dict_data where dict_type in (
    'gis_device_access_mode',
    'gis_device_access_protocol',
    'gis_device_auth_type',
    'gis_device_brand',
    'gis_device_model',
    'gis_device_collect_mode',
    'gis_device_collect_result_status',
    'gis_metric_data_type',
    'gis_monitor_data_status',
    'gis_monitor_data_source_type',
    'gis_raw_data_parse_status',
    'gis_warning_condition_type',
    'gis_warning_level',
    'gis_warning_type',
    'gis_warning_status',
    'gis_warning_process_action',
    'gis_notification_channel',
    'gis_notification_send_status',
    'gis_video_platform_type',
    'gis_control_command_type',
    'gis_control_auth_status',
    'gis_control_execute_status'
);

delete from sys_dict_type where dict_type in (
    'gis_device_access_mode',
    'gis_device_access_protocol',
    'gis_device_auth_type',
    'gis_device_brand',
    'gis_device_model',
    'gis_device_collect_mode',
    'gis_device_collect_result_status',
    'gis_metric_data_type',
    'gis_monitor_data_status',
    'gis_monitor_data_source_type',
    'gis_raw_data_parse_status',
    'gis_warning_condition_type',
    'gis_warning_level',
    'gis_warning_type',
    'gis_warning_status',
    'gis_warning_process_action',
    'gis_notification_channel',
    'gis_notification_send_status',
    'gis_video_platform_type',
    'gis_control_command_type',
    'gis_control_auth_status',
    'gis_control_execute_status'
);

insert into sys_dict_type values(1762510000000000031, 'GIS设备接入模式', 'gis_device_access_mode', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入模式');
insert into sys_dict_type values(1762510000000000032, 'GIS设备接入协议', 'gis_device_access_protocol', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS三期设备接入协议');
insert into sys_dict_type values(1762510000000000033, 'GIS设备认证方式', 'gis_device_auth_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入认证方式');
insert into sys_dict_type values(1762510000000000051, 'GIS设备品牌', 'gis_device_brand', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备品牌');
insert into sys_dict_type values(1762510000000000052, 'GIS设备型号', 'gis_device_model', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备型号');
insert into sys_dict_type values(1762510000000000034, 'GIS设备采集模式', 'gis_device_collect_mode', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集模式');
insert into sys_dict_type values(1762510000000000035, 'GIS设备采集结果状态', 'gis_device_collect_result_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集结果状态');
insert into sys_dict_type values(1762510000000000036, 'GIS指标数据类型', 'gis_metric_data_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS指标数据类型');
insert into sys_dict_type values(1762510000000000037, 'GIS监测数据状态', 'gis_monitor_data_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据状态');
insert into sys_dict_type values(1762510000000000038, 'GIS监测数据来源', 'gis_monitor_data_source_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据来源');
insert into sys_dict_type values(1762510000000000039, 'GIS原始数据解析状态', 'gis_raw_data_parse_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS原始数据解析状态');
insert into sys_dict_type values(1762510000000000040, 'GIS预警条件类型', 'gis_warning_condition_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警条件类型');
insert into sys_dict_type values(1762510000000000041, 'GIS预警等级', 'gis_warning_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警等级');
insert into sys_dict_type values(1762510000000000042, 'GIS预警类型', 'gis_warning_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警类型');
insert into sys_dict_type values(1762510000000000043, 'GIS预警状态', 'gis_warning_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警处置状态');
insert into sys_dict_type values(1762510000000000044, 'GIS预警处置动作', 'gis_warning_process_action', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警处置动作');
insert into sys_dict_type values(1762510000000000045, 'GIS通知渠道', 'gis_notification_channel', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通知渠道');
insert into sys_dict_type values(1762510000000000046, 'GIS通知发送状态', 'gis_notification_send_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通知发送状态');
insert into sys_dict_type values(1762510000000000047, 'GIS视频平台类型', 'gis_video_platform_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS视频平台类型');
insert into sys_dict_type values(1762510000000000048, 'GIS远程控制指令类型', 'gis_control_command_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制指令类型');
insert into sys_dict_type values(1762510000000000049, 'GIS远程控制认证状态', 'gis_control_auth_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制认证状态');
insert into sys_dict_type values(1762510000000000050, 'GIS远程控制执行状态', 'gis_control_execute_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制执行状态');

insert into sys_dict_data values(1762520000000000311, 1, '平台对接', 'PLATFORM', 'gis_device_access_mode', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '平台对接');
insert into sys_dict_data values(1762520000000000312, 2, '设备直连', 'DIRECT', 'gis_device_access_mode', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备直连');
insert into sys_dict_data values(1762520000000000321, 1, 'HTTP', 'HTTP', 'gis_device_access_protocol', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTP协议');
insert into sys_dict_data values(1762520000000000322, 2, 'HTTPS', 'HTTPS', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTPS协议');
insert into sys_dict_data values(1762520000000000323, 3, 'MQTT', 'MQTT', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT协议');
insert into sys_dict_data values(1762520000000000324, 4, 'WebSocket', 'WebSocket', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket协议');
insert into sys_dict_data values(1762520000000000325, 5, 'Modbus TCP', 'ModbusTCP', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus TCP协议');
insert into sys_dict_data values(1762520000000000326, 6, 'Modbus RTU', 'ModbusRTU', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus RTU协议');
insert into sys_dict_data values(1762520000000000327, 7, 'GB28181', 'GB28181', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181协议');
insert into sys_dict_data values(1762520000000000328, 8, '其他', 'OTHER', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他协议');
insert into sys_dict_data values(1762520000000000331, 1, '无认证', 'NONE', 'gis_device_auth_type', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无认证');
insert into sys_dict_data values(1762520000000000332, 2, 'Token', 'TOKEN', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Token认证');
insert into sys_dict_data values(1762520000000000333, 3, 'Basic', 'BASIC', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Basic认证');
insert into sys_dict_data values(1762520000000000334, 4, '签名', 'SIGN', 'gis_device_auth_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '签名认证');
insert into sys_dict_data values(1762520000000000335, 5, '证书', 'CERT', 'gis_device_auth_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '证书认证');
insert into sys_dict_data values(1762520000000000511, 1, 'SCJ', 'SCJ', 'gis_device_brand', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SCJ');
insert into sys_dict_data values(1762520000000000521, 1, 'RTU01', 'RTU01', 'gis_device_model', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RTU01');
insert into sys_dict_data values(1762520000000000341, 1, '主动拉取', 'PULL', 'gis_device_collect_mode', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '主动拉取');
insert into sys_dict_data values(1762520000000000342, 2, '被动订阅', 'SUBSCRIBE', 'gis_device_collect_mode', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '被动订阅');
insert into sys_dict_data values(1762520000000000343, 3, '手工录入', 'MANUAL', 'gis_device_collect_mode', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '手工录入');
insert into sys_dict_data values(1762520000000000344, 4, 'Excel导入', 'IMPORT', 'gis_device_collect_mode', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Excel导入');
insert into sys_dict_data values(1762520000000000345, 5, '模拟数据', 'SIMULATE', 'gis_device_collect_mode', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模拟数据');
insert into sys_dict_data values(1762520000000000351, 1, '成功', 'SUCCESS', 'gis_device_collect_result_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '采集成功');
insert into sys_dict_data values(1762520000000000352, 2, '失败', 'FAILED', 'gis_device_collect_result_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '采集失败');
insert into sys_dict_data values(1762520000000000353, 3, '部分成功', 'PARTIAL_SUCCESS', 'gis_device_collect_result_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '部分成功');
insert into sys_dict_data values(1762520000000000354, 4, '未执行', 'NOT_EXECUTED', 'gis_device_collect_result_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '未执行');
insert into sys_dict_data values(1762520000000000361, 1, '数值', 'NUMBER', 'gis_metric_data_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数值');
insert into sys_dict_data values(1762520000000000362, 2, '文本', 'TEXT', 'gis_metric_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '文本');
insert into sys_dict_data values(1762520000000000363, 3, '布尔', 'BOOLEAN', 'gis_metric_data_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '布尔');
insert into sys_dict_data values(1762520000000000364, 4, 'JSON', 'JSON', 'gis_metric_data_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'JSON');
insert into sys_dict_data values(1762520000000000371, 1, '正常', 'NORMAL', 'gis_monitor_data_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常');
insert into sys_dict_data values(1762520000000000372, 2, '超标', 'EXCEEDED', 'gis_monitor_data_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超标');
insert into sys_dict_data values(1762520000000000373, 3, '异常', 'ABNORMAL', 'gis_monitor_data_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '异常');
insert into sys_dict_data values(1762520000000000374, 4, '无效', 'INVALID', 'gis_monitor_data_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无效');
insert into sys_dict_data values(1762520000000000381, 1, '接口采集', 'HTTP', 'gis_monitor_data_source_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接口采集');
insert into sys_dict_data values(1762520000000000382, 2, 'MQTT', 'MQTT', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT采集');
insert into sys_dict_data values(1762520000000000383, 3, 'WebSocket', 'WEBSOCKET', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket采集');
insert into sys_dict_data values(1762520000000000384, 4, 'Modbus', 'MODBUS', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus采集');
insert into sys_dict_data values(1762520000000000385, 5, '手工录入', 'MANUAL', 'gis_monitor_data_source_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '手工录入');
insert into sys_dict_data values(1762520000000000386, 6, 'Excel导入', 'IMPORT', 'gis_monitor_data_source_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Excel导入');
insert into sys_dict_data values(1762520000000000387, 7, '模拟数据', 'SIMULATE', 'gis_monitor_data_source_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模拟数据');
insert into sys_dict_data values(1762520000000000391, 1, '成功', 'SUCCESS', 'gis_raw_data_parse_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '解析成功');
insert into sys_dict_data values(1762520000000000392, 2, '失败', 'FAILED', 'gis_raw_data_parse_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '解析失败');
insert into sys_dict_data values(1762520000000000393, 3, '部分成功', 'PARTIAL_SUCCESS', 'gis_raw_data_parse_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '部分成功');
insert into sys_dict_data values(1762520000000000401, 1, '大于', 'GT', 'gis_warning_condition_type', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '大于');
insert into sys_dict_data values(1762520000000000402, 2, '小于', 'LT', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小于');
insert into sys_dict_data values(1762520000000000403, 3, '区间外', 'OUT_OF_RANGE', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '区间外');
insert into sys_dict_data values(1762520000000000404, 4, '连续超标', 'CONTINUOUS_EXCEEDED', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续超标');
insert into sys_dict_data values(1762520000000000405, 5, '持续超标', 'DURATION_EXCEEDED', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '持续超标');
insert into sys_dict_data values(1762520000000000406, 6, '离线', 'OFFLINE', 'gis_warning_condition_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '离线');
insert into sys_dict_data values(1762520000000000407, 7, '故障', 'FAULT', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '故障');
insert into sys_dict_data values(1762520000000000408, 8, '数据异常', 'DATA_ABNORMAL', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数据异常');
insert into sys_dict_data values(1762520000000000411, 1, '一级预警', 'LEVEL_1', 'gis_warning_level', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一级预警');
insert into sys_dict_data values(1762520000000000412, 2, '二级预警', 'LEVEL_2', 'gis_warning_level', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '二级预警');
insert into sys_dict_data values(1762520000000000413, 3, '三级预警', 'LEVEL_3', 'gis_warning_level', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三级预警');
insert into sys_dict_data values(1762520000000000421, 1, '水质超标', 'WATER_QUALITY', 'gis_warning_type', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水质超标');
insert into sys_dict_data values(1762520000000000422, 2, '液位超限', 'WATER_LEVEL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '液位超限');
insert into sys_dict_data values(1762520000000000423, 3, '流量异常', 'FLOW', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '流量异常');
insert into sys_dict_data values(1762520000000000424, 4, '雨量异常', 'RAINFALL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨量异常');
insert into sys_dict_data values(1762520000000000425, 5, '设备离线', 'DEVICE_OFFLINE', 'gis_warning_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备离线');
insert into sys_dict_data values(1762520000000000426, 6, '设备故障', 'DEVICE_FAULT', 'gis_warning_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备故障');
insert into sys_dict_data values(1762520000000000427, 7, '数据异常', 'DATA_ABNORMAL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数据异常');
insert into sys_dict_data values(1762520000000000431, 1, '待处置', 'PENDING', 'gis_warning_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待处置');
insert into sys_dict_data values(1762520000000000432, 2, '处理中', 'PROCESSING', 'gis_warning_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '处理中');
insert into sys_dict_data values(1762520000000000433, 3, '已处置', 'PROCESSED', 'gis_warning_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已处置');
insert into sys_dict_data values(1762520000000000434, 4, '已关闭', 'CLOSED', 'gis_warning_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已关闭');
insert into sys_dict_data values(1762520000000000435, 5, '误报', 'FALSE_POSITIVE', 'gis_warning_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '误报');
insert into sys_dict_data values(1762520000000000441, 1, '接收', 'ACCEPT', 'gis_warning_process_action', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接收');
insert into sys_dict_data values(1762520000000000442, 2, '派发', 'DISPATCH', 'gis_warning_process_action', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '派发');
insert into sys_dict_data values(1762520000000000443, 3, '处置', 'PROCESS', 'gis_warning_process_action', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '处置');
insert into sys_dict_data values(1762520000000000444, 4, '关闭', 'CLOSE', 'gis_warning_process_action', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关闭');
insert into sys_dict_data values(1762520000000000445, 5, '标记误报', 'FALSE_POSITIVE', 'gis_warning_process_action', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标记误报');
insert into sys_dict_data values(1762520000000000451, 1, '系统消息', 'SYSTEM', 'gis_notification_channel', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统消息');
insert into sys_dict_data values(1762520000000000452, 2, '短信', 'SMS', 'gis_notification_channel', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '短信');
insert into sys_dict_data values(1762520000000000453, 3, '邮件', 'EMAIL', 'gis_notification_channel', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '邮件');
insert into sys_dict_data values(1762520000000000454, 4, '企业微信', 'WECHAT_WORK', 'gis_notification_channel', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业微信');
insert into sys_dict_data values(1762520000000000455, 5, '钉钉', 'DINGTALK', 'gis_notification_channel', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '钉钉');
insert into sys_dict_data values(1762520000000000461, 1, '待发送', 'PENDING', 'gis_notification_send_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待发送');
insert into sys_dict_data values(1762520000000000462, 2, '发送成功', 'SUCCESS', 'gis_notification_send_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '发送成功');
insert into sys_dict_data values(1762520000000000463, 3, '发送失败', 'FAILED', 'gis_notification_send_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '发送失败');
insert into sys_dict_data values(1762520000000000464, 4, '跳过', 'SKIPPED', 'gis_notification_send_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '跳过');
insert into sys_dict_data values(1762520000000000471, 1, 'GB28181', 'GB28181', 'gis_video_platform_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181');
insert into sys_dict_data values(1762520000000000472, 2, '海康平台', 'HIKVISION', 'gis_video_platform_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '海康平台');
insert into sys_dict_data values(1762520000000000473, 3, '大华平台', 'DAHUA', 'gis_video_platform_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '大华平台');
insert into sys_dict_data values(1762520000000000474, 4, '直播流', 'STREAM_URL', 'gis_video_platform_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '直播流');
insert into sys_dict_data values(1762520000000000475, 5, '其他', 'OTHER', 'gis_video_platform_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他');
insert into sys_dict_data values(1762520000000000481, 1, '开启', 'OPEN', 'gis_control_command_type', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '开启');
insert into sys_dict_data values(1762520000000000482, 2, '关闭', 'CLOSE', 'gis_control_command_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关闭');
insert into sys_dict_data values(1762520000000000483, 3, '启动', 'START', 'gis_control_command_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '启动');
insert into sys_dict_data values(1762520000000000484, 4, '停止', 'STOP', 'gis_control_command_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '停止');
insert into sys_dict_data values(1762520000000000485, 5, '开度调节', 'ADJUST_OPENING', 'gis_control_command_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '开度调节');
insert into sys_dict_data values(1762520000000000486, 6, '复位', 'RESET', 'gis_control_command_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '复位');
insert into sys_dict_data values(1762520000000000491, 1, '待认证', 'PENDING', 'gis_control_auth_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待认证');
insert into sys_dict_data values(1762520000000000492, 2, '认证通过', 'PASSED', 'gis_control_auth_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '认证通过');
insert into sys_dict_data values(1762520000000000493, 3, '认证失败', 'FAILED', 'gis_control_auth_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '认证失败');
insert into sys_dict_data values(1762520000000000494, 4, '无需认证', 'NOT_REQUIRED', 'gis_control_auth_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无需认证');
insert into sys_dict_data values(1762520000000000501, 1, '待执行', 'PENDING', 'gis_control_execute_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待执行');
insert into sys_dict_data values(1762520000000000502, 2, '执行中', 'EXECUTING', 'gis_control_execute_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '执行中');
insert into sys_dict_data values(1762520000000000507, 3, '已收到回执', 'REPLIED', 'gis_control_execute_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已收到回执');
insert into sys_dict_data values(1762520000000000508, 4, '等待状态确认', 'WAITING_STATE', 'gis_control_execute_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '等待状态确认');
insert into sys_dict_data values(1762520000000000503, 5, '成功', 'SUCCESS', 'gis_control_execute_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '成功');
insert into sys_dict_data values(1762520000000000504, 6, '失败', 'FAILED', 'gis_control_execute_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '失败');
insert into sys_dict_data values(1762520000000000505, 7, '超时', 'TIMEOUT', 'gis_control_execute_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超时');
insert into sys_dict_data values(1762520000000000506, 8, '撤销', 'CANCELED', 'gis_control_execute_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '撤销');

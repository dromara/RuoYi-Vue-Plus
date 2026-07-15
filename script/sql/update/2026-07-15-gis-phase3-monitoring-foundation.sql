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

create table if not exists gis_device_metric_config
(
    metric_config_id bigint       not null comment '指标配置ID',
    device_type      varchar(32)  not null comment '设备类型',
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
    unique key uk_gis_device_metric_config_type_metric (device_type, metric_code),
    key idx_gis_device_metric_config_status (status)
) comment = 'GIS设备指标配置表';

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
    unique key uk_gis_monitor_data_history_unique (device_id, metric_code, collect_time, source_type),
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
        'gis:device-access-config:list',
        'gis:device-metric-config:list',
        'gis:device-collect-task:list',
        'gis:monitor-data:latest',
        'gis:monitor-data:history',
        'gis:monitor-data:write',
        'gis:monitor-data:simulate',
        'gis:warning-rule:list',
        'gis:warning-record:list',
        'gis:video-channel:list',
        'gis:video-channel:add',
        'gis:video-channel:edit',
        'gis:video-channel:remove',
        'gis:video-channel:query',
        'gis:video-channel:ptz',
        'gis:control-command:list',
        'gis:control-command:add',
        'gis:control-command:edit',
        'gis:control-command:remove',
        'gis:control-command:query',
        'gis:control-command:send',
        'gis:control-command:auth',
        'gis:control-command:cancel',
        'gis:dashboard:query'
    )
);

delete from sys_menu
where perms in (
    'gis:device-access-config:list',
    'gis:device-metric-config:list',
    'gis:device-collect-task:list',
    'gis:monitor-data:latest',
    'gis:monitor-data:history',
    'gis:monitor-data:write',
    'gis:monitor-data:simulate',
    'gis:warning-rule:list',
    'gis:warning-record:list',
    'gis:video-channel:list',
    'gis:video-channel:add',
    'gis:video-channel:edit',
    'gis:video-channel:remove',
    'gis:video-channel:query',
    'gis:video-channel:ptz',
    'gis:control-command:list',
    'gis:control-command:add',
    'gis:control-command:edit',
    'gis:control-command:remove',
    'gis:control-command:query',
    'gis:control-command:send',
    'gis:control-command:auth',
    'gis:control-command:cancel',
    'gis:dashboard:query'
);

insert into sys_menu values(1762500000000000330, '设备接入配置', 1762500000000000300, 3, 'device-access-config', 'gisControl/device-access-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:device-access-config:list', 'link', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入配置菜单');
insert into sys_menu values(1762500000000000340, '设备指标配置', 1762500000000000300, 4, 'device-metric-config', 'gisControl/device-metric-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:device-metric-config:list', 'profile', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备指标配置菜单');
insert into sys_menu values(1762500000000000350, '设备采集任务', 1762500000000000300, 5, 'device-collect-task', 'gisControl/device-collect-task/index', '', 'N', 'Y', 'C', '0', '0', 'gis:device-collect-task:list', 'clock-circle', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集任务菜单');
insert into sys_menu values(1762500000000000360, '监测数据', 1762500000000000300, 6, 'monitor-data', 'gisControl/monitor-data/index', '', 'N', 'Y', 'C', '0', '0', 'gis:monitor-data:latest', 'dashboard', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据菜单');
insert into sys_menu values(1762500000000000361, '最新监测数据', 1762500000000000360, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-data:latest', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000362, '历史监测数据', 1762500000000000360, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-data:history', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000363, '写入监测数据', 1762500000000000360, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-data:write', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000364, '模拟监测数据', 1762500000000000360, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-data:simulate', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000500, '监测预警', 2065264435655626754, 6, 'monitor-warning', null, '', 'N', 'Y', 'M', '0', '0', '', 'alert-triangle', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测预警目录');
insert into sys_menu values(1762500000000000510, '预警规则', 1762500000000000500, 1, 'warning-rule', 'gisControl/warning-rule/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warning-rule:list', 'setting', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则菜单');
insert into sys_menu values(1762500000000000520, '预警记录', 1762500000000000500, 2, 'warning-record', 'gisControl/warning-record/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warning-record:list', 'bell', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警记录菜单');
insert into sys_menu values(1762500000000000530, '视频通道', 1762500000000000500, 3, 'video-channel', 'gisControl/video-channel/index', '', 'N', 'Y', 'C', '0', '0', 'gis:video-channel:list', 'video-camera', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS视频通道菜单');
insert into sys_menu values(1762500000000000540, '远程控制指令', 1762500000000000500, 4, 'control-command', 'gisControl/control-command/index', '', 'N', 'Y', 'C', '0', '0', 'gis:control-command:list', 'control', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制指令菜单');
insert into sys_menu values(1762500000000000550, '监测看板', 1762500000000000500, 5, 'dashboard', 'gisControl/dashboard/index', '', 'N', 'Y', 'C', '0', '0', 'gis:dashboard:query', 'chart-line', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测看板菜单');
insert into sys_menu values(1762500000000000531, '视频通道查询', 1762500000000000530, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000532, '视频通道新增', 1762500000000000530, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000533, '视频通道修改', 1762500000000000530, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000534, '视频通道删除', 1762500000000000530, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000535, '视频通道详情', 1762500000000000530, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000536, '视频云台控制', 1762500000000000530, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:video-channel:ptz', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000541, '远程控制指令查询', 1762500000000000540, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000542, '远程控制指令新增', 1762500000000000540, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000543, '远程控制指令修改', 1762500000000000540, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000544, '远程控制指令删除', 1762500000000000540, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000545, '远程控制指令详情', 1762500000000000540, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000546, '远程控制指令发送', 1762500000000000540, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:send', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000547, '远程控制指令认证', 1762500000000000540, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:auth', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000548, '远程控制指令撤销', 1762500000000000540, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:control-command:cancel', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- GIS 三期字典
-- ----------------------------
delete from sys_dict_data where dict_type in (
    'gis_warning_level',
    'gis_monitor_data_status',
    'gis_control_execute_status'
);

delete from sys_dict_type where dict_type in (
    'gis_warning_level',
    'gis_monitor_data_status',
    'gis_control_execute_status'
);

insert into sys_dict_type values(1762510000000000037, 'GIS监测数据状态', 'gis_monitor_data_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据状态');
insert into sys_dict_type values(1762510000000000041, 'GIS预警等级', 'gis_warning_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警等级');
insert into sys_dict_type values(1762510000000000050, 'GIS远程控制执行状态', 'gis_control_execute_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制执行状态');

insert into sys_dict_data values(1762520000000000371, 1, '正常', 'NORMAL', 'gis_monitor_data_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常');
insert into sys_dict_data values(1762520000000000372, 2, '超标', 'EXCEEDED', 'gis_monitor_data_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超标');
insert into sys_dict_data values(1762520000000000373, 3, '异常', 'ABNORMAL', 'gis_monitor_data_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '异常');
insert into sys_dict_data values(1762520000000000374, 4, '无效', 'INVALID', 'gis_monitor_data_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无效');
insert into sys_dict_data values(1762520000000000411, 1, '一级预警', 'LEVEL_1', 'gis_warning_level', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一级预警');
insert into sys_dict_data values(1762520000000000412, 2, '二级预警', 'LEVEL_2', 'gis_warning_level', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '二级预警');
insert into sys_dict_data values(1762520000000000413, 3, '三级预警', 'LEVEL_3', 'gis_warning_level', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三级预警');
insert into sys_dict_data values(1762520000000000501, 1, '待执行', 'PENDING', 'gis_control_execute_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待执行');
insert into sys_dict_data values(1762520000000000502, 2, '执行中', 'EXECUTING', 'gis_control_execute_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '执行中');
insert into sys_dict_data values(1762520000000000503, 3, '成功', 'SUCCESS', 'gis_control_execute_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '成功');
insert into sys_dict_data values(1762520000000000504, 4, '失败', 'FAILED', 'gis_control_execute_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '失败');
insert into sys_dict_data values(1762520000000000505, 5, '超时', 'TIMEOUT', 'gis_control_execute_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超时');
insert into sys_dict_data values(1762520000000000506, 6, '撤销', 'CANCELED', 'gis_control_execute_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '撤销');

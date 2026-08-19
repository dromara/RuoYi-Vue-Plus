-- GIS MQTT多厂商设备接入与控制

create table if not exists gis_mqtt_topic_rule
(
    rule_id        bigint       not null comment '规则ID',
    rule_name      varchar(100) not null comment '规则名称',
    topic_template varchar(255) not null comment 'Topic模板',
    message_type   varchar(32)  not null comment '消息类型',
    adapter_code   varchar(64)  not null comment '适配器编码',
    priority       int          not null default 100 comment '优先级',
    status         char(1)      not null default '0' comment '状态',
    create_dept    bigint                default null comment '创建部门',
    create_by      bigint                default null comment '创建人',
    create_time    datetime              default null comment '创建时间',
    update_by      bigint                default null comment '更新人',
    update_time    datetime              default null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志',
    primary key (rule_id),
    key idx_gis_mqtt_topic_rule_topic (topic_template),
    key idx_gis_mqtt_topic_rule_status_priority (status, priority)
) engine = innodb comment ='GIS MQTT Topic规则';

create table if not exists gis_mqtt_metric_mapping
(
    mapping_id   bigint       not null comment '指标映射ID',
    rule_id      bigint       not null comment 'Topic规则ID',
    metric_code  varchar(64)  not null comment '指标编码',
    json_pointer varchar(255) not null comment 'JSON指标路径',
    status       char(1)      not null default '0' comment '状态',
    create_dept  bigint                default null comment '创建部门',
    create_by    bigint                default null comment '创建人',
    create_time  datetime              default null comment '创建时间',
    update_by    bigint                default null comment '更新人',
    update_time  datetime              default null comment '更新时间',
    del_flag     char(1)      not null default '0' comment '删除标志',
    primary key (mapping_id),
    unique key uk_gis_mqtt_metric_rule_code (rule_id, metric_code),
    key idx_gis_mqtt_metric_rule (rule_id)
) engine = innodb comment ='GIS MQTT指标映射';

create table if not exists gis_mqtt_command_mapping
(
    mapping_id             bigint       not null comment '控制映射ID',
    rule_id                bigint       not null comment 'Topic规则ID',
    command_code           varchar(64)  not null comment '控制指令编码',
    command_topic_template varchar(255) not null comment '控制指令Topic模板',
    payload_template       text         not null comment '控制载荷模板',
    reply_topic_template   varchar(255)          default null comment '回执Topic模板',
    status                 char(1)      not null default '0' comment '状态',
    create_dept            bigint                default null comment '创建部门',
    create_by              bigint                default null comment '创建人',
    create_time            datetime              default null comment '创建时间',
    update_by              bigint                default null comment '更新人',
    update_time            datetime              default null comment '更新时间',
    del_flag               char(1)      not null default '0' comment '删除标志',
    primary key (mapping_id),
    unique key uk_gis_mqtt_command_rule_code (rule_id, command_code),
    key idx_gis_mqtt_command_topic (command_topic_template)
) engine = innodb comment ='GIS MQTT控制映射';

create table if not exists gis_mqtt_message_log
(
    message_log_id bigint       not null comment '消息日志ID',
    device_id      bigint                default null comment '监测设备ID',
    message_id     varchar(128) not null comment '消息ID',
    topic          varchar(255) not null comment '消息Topic',
    message_type   varchar(32)  not null comment '消息类型',
    payload        mediumtext            default null comment '原始消息载荷',
    payload_size   int          not null default 0 comment '载荷字节数',
    process_status varchar(32)  not null comment '处理状态',
    error_message  varchar(500)          default null comment '错误信息',
    receive_time   datetime     not null comment '接收时间',
    create_dept    bigint                default null comment '创建部门',
    create_by      bigint                default null comment '创建人',
    create_time    datetime              default null comment '创建时间',
    update_by      bigint                default null comment '更新人',
    update_time    datetime              default null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志',
    primary key (message_log_id),
    unique key uk_gis_mqtt_message_device_id (device_id, message_id),
    key idx_gis_mqtt_message_topic (topic),
    key idx_gis_mqtt_message_device_time (device_id, receive_time)
) engine = innodb comment ='GIS MQTT入站消息日志';

create table if not exists gis_control_command_outbox
(
    outbox_id       bigint       not null comment 'Outbox记录ID',
    command_id      bigint       not null comment '控制指令ID',
    device_id       bigint       not null comment '监测设备ID',
    message_id      varchar(128) not null comment '消息ID',
    topic           varchar(255) not null comment '发布Topic',
    payload         mediumtext   not null comment '控制载荷',
    qos             tinyint      not null default 1 comment 'MQTT服务质量等级',
    execute_status  varchar(32)  not null default 'PENDING' comment '执行状态',
    retry_count     int          not null default 0 comment '重试次数',
    next_retry_time datetime              default null comment '下次重试时间',
    published_time  datetime              default null comment '发布时间',
    timeout_time    datetime     not null comment '超时时间',
    last_error      varchar(500)          default null comment '最近一次错误信息',
    create_dept     bigint                default null comment '创建部门',
    create_by       bigint                default null comment '创建人',
    create_time     datetime              default null comment '创建时间',
    update_by       bigint                default null comment '更新人',
    update_time     datetime              default null comment '更新时间',
    del_flag        char(1)      not null default '0' comment '删除标志',
    primary key (outbox_id),
    unique key uk_gis_control_outbox_message (message_id),
    key idx_gis_control_outbox_execute (execute_status, next_retry_time),
    key idx_gis_control_outbox_device (device_id)
) engine = innodb comment ='GIS控制指令Outbox';

create table if not exists gis_control_command_reply
(
    reply_id       bigint       not null comment '回执ID',
    command_id     bigint       not null comment '控制指令ID',
    device_id      bigint       not null comment '监测设备ID',
    message_id     varchar(128) not null comment '消息ID',
    topic          varchar(255) not null comment '回执Topic',
    payload        mediumtext            default null comment '原始回执载荷',
    execute_status varchar(32)  not null comment '执行状态',
    reason         varchar(500)          default null comment '回执原因',
    reply_time     datetime     not null comment '回执时间',
    create_dept    bigint                default null comment '创建部门',
    create_by      bigint                default null comment '创建人',
    create_time    datetime              default null comment '创建时间',
    update_by      bigint                default null comment '更新人',
    update_time    datetime              default null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志',
    primary key (reply_id),
    unique key uk_gis_control_reply_message (message_id),
    key idx_gis_control_reply_device (device_id),
    key idx_gis_control_reply_execute (execute_status)
) engine = innodb comment ='GIS控制指令回执';

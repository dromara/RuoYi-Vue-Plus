-- GIS MQTT多厂商设备接入与控制

create table if not exists gis_mqtt_topic_rule (
    rule_id bigint not null comment '规则ID',
    rule_name varchar(100) not null comment '规则名称',
    topic_template varchar(255) not null comment 'Topic模板',
    message_type varchar(32) not null comment '消息类型',
    adapter_code varchar(64) not null comment '适配器编码',
    priority int not null default 100 comment '优先级',
    status char(1) not null default '0' comment '状态',
    create_dept bigint default null,
    create_by bigint default null,
    create_time datetime default null,
    update_by bigint default null,
    update_time datetime default null,
    del_flag char(1) not null default '0',
    primary key (rule_id),
    key idx_gis_mqtt_topic_rule_topic (topic_template),
    key idx_gis_mqtt_topic_rule_status_priority (status, priority)
) engine=innodb comment='GIS MQTT Topic规则';

create table if not exists gis_mqtt_metric_mapping (
    mapping_id bigint not null,
    rule_id bigint not null,
    metric_code varchar(64) not null,
    json_pointer varchar(255) not null,
    status char(1) not null default '0',
    create_dept bigint default null, create_by bigint default null, create_time datetime default null,
    update_by bigint default null, update_time datetime default null, del_flag char(1) not null default '0',
    primary key (mapping_id),
    unique key uk_gis_mqtt_metric_rule_code (rule_id, metric_code),
    key idx_gis_mqtt_metric_rule (rule_id)
) engine=innodb comment='GIS MQTT指标映射';

create table if not exists gis_mqtt_command_mapping (
    mapping_id bigint not null,
    rule_id bigint not null,
    command_code varchar(64) not null,
    command_topic_template varchar(255) not null,
    payload_template text not null,
    reply_topic_template varchar(255) default null,
    status char(1) not null default '0',
    create_dept bigint default null, create_by bigint default null, create_time datetime default null,
    update_by bigint default null, update_time datetime default null, del_flag char(1) not null default '0',
    primary key (mapping_id),
    unique key uk_gis_mqtt_command_rule_code (rule_id, command_code),
    key idx_gis_mqtt_command_topic (command_topic_template)
) engine=innodb comment='GIS MQTT控制映射';

create table if not exists gis_mqtt_message_log (
    message_log_id bigint not null,
    device_id bigint default null,
    message_id varchar(128) not null,
    topic varchar(255) not null,
    message_type varchar(32) not null,
    payload mediumtext default null,
    payload_size int not null default 0,
    process_status varchar(32) not null,
    error_message varchar(500) default null,
    receive_time datetime not null,
    create_dept bigint default null, create_by bigint default null, create_time datetime default null,
    update_by bigint default null, update_time datetime default null, del_flag char(1) not null default '0',
    primary key (message_log_id),
    unique key uk_gis_mqtt_message_device_id (device_id, message_id),
    key idx_gis_mqtt_message_topic (topic),
    key idx_gis_mqtt_message_device_time (device_id, receive_time)
) engine=innodb comment='GIS MQTT入站消息日志';

create table if not exists gis_control_command_outbox (
    outbox_id bigint not null,
    command_id bigint not null,
    device_id bigint not null,
    message_id varchar(128) not null,
    topic varchar(255) not null,
    payload mediumtext not null,
    qos tinyint not null default 1,
    execute_status varchar(32) not null default 'PENDING',
    retry_count int not null default 0,
    next_retry_time datetime default null,
    published_time datetime default null,
    timeout_time datetime not null,
    last_error varchar(500) default null,
    create_dept bigint default null, create_by bigint default null, create_time datetime default null,
    update_by bigint default null, update_time datetime default null, del_flag char(1) not null default '0',
    primary key (outbox_id),
    unique key uk_gis_control_outbox_message (message_id),
    key idx_gis_control_outbox_execute (execute_status, next_retry_time),
    key idx_gis_control_outbox_device (device_id)
) engine=innodb comment='GIS控制指令Outbox';

create table if not exists gis_control_command_reply (
    reply_id bigint not null,
    command_id bigint not null,
    device_id bigint not null,
    message_id varchar(128) not null,
    topic varchar(255) not null,
    payload mediumtext default null,
    execute_status varchar(32) not null,
    reason varchar(500) default null,
    reply_time datetime not null,
    create_dept bigint default null, create_by bigint default null, create_time datetime default null,
    update_by bigint default null, update_time datetime default null, del_flag char(1) not null default '0',
    primary key (reply_id),
    unique key uk_gis_control_reply_message (message_id),
    key idx_gis_control_reply_device (device_id),
    key idx_gis_control_reply_execute (execute_status)
) engine=innodb comment='GIS控制指令回执';

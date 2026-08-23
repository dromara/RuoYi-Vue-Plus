-- GIS设备协议配置管理页面增量迁移

create table if not exists gis_device_control_action
(
    action_config_id             bigint        not null comment '控制动作配置ID',
    device_type                 varchar(32)   null comment '设备类型作用域',
    device_id                   bigint        null comment '设备ID作用域',
    access_config_id            bigint        null comment '接入配置ID作用域',
    device_brand                varchar(64)   null comment '设备品牌作用域',
    device_model                varchar(64)   null comment '设备型号作用域',
    action_code                 varchar(128)  not null comment '设备动作编码',
    action_name                 varchar(128)  not null comment '设备动作名称',
    adapter_code                varchar(64)   not null comment '协议适配器编码',
    priority                    int           not null default 0 comment '动作匹配优先级',
    parameter_schema            text          null comment '请求参数JSON Schema',
    endpoint_template           varchar(500)  null comment '请求端点模板',
    request_meta                text          null comment '请求元数据模板',
    request_template            text          not null comment '请求载荷模板',
    reply_rule                  text          null comment '回执规则配置',
    timeout_seconds             int           null comment '超时时间，单位秒',
    retry_count                 int           null comment '最大重试次数',
    state_confirmation_required char(1)       not null default '1' comment '是否需要设备状态确认，0是，1否',
    status                      char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark                      varchar(500)  null comment '备注',
    create_dept                 bigint        null comment '创建部门',
    create_by                   bigint        null comment '创建者',
    create_time                 datetime      null comment '创建时间',
    update_by                   bigint        null comment '更新者',
    update_time                 datetime      null comment '更新时间',
    del_flag                    char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (action_config_id),
    key idx_gis_device_control_action_scope (device_type, device_id, access_config_id, device_brand, device_model),
    key idx_gis_device_control_action_code (action_code, adapter_code, status)
) engine = innodb comment = 'GIS设备控制动作配置表';

create table if not exists gis_mqtt_topic_rule
(
    rule_id        bigint       not null comment '规则ID',
    rule_name      varchar(100) not null comment '规则名称',
    topic_template varchar(255) not null comment 'Topic模板',
    message_type   varchar(32)  not null comment '消息类型',
    adapter_code   varchar(64)  not null comment '适配器编码',
    priority       int          not null default 100 comment '优先级，数值越小越优先',
    status         char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark         varchar(500) null comment '备注',
    create_dept    bigint       null comment '创建部门',
    create_by      bigint       null comment '创建者',
    create_time    datetime     null comment '创建时间',
    update_by      bigint       null comment '更新者',
    update_time    datetime     null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (rule_id),
    key idx_gis_mqtt_topic_rule_topic (topic_template),
    key idx_gis_mqtt_topic_rule_status_priority (status, priority)
) engine = innodb comment = 'GIS MQTT Topic规则表';

set @gis_mqtt_topic_rule_remark_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_mqtt_topic_rule'
      and column_name = 'remark'
);
set @gis_mqtt_topic_rule_add_remark := if(
    @gis_mqtt_topic_rule_remark_exists = 0,
    'alter table gis_mqtt_topic_rule add column remark varchar(500) null comment ''备注'' after status',
    'select 1'
);
prepare gis_mqtt_topic_rule_add_remark_stmt from @gis_mqtt_topic_rule_add_remark;
execute gis_mqtt_topic_rule_add_remark_stmt;
deallocate prepare gis_mqtt_topic_rule_add_remark_stmt;

insert ignore into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, active_menu, ext, create_dept, create_by, create_time, update_by, update_time, remark
)
values
(1762500000000000600, '设备控制动作配置', 1762500000000000300, 8, 'device-control-action', 'gisControl/device-control-action/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceControlAction:list', 'control', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备控制动作配置菜单'),
(1762500000000000610, 'MQTT Topic路由', 1762500000000000300, 9, 'mqtt-topic-rule', 'gisControl/mqtt-topic-rule/index', '', 'N', 'Y', 'C', '0', '0', 'gis:mqttTopicRule:list', 'link', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS MQTT Topic路由规则菜单'),
(1762500000000000601, '设备控制动作查询', 1762500000000000600, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000602, '设备控制动作新增', 1762500000000000600, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000603, '设备控制动作修改', 1762500000000000600, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000604, '设备控制动作删除', 1762500000000000600, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000611, 'MQTT Topic规则查询', 1762500000000000610, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000612, 'MQTT Topic规则新增', 1762500000000000610, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000613, 'MQTT Topic规则修改', 1762500000000000610, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''),
(1762500000000000614, 'MQTT Topic规则删除', 1762500000000000610, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

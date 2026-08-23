-- GIS设备控制协议无关Outbox增量迁移

set @gis_control_command_action_code_exists := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_control_command' and column_name = 'action_code'
);
set @gis_control_command_add_action_code := if(
    @gis_control_command_action_code_exists = 0,
    'alter table gis_control_command add column action_code varchar(128) null comment ''设备动作编码'' after command_type',
    'select 1'
);
prepare stmt from @gis_control_command_add_action_code;
execute stmt;
deallocate prepare stmt;

set @gis_control_command_action_params_exists := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_control_command' and column_name = 'action_params'
);
set @gis_control_command_add_action_params := if(
    @gis_control_command_action_params_exists = 0,
    'alter table gis_control_command add column action_params text null comment ''设备动作参数JSON'' after action_code',
    'select 1'
);
prepare stmt from @gis_control_command_add_action_params;
execute stmt;
deallocate prepare stmt;

set @gis_control_command_type_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command' and column_name = 'command_type');
set @gis_control_command_widen_type := if(@gis_control_command_type_exists = 1, 'alter table gis_control_command modify column command_type varchar(128) not null comment ''兼容旧接口的动作编码''', 'select 1');
prepare stmt from @gis_control_command_widen_type;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_exists := (
    select count(1) from information_schema.tables
    where table_schema = database() and table_name = 'gis_control_command_outbox'
);
set @gis_outbox_protocol_type_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'protocol_type');
set @gis_outbox_add_protocol_type := if(@gis_outbox_exists = 1 and @gis_outbox_protocol_type_exists = 0, 'alter table gis_control_command_outbox add column protocol_type varchar(32) null comment ''协议类型'' after device_id', 'select 1');
prepare stmt from @gis_outbox_add_protocol_type;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_adapter_code_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'adapter_code');
set @gis_outbox_add_adapter_code := if(@gis_outbox_exists = 1 and @gis_outbox_adapter_code_exists = 0, 'alter table gis_control_command_outbox add column adapter_code varchar(64) null comment ''控制协议适配器编码'' after protocol_type', 'select 1');
prepare stmt from @gis_outbox_add_adapter_code;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_access_config_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'access_config_id');
set @gis_outbox_add_access_config := if(@gis_outbox_exists = 1 and @gis_outbox_access_config_exists = 0, 'alter table gis_control_command_outbox add column access_config_id bigint null comment ''接入配置ID'' after adapter_code', 'select 1');
prepare stmt from @gis_outbox_add_access_config;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_correlation_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'correlation_id');
set @gis_outbox_add_correlation := if(@gis_outbox_exists = 1 and @gis_outbox_correlation_exists = 0, 'alter table gis_control_command_outbox add column correlation_id varchar(128) null comment ''请求关联ID'' after message_id', 'select 1');
prepare stmt from @gis_outbox_add_correlation;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_endpoint_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'endpoint');
set @gis_outbox_add_endpoint := if(@gis_outbox_exists = 1 and @gis_outbox_endpoint_exists = 0, 'alter table gis_control_command_outbox add column endpoint varchar(500) null comment ''协议请求端点'' after correlation_id', 'select 1');
prepare stmt from @gis_outbox_add_endpoint;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_request_meta_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'request_meta');
set @gis_outbox_add_request_meta := if(@gis_outbox_exists = 1 and @gis_outbox_request_meta_exists = 0, 'alter table gis_control_command_outbox add column request_meta text null comment ''协议请求元数据'' after endpoint', 'select 1');
prepare stmt from @gis_outbox_add_request_meta;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_request_payload_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'request_payload');
set @gis_outbox_add_request_payload := if(@gis_outbox_exists = 1 and @gis_outbox_request_payload_exists = 0, 'alter table gis_control_command_outbox add column request_payload mediumtext null comment ''协议请求载荷'' after request_meta', 'select 1');
prepare stmt from @gis_outbox_add_request_payload;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_auth_status_exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'gis_control_command_outbox' and column_name = 'auth_status');
set @gis_outbox_add_auth_status := if(@gis_outbox_exists = 1 and @gis_outbox_auth_status_exists = 0, 'alter table gis_control_command_outbox add column auth_status varchar(32) not null default ''PENDING'' comment ''控制指令认证状态'' after access_config_id', 'select 1');
prepare stmt from @gis_outbox_add_auth_status;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_topic_nullable := if(
    @gis_outbox_exists = 0,
    'select 1',
    'alter table gis_control_command_outbox modify column topic varchar(255) null comment ''兼容旧MQTT发布Topic'', modify column payload mediumtext null comment ''兼容旧MQTT控制载荷'''
);
prepare stmt from @gis_outbox_topic_nullable;
execute stmt;
deallocate prepare stmt;

set @gis_outbox_protocol_index_exists := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_control_command_outbox'
      and index_name = 'idx_gis_control_outbox_protocol'
);
set @gis_outbox_add_protocol_index := if(
    @gis_outbox_exists = 1 and @gis_outbox_protocol_index_exists = 0,
    'alter table gis_control_command_outbox add key idx_gis_control_outbox_protocol (protocol_type, adapter_code, execute_status)',
    'select 1'
);
prepare stmt from @gis_outbox_add_protocol_index;
execute stmt;
deallocate prepare stmt;

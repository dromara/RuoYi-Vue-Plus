-- GIS 设备指令回执与状态双阶段确认：动作配置与Outbox快照字段增量迁移

set @gis_action_adapter_column_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_control_action'
      and column_name = 'state_confirmation_adapter_code'
);
set @gis_action_adapter_sql := if(
    @gis_action_adapter_column_exists = 0,
    'alter table gis_device_control_action add column state_confirmation_adapter_code varchar(64) null comment ''状态确认规则适配器编码''',
    'select 1'
);
prepare gis_action_adapter_stmt from @gis_action_adapter_sql;
execute gis_action_adapter_stmt;
deallocate prepare gis_action_adapter_stmt;

set @gis_outbox_snapshot_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_control_command_outbox'
      and column_name = 'action_config_id'
);
set @gis_outbox_snapshot_sql := if(
    @gis_outbox_snapshot_exists = 0,
    'alter table gis_control_command_outbox add column action_config_id bigint null comment ''动作配置ID快照'', add column action_code varchar(128) null comment ''动作编码快照'', add column reply_rule text null comment ''回执规则快照'', add column state_confirmation_required char(1) null comment ''是否需要状态确认快照，0是，1否'', add column state_confirmation_adapter_code varchar(64) null comment ''状态确认适配器编码快照'', add column state_confirmation_started_time datetime null comment ''状态确认开始时间'', add column state_confirmation_time datetime null comment ''状态确认完成时间'', add column state_confirmation_result varchar(500) null comment ''状态确认结果说明''',
    'select 1'
);
prepare gis_outbox_snapshot_stmt from @gis_outbox_snapshot_sql;
execute gis_outbox_snapshot_stmt;
deallocate prepare gis_outbox_snapshot_stmt;

set @gis_reply_response_code_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_control_command_reply'
      and column_name = 'response_code'
);
set @gis_reply_response_code_sql := if(
    @gis_reply_response_code_exists = 0,
    'alter table gis_control_command_reply add column response_code varchar(32) null comment ''业务响应码'' after reason',
    'select 1'
);
prepare gis_reply_response_code_stmt from @gis_reply_response_code_sql;
execute gis_reply_response_code_stmt;
deallocate prepare gis_reply_response_code_stmt;

-- FBOX 动作补充回执规则与状态确认适配器编码
update gis_device_control_action
set reply_rule = '{"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]},"responseCodePointer":"/flexem_error_code","reasonPointer":"/flexem_message"}',
    state_confirmation_required = '0',
    state_confirmation_adapter_code = 'FBOX_STATE_CONFIRM'
where adapter_code = 'FBOX_JSON'
  and action_code in ('PUMP_START', 'PUMP_STOP', 'GATE_ASCENT', 'GATE_STOP', 'GATE_DESCENT');

-- 存量未终结且没有配置快照的Outbox统一标记为超时，不使用当前动作配置反向解释历史指令
update gis_control_command_outbox
set execute_status = 'TIMEOUT',
    last_error = '升级前未保存配置快照'
where action_config_id is null
  and execute_status in ('PENDING', 'SENT', 'WAITING_STATE');

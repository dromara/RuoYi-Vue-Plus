-- GIS 设备状态确认指标表达式配置：动作配置与Outbox快照新增状态确认规则字段

set @gis_action_rule_column_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_control_action'
      and column_name = 'state_confirmation_rule'
);
set @gis_action_rule_sql := if(
    @gis_action_rule_column_exists = 0,
    'alter table gis_device_control_action add column state_confirmation_rule text null comment ''状态确认规则表达式JSON'' after state_confirmation_adapter_code',
    'select 1'
);
prepare gis_action_rule_stmt from @gis_action_rule_sql;
execute gis_action_rule_stmt;
deallocate prepare gis_action_rule_stmt;

set @gis_outbox_rule_column_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_control_command_outbox'
      and column_name = 'state_confirmation_rule'
);
set @gis_outbox_rule_sql := if(
    @gis_outbox_rule_column_exists = 0,
    'alter table gis_control_command_outbox add column state_confirmation_rule text null comment ''状态确认规则表达式快照'' after state_confirmation_adapter_code',
    'select 1'
);
prepare gis_outbox_rule_stmt from @gis_outbox_rule_sql;
execute gis_outbox_rule_stmt;
deallocate prepare gis_outbox_rule_stmt;

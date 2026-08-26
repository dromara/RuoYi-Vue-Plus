-- GIS指标配置新增SpEL换算表达式；存量FBOX电压/电流/电量配置回填 ÷100。
set @metric_convert_expr_exists := (
    select count(*)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_metric_config'
      and column_name = 'convert_expr'
);
set @add_metric_convert_expr_sql := if(
    @metric_convert_expr_exists = 0,
    'alter table gis_device_metric_config add column convert_expr varchar(255) null comment ''指标值换算表达式(SpEL)，变量value为原始值'' after data_type',
    'select 1'
);
prepare add_metric_convert_expr_stmt from @add_metric_convert_expr_sql;
execute add_metric_convert_expr_stmt;
deallocate prepare add_metric_convert_expr_stmt;

update gis_device_metric_config
set convert_expr = 'value * 0.01'
where convert_expr is null
  and source_field in ('A_voltage', 'B_voltage', 'C_voltage', 'A_current', 'B_current', 'C_current', 'electricity');

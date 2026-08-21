-- GIS设备指标配置增加历史数据记录开关
set @gis_metric_history_enabled_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_metric_config'
      and column_name = 'history_enabled'
);
set @gis_metric_history_enabled_sql := if(
    @gis_metric_history_enabled_exists = 0,
    'alter table gis_device_metric_config add column history_enabled char(1) not null default ''0'' comment ''是否记录历史数据，0是，1否'' after dashboard_visible',
    'select 1'
);
prepare gis_metric_history_enabled_stmt from @gis_metric_history_enabled_sql;
execute gis_metric_history_enabled_stmt;
deallocate prepare gis_metric_history_enabled_stmt;

update gis_device_metric_config
set history_enabled = '0'
where history_enabled is null;

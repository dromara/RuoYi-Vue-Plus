-- 监测设备补充所属园区字段，修复部门数据权限查询缺列问题

set @gis_monitor_device_has_dept_id := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_monitor_device'
      and column_name = 'dept_id'
);
set @gis_monitor_device_add_dept_id := if(
    @gis_monitor_device_has_dept_id = 0,
    'alter table gis_monitor_device add column dept_id bigint null comment ''所属园区ID（部门ID）'' after device_id',
    'select 1'
);
prepare stmt from @gis_monitor_device_add_dept_id;
execute stmt;
deallocate prepare stmt;

set @gis_monitor_device_has_dept_index := (
    select count(1)
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_monitor_device'
      and index_name = 'idx_gis_monitor_device_dept_id'
);
set @gis_monitor_device_add_dept_index := if(
    @gis_monitor_device_has_dept_index = 0,
    'alter table gis_monitor_device add key idx_gis_monitor_device_dept_id (dept_id)',
    'select 1'
);
prepare stmt from @gis_monitor_device_add_dept_index;
execute stmt;
deallocate prepare stmt;

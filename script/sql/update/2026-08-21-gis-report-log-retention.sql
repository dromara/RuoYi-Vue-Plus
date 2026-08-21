-- GIS设备接入配置和监测设备增加上报记录开关
set @gis_access_report_log_enabled_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_device_access_config'
      and column_name = 'report_log_enabled'
);
set @gis_access_report_log_enabled_sql := if(
    @gis_access_report_log_enabled_exists = 0,
    'alter table gis_device_access_config add column report_log_enabled char(1) not null default ''0'' comment ''是否记录上报记录，0是，1否'' after retry_count',
    'select 1'
);
prepare gis_access_report_log_enabled_stmt from @gis_access_report_log_enabled_sql;
execute gis_access_report_log_enabled_stmt;
deallocate prepare gis_access_report_log_enabled_stmt;

set @gis_device_report_log_enabled_exists := (
    select count(1)
    from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_monitor_device'
      and column_name = 'report_log_enabled'
);
set @gis_device_report_log_enabled_sql := if(
    @gis_device_report_log_enabled_exists = 0,
    'alter table gis_monitor_device add column report_log_enabled char(1) not null default ''0'' comment ''是否记录上报记录，0是，1否'' after access_config_id',
    'select 1'
);
prepare gis_device_report_log_enabled_stmt from @gis_device_report_log_enabled_sql;
execute gis_device_report_log_enabled_stmt;
deallocate prepare gis_device_report_log_enabled_stmt;

update gis_device_access_config
set report_log_enabled = '0'
where report_log_enabled is null;

update gis_monitor_device
set report_log_enabled = '0'
where report_log_enabled is null;

insert into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762500000000000382, '设备上报记录删除', 1762500000000000380, 2, '', '', '', 'N', 'Y', 'F',
       '0', '0', 'gis:deviceRawData:remove', '#', 1761000000000000103, 1761100000000000001,
       sysdate(), null, null, ''
where not exists (select 1 from sys_menu where perms = 'gis:deviceRawData:remove');

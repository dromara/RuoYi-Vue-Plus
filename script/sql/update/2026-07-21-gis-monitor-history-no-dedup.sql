-- ----------------------------
-- GIS 历史监测数据允许重复上报直接入库
-- ----------------------------
set @gis_monitor_history_drop_unique = (
    select if(count(1) > 0,
        'alter table gis_monitor_data_history drop index uk_gis_monitor_data_history_unique',
        'select 1')
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_monitor_data_history'
      and index_name = 'uk_gis_monitor_data_history_unique'
);
prepare stmt from @gis_monitor_history_drop_unique;
execute stmt;
deallocate prepare stmt;

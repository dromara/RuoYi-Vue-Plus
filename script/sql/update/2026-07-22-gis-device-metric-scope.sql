-- 设备指标配置收敛为品牌型号作用域，监测设备增加默认接入配置

set @gis_metric_config_has_old_scope_index := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'idx_gis_device_metric_config_scope'
);
set @gis_metric_config_drop_old_scope_index := if(
    @gis_metric_config_has_old_scope_index > 0,
    'alter table gis_device_metric_config drop index idx_gis_device_metric_config_scope',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_old_scope_index;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_old_unique := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'uk_gis_device_metric_config_type_metric'
);
set @gis_metric_config_drop_old_unique := if(
    @gis_metric_config_has_old_unique > 0,
    'alter table gis_device_metric_config drop index uk_gis_device_metric_config_type_metric',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_old_unique;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_device_type := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'device_type'
);
set @gis_metric_config_drop_device_type := if(
    @gis_metric_config_has_device_type > 0,
    'alter table gis_device_metric_config drop column device_type',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_device_type;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_device_id := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'device_id'
);
set @gis_metric_config_drop_device_id := if(
    @gis_metric_config_has_device_id > 0,
    'alter table gis_device_metric_config drop column device_id',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_device_id;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_access_config_id := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_device_metric_config' and column_name = 'access_config_id'
);
set @gis_metric_config_drop_access_config_id := if(
    @gis_metric_config_has_access_config_id > 0,
    'alter table gis_device_metric_config drop column access_config_id',
    'select 1'
);
prepare stmt from @gis_metric_config_drop_access_config_id;
execute stmt;
deallocate prepare stmt;

update gis_device_metric_config
set device_brand = 'SCJ'
where device_brand is null or device_brand = '';

update gis_device_metric_config
set device_model = 'RTU01'
where device_model is null or device_model = '';

alter table gis_device_metric_config
    modify column device_brand varchar(64) not null comment '设备品牌',
    modify column device_model varchar(64) not null comment '设备型号';

set @gis_metric_config_has_brand_model_unique := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'uk_gis_device_metric_config_brand_model_metric'
);
set @gis_metric_config_add_brand_model_unique := if(
    @gis_metric_config_has_brand_model_unique = 0,
    'alter table gis_device_metric_config add unique key uk_gis_device_metric_config_brand_model_metric (device_brand, device_model, metric_code)',
    'select 1'
);
prepare stmt from @gis_metric_config_add_brand_model_unique;
execute stmt;
deallocate prepare stmt;

set @gis_metric_config_has_scope_index := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_device_metric_config' and index_name = 'idx_gis_device_metric_config_scope'
);
set @gis_metric_config_add_scope_index := if(
    @gis_metric_config_has_scope_index = 0,
    'alter table gis_device_metric_config add key idx_gis_device_metric_config_scope (device_brand, device_model)',
    'select 1'
);
prepare stmt from @gis_metric_config_add_scope_index;
execute stmt;
deallocate prepare stmt;

update gis_monitor_device
set device_brand = 'SCJ'
where device_brand is null or device_brand = '';

update gis_monitor_device
set device_model = 'RTU01'
where device_model is null or device_model = '';

alter table gis_monitor_device
    modify column device_type varchar(128) null comment '设备类型，多个用英文逗号分隔',
    modify column device_brand varchar(64) not null comment '设备品牌',
    modify column device_model varchar(64) not null comment '设备型号';

set @gis_monitor_device_has_access_config_id := (
    select count(1) from information_schema.columns
    where table_schema = database() and table_name = 'gis_monitor_device' and column_name = 'access_config_id'
);
set @gis_monitor_device_add_access_config_id := if(
    @gis_monitor_device_has_access_config_id = 0,
    'alter table gis_monitor_device add column access_config_id bigint null comment ''默认接入配置ID'' after protocol_type',
    'select 1'
);
prepare stmt from @gis_monitor_device_add_access_config_id;
execute stmt;
deallocate prepare stmt;

set @gis_monitor_device_has_access_config_index := (
    select count(1) from information_schema.statistics
    where table_schema = database() and table_name = 'gis_monitor_device' and index_name = 'idx_gis_monitor_device_access_config'
);
set @gis_monitor_device_add_access_config_index := if(
    @gis_monitor_device_has_access_config_index = 0,
    'alter table gis_monitor_device add key idx_gis_monitor_device_access_config (access_config_id)',
    'select 1'
);
prepare stmt from @gis_monitor_device_add_access_config_index;
execute stmt;
deallocate prepare stmt;

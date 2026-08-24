-- GIS排口口径调整：所属企业、接入河道改为所属对象类型+所属对象（一个排口只属于一个对象）
-- 新增 target_type/target_id 并回填存量数据；旧列 enterprise_id/river_id 保留但不再维护。

alter table gis_outfall
    add column target_type varchar(32) null comment '所属对象类型，参考GIS设备绑定对象类型' after outfall_name;

alter table gis_outfall
    add column target_id bigint null comment '所属对象ID' after target_type;

update gis_outfall
set target_type = 'ENTERPRISE',
    target_id = enterprise_id
where enterprise_id is not null
  and target_type is null;

update gis_outfall
set target_type = 'RIVER',
    target_id = river_id
where river_id is not null
  and target_type is null;

alter table gis_outfall
    add key idx_gis_outfall_target (target_type, target_id);

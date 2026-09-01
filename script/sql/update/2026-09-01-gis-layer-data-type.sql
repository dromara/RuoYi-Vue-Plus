-- ----------------------------
-- 图层数据类型：gis_layer 增加 data_type 列 + gis_layer_data_type 字典
-- 依赖 gis_layer、sys_dict_type、sys_dict_data 表已由基础脚本创建。
-- ----------------------------

alter table gis_layer add column data_type varchar(16) NULL default null comment '数据类型：point=管点，pipeline=管网，river=河道' after geometry_type;

-- 已存量图层数据类型回填（按几何类型推断）
update gis_layer set data_type = 'pipeline' where data_type is null and geometry_type = 'LINESTRING';
update gis_layer set data_type = 'point' where data_type is null and geometry_type = 'POINT';
update gis_layer set data_type = 'river' where data_type is null and geometry_type = 'POLYGON';

delete from sys_dict_data where dict_type = 'gis_layer_data_type';
delete from sys_dict_type where dict_type = 'gis_layer_data_type';

insert into sys_dict_type values(1762510000000000301, 'GIS图层数据类型', 'gis_layer_data_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS图层导入数据类型');
insert into sys_dict_data values(1762520000000000268, 1, '管点', 'point', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管点数据');
insert into sys_dict_data values(1762520000000000269, 2, '管网', 'pipeline', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网数据');
insert into sys_dict_data values(1762520000000000270, 3, '河道', 'river', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道数据');

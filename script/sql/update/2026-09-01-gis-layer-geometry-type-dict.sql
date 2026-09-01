-- ----------------------------
-- 图层几何类型字典：gis_layer_geometry_type（POINT=点，LINESTRING=线，POLYGON=面）
-- 依赖 sys_dict_type、sys_dict_data 表已由基础脚本创建。
-- ----------------------------

delete from sys_dict_data where dict_type = 'gis_layer_geometry_type';
delete from sys_dict_type where dict_type = 'gis_layer_geometry_type';

insert into sys_dict_type values(1762510000000000302, 'GIS图层几何类型', 'gis_layer_geometry_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS图层几何类型');
insert into sys_dict_data values(1762520000000000271, 1, '点', 'POINT', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '点要素');
insert into sys_dict_data values(1762520000000000272, 2, '线', 'LINESTRING', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '线要素');
insert into sys_dict_data values(1762520000000000273, 3, '面', 'POLYGON', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '面要素');

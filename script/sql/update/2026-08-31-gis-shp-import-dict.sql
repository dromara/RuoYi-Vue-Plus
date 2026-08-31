-- ----------------------------
-- SHP 导入补充字典数据（数据源：全椒县雨污水管网普查 shp 实际枚举值）
-- 追加字典：'GIS节点类型', 'gis_pipeline_node_type'（字典类型已在 gis.sql 初始化，此处仅补充数据）
-- 追加字典：'GIS管材', 'gis_pipeline_material'（字典类型已在 gis.sql 初始化，此处仅补充数据）
-- node_type 新增 11 项（避开 gis.sql 中 gis_device_type 已占用的 ID 段，启用空闲段 1762520000000000251-0261）
-- ----------------------------
insert into sys_dict_data values(1762520000000000251, 8,  '窨井',   'CELLAR_WELL',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000252, 9,  '化粪池', 'SEPTIC_TANK',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000253, 10, '预留口', 'RESERVED_OUTLET',  'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000254, 11, '户出',   'HOUSEHOLD_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000255, 12, '泵站',   'PUMP_STATION',     'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000256, 13, '出水口', 'OUTLET',           'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000257, 14, '进水口', 'INLET',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000258, 15, '暗井',   'BLIND_WELL',       'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000259, 16, '排口',   'DISCHARGE_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000260, 17, '检修井', 'MAINTENANCE_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000261, 18, '立管',   'RISER',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');

-- material 新增 6 项（避开 gis.sql 中 gis_attachment_type 已占用的 ID 段，启用空闲段 1762520000000000262-0267；dict_value 与既有 8 项口径一致取中文）
insert into sys_dict_data values(1762520000000000262, 9, '铸铁', '铸铁', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000263, 10, '铁', '铁', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000264, 11, '拖拉管', '拖拉管', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000265, 12, '方渠', '方渠', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000266, 13, '渠', '渠', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000267, 14, '空管', '空管', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');

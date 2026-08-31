-- ----------------------------
-- SHP 导入补充字典数据（数据源：全椒县雨污水管网普查 shp 实际枚举值）
-- 追加字典：'GIS节点类型', 'gis_pipeline_node_type'（字典类型已在 gis.sql 初始化，此处仅补充数据）
-- 追加字典：'GIS管材', 'gis_pipeline_material'（字典类型已在 gis.sql 初始化，此处仅补充数据）
-- node_type 新增 11 项（沿用 gis.sql 中 gis_pipeline_node_type 的 ID 段 1762520000000000081-087 之后）
-- ----------------------------
insert into sys_dict_data values(1762520000000000088, 8,  '窨井',   'CELLAR_WELL',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000089, 9,  '化粪池', 'SEPTIC_TANK',      'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000090, 10, '预留口', 'RESERVED_OUTLET',  'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000091, 11, '户出',   'HOUSEHOLD_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000092, 12, '泵站',   'PUMP_STATION',     'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000093, 13, '出水口', 'OUTLET',           'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000094, 14, '进水口', 'INLET',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000095, 15, '暗井',   'BLIND_WELL',       'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000096, 16, '排口',   'DISCHARGE_OUTLET', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000097, 17, '检修井', 'MAINTENANCE_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');
insert into sys_dict_data values(1762520000000000098, 18, '立管',   'RISER',            'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充节点类型');

-- material 新增 6 项（沿用 gis.sql 中 gis_pipeline_material 的 ID 段 1762520000000000221-228 之后）
insert into sys_dict_data values(1762520000000000229, 9,  '铸铁',   'CAST_IRON',      'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000230, 10, '铁',     'IRON',           'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000231, 11, '拖拉管', 'TRACTION_PIPE',  'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000232, 12, '方渠',   'SQUARE_CHANNEL', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000233, 13, '渠',     'CHANNEL',        'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');
insert into sys_dict_data values(1762520000000000234, 14, '空管',   'EMPTY_PIPE',     'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SHP导入补充管材');

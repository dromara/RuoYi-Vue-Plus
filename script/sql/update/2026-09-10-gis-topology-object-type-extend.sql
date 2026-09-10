-- ----------------------------------------------------------------------------
-- 拓扑对象类型字典补充：排水户(ENTERPRISE)、河道(RIVER)、监测设备(MONITOR_DEVICE)
-- 配套后端：GisTopologyEdgeServiceImpl 对象类型校验与 resolveObject 已支持上述类型
-- （排水户排向河道 DRAIN_TO、排水户关联监测设备 RELATED，SHP 导入自动生成）
-- ----------------------------------------------------------------------------

delete from sys_dict_data where dict_type = 'gis_topology_object_type' and dict_value in ('ENTERPRISE', 'RIVER', 'MONITOR_DEVICE');

insert into sys_dict_data values(1762520000000000204, 4, '排水户', 'ENTERPRISE', 'gis_topology_object_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户');
insert into sys_dict_data values(1762520000000000205, 5, '河道', 'RIVER', 'gis_topology_object_type', '', 'error', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000206, 6, '监测设备', 'MONITOR_DEVICE', 'gis_topology_object_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '监测设备');

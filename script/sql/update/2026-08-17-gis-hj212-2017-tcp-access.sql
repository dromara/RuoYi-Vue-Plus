-- ----------------------------
-- GIS HJ 212-2017 TCP设备接入配置
-- ----------------------------

delete from sys_dict_data where dict_type = 'gis_device_protocol_type' and dict_value = 'HJ212';
insert into sys_dict_data values(1762520000000000107, 7, 'HJ 212-2017', 'HJ212', 'gis_device_protocol_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017协议');

delete from sys_dict_data where dict_type = 'gis_device_access_protocol' and dict_value = 'HJ212';
insert into sys_dict_data values(1762520000000000329, 9, 'HJ 212-2017', 'HJ212', 'gis_device_access_protocol', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017协议');

delete from sys_dict_data where dict_type = 'gis_monitor_data_source_type' and dict_value = 'HJ212';
insert into sys_dict_data values(1762520000000000388, 8, 'HJ 212-2017', 'HJ212', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017采集');

delete from sys_dict_data where dict_type = 'gis_device_auth_type' and dict_value = 'PASSWORD';
insert into sys_dict_data values(1762520000000000336, 6, '密码', 'PASSWORD', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '密码认证');

delete from gis_device_access_config where config_code = 'HJ212_2017_TCP';
insert into gis_device_access_config values(1762530000000000603, 'HJ212_2017_TCP', 'HJ 212-2017 TCP主动上报', 'DIRECT', 'HJ212', 'tcp://0.0.0.0:9021', 'NONE', null, null, 30, 0, null, null, '0', '0', 'HJ 212-2017标准TCP长连接设备主动上报。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');

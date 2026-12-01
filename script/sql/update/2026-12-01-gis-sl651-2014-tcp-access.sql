-- ----------------------------
-- GIS SL 651-2014 TCP设备接入配置
-- ----------------------------

delete from sys_dict_data where dict_type = 'gis_device_protocol_type' and dict_value = 'SL651';
insert into sys_dict_data values(1762580000000000101, 8, 'SL 651-2014', 'SL651', 'gis_device_protocol_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014水文监测数据通信规约');

delete from sys_dict_data where dict_type = 'gis_device_access_protocol' and dict_value = 'SL651';
insert into sys_dict_data values(1762580000000000102, 10, 'SL 651-2014', 'SL651', 'gis_device_access_protocol', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014水文监测数据通信规约');

delete from sys_dict_data where dict_type = 'gis_monitor_data_source_type' and dict_value = 'SL651';
insert into sys_dict_data values(1762580000000000103, 9, 'SL 651-2014', 'SL651', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014采集');

-- 设备品牌/型号字典
delete from sys_dict_data where dict_type = 'gis_device_brand' and dict_value = 'RM-LS';
insert into sys_dict_data values(1762580000000000111, 3, 'RM-LS', 'RM-LS', 'gis_device_brand', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RM-LS设备品牌');

delete from sys_dict_data where dict_type = 'gis_device_model' and dict_value = 'RM-LS-400XC';
insert into sys_dict_data values(1762580000000000112, 5, 'RM-LS-400XC', 'RM-LS-400XC', 'gis_device_model', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RM-LS-400XC管网图像液位一体机');

delete from gis_device_access_config where config_code = 'SL651_2014_TCP';
insert into gis_device_access_config values(1762530000000000606, 'SL651_2014_TCP', 'SL 651-2014 TCP主动上报', 'DIRECT', 'SL651', 'tcp://0.0.0.0:9022', 'NONE', null, null, 30, 0, '0', null, null, '0', '0', 'SL 651-2014水文监测数据通信规约TCP长连接设备主动上报。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');

-- FBOX水泵、闸门和电柜MQTT接入配置

drop table if exists gis_mqtt_metric_mapping;

insert into gis_device_access_config
(config_id, config_code, config_name, access_mode, protocol_type, endpoint_url, auth_type,
 timeout_seconds, retry_count, enabled, status, remark, del_flag)
values
(1762530000000000604, 'FBOX_MQTT', 'FBOX水泵闸门电柜MQTT接入', 'DIRECT', 'MQTT',
 'mqtt://36.138.207.41:11883', 'NONE', 30, 3, '0', '0', '共享订阅接入FBOX JSON设备。', '0')
on duplicate key update config_name = values(config_name), endpoint_url = values(endpoint_url),
 timeout_seconds = values(timeout_seconds), retry_count = values(retry_count), enabled = '0', status = '0', del_flag = '0';

insert into gis_mqtt_topic_rule
(rule_id, rule_name, topic_template, message_type, adapter_code, priority, status, del_flag)
values
(1762540000000000101, 'FBOX设备遥测上报', 'device/{deviceCode}/osd', 'TELEMETRY', 'FBOX_JSON', 10, '0', '0'),
(1762540000000000102, 'FBOX设备控制回执', 'device/{deviceCode}/server_reply', 'FBOX_REPLY', 'FBOX_JSON', 20, '0', '0')
on duplicate key update rule_name = values(rule_name), topic_template = values(topic_template),
 message_type = values(message_type), adapter_code = values(adapter_code), priority = values(priority), status = '0', del_flag = '0';

insert into gis_mqtt_command_mapping
(mapping_id, rule_id, command_code, command_topic_template, payload_template, reply_topic_template, status, del_flag)
values
(1762540000000000301, 1762540000000000101, 'PUMP_START', 'device/{deviceCode}/server', '{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 'device/{deviceCode}/server_reply', '0', '0'),
(1762540000000000302, 1762540000000000101, 'PUMP_STOP', 'device/{deviceCode}/server', '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 'device/{deviceCode}/server_reply', '0', '0'),
(1762540000000000311, 1762540000000000101, 'GATE_ASCENT', 'device/{deviceCode}/server', '{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 'device/{deviceCode}/server_reply', '0', '0'),
(1762540000000000312, 1762540000000000101, 'GATE_STOP', 'device/{deviceCode}/server', '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 'device/{deviceCode}/server_reply', '0', '0'),
(1762540000000000313, 1762540000000000101, 'GATE_DESCENT', 'device/{deviceCode}/server', '{"remote_descent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 'device/{deviceCode}/server_reply', '0', '0')
on duplicate key update command_topic_template = values(command_topic_template), payload_template = values(payload_template),
 reply_topic_template = values(reply_topic_template), status = '0', del_flag = '0';

insert into gis_device_control_action
(action_config_id, device_type, access_config_id, device_brand, device_model, action_code, action_name,
 adapter_code, priority, endpoint_template, request_template, timeout_seconds, retry_count,
 state_confirmation_required, status, remark, del_flag)
values
(1762540000000000401, 'PUMP_STATION', 1762530000000000604, 'FLEXEM', 'FBOX_PUMP', 'PUMP_START', '水泵启动',
 'FBOX_JSON', 100, 'device/{deviceCode}/server', '{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 30, 3, '0', '0', 'FBOX设备配置动作。', '0'),
(1762540000000000402, 'PUMP_STATION', 1762530000000000604, 'FLEXEM', 'FBOX_PUMP', 'PUMP_STOP', '水泵停止',
 'FBOX_JSON', 100, 'device/{deviceCode}/server', '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 30, 3, '0', '0', 'FBOX设备配置动作。', '0'),
(1762540000000000411, 'GATE', 1762530000000000604, 'FLEXEM', 'FBOX_GATE', 'GATE_ASCENT', '闸门上升',
 'FBOX_JSON', 100, 'device/{deviceCode}/server', '{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 30, 3, '0', '0', 'FBOX设备配置动作。', '0'),
(1762540000000000412, 'GATE', 1762530000000000604, 'FLEXEM', 'FBOX_GATE', 'GATE_STOP', '闸门停止',
 'FBOX_JSON', 100, 'device/{deviceCode}/server', '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 30, 3, '0', '0', 'FBOX设备配置动作。', '0'),
(1762540000000000413, 'GATE', 1762530000000000604, 'FLEXEM', 'FBOX_GATE', 'GATE_DESCENT', '闸门下降',
 'FBOX_JSON', 100, 'device/{deviceCode}/server', '{"remote_descent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}', 30, 3, '0', '0', 'FBOX设备配置动作。', '0')
on duplicate key update action_name = values(action_name), adapter_code = values(adapter_code),
 priority = values(priority), endpoint_template = values(endpoint_template), request_template = values(request_template),
 timeout_seconds = values(timeout_seconds), retry_count = values(retry_count),
 state_confirmation_required = values(state_confirmation_required), status = '0', del_flag = '0';

insert into gis_monitor_device
(device_id, device_code, device_name, device_type, device_brand, device_model, protocol_type,
 access_config_id, health_status, status, remark, del_flag)
values
(1762550000000000101, 'SN1787116630', '闸门一', 'GATE', 'FLEXEM', 'FBOX_GATE', 'MQTT', 1762530000000000604, 'OFFLINE', '0', 'FBOX MQTT现场设备。', '0'),
(1762550000000000102, 'SN1787123452', '闸门二', 'GATE', 'FLEXEM', 'FBOX_GATE', 'MQTT', 1762530000000000604, 'OFFLINE', '0', 'FBOX MQTT现场设备。', '0'),
(1762550000000000103, 'SN1787118957', '水泵一', 'PUMP_STATION', 'FLEXEM', 'FBOX_PUMP', 'MQTT', 1762530000000000604, 'OFFLINE', '0', 'FBOX MQTT现场设备。', '0'),
(1762550000000000104, 'SN1787124341', '水泵二', 'PUMP_STATION', 'FLEXEM', 'FBOX_PUMP', 'MQTT', 1762530000000000604, 'OFFLINE', '0', 'FBOX MQTT现场设备。', '0'),
(1762550000000000105, 'SN1787123482', '电柜', 'ELECTRIC_CABINET', 'FLEXEM', 'FBOX_CABINET', 'MQTT', 1762530000000000604, 'OFFLINE', '0', 'FBOX MQTT现场设备。', '0')
on duplicate key update device_name = values(device_name), device_type = values(device_type),
 device_brand = values(device_brand), device_model = values(device_model), protocol_type = 'MQTT',
 access_config_id = values(access_config_id), status = '0', del_flag = '0';

insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, display_order, warning_enabled, popup_visible, dashboard_visible, status, remark, del_flag)
values
(1762550000000000201, 'FLEXEM', 'FBOX_PUMP', 'PUMP_MODE', '水泵模式', 'mode', null, 'NUMBER', 1, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000202, 'FLEXEM', 'FBOX_PUMP', 'PUMP_STATUS', '水泵状态', 'status', null, 'NUMBER', 2, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000203, 'FLEXEM', 'FBOX_PUMP', 'PUMP_REMOTE_OPEN', '水泵远程启', 'remote_open', null, 'NUMBER', 3, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000204, 'FLEXEM', 'FBOX_PUMP', 'PUMP_REMOTE_STOP', '水泵远程停', 'remote_stop', null, 'NUMBER', 4, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000205, 'FLEXEM', 'FBOX_PUMP', 'PUMP_FAULT', '水泵故障', 'fault', null, 'NUMBER', 5, '0', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000211, 'FLEXEM', 'FBOX_GATE', 'GATE_MODE', '闸门模式', 'mode', null, 'NUMBER', 1, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000212, 'FLEXEM', 'FBOX_GATE', 'GATE_REMOTE_ASCENT', '闸门远程上升', 'remote_ascent', null, 'NUMBER', 2, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000213, 'FLEXEM', 'FBOX_GATE', 'GATE_REMOTE_STOP', '闸门远程停止', 'remote_stop', null, 'NUMBER', 3, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000214, 'FLEXEM', 'FBOX_GATE', 'GATE_REMOTE_DESCENT', '闸门远程下降', 'remote_descent', null, 'NUMBER', 4, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000215, 'FLEXEM', 'FBOX_GATE', 'GATE_ASCENDING_STATE', '闸门上升状态', 'ascending_state', null, 'NUMBER', 5, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000216, 'FLEXEM', 'FBOX_GATE', 'GATE_DESCENDING_STATE', '闸门下降状态', 'descending_state', null, 'NUMBER', 6, '1', '0', '0', '0', '保存原始0/1值。', '0'),
(1762550000000000221, 'FLEXEM', 'FBOX_CABINET', 'A_VOLTAGE', 'A相电压', 'A_voltage', 'V', 'NUMBER', 1, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000222, 'FLEXEM', 'FBOX_CABINET', 'B_VOLTAGE', 'B相电压', 'B_voltage', 'V', 'NUMBER', 2, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000223, 'FLEXEM', 'FBOX_CABINET', 'C_VOLTAGE', 'C相电压', 'C_voltage', 'V', 'NUMBER', 3, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000224, 'FLEXEM', 'FBOX_CABINET', 'A_CURRENT', 'A相电流', 'A_current', 'A', 'NUMBER', 4, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000225, 'FLEXEM', 'FBOX_CABINET', 'B_CURRENT', 'B相电流', 'B_current', 'A', 'NUMBER', 5, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000226, 'FLEXEM', 'FBOX_CABINET', 'C_CURRENT', 'C相电流', 'C_current', 'A', 'NUMBER', 6, '1', '0', '0', '0', '原始值除以100。', '0'),
(1762550000000000227, 'FLEXEM', 'FBOX_CABINET', 'ELECTRICITY', '实时电量', 'electricity', 'kWh', 'NUMBER', 7, '1', '0', '0', '0', '原始值除以100。', '0')
on duplicate key update metric_name = values(metric_name), source_field = values(source_field),
 unit = values(unit), data_type = values(data_type), status = '0', del_flag = '0';

insert into sys_dict_data
values(1762520000000000099, 9, '电柜设备', 'ELECTRIC_CABINET', 'gis_device_type', '',
 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '电柜设备')
on duplicate key update dict_label = values(dict_label), dict_value = values(dict_value), is_default = values(is_default);

insert into sys_dict_data
values(1762520000000000561, 2, 'FLEXEM', 'FLEXEM', 'gis_device_brand', '',
 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FLEXEM设备品牌')
on duplicate key update dict_label = values(dict_label), dict_value = values(dict_value), is_default = values(is_default);

insert into sys_dict_data
values(1762520000000000562, 2, 'FBOX_GATE', 'FBOX_GATE', 'gis_device_model', '',
 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX闸门型号'),
(1762520000000000563, 3, 'FBOX_PUMP', 'FBOX_PUMP', 'gis_device_model', '',
 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX水泵型号'),
(1762520000000000564, 4, 'FBOX_CABINET', 'FBOX_CABINET', 'gis_device_model', '',
 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX电柜型号')
on duplicate key update dict_label = values(dict_label), dict_value = values(dict_value), is_default = values(is_default);

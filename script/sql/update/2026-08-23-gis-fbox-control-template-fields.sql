-- FBOX 控制请求协议辅助字段改为由配置模板显式声明。

update gis_device_control_action
set request_template = case action_code
    when 'PUMP_START' then '{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'PUMP_STOP' then '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_ASCENT' then '{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_STOP' then '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_DESCENT' then '{"remote_descent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    else request_template
end
where adapter_code = 'FBOX_JSON'
  and action_code in ('PUMP_START', 'PUMP_STOP', 'GATE_ASCENT', 'GATE_STOP', 'GATE_DESCENT')
  and request_template in ('{"remote_open":1}', '{"remote_stop":1}', '{"remote_ascent":1}', '{"remote_descent":1}');

update gis_mqtt_command_mapping mapping
join gis_mqtt_topic_rule rule on rule.rule_id = mapping.rule_id
set mapping.payload_template = case mapping.command_code
    when 'PUMP_START' then '{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'PUMP_STOP' then '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_ASCENT' then '{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_STOP' then '{"remote_stop":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    when 'GATE_DESCENT' then '{"remote_descent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}'
    else mapping.payload_template
end
where rule.adapter_code = 'FBOX_JSON'
  and mapping.command_code in ('PUMP_START', 'PUMP_STOP', 'GATE_ASCENT', 'GATE_STOP', 'GATE_DESCENT')
  and mapping.payload_template in ('{"remote_open":1}', '{"remote_stop":1}', '{"remote_ascent":1}', '{"remote_descent":1}');

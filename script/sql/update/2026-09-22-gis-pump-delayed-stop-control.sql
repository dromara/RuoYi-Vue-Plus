-- 水泵延迟关闭时间（delayed_pump_stop_time，单位分钟）控制动作与执行指令。
--
-- 背景：水泵新增可写属性「延迟关闭时间」，需要提供下发入口。下发链路本身已是配置驱动
-- （动作编码、请求模板、回执规则均由 gis_device_control_action 承载），但此前存在三处缺口，
-- 已由本次代码改动补齐：
--   1. 动作参数无法进入报文 —— GisMqttDeviceControlAdapter 新增 {param.<参数名>} 占位符渲染；
--   2. FBOX 适配器拒绝写值报文 —— FboxJsonMqttProtocolAdapter 改为「无 remote_* 字段时跳过」
--      开关类动作校验（含 remote_* 时仍保持原严格规则）；
--   3. 参数 Schema 只校验 required/additionalProperties ——
--      GisDeviceControlActionParameterValidator 补 type 与 minimum/maximum 校验。
-- 本脚本只负责落数据，不含任何表结构变更。
--
-- 幂等性：动作配置按唯一键 action_code 使用 on duplicate key update；
-- 执行指令按唯一键 (device_id, action_code) 使用 on duplicate key update；
-- 指标配置使用 where not exists 判重，避免与环境中已通过页面手工创建的同行重复。

-- 1. 控制动作：设置水泵延迟关闭时间
-- 说明：{param.delayed_pump_stop_time} 按 JSON 字面量渲染，因此模板中不加引号；
-- flexem_message_id / flexem_timestamp 继续由模板显式声明，平台不做隐式注入。
insert into gis_device_control_action
(action_config_id, device_type, device_id, access_config_id, device_brand, device_model,
 action_code, action_name, adapter_code, priority, parameter_schema,
 endpoint_template, request_meta, request_template, reply_rule,
 timeout_seconds, retry_count, state_confirmation_required, state_confirmation_adapter_code,
 state_confirmation_rule, status, remark, del_flag)
values
(1762540000000000421, 'PUMP_STATION', null, 1762530000000000604, 'FLEXEM', 'FBOX_PUMP',
 'PUMP_SET_DELAYED_STOP', '设置水泵延迟关闭时间', 'FBOX_JSON', 100,
 '{"type":"object","required":["delayed_pump_stop_time"],"properties":{"delayed_pump_stop_time":{"type":"integer","minimum":0,"maximum":120,"description":"延迟关闭时间，单位分钟"}},"additionalProperties":false}',
 'device/{deviceCode}/server', null,
 '{"delayed_pump_stop_time":{param.delayed_pump_stop_time},"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}',
 '{"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]},"responseCodePointer":"/flexem_error_code","reasonPointer":"/flexem_message"}',
 30, 3, '1', null, null, '0',
 '写值型动作：设置水泵延迟关闭时间（整数分钟，0-120）。不需要状态确认，由设备回执判定终态。', '0')
on duplicate key update
 device_type = values(device_type), device_id = values(device_id),
 access_config_id = values(access_config_id), device_brand = values(device_brand),
 device_model = values(device_model), action_name = values(action_name),
 adapter_code = values(adapter_code), priority = values(priority),
 parameter_schema = values(parameter_schema), endpoint_template = values(endpoint_template),
 request_meta = values(request_meta), request_template = values(request_template),
 reply_rule = values(reply_rule), timeout_seconds = values(timeout_seconds),
 retry_count = values(retry_count), state_confirmation_required = values(state_confirmation_required),
 state_confirmation_adapter_code = values(state_confirmation_adapter_code),
 state_confirmation_rule = values(state_confirmation_rule), status = values(status),
 remark = values(remark), del_flag = '0';

-- 2. 执行指令：两台存量水泵设备各一条「设置延迟关闭时间」指令
-- 说明：POST /gis/control-command/execute 要求 (device_id, action_code) 存在唯一且已认证通过的指令，
-- 否则接口拒绝执行；此处直接置 auth_status = 'PASSED'，若现场要求二次认证可自行改回 'PENDING'。
-- 设备ID来源：SN1787118957 → 1762550000000000103、SN1787124341 → 1762550000000000104。
insert into gis_control_command
(command_id, command_code, device_id, target_type, target_id, command_type, action_code, action_params,
 command_payload, request_user_id, request_time, auth_status, execute_status, execute_result,
 feedback_time, remark, del_flag)
values
(1762570000000000101, 'CTRL_PUMP_DELAYED_STOP_1', 1762550000000000103, null, null,
 'PUMP_SET_DELAYED_STOP', 'PUMP_SET_DELAYED_STOP', null, null, null, sysdate(), 'PASSED', 'PENDING',
 null, null, '水泵一延迟关闭时间设置指令。', '0'),
(1762570000000000102, 'CTRL_PUMP_DELAYED_STOP_2', 1762550000000000104, null, null,
 'PUMP_SET_DELAYED_STOP', 'PUMP_SET_DELAYED_STOP', null, null, null, sysdate(), 'PASSED', 'PENDING',
 null, null, '水泵二延迟关闭时间设置指令。', '0')
on duplicate key update
 command_code = values(command_code), command_type = values(command_type),
 action_code = values(action_code), auth_status = values(auth_status),
 remark = values(remark), del_flag = '0';

-- 3. 指标配置：水泵延迟关闭时间（读通道，用于回显设备当前设定值）
-- 说明：该指标语义是「设备上报 → 平台展示」，与控制动作（下发）是两条独立通道，不可互相替代。
-- 判重按 (品牌, 型号, 来源字段) 而非指标编码：同一设备字段不应配置成多条指标，
-- 这样即使某环境的指标编码与这里不同（例如历史遗留的 PUMP_STOP_TIME），也不会重复插入。
insert into gis_device_metric_config
(metric_config_id, device_brand, device_model, metric_code, metric_name, source_field, unit,
 data_type, display_order, warning_enabled, popup_visible, dashboard_visible, status, remark, del_flag)
select 1762550000000000229, 'FLEXEM', 'FBOX_PUMP', 'PUMP_DELAYED_STOP_TIME', '水泵延迟关闭时间',
 'delayed_pump_stop_time', '分钟', 'NUMBER', 6, '1', '0', '0', '0',
 '设备侧延迟关闭时间，单位分钟。', '0'
from dual
where not exists (
 select 1 from gis_device_metric_config
 where device_brand = 'FLEXEM' and device_model = 'FBOX_PUMP'
   and source_field = 'delayed_pump_stop_time'
);

-- 水泵启动（PUMP_START）支持同一条报文携带可选的「延迟关闭时间」。
--
-- 背景：大屏泵站「启动」弹窗与控制指令「执行指令」弹窗都能填「自动关闭时间」，
-- 但 PUMP_START 动作配置的 request_template 没有引用动作参数、parameter_schema 为空
-- （空 Schema 会让 GisDeviceControlActionParameterValidator 直接放行），
-- 于是填写的分钟数被静默丢弃：泵启动了，延迟关闭时间从未下发。
--
-- 本次直接在 PUMP_START 上扩展，不新增动作码：
--   1. request_template 增加可选成员占位符 {#param.delayed_pump_stop_time}：
--      参数有值时展开为 "delayed_pump_stop_time":<分钟>,，缺失时整段省略（连同分隔逗号）；
--      因此留空时报文与扩展前逐字段一致，不会下发 null。
--   2. parameter_schema 声明 delayed_pump_stop_time 为可选整数、最小 0、不设上限。
--      留空 = 不下发该字段（沿用设备当前设定）；0 = 显式下发 0，具体含义由设备侧定义。
--   3. FBOX 适配器的 remote_* 校验为条件触发，本报文含且仅含一个值为 1 的 remote_open，
--      因此「启泵 + 写延时」组合报文与既有开关类动作走同一条校验路径。
--
-- 幂等：按唯一键 action_code 更新，可重复执行；不涉及表结构变更，
-- 也无需新增执行指令（PUMP_START 的执行指令已在 2026-08-19-gis-fbox-mqtt-device-access.sql 按设备落库）。
update gis_device_control_action
set request_template = '{"remote_open":1,{#param.delayed_pump_stop_time}"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}',
    parameter_schema = '{"type":"object","properties":{"delayed_pump_stop_time":{"type":"integer","minimum":0,"description":"延迟关闭时间（分钟）"}},"additionalProperties":false}'
where action_code = 'PUMP_START'
  and adapter_code = 'FBOX_JSON'
  and del_flag = '0';

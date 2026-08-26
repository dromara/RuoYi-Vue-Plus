## Why

指标来源字段（`source_field`）目前由 MQTT、HTTP、HJ212 三套通道各自实现取值逻辑，存在重复代码、语义不一致和低效匹配：MQTT 两份适配器复制了相同的 JSON Pointer 转义，且每帧报文重复编译；HTTP 每次匹配做多轮大小写扫描；HTTP 的“selectBest”实际是先到先得，方法名与行为不符。此问题随新增协议通道和配置量增长会持续放大，需要收敛为统一、可测试、行为明确的解析机制。

## What Changes

- 新增统一的指标来源字段解析组件（`GisMetricSourceFieldResolver`），按协议类型注册取值器，MQTT、HTTP、HJ212 适配器收敛到同一入口取值。
- MQTT：抽出公共 JSON Pointer 解析工具并预编译缓存，消除 FBOX/GENERIC 两份重复的 `toPointer`；明确“裸字段名=根级字段、以 `/` 开头=嵌套路径”的规则并文档化。
- HTTP：报文负载解析一次，构建大小写不敏感、支持点路径的查找结构，之后 O(1) 命中；将“重复来源字段”的选择规则从隐式的先到先得改为按展示顺序优先并注释说明。
- HJ212：保持基于污染物编码的 Map 匹配，补充归一化与冲突规则说明，避免实现差异。
- 新增针对三种匹配语义的组件级测试，覆盖大小写、嵌套路径、冲突选择与未匹配场景；现有适配器行为保持不变，无接口和数据库变更。

## Capabilities

### New Capabilities
- `metric-source-field-resolution`: GIS 协议适配层按指标配置的来源字段从原始报文中解析指标值，统一各通道的匹配语义与性能特征。

### Modified Capabilities

无。现有协议适配能力仅调整实现方式，不改变对外接口与已支持报文形态。

## Impact

- 后端：`ruoyi-gis` 模块的 `FboxJsonMqttProtocolAdapter`、`GenericJsonMqttProtocolAdapter`、`GisGenericHttpJsonUploadAdapter`、`GisHttpDeviceUploadContext`、`GisHj212UploadServiceImpl`，新增 `service/support` 下的解析组件。
- 测试：上述适配器测试补充/调整，新增解析组件单元测试。
- 无数据库脚本、接口路径、权限码或响应字段变更；存量 `source_field` 配置语义保持不变。

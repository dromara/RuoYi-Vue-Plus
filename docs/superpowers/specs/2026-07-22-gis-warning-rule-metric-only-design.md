# GIS预警规则按指标编码匹配设计

## 背景

GIS 三期已经具备监测数据写入、预警规则、预警记录、处置记录和真实 HTTP JSON 设备上报链路。真实设备上报时，原始字段通过设备指标配置的 `sourceField` 映射为系统标准 `metricCode`，统一写入历史数据、最新数据，并触发预警评估。

当前预警规则模型仍保留 `targetType`、`targetId` 和 `deviceType` 等适用范围字段，容易让规则配置和真实设备映射口径分裂。用户确认：预警规则匹配只需要匹配指标编码，业务对象归属应由设备当前绑定关系决定，不作为规则匹配条件。

## 目标

1. 预警规则只按启用状态、规则状态和 `metricCode` 参与匹配。
2. 去掉预警规则的对象类型和对象 ID，避免规则按企业、排口等对象维度配置。
3. 前端预警规则表单中，指标编码改为弹窗选择，参考企业、排口等关联选择器交互。
4. 真实设备上报触发预警时，预警记录继续补齐 `targetType`、`targetId`、`enterpriseId` 等结果归属字段，用于列表筛选、地图弹窗和看板统计。
5. 保持已有预警记录处置闭环不变。

## 非目标

- 不新增新的预警规则类型。
- 不接入真实短信、邮件、企业微信或钉钉通知发送。
- 不修改 `/data/upload` 协议字段口径，设备编码继续固定使用 `ST`，采集时间继续固定使用 `TT`。
- 不修改地图真实页面或 Mars3D/Cesium 相关代码。
- 不把预警规则配置成设备品牌、设备型号或具体设备维度规则；如后续需要，再单独设计多维规则作用域。

## 方案比较

### 方案 A：保留对象和设备类型条件

优点是规则可以配置得很细。缺点是配置复杂，真实设备原始字段已统一为标准指标编码后，再按对象和设备类型筛选会增加误配风险；设备绑定变化时，规则和业务对象关系还需要额外维护。

### 方案 B：规则只按指标编码匹配

优点是配置简单，和 `sourceField -> metricCode` 标准化链路一致。不同品牌、型号、设备字段差异都在指标配置层解决，预警规则只面向标准指标。业务对象归属由写入时的设备绑定关系补齐，查询和展示仍可按企业、排口等对象过滤。

本次采用方案 B。

## 后端设计

### 预警规则模型

`gis_warning_rule` 下线规则范围字段：

- 删除 `target_type`。
- 删除 `target_id`。
- 同步删除 `device_type`，避免页面和接口继续暴露无效规则条件。
- 保留 `metric_code`、`condition_type`、`threshold_value`、`threshold_min`、`threshold_max`、`duration_minutes`、`warning_level`、`warning_type`、`enabled`、`status`。

全量 SQL 和增量 SQL 都要同步调整。已有库需要新增 `script/sql/update/2026-07-22-gis-warning-rule-metric-only.sql`，对旧表执行字段和索引调整。

### 规则查询和评估

`GisWarningRuleMapper.selectEnabledRules` 改为只接收 `metricCode`，查询条件为：

- `enabled = '0'`
- `status = '0'`
- `metric_code = 当前监测数据 metricCode`

预警命中仍由 `GisWarningEvaluateServiceImpl.matches` 判断阈值、区间外和数据异常等条件。开放预警去重继续使用规则、设备、指标和结果归属字段，避免同一设备同一指标持续上报时重复生成未闭环记录。

### 结果归属补齐

监测数据写入服务在构建历史数据前，按设备当前启用绑定推导业务归属：

- 若设备存在启用绑定，取当前设备的启用绑定作为 `targetType/targetId`。
- 若绑定对象可以推导企业，例如排口、应急池直接关联企业，则补齐 `enterpriseId`。
- 若绑定对象本身就是企业，则 `enterpriseId = targetId`。
- 若设备无绑定，历史/最新数据和预警记录允许 `targetType/targetId/enterpriseId` 为空，但设备维度预警仍可生成。

历史数据、最新数据和预警记录使用同一套归属补齐结果，保证后台列表、地图弹窗和看板统计口径一致。

## 前端设计

### 预警规则页面

`src/views/gisControl/warning-rule/index.vue` 调整：

- 查询区去掉设备类型，保留规则编号、规则名称、指标编码、预警等级和状态。
- 新增/编辑表单去掉对象类型、对象 ID 和设备类型。
- 指标编码字段改为 `GisRelationSelector`，目标资源为设备指标配置，提交值使用 `metricCode`。
- 弹窗选择列表展示指标名称、指标编码，可附带单位或数据类型。
- 列表和详情去掉设备类型、对象类型和对象 ID。

### 关联选择器资源

在 `_shared/relation-resources.ts` 增加 `deviceMetricConfig` 资源：

- `idField`: `metricConfigId`
- 前端表单通过选择器 `valueField` 使用 `metricCode`
- `codeField`: `metricCode`
- `nameField`: `metricName`
- `extraField`: `unit` 或 `dataType`
- 列表接口复用 `/gis/device-metric-config/list`
- 查询条件支持指标编码和指标名称，默认只查询启用记录。

选择器仍保持通用弹窗确认交互，不恢复手工输入 ID。

## 数据迁移

全量 SQL：

- `gis_warning_rule` 删除 `target_type`、`target_id`、`device_type` 字段。
- 将 `idx_gis_warning_rule_metric (device_type, metric_code)` 调整为 `idx_gis_warning_rule_metric (metric_code)`。

增量 SQL：

- 若旧表存在 `idx_gis_warning_rule_metric`，先删除旧索引。
- 删除 `target_type`、`target_id`、`device_type` 字段。
- 新增 `idx_gis_warning_rule_metric (metric_code)`。

迁移不改已有 `gis_warning_record`，历史预警记录仍保留业务对象归属。

## 测试策略

后端：

- `GisWarningServiceImplTest` 覆盖规则查询只传 `metricCode`，不传设备类型。
- 覆盖真实写入历史数据时补齐设备绑定对象和企业归属。
- 覆盖真实 HTTP 上报超阈值后生成带业务归属的预警记录。
- `GisPhase3SqlPolicyTest` 覆盖预警规则表不再包含 `target_type`、`target_id`、`device_type`，且指标索引只基于 `metric_code`。

前端：

- 新增或更新 `warning-rule` schema 测试，断言预警规则表单不再包含对象类型、对象 ID 和设备类型。
- 断言指标编码字段使用 `GisRelationSelector`，目标为 `deviceMetricConfig`，提交字段仍为 `metricCode`。
- 更新 `_shared/relation-resources` 测试，覆盖 `deviceMetricConfig` 选择资源。

## 验收标准

- 预警规则新增、编辑、查询和详情不再出现对象类型、对象 ID 和设备类型。
- 预警规则通过指标配置弹窗选择指标编码，不手工输入指标编码。
- 真实 HTTP JSON 上报命中指标阈值后，可以生成预警记录。
- 生成的预警记录保留设备、指标、业务对象和企业归属，能按现有预警记录列表和地图弹窗筛选。
- 目标后端测试、前端聚焦测试和 `git diff --check` 通过。

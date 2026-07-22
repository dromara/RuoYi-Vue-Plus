# GIS预警规则统一规则范围设计

## 背景

GIS 三期预警链路已经支持监测数据写入后按指标编码触发预警，也已经通过定时任务刷新设备在线、离线等健康状态。上一轮将预警规则收口为指标规则只按 `metricCode` 匹配，并删除对象类型、对象 ID 和设备类型匹配条件，解决了真实上报指标标准化后的规则误配问题。

用户进一步确认：预警规则不只服务设备上报的指标数据，也要统一承载设备本身的状态预警，例如设备离线、设备故障。设备离线由定时任务根据最新上报时间判断，但是否产生预警、持续多久触发、预警等级和预警内容，都应由预警规则配置统一决定。

因此，本次设计在保留“指标规则不按对象/设备类型匹配”的基础上，新增规则范围，区分指标数据规则和设备状态规则。

## 目标

1. 预警规则统一支持两类规则：
   - 指标数据预警：按标准 `metricCode` 匹配监测数据。
   - 设备状态预警：按设备状态事件匹配，例如离线、故障。
2. 设备离线不再使用全局固定阈值决定是否预警，而是按启用的设备状态预警规则中的 `durationMinutes` 判断。
3. 预警规则配置页面按规则范围和条件类型动态展示字段，避免同时暴露无关阈值。
4. 预警内容支持模板配置，并在生成预警记录时用变量填充设备、指标、业务对象、阈值和时间信息。
5. 预警记录、处置记录、通知日志、看板统计继续复用现有闭环。

## 非目标

- 不恢复 `targetType/targetId/deviceType` 作为预警规则匹配条件。
- 不按企业、排口、具体设备、品牌或型号配置差异化阈值；后续如果需要多维作用域，应单独设计。
- 不接入真实短信、邮件、企业微信或钉钉发送。
- 不修改 `/data/upload` 协议字段口径。
- 不修改真实 GIS 一张图、Mars3D/Cesium 或前端地图页面。

## 术语

- `ruleScope`：规则范围，表示规则针对指标数据还是设备状态。
- `METRIC_DATA`：指标数据规则，触发源是监测历史数据。
- `DEVICE_STATUS`：设备状态规则，触发源是设备健康状态刷新或人工状态变更。
- `contentTemplate`：预警内容模板，生成预警记录时按上下文变量渲染为最终内容。

## 方案比较

### 方案 A：沿用指标规则，把离线伪造成指标

可以给离线构造一个虚拟 `metricCode`，让离线也进入指标评估服务。优点是改动小；缺点是语义错误，设备离线本身没有监测值，后续页面会继续显示指标编码和阈值，配置人员难以理解。

### 方案 B：设备离线绕过规则直接生成预警

定时任务发现设备离线时直接写预警记录。优点是实现简单；缺点是预警等级、持续分钟、内容模板无法由规则统一配置，和用户确认的“统一按照预警规则来”不一致。

### 方案 C：同一张规则表增加规则范围

同一张 `gis_warning_rule` 增加 `rule_scope`，指标数据规则按 `metricCode` 匹配，设备状态规则按状态条件匹配。触发器分开，但生成预警记录、内容模板、通知和处置闭环复用同一套规则和记录模型。

本次采用方案 C。

## 数据模型

### 预警规则

`gis_warning_rule` 新增字段：

- `rule_scope varchar(32) not null default 'METRIC_DATA' comment '规则范围'`
- `content_template varchar(1000) null comment '预警内容模板'`

字段使用规则：

- `rule_scope = METRIC_DATA` 时，`metric_code` 必填。
- `rule_scope = DEVICE_STATUS` 时，`metric_code` 为空。
- `condition_type = GT/LT` 时，使用 `threshold_value`。
- `condition_type = OUT_OF_RANGE` 时，使用 `threshold_min` 和 `threshold_max`。
- `condition_type = OFFLINE` 时，使用 `duration_minutes`。
- `condition_type = FAULT` 时，不使用指标和阈值字段。
- `condition_type = DATA_ABNORMAL` 时，不使用阈值字段，但指标规则仍需要 `metric_code`。

索引建议：

- 保留指标规则索引：`idx_gis_warning_rule_metric (rule_scope, metric_code)`。
- 新增状态规则索引：`idx_gis_warning_rule_scope_condition (rule_scope, condition_type)`。

### 预警记录

`gis_warning_record` 新增字段：

- `warning_content varchar(1000) null comment '预警内容'`

生成预警时：

- `warning_title` 继续保留规则名称或简短标题。
- `warning_content` 保存模板渲染后的完整预警内容。
- 通知日志 `content` 优先使用 `warning_content`。
- 指标预警写入 `metric_code/metric_value/threshold_desc`。
- 设备状态预警允许 `metric_code = null`，`metric_value` 写状态值，例如 `OFFLINE`。

## 后端设计

### 规则查询

`GisWarningRuleMapper` 拆分规则查询方法：

- `selectEnabledMetricRules(String metricCode)`：查询启用、正常、`ruleScope=METRIC_DATA` 且指标编码匹配的规则。
- `selectEnabledDeviceStatusRules(String conditionType)`：查询启用、正常、`ruleScope=DEVICE_STATUS` 且条件类型匹配的规则。

不恢复对象类型、对象 ID 或设备类型过滤。

### 指标数据预警

`GisWarningEvaluateServiceImpl.evaluateMonitorData(...)` 继续在监测数据写入后触发。

处理流程：

1. 监测数据写入服务补齐设备、业务对象和企业归属。
2. 根据 `history.metricCode` 查询 `METRIC_DATA` 规则。
3. 按条件类型判断阈值或数据异常。
4. 命中后按规则、设备、指标和业务归属查找未闭环预警。
5. 不存在则创建预警记录，存在则更新最近触发时间、触发值和触发次数。
6. 使用规则 `contentTemplate` 渲染 `warningContent`。

### 设备状态预警

新增或扩展设备状态预警评估服务，例如 `IGisDeviceStatusWarningEvaluateService`。

触发入口：

- 定时任务 `GisDeviceHealthStatusScheduler` 调用设备状态刷新服务。
- 手工标记设备状态时也可以触发状态预警评估。

离线规则处理流程：

1. 查询启用的 `DEVICE_STATUS + OFFLINE` 规则。
2. 对每条规则按 `durationMinutes` 计算离线截止时间。
3. 找出启用设备中 `lastCollectTime` 为空或早于截止时间的设备。
4. 按设备当前启用绑定补齐 `targetType/targetId/enterpriseId`。
5. 按规则、设备、预警类型和业务归属查找未闭环离线预警。
6. 不存在则创建 `warningType=DEVICE_OFFLINE` 的预警记录，存在则更新最近触发时间和触发次数。

设备恢复在线时：

- 若存在系统生成的未闭环 `DEVICE_OFFLINE` 预警，自动更新最近触发时间并关闭为 `CLOSED`，备注写“设备恢复在线自动关闭”。
- 已被人工标记为误报或已关闭的记录不再重复处理。
- 自动关闭只针对同规则、同设备、同业务归属的离线预警，避免影响其他指标预警。

### 业务归属

将设备启用绑定解析逻辑从监测数据写入服务中抽出为共享能力，例如：

- `GisMonitorTargetResolveService.resolveByDeviceId(Long deviceId)`

指标数据预警和设备状态预警都通过同一服务补齐：

- `targetType`
- `targetId`
- `enterpriseId`
- 后续模板需要的 `targetName/targetCode/enterpriseName`

## 预警内容模板

### 默认模板

指标规则默认模板：

```text
{enterpriseName}-{targetName}（{targetCode}）({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}{conditionText}{thresholdDesc}
```

设备离线默认模板：

```text
{enterpriseName}-{targetName}（{targetCode}）设备({deviceCode})于{triggerTime}离线，最近上报时间：{lastCollectTime}
```

如果规则未配置模板，使用后端默认模板生成内容。

### 支持变量

通用变量：

- `{ruleName}`：规则名称
- `{warningLevel}`：预警等级
- `{warningType}`：预警类型
- `{triggerTime}`：触发时间
- `{enterpriseName}`：企业名称
- `{targetType}`：业务对象类型
- `{targetName}`：业务对象名称
- `{targetCode}`：业务对象编码
- `{deviceName}`：设备名称
- `{deviceCode}`：设备编码

指标变量：

- `{metricName}`：指标名称
- `{metricCode}`：指标编码
- `{metricValue}`：监测值
- `{thresholdValue}`：阈值
- `{thresholdMin}`：最小阈值
- `{thresholdMax}`：最大阈值
- `{thresholdDesc}`：阈值描述
- `{conditionText}`：条件文本，例如“大于”“小于”“区间外”

设备状态变量：

- `{healthStatus}`：设备状态
- `{lastCollectTime}`：最近上报时间
- `{durationMinutes}`：持续分钟

变量缺值时渲染为空字符串，不中断预警生成。

## 前端设计

### 规则配置页面

预警规则页面增加“规则范围”字段：

- 指标数据
- 设备状态

动态展示规则：

| 规则范围 | 条件类型 | 指标编码 | 阈值 | 最小阈值 | 最大阈值 | 持续分钟 |
| --- | --- | --- | --- | --- | --- | --- |
| 指标数据 | 大于 | 显示 | 显示 | 隐藏 | 隐藏 | 隐藏 |
| 指标数据 | 小于 | 显示 | 显示 | 隐藏 | 隐藏 | 隐藏 |
| 指标数据 | 区间外 | 显示 | 隐藏 | 显示 | 显示 | 隐藏 |
| 指标数据 | 数据异常 | 显示 | 隐藏 | 隐藏 | 隐藏 | 隐藏 |
| 指标数据 | 连续超标/持续超标 | 显示 | 显示 | 按条件需要显示 | 按条件需要显示 | 显示 |
| 设备状态 | 离线 | 隐藏 | 隐藏 | 隐藏 | 隐藏 | 显示 |
| 设备状态 | 故障 | 隐藏 | 隐藏 | 隐藏 | 隐藏 | 隐藏 |

规则范围切换时：

- 从指标数据切到设备状态，清空 `metricCode` 和阈值字段。
- 从设备状态切到指标数据，清空设备状态专用条件遗留值。
- 条件类型变更时清理当前条件不使用的阈值字段，避免隐藏字段提交旧值。

### 内容模板编辑

表单新增“预警内容模板”多行文本。

页面提供变量提示，不做复杂模板设计器。变量提示按规则范围分组展示，避免在设备状态规则中提示指标变量造成误解。

## 数据迁移

全量 SQL 和增量 SQL 同步：

1. `gis_warning_rule` 增加 `rule_scope` 和 `content_template`。
2. 存量规则默认写为 `rule_scope='METRIC_DATA'`。
3. `gis_warning_record` 增加 `warning_content`。
4. 调整 `gis_warning_rule` 指标索引为 `(rule_scope, metric_code)`。
5. 新增状态规则索引 `(rule_scope, condition_type)`。

不迁移旧预警记录内容，历史记录允许 `warning_content` 为空。

## 测试策略

后端：

- 覆盖指标规则只查询 `METRIC_DATA + metricCode`。
- 覆盖设备离线规则按 `DEVICE_STATUS + OFFLINE + durationMinutes` 生成预警。
- 覆盖设备恢复在线自动关闭离线预警。
- 覆盖模板变量渲染，缺值变量不抛错。
- 覆盖 SQL 全量和增量脚本字段、索引、字典值。

前端：

- 覆盖规则范围字段存在。
- 覆盖指标数据规则使用设备指标配置选择器。
- 覆盖设备状态规则隐藏指标编码。
- 覆盖不同条件类型动态显示阈值、最小阈值、最大阈值和持续分钟。
- 覆盖预警内容模板字段和变量提示。

## 验收标准

- 预警规则可以配置指标数据规则和设备状态规则。
- 设备离线预警由启用的设备状态规则触发，离线持续分钟来自规则配置。
- 指标数据规则仍只按标准 `metricCode` 匹配，不恢复对象或设备类型匹配。
- 预警规则页面字段按规则范围和条件类型动态展示隐藏。
- 生成的预警记录包含模板渲染后的 `warningContent`。
- 设备离线预警和指标预警都补齐设备、业务对象和企业归属。
- 后端目标测试、前端聚焦测试和 `git diff --check` 通过。

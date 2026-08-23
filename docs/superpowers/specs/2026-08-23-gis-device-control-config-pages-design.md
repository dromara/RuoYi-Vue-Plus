# GIS设备协议配置管理页面设计

## 背景

当前 GIS 前端已经提供设备接入配置、设备指标配置和设备采集任务页面，但设备控制动作配置尚未形成可维护的后台页面。动作配置表已经存在，控制发送链路也已经改为按设备或接入配置解析动作并通过协议适配器发送；由于缺少 CRUD 接口和管理页面，生产环境仍需要直接执行 SQL 维护动作。

MQTT Topic 路由规则同样已有运行时模型和 SQL，但缺少管理入口。该配置只负责 MQTT 入站消息的 Topic 匹配、消息类型和适配器路由，不应与出站控制动作配置混合。

## 目标

- 新增设备控制动作配置的后端 CRUD、状态修改、权限菜单、前端 API 和后台管理页。
- 新增 MQTT Topic 路由规则的后端 CRUD、状态修改、权限菜单、前端 API 和后台管理页。
- 动作编码保持不透明字符串，不恢复 `OPEN/CLOSE/START/STOP` 等平台标准动作。
- 动作模板、参数 Schema、协议适配器和作用域配置全部由管理页维护，控制服务继续 fail-closed。
- 明确旧 MQTT 出站指令映射不再作为出站控制页面或配置来源。

## 非目标

- 本次不实现 HTTP/HJ212 真实主动控制适配器。
- 本次不提供 Java SPI 适配器注册管理；适配器代码属于部署代码能力，页面只填写已注册的编码。
- 本次不维护 `gis_mqtt_command_mapping` 出站控制映射表。
- 本次不修改 GIS 一张图、Mars3D/Cesium 或大屏页面。

## 设计

### 1. 设备控制动作配置

后端新增标准 GIS CRUD 模块：

- Controller：`/gis/device-control-action`
- Service：`IGisDeviceControlActionService`、`GisDeviceControlActionServiceImpl`
- Mapper：复用 `GisDeviceControlActionMapper`
- 权限：`gis:deviceControlAction:list/query/add/edit/remove`
- 状态接口：`PUT /gis/device-control-action/status`

列表查询支持动作编码、动作名称、适配器编码、设备类型、品牌、型号、接入配置和状态。新增、编辑表单维护：

- 作用域：设备类型、设备、接入配置、品牌、型号
- 动作：动作编码、动作名称、优先级
- 协议：适配器编码、请求端点模板
- 请求：参数 JSON Schema、请求元数据模板、请求载荷模板
- 回执：回执规则、状态确认开关
- 可靠性：超时秒数、重试次数
- 通用：状态、备注

设备和接入配置使用 `GisRelationSelector`，不允许手工输入关联 ID。设备类型、品牌、型号使用 GIS 字典。适配器编码使用自由文本输入并在保存时校验非空；后端发送时由注册表校验是否存在。

表单中的 JSON 字段使用多行文本框。前端只做空值和基础 JSON 格式提示，参数字段的 Schema 语义、必填字段和未知字段校验仍以发送前后端校验为准。

### 2. MQTT Topic 路由规则

后端新增标准 GIS CRUD 模块：

- Controller：`/gis/mqtt-topic-rule`
- Service：`IGisMqttTopicRuleService`、`GisMqttTopicRuleServiceImpl`
- Mapper：复用 `GisMqttTopicRuleMapper`
- 权限：`gis:mqttTopicRule:list/query/add/edit/remove`
- 状态接口：`PUT /gis/mqtt-topic-rule/status`

列表和表单维护规则名称、Topic 模板、消息类型、适配器编码、优先级、状态和备注。Topic 模板保留 `{deviceCode}`、`+`、末尾 `#` 等运行时 matcher 支持的原始格式，不在前端做 MQTT 主题语义改写。

消息类型和适配器编码均按后端运行时约定处理：消息类型使用自由字符串；适配器编码使用自由文本，不伪造适配器下拉选项。规则启用或禁用使用状态列 `ApiSwitch`。

### 3. 前端页面

新增前端目录：

- `src/api/gis/device-control-action/index.ts`
- `src/api/gis/device-control-action/model.d.ts`
- `src/views/gisControl/device-control-action/index.vue`
- `src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts`
- `src/api/gis/mqtt-topic-rule/index.ts`
- `src/api/gis/mqtt-topic-rule/model.d.ts`
- `src/views/gisControl/mqtt-topic-rule/index.vue`
- `src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts`

两个页面统一使用 `Phase3CrudPage`、`GisNativeSearchForm`、`GisNativeForm` 和 `VxeGrid`。列表操作只保留详情、编辑、删除；状态使用状态列开关。页面不导入地图模块，不回退旧 adapter。

### 4. 菜单与权限

在 GIS 三期设备管理目录下新增两个菜单节点和按钮权限。全量 SQL 和独立增量 SQL 均补齐，增量脚本使用幂等插入或更新方式，不覆盖用户已有菜单配置。

### 5. 数据流和错误处理

1. 用户在动作配置页保存配置。
2. 控制指令页输入设备和动作编码。
3. 控制服务按设备作用域解析启用动作。
4. 适配器注册表按 `adapterCode` 获取协议实现。
5. 未配置动作、未注册适配器、参数不符合 Schema 时拒绝发送并返回业务错误。
6. MQTT Topic 规则只进入入站 Topic matcher，不影响控制动作解析。

## 测试

后端新增或更新测试覆盖：

- 动作配置 CRUD 参数校验、作用域字段和状态修改权限。
- Topic 规则 CRUD 参数校验、Topic 模板保存和状态修改权限。
- SQL 菜单、按钮权限和表结构增量契约。

前端新增聚焦 Vitest 覆盖：

- 两个 API 模块的路由和方法。
- 动作配置表单字段、关系选择器、JSON 字段、状态列和权限码。
- Topic 规则表单字段、Topic 模板原样保存、状态列和权限码。
- 两个页面不使用旧 adapter、不导入地图代码。

最小验证命令：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=... -Dsurefire.failIfNoSpecifiedTests=false test
pnpm exec vitest run --dom <target-test-files>
pnpm exec prettier --check <changed-files>
pnpm exec eslint <changed-files>
git diff --check
```

全量前端 `typecheck` 继续按仓库既有基线执行，若被地图或工作流等非本次路径错误阻断，验收记录必须明确列出，不得归因于本次配置页面。

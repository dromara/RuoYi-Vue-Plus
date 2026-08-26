# GIS 设备动作配置适配器选择器设计

## 目标

设备控制动作配置的“适配器编码”目前是自由文本输入，用户需要改成类似企业、河道的关系选择器弹窗：列表展示适配器编码、适配器名称、适配器备注，可按名称（及编码）筛选，选择结果回填到 `adapterCode` 字段。

## 背景与问题

设备动作配置（`gis_device_control_action.adapter_code`）在保存时必填，发送时由 `GisControlCommandServiceImpl` 调用 `GisDeviceControlAdapterRegistry.getRequired(adapterCode)` 校验并路由。当前页面使用普通 `Input` 手输编码，存在以下问题：

1. 用户只能靠记忆填写适配器编码，填错或填了未注册编码时保存界面无法发现，发送阶段才报“控制适配器未注册”；
2. 可选项与编码说明没有入口，新适配器注册后配置人员无法感知；
3. MQTT 遥测解析另有 `GisMqttProtocolAdapter`/`GisMqttAdapterRegistry` 注册表（GENERIC_JSON/FBOX_JSON），与设备动作配置实际使用的控制适配器注册表（当前为 FBOX_JSON）不是同一个来源。若把遥测适配器编码暴露给动作配置选择，会选到发送时无法路由的编码，因此本接口以控制适配器注册表为数据源。

## 方案

### 1. 控制适配器元数据补充

`IGisDeviceControlAdapter` 增加默认方法：

- `default String name()`：适配器显示名称，默认回退为编码；
- `default String remark()`：适配器备注，默认空字符串。

`GisMqttDeviceControlAdapter`（FBOX_JSON）显式提供名称“FBOX JSON控制适配器”与中文备注。默认方法保证既有测试中的匿名适配器实现无需改动。

### 2. 注册表列表能力

`GisDeviceControlAdapterRegistry` 新增：

- `list(String name, String code)`：按名称/编码做去除首尾空白、大小写不敏感的模糊匹配，返回 `List<GisDeviceControlAdapterVo>`，保持注册顺序；
- `list()`：全量列表。

新增只读 VO `GisDeviceControlAdapterVo`（`code`/`name`/`remark`），不涉及数据库表。

### 3. 只读列表接口

新增 `GisDeviceControlAdapterController`：

```text
GET /gis/control-adapter/list?name=&code=
```

- 参数均可选，返回 `R<List<GisDeviceControlAdapterVo>>`；
- 权限沿用 `gis:deviceControlAction:list`（与设备动作配置页面同权限级），不新增菜单和权限码；
- 只读接口，不写日志、不设幂等限制。

### 4. 前端适配器选择器

新增 `src/views/gisControl/_shared/adapter-selector.vue`（`GisAdapterSelector`），交互参照 `GisRelationSelector`（企业/河道选择器）：

- 只读输入框展示“适配器名称 / 适配器编码”，带行内 × 清除；
- “选择”按钮打开弹窗，弹窗标题“选择适配器”；
- 弹窗内搜索区：适配器名称、适配器编码输入框 + 查询/重置；
- 列表列：适配器编码、适配器名称、适配器备注；
- 单选：表格带 checkbox（参照 `GisRelationSelector` 单选语义，只保留一个勾选项），点击行或勾选 checkbox 均可选中高亮，确定后回填编码并抛出所选行对象；
- 编辑回显：`value` 变化时按编码调用列表接口补齐名称显示。

组件注册进 `GisNativeForm` 组件映射，设备控制动作配置表单的 `adapterCode` 字段由 `Input` 改为 `GisAdapterSelector`，保持 `required` 校验。

前端 API 模块：

```text
src/api/gis/control-adapter/model.d.ts
src/api/gis/control-adapter/index.ts
```

提供 `controlAdapterList(params?)` 与 `GisDeviceControlAdapterVo`/`GisDeviceControlAdapterQuery` 类型。

### 5. MQTT Topic 路由规则同步接入

MQTT Topic 路由规则的 `adapterCode` 在运行时由 `GisMqttAdapterRegistry`（`GisMqttProtocolAdapter`，GENERIC_JSON/FBOX_JSON）校验，用于遥测/回执解析，与控制适配器不是同一注册表。因此：

- `GisMqttProtocolAdapter` 同样补充 `name()`/`remark()` 默认方法，两个生产适配器显式提供元数据；
- `GisMqttAdapterRegistry` 新增 `list(String name, String code)`/`list()`，按名称/编码模糊过滤；
- 新增只读接口 `GET /gis/mqtt-adapter/list`，权限沿用 `gis:mqttTopicRule:list`；
- `GisAdapterSelector` 增加 `source` 属性（`control` 默认 / `mqtt`），内部切换 `controlAdapterList` 与 `mqttAdapterList` 两个数据源；
- MQTT Topic 路由规则表单的 `adapterCode` 字段改用 `GisAdapterSelector` 并传 `source: 'mqtt'`。

## 非目标

- 不新增数据库表、字段、菜单、权限码或 SQL；
- 不做多选，适配器编码单值语义不变；
- 列表/搜索页的适配器编码查询框保持文本筛选，仅表单配置改为弹窗选择。

## 测试

- 后端：`GisDeviceControlAdapterRegistryTest` 扩展元数据列表与名称/编码过滤用例；新增 `GisDeviceControlAdapterControllerPolicyTest` 校验路由、权限、只读与返回类型；
- 前端：新增 `adapter-selector.test.ts` 源码契约测试（列、搜索、回显、清除、注册）；更新 `device-control-action-schema.test.ts` 断言 `adapterCode` 使用 `GisAdapterSelector`；
- 验证命令：JDK 25 聚焦 Maven 测试、`pnpm exec vitest run --dom` 聚焦文件、修改路径 ESLint、GIS 路径 typecheck 过滤、双仓库 `git diff --check`。

## 验收

设备控制动作配置与 MQTT Topic 路由规则的新增/编辑弹窗中，“适配器编码”不再是自由文本框，点击选择按钮弹出适配器列表，可按名称筛选，选择后回填编码；动作配置只展示控制适配器（当前 FBOX_JSON），Topic 路由只展示遥测解析适配器（GENERIC_JSON/FBOX_JSON），都不会出现本页无法路由的编码。

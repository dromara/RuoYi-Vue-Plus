# GIS 设备动作配置适配器选择器实施计划

> **For agentic workers:** 本计划已按仓库 TDD/契约测试约定实施完成，任务清单使用 ✅/❌ 标注。

**Goal:** 设备控制动作配置与 MQTT Topic 路由规则的适配器编码由自由文本改为选择器弹窗，列表展示适配器编码、名称、备注，可按名称筛选；新增控制适配器与 MQTT 协议适配器两个只读列表接口。

**Architecture:** 控制适配器与 MQTT 协议适配器 SPI 均补充名称/备注元数据，注册表提供带过滤的列表方法；新增 `GET /gis/control-adapter/list` 与 `GET /gis/mqtt-adapter/list`；前端新增 `GisAdapterSelector` 组件（支持 `source: control|mqtt` 切换数据源）并注册进 `GisNativeForm`，设备动作配置与 MQTT Topic 路由表单接入。

**Tech Stack:** Java 25、Spring Boot、JUnit 5/Mockito；前端 `nanda-gis-web`：Vue 3 + Vite + antdv-next + Vitest。

## Global Constraints

- 数据源必须为设备动作配置实际使用的控制适配器注册表（`GisDeviceControlAdapterRegistry`），不能暴露遥测解析用的 `GisMqttProtocolAdapter` 编码，避免选到发送时无法路由的适配器。
- MQTT Topic 路由规则的适配器必须走遥测解析用的 `GisMqttAdapterRegistry`（`GisMqttProtocolAdapter`），两个页面各用各的数据源。
- 不新增数据库表、字段、菜单、权限码或 SQL；接口权限沿用 `gis:deviceControlAction:list`。
- 前端遵循仓库原生表单/VXE 约定，选择器参照 `GisRelationSelector`（企业/河道）交互，不恢复旧 adapter 封装。
- Git 提交信息使用中文，Conventional Commits 格式。
- 设计文档：[2026-08-26-gis-mqtt-adapter-selector-design.md](../specs/2026-08-26-gis-mqtt-adapter-selector-design.md)

---

### Task 1: 控制适配器元数据与注册表列表

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/IGisDeviceControlAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/mqtt/GisMqttDeviceControlAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/GisDeviceControlAdapterRegistry.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceControlAdapterVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/adapter/GisDeviceControlAdapterRegistryTest.java`

- [x] **Step 1:** `IGisDeviceControlAdapter` 增加 `name()`/`remark()` 默认方法（中文 JavaDoc），生产适配器 FBOX_JSON 显式提供名称与备注。
- [x] **Step 2:** 新增只读 VO `GisDeviceControlAdapterVo`（`code`/`name`/`remark`）。
- [x] **Step 3:** 注册表新增 `list(String name, String code)` 与 `list()`，名称/编码大小写不敏感模糊过滤，保持注册顺序。
- [x] **Step 4:** 扩展注册表测试：元数据顺序、按名称/编码过滤、空结果。

### Task 2: 只读列表接口与契约测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceControlAdapterController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDeviceControlAdapterControllerPolicyTest.java`

- [x] **Step 1:** 新增 `GET /gis/control-adapter/list`，可选 `name`/`code` 参数，权限 `gis:deviceControlAction:list`，返回 `R<List<GisDeviceControlAdapterVo>>`。
- [x] **Step 2:** 新增反射契约测试，校验路由、GET 只读、权限码、返回类型与可选参数。

### Task 3: 前端 API 与适配器选择器组件

**Files:**
- Create: `nanda-gis-web/src/api/gis/control-adapter/model.d.ts`
- Create: `nanda-gis-web/src/api/gis/control-adapter/index.ts`
- Create: `nanda-gis-web/src/views/gisControl/_shared/adapter-selector.vue`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/native-form.ts`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/native-form.vue`

- [x] **Step 1:** 新增 `controlAdapterList(params?)` API 与类型。
- [x] **Step 2:** 新增 `GisAdapterSelector`：只读输入 + 选择弹窗 + 名称/编码搜索 + 编码/名称/备注列 + 编辑回显 + 行内清除。
- [x] **Step 3:** 注册到 `GisNativeForm` 组件映射。

### Task 4: 设备动作配置表单接入与前端测试

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/device-control-action/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts`
- Create: `nanda-gis-web/src/views/gisControl/_shared/__tests__/adapter-selector.test.ts`

- [x] **Step 1:** `adapterCode` 表单字段由 `Input` 改为 `GisAdapterSelector`，保留必填校验。
- [x] **Step 2:** 新增适配器选择器源码契约测试，更新设备动作配置 schema 测试。

### Task 5: 验证与文档

- [x] **Step 1:** 运行 JDK 25 后端聚焦测试（注册表 5 个、控制器契约 1 个、MQTT 控制适配器回归 5 个）。
- [x] **Step 2:** 运行前端聚焦 Vitest（共享与设备动作配置 12 个 + 共享目录全量 32 个），修改路径 ESLint 通过，GIS 路径 typecheck 过滤无新增诊断。
- [x] **Step 3:** 双仓库 `git diff --check` 通过。
- [x] **Step 4:** 更新设计文档、本计划、`GIS-DESIGN-CHANGES.md`（GIS-CHANGE-0174）、三期台账与技能进度。

### Task 6: MQTT Topic 路由适配器选择器

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GisMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GisMqttAdapterRegistry.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMqttAdapterVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMqttAdapterController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/GisMqttAdapterRegistryTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttAdapterControllerPolicyTest.java`
- Create: `nanda-gis-web/src/api/gis/mqtt-adapter/model.d.ts`、`index.ts`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/adapter-selector.vue`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/__tests__/adapter-selector.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts`

- [x] **Step 1:** `GisMqttProtocolAdapter` 补充 `name()`/`remark()` 默认方法，两个生产适配器显式提供元数据。
- [x] **Step 2:** `GisMqttAdapterRegistry` 新增 `list(String name, String code)`/`list()`，新增 `GisMqttAdapterVo` 与 `GET /gis/mqtt-adapter/list`（权限 `gis:mqttTopicRule:list`）。
- [x] **Step 3:** 修复两个注册表用 `Map.copyOf` 导致列表顺序不稳定的问题，改为不可变 `LinkedHashMap` 保持注册顺序。
- [x] **Step 4:** 前端新增 `mqtt-adapter` API，`GisAdapterSelector` 增加 `source: control|mqtt` 数据源切换，MQTT Topic 路由表单 `adapterCode` 改用选择器并传 `source: 'mqtt'`。
- [x] **Step 5:** 后端聚焦测试 28 个、前端聚焦 38 个通过，ESLint 与 GIS 路径 typecheck 过滤无新增诊断，双仓库 `git diff --check` 通过；更新 `GIS-DESIGN-CHANGES.md`（GIS-CHANGE-0175）、三期台账与技能进度。

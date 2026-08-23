# GIS设备协议配置管理页面实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐设备控制动作配置和 MQTT Topic 路由规则的后端 CRUD、菜单权限、增量 SQL、前端 API 与管理页面。

**Architecture:** 两个配置模块保持独立：`gis_device_control_action` 驱动出站控制动作解析，`gis_mqtt_topic_rule` 只驱动 MQTT 入站 Topic 路由。后端沿用 GIS 标准单表 CRUD，前端沿用 `Phase3CrudPage`；旧 `gis_mqtt_command_mapping` 不新增管理入口。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Vue 3、TypeScript、antdv-next、VXE Table、Vitest、MySQL 增量 SQL。

## Global Constraints

- 动作编码全部来自设备或协议配置，不恢复平台标准动作枚举或字典。
- GIS Java 类、字段和公共方法使用中文 JavaDoc，并标注 `@author Liu Hao`。
- GIS 表使用 `gis_` 前缀，表和字段 SQL 注释使用中文。
- HTTP/HJ212 真实主动控制适配器不在本计划实现，未注册适配器继续 fail-closed。
- `gis_mqtt_command_mapping` 不新增页面，不重新进入控制发送主链路。
- 前端不导入地图、大屏或旧 adapter，使用 GIS 原生表单与 VXE Grid。
- 后端和前端均按 TDD 先写失败测试，再写生产代码。

---

### Task 1: 建立后端配置 CRUD 契约测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceProtocolConfigServiceTest.java`

**Interfaces:**
- Consumes: 现有 `GisDeviceControlActionBo`、`GisMqttTopicRuleBo` 和两个 Mapper。
- Produces: 控制器路由、权限、Service 校验和 SQL 菜单契约，后续任务必须使这些测试通过。

- [ ] **Step 1: 写控制器失败测试**

在 `configurationControllersExposeExpectedRoutesAndPermissions()` 增加：

```java
assertController(GisDeviceControlActionController.class, GisDeviceControlActionBo.class,
    "/gis/device-control-action", "gis:deviceControlAction:list");
assertController(GisMqttTopicRuleController.class, GisMqttTopicRuleBo.class,
    "/gis/mqtt-topic-rule", "gis:mqttTopicRule:list");
```

并反射断言两个控制器的 `changeStatus` 使用 `PUT /status`，权限分别是 `gis:deviceControlAction:edit` 和 `gis:mqttTopicRule:edit`。

- [ ] **Step 2: 写 Service 失败测试**

新增 `GisDeviceProtocolConfigServiceTest`，覆盖：

```java
@Test
void actionConfigurationRequiresCodeNameAdapterAndRequestTemplate() { }

@Test
void actionConfigurationAppliesDefaultsAndPersistsOpaqueActionCode() { }

@Test
void mqttTopicRuleRejectsInvalidWildcardPlacement() { }

@Test
void mqttTopicRulePersistsValidDeviceCodeTemplate() { }
```

Mockito 只模拟 Mapper 持久化，断言真实 Service 对实体的校验、默认值和 Topic matcher 语义。

- [ ] **Step 3: 写 SQL 失败测试**

在 `GisPhase3SqlPolicyTest` 断言全量 SQL 和新增量 SQL包含：

```text
gisControl/device-control-action/index
gis:deviceControlAction:list
gisControl/mqtt-topic-rule/index
gis:mqttTopicRule:list
2026-08-23-gis-device-protocol-config-pages.sql
```

同时断言新增页面 SQL 不包含 `gis:mqttCommandMapping:list`。

- [ ] **Step 4: 运行测试并确认预期失败**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest,GisDeviceProtocolConfigServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 编译失败，提示两个 Controller、两个 Service 实现和增量 SQL 尚不存在。

---

### Task 2: 实现设备控制动作配置后端 CRUD

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceControlActionBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceControlActionVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceControlActionMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceControlActionService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceControlActionController.java`

**Interfaces:**
- Consumes: `GisDeviceControlActionBo`、`PageQuery`、`GisDeviceControlActionMapper`。
- Produces: `queryById`、`queryPageList`、`queryList`、`insertByBo`、`updateByBo`、`updateStatus`、`deleteWithValidByIds`。

- [ ] **Step 1: 补齐 BO 校验与查询字段**

保留不透明 `actionCode`，对新增和编辑增加：

```java
@NotBlank(message = "控制动作编码不能为空", groups = {AddGroup.class, EditGroup.class})
private String actionCode;

@NotBlank(message = "控制动作名称不能为空", groups = {AddGroup.class, EditGroup.class})
private String actionName;

@NotBlank(message = "协议适配器编码不能为空", groups = {AddGroup.class, EditGroup.class})
private String adapterCode;

@NotBlank(message = "请求载荷模板不能为空", groups = {AddGroup.class, EditGroup.class})
private String requestTemplate;
```

- [ ] **Step 2: 实现标准 Service 接口与查询**

`buildQueryWrapper` 支持 `actionCode/actionName/adapterCode/deviceType/deviceId/accessConfigId/deviceBrand/deviceModel/status`，排序使用 `priority DESC, actionConfigId ASC`。

- [ ] **Step 3: 实现保存校验和默认值**

`validEntityBeforeSave` 必须：

```java
if (entity.getPriority() == null) entity.setPriority(0);
if (entity.getTimeoutSeconds() != null && entity.getTimeoutSeconds() <= 0) {
    throw new ServiceException("超时时间必须大于0");
}
if (entity.getRetryCount() != null && entity.getRetryCount() < 0) {
    throw new ServiceException("重试次数不能小于0");
}
if (StringUtils.isBlank(entity.getStateConfirmationRequired())) entity.setStateConfirmationRequired("1");
if (StringUtils.isBlank(entity.getStatus())) entity.setStatus("0");
GisValidationSupport.validStatus(entity.getStateConfirmationRequired());
GisValidationSupport.validStatus(entity.getStatus());
```

`parameterSchema/requestMeta/replyRule` 非空时使用 `JsonMapper.readTree` 校验合法 JSON；`requestTemplate` 保持文本模板，不强制 JSON。

- [ ] **Step 4: 实现 Controller**

提供 `GET /list`、`GET /{actionConfigId}`、`POST`、`PUT`、`PUT /status`、`DELETE /{actionConfigIds}`，权限前缀统一为 `gis:deviceControlAction`。

- [ ] **Step 5: 运行动作配置测试**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceProtocolConfigServiceTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 动作配置相关测试通过，Topic 规则测试仍因实现缺失失败。

---

### Task 3: 实现 MQTT Topic 路由规则后端 CRUD

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqttTopicRule.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMqttTopicRuleBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMqttTopicRuleVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqttTopicRuleMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMqttTopicRuleService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMqttTopicRuleServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMqttTopicRuleController.java`

**Interfaces:**
- Consumes: `GisMqttTopicRuleBo`、`PageQuery`、`GisMqttTopicMatcher.Rule`。
- Produces: Topic 规则标准 CRUD 和状态修改接口，运行时 `selectEnabledRules()` 保持兼容。

- [ ] **Step 1: 规范 BO/VO 注释与校验**

将压缩单行 JavaDoc 改为项目标准格式，新增 `remark` 字段，并为 `ruleName/topicTemplate/messageType/adapterCode` 增加 Add/Edit 分组 `@NotBlank`。

- [ ] **Step 2: 实现 Service 和查询**

查询字段支持 `ruleName/topicTemplate/messageType/adapterCode/status`，排序使用 `priority ASC, ruleId ASC`。

- [ ] **Step 3: 复用 Topic matcher 做保存校验**

保存前执行：

```java
new GisMqttTopicMatcher(List.of(new GisMqttTopicMatcher.Rule(
    entity.getTopicTemplate(), entity.getMessageType(), entity.getAdapterCode())));
```

捕获 `IllegalArgumentException` 后转换为 `ServiceException`，默认 `priority=100`、`status="0"`。

- [ ] **Step 4: 实现 Controller**

提供 `GET /list`、`GET /{ruleId}`、`POST`、`PUT`、`PUT /status`、`DELETE /{ruleIds}`，权限前缀统一为 `gis:mqttTopicRule`。

- [ ] **Step 5: 运行后端 CRUD 测试**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceProtocolConfigServiceTest,GisPhase3ControllerPolicyTest,GisMqttTopicMatcherTest,GisMqttRouteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 两个 CRUD 模块和 MQTT 运行时回归测试全部通过。

---

### Task 4: 补齐全量 SQL、增量 SQL、菜单和权限

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql`
- Create: `script/sql/update/2026-08-23-gis-device-protocol-config-pages.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**Interfaces:**
- Consumes: 设备管理父菜单 `1762500000000000300`。
- Produces: 两个菜单节点、十个按钮权限和 `gis_mqtt_topic_rule.remark` 字段迁移。

- [ ] **Step 1: 扩展 Topic 规则表**

全量 SQL 和 MQTT 建表增量增加：

```sql
remark varchar(500) null comment '备注'
```

- [ ] **Step 2: 新增菜单和按钮权限**

使用未占用的固定 ID 新增：

```text
设备控制动作配置 -> gisControl/device-control-action/index
MQTT Topic路由 -> gisControl/mqtt-topic-rule/index
```

各自包含 `query/add/edit/remove` 四个按钮权限，菜单自身使用 `list` 权限。

- [ ] **Step 3: 编写幂等增量 SQL**

`2026-08-23-gis-device-protocol-config-pages.sql` 逐列检查 `information_schema.columns` 后增加 `remark`，菜单使用 `insert ... on duplicate key update`，不删除现有菜单。

- [ ] **Step 4: 运行 SQL 策略测试**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisMqttSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: SQL 表字段、菜单路径、权限和旧映射排除契约通过。

---

### Task 5: 实现两个前端配置模块

**Files:**
- Create: `../nanda-gis-web/src/api/gis/device-control-action/index.ts`
- Create: `../nanda-gis-web/src/api/gis/device-control-action/model.d.ts`
- Create: `../nanda-gis-web/src/views/gisControl/device-control-action/index.vue`
- Create: `../nanda-gis-web/src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts`
- Create: `../nanda-gis-web/src/api/gis/mqtt-topic-rule/index.ts`
- Create: `../nanda-gis-web/src/api/gis/mqtt-topic-rule/model.d.ts`
- Create: `../nanda-gis-web/src/views/gisControl/mqtt-topic-rule/index.vue`
- Create: `../nanda-gis-web/src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`

**Interfaces:**
- Consumes: `/gis/device-control-action`、`/gis/mqtt-topic-rule` 和现有 `Phase3CrudPage`。
- Produces: 两个后台 CRUD 页面和状态修改调用。

- [ ] **Step 1: 写前端失败测试**

动作页面测试断言 `actionCode/actionName/deviceId/accessConfigId/deviceType/deviceBrand/deviceModel/adapterCode/parameterSchema/endpointTemplate/requestMeta/requestTemplate/replyRule/timeoutSeconds/retryCount/stateConfirmationRequired/status` 字段存在，设备和接入配置使用 `GisRelationSelector`。

Topic 页面测试断言 `ruleName/topicTemplate/messageType/adapterCode/priority/status/remark` 字段存在，API 根路径正确，页面没有 `mqttCommandMapping`。

- [ ] **Step 2: 运行前端测试并确认失败**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts
```

Expected: 文件或 API 模块不存在导致失败。

- [ ] **Step 3: 实现 API 和类型模型**

每个 API 模块提供 `list/info/add/update/remove/changeStatus`。`changeStatus` 只提交主键与 `status` 到 `${Api.root}/status`。

- [ ] **Step 4: 实现动作配置页面**

使用 `Phase3CrudPage`；查询栏提供动作编码、动作名称、适配器、设备类型和状态；表单按作用域、动作、请求、回执和可靠性字段组织，多行 JSON/模板字段使用跨两列 `Textarea`。

- [ ] **Step 5: 实现 Topic 路由页面**

使用 `Phase3CrudPage`；查询栏提供规则名称、Topic、消息类型、适配器和状态；状态列使用 `ApiSwitch`。

- [ ] **Step 6: 更新 Phase3 契约并运行测试**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
```

Expected: 两个新模块和 Phase3 页面契约全部通过。

---

### Task 6: 复盘、全量验证和提交

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Task 1-5 完成的后端、SQL 和前端功能。
- Produces: 可追溯的验收证据和两个仓库的独立提交。

- [ ] **Step 1: 运行后端聚焦和全量测试**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceProtocolConfigServiceTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest,GisMqttSqlPolicyTest,GisMqttTopicMatcherTest,GisMqttRouteServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

- [ ] **Step 2: 运行前端验证**

```bash
pnpm exec vitest run --dom src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
pnpm exec prettier --check <本次前端修改文件>
pnpm exec eslint <本次前端修改文件>
pnpm typecheck
```

若全量 typecheck 仍只有既有地图、工作流等非本次错误，记录具体事实，并对本次路径确认无新增诊断。

- [ ] **Step 3: 运行双仓库静态检查**

```bash
git diff --check
git -C ../nanda-gis-web diff --check
rg -n "GIS_CONTROL_COMMAND_TYPE|gisControlCommandTypeOptions" ../nanda-gis-web/src/views/gisControl ../nanda-gis-web/src/api/gis
rg -n "mqttCommandMapping" ../nanda-gis-web/src/views/gisControl/device-control-action ../nanda-gis-web/src/views/gisControl/mqtt-topic-rule
```

- [ ] **Step 4: 更新复盘与台账**

按“现象 → 根因 → 解决方案 → 相关文件”追加配置页面缺口复盘，将 `GIS-CHANGE-0150` 和三期任务状态改为已完成，更新 GIS skill 当前进度。

- [ ] **Step 5: 分仓库提交**

后端提交：

```bash
git commit -m "feat(gis): 补齐设备协议配置管理"
```

前端提交：

```bash
git commit -m "feat(gis): 增加设备协议配置页面"
```

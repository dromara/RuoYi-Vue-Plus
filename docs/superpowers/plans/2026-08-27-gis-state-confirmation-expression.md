# GIS 设备状态确认指标表达式配置实施计划

**Goal:** 把设备动作状态确认规则开放为页面可配置的指标表达式，后台用设备最新指标执行表达式推进动作终态。

**Architecture:** `gis_device_control_action` 新增 `state_confirmation_rule`（JSON 表达式），发送时快照到 `gis_control_command_outbox`；新增 `GisStateConfirmationRuleEvaluator` 执行规则，`MetricExpressionStateConfirmationAdapter`（`METRIC_EXPRESSION_CONFIRM`）读取 Outbox 快照规则判定；遥测入库链路、注册表、前端适配器选择器全部复用现有机制。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、Jackson `JsonMapper`、JUnit 5/Mockito、Vue 3、TypeScript、antdv-next、VXE Table、Vitest、MySQL。

## Global Constraints

- 项目使用 JDK 25；后端 Maven 测试必须使用 JDK 25。
- 所有新增 Java 类带 `@author Liu Hao`，公共字段和方法补 JavaDoc，枚举性质字段使用枚举类。
- GIS 设计变更记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`。
- 新增 SQL 写入 `script/sql/gis.sql` 和 `script/sql/update/2026-08-27-gis-state-confirmation-expression.sql`，不修改 `ry_vue.sql`。
- 不自动向真实设备发送控制指令；测试只使用 mock、适配器单元测试和数据库契约静态检查。
- 规则 JSON 格式与判定语义见设计文档 `docs/superpowers/specs/2026-08-27-gis-state-confirmation-expression-design.md`。

## 文件结构

| 文件 | 职责 |
|---|---|
| `script/sql/gis.sql` | 全量动作配置与 Outbox 新字段 |
| `script/sql/update/2026-08-27-gis-state-confirmation-expression.sql` | 幂等增量迁移 |
| `GisDeviceControlAction*`（Entity/BO/VO） | 动作配置规则字段 |
| `GisControlCommandOutbox` | 规则快照字段 |
| `GisStateConfirmationContext` | 上下文携带规则快照 |
| `GisControlCommandServiceImpl` | 发送/执行时快照规则 |
| `GisDeviceStateConfirmationService` | 把 Outbox 规则传入上下文 |
| `GisStateConfirmationRuleEvaluator`（新增） | 表达式规则解析与执行 |
| `MetricExpressionStateConfirmationAdapter`（新增） | `METRIC_EXPRESSION_CONFIRM` 适配器 |
| `GisDeviceControlActionServiceImpl` | 保存校验表达式规则 |
| `nanda-gis-web` 动作配置页面与 API 模型 | 规则字段编辑与展示 |

---

### Task 1: 建立 SQL 与领域契约

**Files:**
- Create: `script/sql/update/2026-08-27-gis-state-confirmation-expression.sql`
- Modify: `script/sql/gis.sql`
- Modify: `GisDeviceControlAction`、`GisDeviceControlActionBo`、`GisDeviceControlActionVo`
- Modify: `GisControlCommandOutbox`
- Test: `GisMqttSqlPolicyTest`

- [x] **Step 1:** 在 SQL 契约测试中先写失败断言（全量/增量 SQL 含 `state_confirmation_rule` 与中文注释）
- [x] **Step 2:** 运行聚焦测试确认契约失败
- [x] **Step 3:** 增量 SQL（`information_schema.columns` 幂等）与全量 SQL 增加两处字段；Entity/BO/VO/Outbox 增加 Java 字段与 JavaDoc
- [x] **Step 4:** 重跑聚焦测试与 `git diff --check`

### Task 2: 规则执行器与表达式适配器

**Files:**
- Create: `GisStateConfirmationRuleEvaluator`
- Create: `MetricExpressionStateConfirmationAdapter`
- Modify: `GisStateConfirmationContext`
- Test: `GisStateConfirmationRuleEvaluatorTest`、`MetricExpressionStateConfirmationAdapterTest`
- Test: `FboxStateConfirmationAdapterTest`（适配上下文新字段）

- [x] **Step 1:** 编写执行器与适配器测试（操作符矩阵、AND/OR、PENDING、REJECTED）
- [x] **Step 2:** 实现执行器与适配器；上下文新增 `confirmationRule`；更新 FBOX 测试构造
- [x] **Step 3:** 运行 `control/state` 聚焦测试

### Task 3: 快照传递与保存校验

**Files:**
- Modify: `GisControlCommandServiceImpl`（send/execute 快照规则）
- Modify: `GisDeviceStateConfirmationService`（evaluate 传规则）
- Modify: `GisDeviceControlActionServiceImpl`（保存校验）
- Test: `GisDeviceControlActionServiceTest`、`GisDeviceStateConfirmationServiceTest`、`GisControlCommandServiceExecuteTest`

- [x] **Step 1:** 更新服务测试断言（快照写入、校验拒绝/放行）
- [x] **Step 2:** 实现快照传递与保存校验
- [x] **Step 3:** 运行聚焦测试

### Task 4: 前端规则字段

**Files (nanda-gis-web):**
- Modify: `src/api/gis/device-control-action/model.d.ts`
- Modify: `src/views/gisControl/device-control-action/index.vue`
- Test: `src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts`

- [x] **Step 1:** 更新 schema 测试（新字段、联动显示断言）
- [x] **Step 2:** 模型加字段；表单加"状态确认规则(JSON)"（适配器为表达式时显示）；列表/详情展示
- [x] **Step 3:** 运行 `pnpm test:unit -- device-control-action` 与 GIS 路径 typecheck

### Task 5: 回归验证与收尾

- [x] **Step 1:** 后端 `ruoyi-gis` 聚焦测试全绿（JDK 25）
- [x] **Step 2:** 双仓库 `git diff --check`
- [x] **Step 3:** 更新 `GIS-DESIGN-CHANGES.md` 变更记录与技能"当前进度"（复盘）

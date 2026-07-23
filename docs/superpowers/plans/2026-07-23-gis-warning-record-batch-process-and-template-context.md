# GIS预警记录批量处置与模板变量修复实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 预警记录支持一次提交多条记录的统一批量处置，并修复指标预警内容模板中设备、业务对象和企业变量为空的问题。

**Architecture:** 后端新增一个 `POST /gis/warning-record/batch-process` 接口，使用请求体传批量 ID 和动作，Service 复用现有状态流转私有方法并用事务保证整批一致。模板变量在监测写入链路补齐上下文，评估服务只消费完整 history VO。前端在现有预警记录页开启表格多选，增加批量处置弹窗并只调用统一批量 API。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、Vue 3、TypeScript、antdv-next、VXE Grid、Vitest、pnpm。

## Global Constraints

- GIS 后端变更在 `ruoyi-modules/ruoyi-gis` 中完成。
- GIS 前端变更在同级 `nanda-gis-web` 仓库中完成。
- Java 类注释添加 `@author Liu Hao`，新增字段和方法保持 JavaDoc。
- 不修改 `gis_warning_record` 和 `gis_warning_process_record` 表结构。
- 不修改真实 GIS 一张图、Mars3D/Cesium 或地图组件。
- 批量处置一批中任一记录校验失败时整体回滚。
- 前端批量处置只调用统一批量接口，不循环调用单条接口。
- 前端聚焦测试使用 `pnpm exec vitest run --dom <test-file>`。

---

## File Structure

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningBatchProcessBo.java`：新增批量处置请求 BO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDataHistoryVo.java`：新增 `targetCode/targetName` 响应上下文字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisWarningRecordController.java`：新增统一批量处置接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisWarningRecordService.java`：新增批量处置接口方法。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRecordServiceImpl.java`：实现批量状态流转。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：监测写入触发评估前补齐 history VO 上下文。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`：指标预警模板变量读取补齐后的 history VO。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`：增加批量处置和模板变量回归测试。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/model.d.ts`：新增批量处置请求类型。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/index.ts`：新增批量处置 API。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/index.vue`：开启多选、增加批量处置弹窗。
- `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`：增加批量处置前端契约测试。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase3/README.md`、`.codex/skills/gis/SKILL.md`：收口设计变更、阶段台账和开发复盘。

### Task 1: 后端批量处置接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningBatchProcessBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisWarningRecordController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisWarningRecordService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRecordServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`

**Interfaces:**
- Consumes: `GisWarningRecordMapper.selectById(Long)`、`GisWarningRecordMapper.updateById(GisWarningRecord)`、`GisWarningProcessRecordMapper.insert(GisWarningProcessRecord)`。
- Produces: `Boolean batchProcess(GisWarningBatchProcessBo bo)` and `POST /gis/warning-record/batch-process`。

- [x] **Step 1: Write failing batch process tests**

Add tests that call `warningRecordService.batchProcess(bo)` with two IDs and `processAction=PROCESS`, asserting two updates and two process records. Add a second test with an unsupported transition and assert `ServiceException` with `预警状态不允许执行该操作`.

- [x] **Step 2: Run tests to verify failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisWarningBatchProcessBo` and `batchProcess` do not exist.

- [x] **Step 3: Implement BO, service and controller**

Create `GisWarningBatchProcessBo` with `warningIds/processAction/processContent/attachmentIds`. Add service interface method, implement validation and action dispatch in `GisWarningRecordServiceImpl`, and add controller route using existing permission/log/repeat-submit style.

- [x] **Step 4: Run tests to verify pass**

Run the same Maven command. Expected: PASS.

### Task 2: 指标预警模板变量上下文补齐

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDataHistoryVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMonitorTargetContext target` resolved in `GisMonitorDataWriteServiceImpl.write(...)`。
- Produces: `GisMonitorDataHistoryVo.device/enterprise/targetCode/targetName` for `GisWarningEvaluateServiceImpl.warningVariables(...)`。

- [x] **Step 1: Write failing template context test**

Add a test that builds `GisMonitorDataHistoryVo` with `device.deviceName=水质监测仪`、`device.deviceCode=DEV-001`、`targetName=一号排口`、`targetCode=OUT-001`、`enterprise.enterpriseName=南大企业` and asserts generated `warningContent` contains all values.

- [x] **Step 2: Run tests to verify failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `targetName/targetCode` are not present on the VO or are rendered as empty.

- [x] **Step 3: Implement context propagation**

Add `targetCode/targetName` fields to history VO. In monitor data write service, after converting history entity to VO, set `device` and target context values. In warning evaluator, read `history.getTargetName()` and `history.getTargetCode()` instead of hardcoded blanks.

- [x] **Step 4: Run tests to verify pass**

Run the same Maven command. Expected: PASS.

### Task 3: 前端批量处置入口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-record/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/index.vue`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`

**Interfaces:**
- Consumes: `POST /gis/warning-record/batch-process`。
- Produces: `warningRecordBatchProcess(data: GisWarningRecordBatchProcessForm)` and a toolbar batch modal on warning record page.

- [x] **Step 1: Write failing frontend contract test**

Update schema test to assert `warningRecordBatchProcess` exists, `GisWarningRecordBatchProcessForm` contains `warningIds` and `processAction`, the page imports the batch API, enables checkbox selection, and contains `批量处置`.

- [x] **Step 2: Run frontend test to verify failure**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts
```

Expected: FAIL because batch API and page behavior do not exist.

- [x] **Step 3: Implement API and page**

Add the batch request type and API wrapper. In the warning record page, track selected rows, show a batch process modal with action select and content textarea, submit selected IDs once, then reload and clear selection.

- [x] **Step 4: Run frontend test to verify pass**

Run the same Vitest command. Expected: PASS.

### Task 4: 文档收口与验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Completed backend and frontend behavior.
- Produces: Updated GIS design change log, phase 3 README status, and known progress/pitfall notes.

- [x] **Step 1: Update design change log and phase README**

Add a 2026-07-23 entry describing batch warning process and template context fix. Mark implementation status as completed after verification.

- [x] **Step 2: Update GIS skill progress and pitfalls**

Append a concise progress note and a pitfall entry for template context propagation.

- [x] **Step 3: Run final verification**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
pnpm exec vitest run --dom src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts
git diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: backend and frontend target tests PASS; both diff checks produce no output.

# GIS 管网与节点检测信息实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为管网和管网节点新增唯一可修改的检测记录，并让检测图片、报告、视频按检测记录 ID 查询和查看。

**Architecture:** 新增统一 `gis_inspection_record` 业务表，以 `biz_type + biz_id` 关联管网或节点并用唯一索引保证一对一。后端按 GIS 标准 CRUD 分层提供查询、新增、修改、删除和附件业务解析；前端在管网/节点详情弹窗增加检测信息页签，复用通用附件面板。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、RuoYi-Plus、MySQL GIS SQL、Vue 3、TypeScript、Antdv Next、VXE/Vitest。

## Global Constraints

- GIS 表名必须使用 `gis_` 前缀，SQL 写入 `script/sql/gis.sql`，增量 SQL 写入 `script/sql/update/`。
- Java 类、属性、方法补充中文 JavaDoc，生产类使用 `@author Liu Hao`；日期时间使用 `LocalDateTime`。
- GIS 不得直接依赖 `ruoyi-system`，跨模块能力沿用已有 API 契约。
- 前端使用 `nanda-gis-web` 的 Vue 3 + antdv-next 原生表单/表格模式，不使用旧 adapter。
- 多选字段保存稳定编码逗号集合；节点字段与管网字段按 `biz_type` 隔离校验。
- 同一 `biz_type + biz_id` 只能有一条检测记录；附件业务标识必须是 `inspection_id`。

## 文件边界

- 后端新增 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisInspectionRecord.java` 及其 `bo`、`vo`、`mapper`、`service`、`service.impl`、`controller` 文件。
- 后端修改附件业务类型枚举、附件业务解析器和必要的 GIS 删除服务。
- SQL 修改 `script/sql/gis.sql`，新增 `script/sql/update/2026-08-20-gis-inspection-record.sql`。
- 前端新增 `../nanda-gis-web/src/api/gis/inspection-record/index.ts`、`model.d.ts`，以及共享检测信息页签/弹窗组件；修改管网和节点详情弹窗及其测试。
- 文档维护设计规格、二期台账、全局设计变更和实施验收记录。

### Task 1: SQL、枚举和基础领域模型

**Files:**
- Create: `script/sql/update/2026-08-20-gis-inspection-record.sql`
- Modify: `script/sql/gis.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisInspectionBizTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisInspectionNodeDefectTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisInspectionRecord.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisInspectionRecordBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisInspectionRecordVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisInspectionRecordMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisInspectionRecordSqlPolicyTest.java`

**Interfaces:**
- Produces entity table mapping and enum codes `PIPELINE`, `PIPELINE_NODE`, `LEAK`, `DETACH` for service/controller tasks.
- The table must contain `inspection_id`, `biz_type`, `biz_id`, node fields, pipeline structural/functional fields, unit/time/remark and standard audit fields; unique key is `(biz_type,biz_id)`.

- [ ] **Step 1: Write SQL policy tests** asserting table name, required columns, unique index, three attachment dictionary values, inspection-record business type, and idempotent upgrade SQL.
- [ ] **Step 2: Run the focused test and verify it fails** with missing table/enum contracts.
- [ ] **Step 3: Add full and incremental SQL plus Java enums/entity/BO/VO/mapper** following nearby GIS generated modules and `LocalDateTime`.
- [ ] **Step 4: Run `GisInspectionRecordSqlPolicyTest` and `git diff --check`**; both must pass.
- [ ] **Step 5: Commit** with `feat(gis): 新增检测记录基础模型`.

### Task 2: 检测记录服务与接口策略

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisInspectionRecordService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisInspectionRecordServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisInspectionRecordController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisInspectionRecordServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisInspectionRecordPolicyTest.java`

**Interfaces:**
- `GisInspectionRecordService` exposes `queryByBiz(String bizType, Long bizId)`, `insertByBo(GisInspectionRecordBo bo)`, `updateByBo(GisInspectionRecordBo bo)`, and `deleteByIds(Collection<Long> ids)`.
- Controller paths are `GET /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}`, `POST /gis/inspection-record`, `PUT /gis/inspection-record`, `DELETE /gis/inspection-record/{inspectionIds}`；查询接口的 `bizType` 参数使用 `GisInspectionBizTypeEnum`，允许值为 `PIPELINE`、`PIPELINE_NODE`。

- [ ] **Step 1: Write service tests** for pipeline/node target existence, object-type field isolation, duplicate rejection, immutable `bizType/bizId`, permission boundaries and logical deletion.
- [ ] **Step 2: Run focused tests to verify failure.**
- [ ] **Step 3: Implement service validation and controller permissions** using existing GIS service patterns, `@SaCheckPermission("gis:inspectionRecord:*")`, operation logs and data-scope checks.
- [ ] **Step 4: Run focused Java tests and compile `ruoyi-gis`.**
- [ ] **Step 5: Commit** with `feat(gis): 新增检测记录接口`.

### Task 3: 附件业务关联到检测记录

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentBizTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java`
- Modify: attachment policy/service tests under `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/`

**Interfaces:**
- Attachment calls use `bizType=INSPECTION_RECORD`, `bizId=inspectionId`, and one of `DETECTION_IMAGE`, `DETECTION_REPORT`, `DETECTION_VIDEO`.
- Resolver must load the inspection record and validate its pipeline/node target and current data permission before listing/uploading/downloading/deleting.

- [ ] **Step 1: Add failing resolver/policy tests** for valid inspection IDs, invalid IDs, wrong business types, cross-scope records and all three detection attachment types.
- [ ] **Step 2: Run focused attachment tests to verify failure.**
- [ ] **Step 3: Implement enum and resolver branch** without changing existing enterprise/pipeline/node attachment semantics.
- [ ] **Step 4: Run attachment and inspection policy tests plus compile.**
- [ ] **Step 5: Commit** with `feat(gis): 支持检测记录附件关联`.

### Task 4: 删除链路与业务审计

**Files:**
- Modify: pipeline and pipeline-node service implementations and their policy tests.
- Modify: GIS change-log integration points if the existing service pattern requires explicit inspection-record logging.

**Interfaces:**
- Deleting a pipeline/node must logically delete its one inspection record or reject deletion according to existing GIS deletion policy; this plan selects logical cascade to avoid orphan records.

- [ ] **Step 1: Add failing tests** proving pipeline/node deletion does not leave an active inspection record and inspection mutations write the standard GIS change log.
- [ ] **Step 2: Run focused tests to verify failure.**
- [ ] **Step 3: Add transactional logical-cascade and audit calls** using existing mapper/service boundaries.
- [ ] **Step 4: Run pipeline, node, inspection and change-log focused tests.**
- [ ] **Step 5: Commit** with `fix(gis): 收口检测记录删除审计`.

### Task 5: 前端 API、类型和检测信息组件

**Files:**
- Create: `../nanda-gis-web/src/api/gis/inspection-record/index.ts`
- Create: `../nanda-gis-web/src/api/gis/inspection-record/model.d.ts`
- Create: `../nanda-gis-web/src/views/gisControl/_shared/inspection-record-panel.vue`
- Create: `../nanda-gis-web/src/views/gisControl/_shared/inspection-record-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/options.ts` and relevant dictionary constants.
- Test: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/inspection-record.test.ts`

**Interfaces:**
- API functions: `inspectionRecordByBiz(bizType, bizId)`, `inspectionRecordAdd(data)`, `inspectionRecordUpdate(data)`, `inspectionRecordRemove(ids)`.
- Panel receives `{ bizType: 'PIPELINE'|'PIPELINE_NODE', bizId: ID }`, renders the proper schema, and passes `inspectionId` to `AttachmentPanel` with fixed attachment type.

- [ ] **Step 1: Write failing Vitest/source-contract tests** for API paths, node/pipeline conditional fields, one-record upsert display and three fixed attachment buttons.
- [ ] **Step 2: Run the focused test to verify failure.**
- [ ] **Step 3: Implement API models, panel, modal and schema** with native GIS form and existing attachment panel; serialize date-time and comma-separated multi-select values according to shared form conventions.
- [ ] **Step 4: Run focused Vitest and ESLint for changed paths.**
- [ ] **Step 5: Commit frontend changes** with `feat(gis): 新增检测信息前端组件`.

### Task 6: 管网和节点详情页签接入

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
- Modify related detail tests.

**Interfaces:**
- Both detail modals pass the actual primary key and fixed business type to the shared inspection panel; they must not pass pipeline/node ID directly to attachment queries.

- [ ] **Step 1: Add failing detail tests** for tab presence, business type, empty-state creation, and attachment query using returned `inspectionId`.
- [ ] **Step 2: Implement tab wiring and reload event propagation.**
- [ ] **Step 3: Run pipeline/node detail tests and changed-path ESLint/typecheck.**
- [ ] **Step 4: Commit** with `feat(gis): 接入管网节点检测信息页签`.

### Task 7: 全量验收、文档复盘与交付

**Files:**
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify relevant SQL/API test indexes if needed.

- [ ] **Step 1: Run backend focused regression** including SQL, controller policy, service, attachment resolver, pipeline/node and change-log tests under JDK 25.
- [ ] **Step 2: Run frontend focused Vitest, changed-path ESLint, filtered typecheck and both repositories' `git diff --check`.**
- [ ] **Step 3: Append the actual issue/root-cause/solution/files to `GIS-INTEGRATION-PITFALLS.md`.**
- [ ] **Step 4: Update phase ledger with implementation commit and verification counts; mark the task complete only with evidence.**
- [ ] **Step 5: Commit documentation and final acceptance** with `docs(gis): 完成检测信息实施验收`.

## Verification Commands

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  ./mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
  -Dtest=GisInspectionRecordSqlPolicyTest,GisInspectionRecordPolicyTest,GisInspectionRecordServiceImplTest,GisAttachmentBizResolverTest \
  -Dsurefire.failIfNoSpecifiedTests=false test

cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/inspection-record.test.ts
pnpm exec eslint src/api/gis/inspection-record src/views/gisControl/_shared/inspection-record-panel.vue src/views/gisControl/_shared/inspection-record-modal.vue src/views/gisControl/pipeline src/views/gisControl/pipeline-node
pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false 2>&1 | rg "inspection-record|pipeline-detail|pipeline-node-detail" || true
```

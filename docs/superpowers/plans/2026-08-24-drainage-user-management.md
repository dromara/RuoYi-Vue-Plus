# 排水户管理调整 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 企业管理的用户可见文案统一调整为排水户管理，并增加可选的公司/小区/公建类型字段，存量数据默认归为公司。

**Architecture:** 保留现有 `enterprise` 内部模型和 API 协议，仅在 `gis_enterprise` 增加 `enterprise_type` 字段。类型展示统一接入 `gis_enterprise_type` 字典，后端 Excel 注解负责导入导出转换，前端 GIS schema 负责查询、编辑和详情展示。

**Tech Stack:** Spring Boot、MyBatis-Plus、Fesod Excel、MySQL 初始化/升级 SQL、Vue 3、TypeScript、antdv-next、VXE Grid、Vitest。

## Global Constraints

- 内部 Java/TS 类名、字段名、API 路径、权限码和业务类型编码继续使用 `enterprise`。
- 排水户类型编码固定为 `COMPANY`、`RESIDENTIAL`、`PUBLIC`，展示文本分别为公司、小区、公建。
- 存量数据和新增未填写类型统一按 `COMPANY` 处理。
- 页面选项必须复用 `src/views/gisControl/_shared/options.ts` 的懒加载字典机制。
- 修改行为先写/更新聚焦测试，再实现生产代码，并在结束前运行新旧相关验证命令。

### Task 1: 数据库字段与字典初始化

**Files:**
- Modify: `script/sql/gis.sql:5-38,1370-1545`
- Create: `script/sql/update/2026-08-24-gis-enterprise-type.sql`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnterpriseTypeSqlPolicyTest.java`

**Interfaces:**
- Produces database column `gis_enterprise.enterprise_type` and dictionary type `gis_enterprise_type` consumed by backend Excel conversion and frontend dictionary loading.

- [ ] **Step 1: Write the failing SQL policy test** asserting the full schema, migration backfill/default, dictionary type, and three dictionary values.
- [ ] **Step 2: Run the focused test and confirm it fails** because the column, migration, and dictionary entries do not exist.
- [ ] **Step 3: Add `enterprise_type varchar(32) not null default 'COMPANY'` to `gis.sql`, update table/comment wording to 排水户, register the dictionary type/data, and create the idempotent update SQL that adds the column when absent then backfills null/blank values.
- [ ] **Step 4: Run the focused SQL policy test and confirm it passes.**

### Task 2: 后端模型、查询与 Excel 契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnterpriseTypeContractTest.java`

**Interfaces:**
- Consumes `enterprise_type` and `gis_enterprise_type` from Task 1.
- Produces `GisEnterprise{,Bo,Vo}.enterpriseType` and query filtering by that field.

- [ ] **Step 1: Write the failing contract test** asserting model fields, `@ExcelDictFormat(dictType = "gis_enterprise_type")` on BO/VO, query wrapper filtering, and defaulting blank imports/new writes to `COMPANY`.
- [ ] **Step 2: Run the focused test and confirm it fails.**
- [ ] **Step 3: Add the field and annotations, include `enterpriseType` in `buildQueryWrapper`, normalize blank values in insert/import/update paths, and update JavaDoc/log/audit text to 排水户 while retaining enterprise identifiers.
- [ ] **Step 4: Run `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseTypeContractTest test` and the existing `GisEnterpriseServiceImplTest`; fix only regressions caused by this change.

### Task 3: 前端字典、API model、页面 schema 与文案

**Files:**
- Modify: `../nanda-gis-web/src/constants/dict-enum.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/options.ts`
- Modify: `../nanda-gis-web/src/api/gis/enterprise/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/data.tsx`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/enterprise-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/enterprise-detail-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/enterprise-geojson-import-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/enterprise-search.vue`
- Test: `../nanda-gis-web/src/views/gisControl/enterprise/__tests__/enterprise-schema.test.ts`

**Interfaces:**
- Consumes `enterpriseType` and dictionary values from Tasks 1-2.
- Produces UI behavior with query select, table/detail rendering, form select default `COMPANY`, and revised visible copy.

- [ ] **Step 1: Write the failing Vitest contract test** asserting dictionary registration, type field in model/schema/table/detail, default form value, and no old user-facing management copy in the enterprise page files.
- [ ] **Step 2: Run the focused test and confirm it fails.**
- [ ] **Step 3: Wire `gisEnterpriseTypeOptions`, use `renderGisOption`/`formatGisOption`, add the type field to query/modal/detail, change visible text to 排水户 wording, and preserve all enterprise API imports/permissions.
- [ ] **Step 4: Run `pnpm test:unit -- src/views/gisControl/enterprise/__tests__/enterprise-schema.test.ts` and the existing enterprise GeoJSON test.

### Task 4: 回归验证与交付检查

**Files:**
- Modify only files identified by failing tests or formatting diagnostics.

- [ ] **Step 1: Run `git diff --check` in both repositories.
- [ ] **Step 2: Run frontend focused tests and `pnpm typecheck`; record any pre-existing unrelated failures.
- [ ] **Step 3: Run backend focused tests and compile the `ruoyi-gis` module.
- [ ] **Step 4: Re-scan for user-visible enterprise-management copy and verify internal `enterprise` identifiers remain unchanged.

# 企业 GeoJSON 导入 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为企业管理增加按企业名称匹配并更新 `boundaryJson` 的 GeoJSON 导入能力，记录未匹配记录到 GIS 导入日志，并在前端导入结果弹窗中展示。

**Architecture:** 后端在 `GisEnterpriseController` 增加独立 multipart 接口，委托 `IGisEnterpriseService` 解析并更新企业，委托 `GisAuditLogService` 写入导入日志；GeoJSON 的 `geometry` 对象作为企业 `boundaryJson` 保存。前端新增独立 GeoJSON 上传弹窗，复用现有导入请求和结果提示，但不改变 Excel 导入流程。

**Tech Stack:** Spring Boot、MyBatis-Plus、Jackson、JUnit 5/Mockito、Vue 3、TypeScript、antdv-next、Vitest。

## Global Constraints

- 企业名称匹配使用去首尾空格后的精确匹配，不做模糊匹配。
- 仅接受标准 `FeatureCollection`，每个 Feature 使用 `properties.name`，保存 `geometry` JSON。
- 不匹配、名称为空、geometry 为空的记录忽略，不更新企业，并写入导入日志备注。
- 保留现有 Excel 导入入口；GeoJSON 使用独立按钮和独立上传弹窗。
- 新增权限沿用 `gis:enterprise:import`，接口字段名固定为 `file`。
- 不修改数据库表结构；复用 `gis_import_log` 的 `remark` 保存忽略清单。

### Task 1: 后端 GeoJSON 导入服务契约与测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseGeoJsonImportServiceTest.java`

**Interfaces:**
- Produces `String importBoundaryGeoJson(String fileName, InputStream inputStream)` on `IGisEnterpriseService`.
- The return string contains total, success, ignored counts and ignored names; it is suitable for the HTTP response message.

- [x] **Step 1: Write failing service tests** for valid FeatureCollection matching `properties.name`, saving geometry JSON, exact matching after trim, ignoring unknown/blank names, and invalid root JSON.
- [x] **Step 2: Run the focused test** and confirm it fails because the service method is absent.
- [x] **Step 3: Implement minimal parsing and update logic** using Jackson `ObjectMapper`, a name-to-enterprise lookup, `MapstructUtils`/entity update or mapper update, and `GisAuditLogService.recordImport` with `enterprise-geojson`.
- [x] **Step 4: Run the focused test** and confirm all cases pass.
- [x] **Step 5: Add controller contract test** asserting `/gis/enterprise/import-geojson`, multipart `file`, permission, and service delegation.

### Task 2: 后端 Controller 接口

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`

**Interfaces:**
- Consumes `MultipartFile file` at `POST /gis/enterprise/import-geojson`.
- Produces `R<Void>` whose message is the service summary.

- [x] **Step 1: Add the failing source contract assertion** for endpoint, permission, multipart media type, and `file` part.
- [x] **Step 2: Run the contract test** and confirm it fails.
- [x] **Step 3: Add the endpoint**, validate non-empty file, call `enterpriseService.importBoundaryGeoJson(...)`, and return `R.ok(message)`.
- [x] **Step 4: Run the backend focused tests** for controller and service.

### Task 3: 前端 API 与 GeoJSON 上传弹窗

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/enterprise/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/enterprise/enterprise-geojson-import-modal.vue`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/enterprise/__tests__/enterprise-geojson-import.test.ts`

**Interfaces:**
- Produces `enterpriseGeoJsonImport(file: Blob | File)` calling `/gis/enterprise/import-geojson`.
- Modal emits `reload` and displays backend `msg` in a scrollable result dialog.

- [x] **Step 1: Write failing Vitest/source tests** for endpoint URL, GeoJSON accept list, single-file restriction, reload emission, and returned message display.
- [x] **Step 2: Run the focused frontend test** and confirm it fails.
- [x] **Step 3: Implement the API function and modal**, reusing `gisImport`, `useVbenModal`, antdv-next `Upload.Dragger`, and `window.modal` result display.
- [x] **Step 4: Run the focused frontend test** and confirm it passes.

### Task 4: 企业列表接入 GeoJSON 按钮并验证

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/enterprise/index.vue`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/enterprise/__tests__/enterprise-index.test.ts`

- [x] **Step 1: Add failing source assertions** for independent GeoJSON modal, `gis:enterprise:import` permission, button label, and reload binding.
- [x] **Step 2: Run the focused test** and confirm it fails.
- [x] **Step 3: Add modal registration, `handleGeoJsonImport`, toolbar button, and modal component binding** without changing Excel import behavior.
- [x] **Step 4: Run frontend focused tests and `pnpm typecheck`** in `nanda-gis-web`.
- [x] **Step 5: Run backend `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` and focused GIS tests.**

## Verification Checklist

- [x] `git diff --check` passes in both repositories.
- [x] Backend tests cover update, ignore, malformed GeoJSON, and import log summary.
- [x] Frontend tests cover button/modal/API contract and result-message rendering.
- [x] Existing Excel import button and endpoint remain unchanged.

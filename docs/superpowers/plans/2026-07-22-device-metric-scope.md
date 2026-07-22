# Device Metric Scope Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 设备指标配置物理移除设备类型、监测设备、接入配置作用域，并让监测设备支持多设备类型和默认接入配置。

**Architecture:** 后端在 `ruoyi-gis` 模块收敛指标配置数据模型和匹配 Mapper，监测设备增加默认接入配置字段。前端在 `nanda-gis-web` 更新 GIS native form schema、API 类型和源码结构测试。

**Tech Stack:** Java 21、Spring Boot、MyBatis-Plus、RuoYi Plus、Vue 3、TypeScript、antdv-next、VXE Grid、Vitest。

## Global Constraints

- 指标配置表物理删除 `device_type`、`device_id`、`access_config_id`。
- 指标配置仅按 `device_brand + device_model` 匹配设备，按 `metric_code` 匹配指标。
- 接入配置保留在采集任务、接入链路和原始数据归因中。
- 监测设备 `device_type` 用逗号分隔保存多值，前端用多选下拉。
- 监测设备新增单默认 `access_config_id`，前端选择后自动带出 `protocol_type`。
- 品牌和型号在指标配置、监测设备表单和后端保存校验中必填。

---

### Task 1: Backend Metric Config Scope

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceMetricConfig.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceMetricConfigBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceMetricConfigVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceMetricConfigMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`

**Interfaces:**
- Produces: `selectEnabledByBrandModelAndMetricCode(String deviceBrand, String deviceModel, String metricCode)`
- Produces: `selectEnabledByDeviceBrandModel(GisMonitorDeviceVo device)`
- Produces: `existsByBrandModelAndMetricCode(String deviceBrand, String deviceModel, String metricCode, Long excludeId)`

- [ ] **Step 1: Write/update tests first**

Update focused tests or source-level tests so old device type/device/access scope expectations fail and brand-model matching is required.

- [ ] **Step 2: Run tests to verify RED**

Run backend focused test command or compile check and confirm it fails on missing new methods/fields.

- [ ] **Step 3: Implement mapper/service/model changes**

Remove deleted fields from metric config Entity/BO/VO, remove relation filling, add brand/model required validation, change mapper methods and upload/write services to brand-model matching.

- [ ] **Step 4: Run backend verification**

Run `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`.

### Task 2: Backend Monitor Device Access Config And Multi Type

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorDevice.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-22-gis-device-metric-scope.sql`

**Interfaces:**
- Produces: `GisMonitorDevice.accessConfigId`
- Produces: `GisMonitorDeviceVo.accessConfig`

- [ ] **Step 1: Write/update tests first**

Add source-level or Java tests covering `accessConfigId`, required brand/model, and multi-type query support.

- [ ] **Step 2: Run tests to verify RED**

Run the focused backend verification and confirm failure before production edits.

- [ ] **Step 3: Implement backend device changes**

Add `accessConfigId`, fill access config relation, validate comma-separated device types, keep protocol type validation, and update SQL.

- [ ] **Step 4: Run backend verification**

Run `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`.

### Task 3: Frontend Metric Config And Monitor Device Forms

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/device-metric-config/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/monitor-device/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts`

**Interfaces:**
- Consumes: backend metric config only has `deviceBrand` and `deviceModel`.
- Consumes: monitor device accepts comma-separated `deviceType` and `accessConfigId`.

- [ ] **Step 1: Update frontend tests first**

Make schema tests assert removed metric config fields, brand/model required, monitor device multi-select, access config selector, and protocol auto-fill.

- [ ] **Step 2: Run frontend tests to verify RED**

Run `pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts`.

- [ ] **Step 3: Implement frontend changes**

Update API model types, remove metric config scope fields, add multi-select serialization, add access config selector protocol auto-fill, and update dictionary renderers.

- [ ] **Step 4: Run frontend verification**

Run the same Vitest command. Run `pnpm typecheck` and report existing unrelated failures if present.

### Task 4: Commit

**Files:**
- Include all backend, frontend, SQL, test, spec, and plan changes.

- [ ] **Step 1: Inspect diffs**

Run `git diff --stat` and `git diff --check` in both repositories.

- [ ] **Step 2: Commit backend**

Run `git add ...` for backend changes and commit with a Chinese Conventional Commit message.

- [ ] **Step 3: Commit frontend**

Run `git add ...` for frontend changes and commit with a Chinese Conventional Commit message.

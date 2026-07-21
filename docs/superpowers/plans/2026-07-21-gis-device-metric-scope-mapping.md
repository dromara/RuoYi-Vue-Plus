# GIS Device Metric Scope Mapping Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 支持不同品牌、型号、接入配置或单设备使用不同原始字段映射到同一标准监测指标。

**Architecture:** 继续保留统一 `POST /data/upload` HTTP 入口和 `GisGenericHttpJsonUploadAdapter` 通用 JSON adapter。指标配置表在设备类型默认映射之外增加可选作用域字段，adapter 按设备、接入配置、品牌型号、品牌、设备类型默认的优先级选择同一 `sourceField` 的最具体映射，再写入统一监测数据服务。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi Plus、Vue 3、antdv-next、VXE Table、Vitest。

## Global Constraints

- GIS 后端只修改 `ruoyi-modules/ruoyi-gis`。
- 前端只修改 `../nanda-gis-web/src/api/gis` 和 `../nanda-gis-web/src/views/gisControl` 相关文件。
- 设备 HTTP 上报仍只暴露统一 `/data/upload`，不新增品牌专用公网 Controller。
- 监测数据写入必须继续调用 `IGisMonitorDataWriteService`。
- 设备主动上报 ACK 不因业务解析异常阻断。
- SQL 需要同步 `script/sql/gis.sql` 和 `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`。
- 完成后同步 GIS 设计变更、避坑文档、三期台账和 `.codex/skills/gis/SKILL.md`。

---

### Task 1: 后端作用域映射

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceMetricConfig.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceMetricConfigBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceMetricConfigVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceMetricConfigMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapterTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMonitorDeviceVo.deviceId/deviceType/deviceBrand/deviceModel`
- Produces: `GisDeviceMetricConfigMapper.selectEnabledByDeviceScope(GisMonitorDeviceVo device, Long accessConfigId)`

- [ ] **Step 1: Write failing adapter test**

Add a test where A brand maps `BAT` to `BATTERY_LEVEL`, B brand maps `BAT` to `OTHER_METRIC`, and B brand maps `POWER` to `BATTERY_LEVEL`. Run the adapter for a B brand device with both fields and assert it writes `OTHER_METRIC` for `BAT` and `BATTERY_LEVEL` for `POWER`.

- [ ] **Step 2: Run RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisGenericHttpJsonUploadAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: fail because mapper and config fields do not support scoped mappings yet.

- [ ] **Step 3: Implement backend fields and mapper selection**

Add nullable fields `deviceId/accessConfigId/deviceBrand/deviceModel` to entity, BO, and VO. Add mapper query that returns enabled metric configs matching the current device type and nullable scope fields.

- [ ] **Step 4: Implement adapter priority**

Update `GisGenericHttpJsonUploadAdapter` to resolve access config ID once, query scoped configs, and for duplicate `sourceField` keep the highest score: device ID, access config, brand+model, brand, default.

- [ ] **Step 5: Run GREEN**

Run the same Maven command and expect all tests in `GisGenericHttpJsonUploadAdapterTest` to pass.

### Task 2: SQL and contracts

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**Interfaces:**
- Produces: table columns `device_id`, `access_config_id`, `device_brand`, `device_model` on `gis_device_metric_config`

- [ ] **Step 1: Write SQL policy assertions**

Extend SQL policy test to assert both full and update SQL contain the four new column names in `gis_device_metric_config`.

- [ ] **Step 2: Run RED**

Run `GisPhase3SqlPolicyTest` and expect it to fail before SQL is updated.

- [ ] **Step 3: Update SQL**

Add the four nullable columns with Chinese comments to full and update SQL.

- [ ] **Step 4: Run GREEN**

Run `GisPhase3SqlPolicyTest` and expect it to pass.

### Task 3: 前端指标配置页面

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-metric-config/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`
- Test: `../nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`

**Interfaces:**
- Consumes: backend fields `deviceId/accessConfigId/deviceBrand/deviceModel`
- Produces: visible optional scope fields in query, form, columns, and detail

- [ ] **Step 1: Write failing front-end contract assertions**

Assert the device metric config page includes `deviceId`, `accessConfigId`, `deviceBrand`, and `deviceModel`, and model type declares the four fields.

- [ ] **Step 2: Run RED**

Run focused Vitest for phase3 contract and expect failure.

- [ ] **Step 3: Update page and model**

Add optional scope fields to model, query schema, form schema, columns, and detail fields. Use `GisRelationSelector` for `deviceId`, `InputNumber` for `accessConfigId`, and `Input` for brand/model.

- [ ] **Step 4: Run GREEN**

Run focused Vitest and ESLint.

### Task 4: 文档与最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Produces: persistent design and known-issue memory for scoped metric mapping.

- [ ] **Step 1: Update docs**

Record that HTTP JSON metric mapping is no longer only `deviceType + sourceField`; it supports optional `deviceId/accessConfigId/deviceBrand/deviceModel` scopes.

- [ ] **Step 2: Run final backend tests**

Run adapter, config service, controller policy, and SQL policy focused Maven tests.

- [ ] **Step 3: Run final frontend tests**

Run focused Vitest and ESLint for device metric config and phase3 shared pages.

- [ ] **Step 4: Run diff checks**

Run `git diff --check` in backend and `git -C ../nanda-gis-web diff --check`.

# GIS Device Brand Model Dict Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make device brand and device model dictionary-backed selects in device metric config and monitor device forms.

**Architecture:** Keep existing database fields and backend matching logic unchanged. Add two dictionary types to SQL seed scripts, expose them through the frontend GIS dictionary option layer, and switch affected native-form schemas from `Input` to `Select`.

**Tech Stack:** Vue 3, TypeScript, antdv-next, GIS native form, Vitest, RuoYi Plus SQL dictionary initialization.

## Global Constraints

- Do not change `device_brand` or `device_model` column types.
- Dictionary types are `gis_device_brand` and `gis_device_model`.
- Initial dictionary values are `SCJ` for brand and `RTU01` for model.
- Select component props must include `getPopupContainer`.
- Use existing `_shared/options.ts` lazy dictionary pattern.
- Use existing `_shared/render.tsx` dictionary render helpers for list and detail display.

---

### Task 1: Frontend Schema Tests

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts`

**Interfaces:**
- Consumes: existing source-reading Vitest tests.
- Produces: failing assertions for new dictionary select behavior.

- [ ] **Step 1: Add failing assertions**

Add assertions that expect:

```ts
expect(source).toContain('gisDeviceBrandOptions');
expect(source).toContain('gisDeviceModelOptions');
expect(brandFormFieldLine).toContain("component: 'Select'");
expect(brandFormFieldLine).toContain('options: gisDeviceBrandOptions');
expect(modelFormFieldLine).toContain("component: 'Select'");
expect(modelFormFieldLine).toContain('options: gisDeviceModelOptions');
```

- [ ] **Step 2: Verify red**

Run:

```bash
cd ../nanda-gis-web
pnpm test:unit -- src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
```

Expected: FAIL because the options exports and Select schema usage do not exist yet.

### Task 2: Frontend Dictionary Wiring And Forms

**Files:**
- Modify: `../nanda-gis-web/src/constants/dict-enum.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/options.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`

**Interfaces:**
- Consumes: `DictEnum.GIS_DEVICE_BRAND`, `DictEnum.GIS_DEVICE_MODEL`.
- Produces: `gisDeviceBrandOptions` and `gisDeviceModelOptions`.

- [ ] **Step 1: Add dictionary constants and options**

Add constants:

```ts
GIS_DEVICE_BRAND: 'gis_device_brand',
GIS_DEVICE_MODEL: 'gis_device_model',
```

Add them to `gisDictTypes` and export:

```ts
export const gisDeviceBrandOptions = createLazyGisOptions(
  DictEnum.GIS_DEVICE_BRAND,
);
export const gisDeviceModelOptions = createLazyGisOptions(
  DictEnum.GIS_DEVICE_MODEL,
);
```

- [ ] **Step 2: Switch device metric config fields**

Use `Select` with `getPopupContainer` and the new options for query and modal schema. Preserve existing disabled behavior when `deviceId` is selected.

- [ ] **Step 3: Switch monitor device fields**

Use `Select` with `getPopupContainer` and the new options for modal schema. Render detail values through `renderGisOption`.

- [ ] **Step 4: Verify green**

Run the same focused Vitest command from Task 1. Expected: PASS.

### Task 3: SQL Dictionary Initialization

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

**Interfaces:**
- Consumes: existing `sys_dict_type` and `sys_dict_data` insert format.
- Produces: dictionary rows for `gis_device_brand` and `gis_device_model`.

- [ ] **Step 1: Update dictionary delete lists**

Add both dictionary types to `delete from sys_dict_data where dict_type in (...)` and `delete from sys_dict_type where dict_type in (...)`.

- [ ] **Step 2: Add dictionary type rows**

Add:

```sql
insert into sys_dict_type values(1762510000000000051, 'GIS设备品牌', 'gis_device_brand', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备品牌');
insert into sys_dict_type values(1762510000000000052, 'GIS设备型号', 'gis_device_model', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备型号');
```

- [ ] **Step 3: Add dictionary data rows**

Add:

```sql
insert into sys_dict_data values(1762520000000000511, 1, 'SCJ', 'SCJ', 'gis_device_brand', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SCJ');
insert into sys_dict_data values(1762520000000000521, 1, 'RTU01', 'RTU01', 'gis_device_model', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RTU01');
```

- [ ] **Step 4: Verify SQL references**

Run:

```bash
rg -n "gis_device_brand|gis_device_model|GIS_DEVICE_BRAND|GIS_DEVICE_MODEL" script/sql ../nanda-gis-web/src
```

Expected: both dictionary types appear in SQL delete lists, type inserts, data inserts, frontend constants, frontend options, and affected schemas.

### Task 4: Final Verification

**Files:**
- No new files.

**Interfaces:**
- Consumes: completed frontend and SQL changes.
- Produces: verified diff.

- [ ] **Step 1: Run focused tests**

```bash
cd ../nanda-gis-web
pnpm test:unit -- src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
```

Expected: PASS.

- [ ] **Step 2: Check diffs**

```bash
git -C ../nanda-gis-web diff -- src/constants/dict-enum.ts src/views/gisControl/_shared/options.ts src/views/gisControl/device-metric-config/index.vue src/views/gisControl/monitor-device/data.tsx src/views/gisControl/monitor-device/monitor-device-detail-modal.vue src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts
git diff -- script/sql/gis.sql script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql
```

Expected: only scoped dictionary and form/render changes.

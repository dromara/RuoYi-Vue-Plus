# GIS 一期第 2 步关联数据 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增排口、应急池、河道水利设施、排水节点四类关联数据的后端 CRUD，并强化企业、河道、管网删除保护。

**Architecture:** 按 `ruoyi-gis` 第 1 步已有单表 CRUD 风格实现 Entity、BO、VO、Mapper、Service、Controller。查询、唯一性、枚举、坐标、非负数校验放在 Service，Controller 只负责权限、入参校验和返回包装。

**Tech Stack:** Java、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi common modules、JUnit 5、Mockito。

---

### Task 1: Tests First

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

- [ ] Add enum policy assertions for all new enum classes.
- [ ] Add outfall service tests for duplicate code, invalid type, missing coordinate pair, insert success, and river delete association count.
- [ ] Add emergency pool service tests for duplicate code, enterprise owner without enterprise id, negative capacity, insert success, and enterprise association count.
- [ ] Add hydraulic facility service tests for duplicate code, invalid type, negative control-independent fields, insert success, and river association count.
- [ ] Add pipeline node service tests for duplicate code, invalid type, negative counts, insert success, and pipeline association count.
- [ ] Update enterprise service test to use `GisOutfallMapper` instead of the old placeholder mapper.
- [ ] Run target tests and confirm they fail because production classes or methods are missing.

### Task 2: Domain, BO, VO, Mapper, Service, Controller

**Files:**
- Create or modify files under `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/{domain,domain/bo,domain/vo,mapper,service,service/impl,controller,enums}`

- [ ] Add six enum classes ending in `Enum`, with `code`、`info` and `isValid(String code)`.
- [ ] Add four entities with `@TableName`、`@TableId`、`@TableLogic` and JavaDoc fields.
- [ ] Add four BO classes with Add/Edit validation for primary key, code and name.
- [ ] Add four VO classes with `@AutoMapper(target = Entity.class)`.
- [ ] Add four Mapper interfaces extending `BaseMapperPlus<Entity, Vo>` and default methods for unique code and association counts.
- [ ] Add four Service interfaces with generator-compatible CRUD methods and `updateStatus`.
- [ ] Add four ServiceImpl classes with wrapper queries, insert/update, validation, status update and logical delete.
- [ ] Add four Controller classes under `/gis/outfall`、`/gis/emergencyPool`、`/gis/hydraulicFacility`、`/gis/pipelineNode`.

### Task 3: Main Data Delete Protection

**Files:**
- Modify: `GisEnterpriseServiceImpl.java`
- Modify: `GisRiverServiceImpl.java`
- Modify: `GisPipelineServiceImpl.java`
- Modify related tests.

- [ ] Replace `GisEnterpriseOutfallMapper` injection with `GisOutfallMapper`.
- [ ] Add `GisOutfallMapper` and `GisHydraulicFacilityMapper` checks before river deletion.
- [ ] Add `GisPipelineNodeMapper` checks before pipeline deletion.
- [ ] Keep existing error messages simple and stable: “企业存在关联数据，不允许删除”、“河道存在关联数据，不允许删除”、“管网存在关联数据，不允许删除”。

### Task 4: SQL

**Files:**
- Modify: `script/sql/gis.sql`

- [ ] Append `gis_outfall`、`gis_emergency_pool`、`gis_hydraulic_facility`、`gis_pipeline_node` DDL.
- [ ] Use Chinese table and column comments.
- [ ] Use `double` for non-financial numeric fields and avoid `decimal`.
- [ ] Add unique keys for each business code and indexes for parent association ids.

### Task 5: Verification and Review Notes

**Files:**
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [ ] Run `git diff --check`.
- [ ] Run SQL and Java type policy checks for `decimal` / `BigDecimal`.
- [ ] Run target tests.
- [ ] Run GIS module Maven compile with the approved JDK command.
- [ ] Append GIS pitfalls in “现象 → 根因 → 解决方案 → 相关文件” format.
- [ ] Update GIS skill current progress and known issues.
- [ ] Commit with a Chinese message.

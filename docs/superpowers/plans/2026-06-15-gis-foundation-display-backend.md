# GIS Foundation Display Backend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the backend slice for GIS foundation display: layer metadata, legend metadata, popup aggregation, and nearby emergency facility lookup.

**Architecture:** Keep this slice inside `ruoyi-gis`. Store configurable map layers and legends in two small `gis_` tables, and aggregate popup data from existing enterprise, outfall, emergency pool, archive, and spatial feature tables. Do not introduce device, warning, topology, dashboard, or frontend map changes in this slice.

**Tech Stack:** Java 21, Spring Boot 4.1, RuoYi-Vue-Plus, MyBatis-Plus, Mapstruct Plus, JUnit 5, Mockito.

---

## File Structure

- `script/sql/gis.sql`: add `gis_map_layer`, `gis_map_legend`, seed layer and legend rows, and add menu button permissions for map display endpoints.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayer.java`: map layer entity.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLegend.java`: map legend entity.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java`: layer response object.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLegendVo.java`: legend response object.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupDetailVo.java`: popup aggregation response.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupSummaryItemVo.java`: popup core metric item.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupTabVo.java`: popup tab metadata.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyFacilityVo.java`: nearby emergency facility response.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLayerMapper.java`: layer mapper.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLegendMapper.java`: legend mapper.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapDisplayService.java`: display service interface.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`: layer, legend, popup, and emergency facility aggregation.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java`: popup endpoints.
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`: add layer and legend endpoints.
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`: TDD coverage for layer, legend, popup, and emergency facility behavior.

## Tasks

### Task 1: Layer And Legend Metadata

- [x] Write failing tests for active layer and legend sorting.
- [x] Add map layer and map legend entity, VO, mapper, service query methods, and SQL tables.
- [x] Add `GET /gis/map/layers` and `GET /gis/map/legends`.
- [x] Run target test and module compile.

### Task 2: Popup Detail Aggregation

- [x] Write failing tests for enterprise popup detail.
- [x] Add popup VO types and service aggregation methods.
- [x] Add `GET /gis/popup/{featureType}/{businessId}`.
- [x] Run target test and module compile.

### Task 3: Nearby Emergency Facilities

- [x] Write failing tests for nearby emergency pool ordering.
- [x] Add emergency facility VO and service distance sorting.
- [x] Add `GET /gis/popup/{featureType}/{businessId}/emergency-facilities`.
- [x] Run target test and module compile.

### Task 4: Review And Documentation

- [x] Run `GisMapDisplayServiceImplTest` and existing GIS policy tests.
- [x] Run `ruoyi-gis` compile.
- [x] Update GIS integration pitfalls and skill progress.
- [x] Review diff and commit if requested.

## Notes

- 本轮按方案 A 只实现后端基础展示切片，不改前端地图组件，不引入设备、监测、预警、看板和完整拓扑。
- 弹窗详情聚合已支持 `enterprise`、`outfall`、`emergency_pool`；当前 TDD 重点覆盖企业弹窗、图层/图例查询和应急池距离排序。
- 关联应急设施当前只查询 `gis_emergency_pool`，按可用状态优先、同状态距离升序返回。

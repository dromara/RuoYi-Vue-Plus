# GIS 基础展示后端实施计划

> **执行约束：** 按任务逐项推进，使用复选框（`- [ ]` / `- [x]`）记录状态；涉及 GIS 业务时遵守 `nanda-ai-coding` 和 RuoYi Plus 后端分层约定。

**目标：** 完成 GIS 基础展示后端切片，包括图层元数据、图例元数据、弹窗详情聚合和附近应急设施查询。

**架构：** 本切片全部放在 `ruoyi-gis` 模块内。图层和图例使用两张轻量 `gis_` 配置表保存；弹窗数据从现有企业、排口、应急池、资料归档和统一空间要素表聚合。本轮不引入设备、预警、完整拓扑、看板或前端地图组件改动。

**技术栈：** Java 21、Spring Boot 4.1、RuoYi-Vue-Plus、MyBatis-Plus、Mapstruct Plus、JUnit 5、Mockito。

---

## 文件结构

- `script/sql/gis.sql`：新增 `gis_map_layer`、`gis_map_legend`，写入基础图层和图例数据，并补地图展示接口菜单按钮权限。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayer.java`：地图图层实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLegend.java`：地图图例实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java`：图层响应对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLegendVo.java`：图例响应对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupDetailVo.java`：弹窗聚合响应对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupSummaryItemVo.java`：弹窗核心指标项。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupTabVo.java`：弹窗标签页元数据。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyFacilityVo.java`：附近应急设施响应对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLayerMapper.java`：图层 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLegendMapper.java`：图例 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapDisplayService.java`：地图展示服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`：图层、图例、弹窗和应急设施聚合实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java`：弹窗接口控制器。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`：新增图层和图例接口。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`：覆盖图层、图例、弹窗和应急设施行为的 TDD 测试。

## 任务

### 任务 1：图层与图例元数据

- [x] 编写启用图层、启用图例排序的失败测试。
- [x] 新增地图图层和地图图例的 Entity、VO、Mapper、Service 查询方法和 SQL 表。
- [x] 新增 `GET /gis/map/layers` 和 `GET /gis/map/legends`。
- [x] 运行目标测试和模块编译。

### 任务 2：弹窗详情聚合

- [x] 编写企业弹窗详情失败测试。
- [x] 新增弹窗 VO 类型和 Service 聚合方法。
- [x] 新增 `GET /gis/popup/{featureType}/{businessId}`。
- [x] 运行目标测试和模块编译。

### 任务 3：附近应急设施

- [x] 编写附近应急池排序失败测试。
- [x] 新增应急设施 VO 和 Service 距离排序逻辑。
- [x] 新增 `GET /gis/popup/{featureType}/{businessId}/emergency-facilities`。
- [x] 运行目标测试和模块编译。

### 任务 4：复核与文档

- [x] 运行 `GisMapDisplayServiceImplTest` 和既有 GIS 策略测试。
- [x] 运行 `ruoyi-gis` 编译。
- [x] 更新 GIS 集成问题复盘和 skill 当前进度。
- [x] 复核 diff，并在需要时提交。

## 说明

- 本轮按方案 A 只实现后端基础展示切片，不改前端地图组件，不引入设备、监测、预警、看板和完整拓扑。
- 弹窗详情聚合已支持 `enterprise`、`outfall`、`emergency_pool`；当前 TDD 重点覆盖企业弹窗、图层/图例查询和应急池距离排序。
- 关联应急设施当前只查询 `gis_emergency_pool`，按可用状态优先、同状态距离升序返回。

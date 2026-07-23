# GIS旧图层配置下线与地图查询收口设计

## 背景

用户最终确认只下线 `GisMapLayerConfigController` 与 `gis_map_layer_config` 相关业务，并进一步收口 `/gis/map`：只保留要素检索和地图模拟弹窗依赖的查询接口。

用户随后进一步确认 `gis_map_favorite` 相关业务也删除。最终口径为：只保留 `gis_user_layer_preference`，并由 `GisLayerController` 与 `gis_layer` 图层发布业务联动；不再保留地图收藏或图层收藏能力。

## 范围

- 保留地图查询入口：`GisMapController`、`IGisMapService`、`GisMapServiceImpl`，但仅保留要素检索、详情、关联、周边四类接口。
- 删除 `GisMapController` 中地图配置、图层列表、图层数据、地图偏好和地图收藏入口。
- 删除旧地图图层配置 CRUD：`GisMapLayerConfigController`、`IGisMapLayerConfigService`、`GisMapLayerConfigServiceImpl`、`GisMapLayerConfigMapper`、`GisMapLayerConfig`、`GisMapLayerConfigBo`、`GisMapLayerConfigVo`。
- 删除 `script/sql/gis.sql` 中 `gis_map_layer_config` 建表和初始化数据。
- 保留 `gis_user_layer_preference`，其 `layer_code` 指向 `gis_layer.layer_code`。
- 删除 `gis_map_favorite` 表、Entity/BO/VO/Mapper、Service 方法、Controller 入口和 `gis:layer:favorite` 权限。
- 在 `GisLayerController` 保留图层发布列表和图层偏好接口。
- 保留 `gis:map:query` 权限，仅用于 `/gis/map/search`、`/gis/map/feature-detail`、`/gis/map/relations`、`/gis/map/nearby`。
- 保留后台“地图弹窗模拟”菜单，组件路径为 `gisControl/map-popup-simulator/index`，权限复用 `gis:map:query`；页面内收藏入口随 `gis_map_favorite` 一起删除。

## 接口设计

保留的地图查询接口：

- `GET /gis/map/search`
- `GET /gis/map/feature-detail`
- `GET /gis/map/relations`
- `GET /gis/map/nearby`

查询类接口和后台“地图弹窗模拟”菜单权限继续使用 `gis:map:query`。不再保留 `gis:map:favorite` 或 `gis:layer:favorite`。

`GET /gis/layer/published`

- 权限：`gis:layer:list`
- 返回已发布图层列表。
- 每条 `GisLayerVo` 补充当前用户偏好可见状态。

`POST /gis/layer/preference`

- 权限：`gis:layer:preference`
- 请求：`GisMapLayerPreferenceBo`
- 使用 `layerCode` 查找已存在的 `gis_layer`，保存当前用户的可见偏好。

## 数据设计

`gis_user_layer_preference` 保持表名，继续以 `user_id + layer_code` 唯一约束用户图层可见偏好。

`gis_map_favorite` 全链路删除。全量 SQL 不再建表，增量 SQL 对存量库执行 `drop table if exists gis_map_favorite;`。

删除图层时，服务层同步清理该图层的用户偏好，避免孤儿数据。

## 测试策略

- SQL 策略测试确认 `gis_map_layer_config` 与 `gis_map_favorite` 已下线，`gis_user_layer_preference` 仍存在并按图层字段建模，同时“地图弹窗模拟”菜单仍初始化。
- Controller 策略测试确认 `GisLayerController` 暴露图层发布和偏好接口，不暴露收藏接口。
- Controller 策略测试确认 `GisMapController` 仅暴露 `search`、`featureDetail`、`relations`、`nearby`，且不再暴露 map 配置、图层数据、偏好和收藏入口。
- Service 单测覆盖保存偏好、发布图层返回偏好状态、删除图层清理偏好。
- 编译验证确保旧 `GisMapLayerConfig*` 与 `GisMapFavorite*` 无残留引用，`GisMapServiceImpl` 不再保留 map 图层配置/图层数据聚合依赖。

## 影响

后端不再提供旧地图图层配置 CRUD、旧 `/gis/map/layer-preference`、地图底座配置、地图图层数据、`/gis/map/favorite/**` 或 `/gis/layer/favorite/**` 入口。地图模拟弹窗继续通过地图检索、要素详情、关联设施和周边设施查询完成联动；图层偏好只通过 `/gis/layer/**` 入口承接。

# GIS 二期第 4 步地图收藏定位后端设计

## 背景

GIS 二期已完成地图底座、图层数据、全要素检索和统一要素详情后端接口。二期需求中“常用点位收藏”需要用户能够把企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备加入个人收藏，并在前端地图中快速定位。

当前用户已明确要求 GIS 二期前端地图实现由人工处理，因此本步只建设后端收藏数据与接口，不修改 `nanda-gis-web` 地图展示、图层、搜索定位或高亮相关文件。

## 目标

- 新增用户级地图收藏数据表 `gis_map_favorite`。
- 新增 `/gis/map/favorite/list`、`POST /gis/map/favorite`、`DELETE /gis/map/favorite/{favoriteIds}` 后端接口。
- 收藏对象使用现有 `GisMapBizTypeEnum` 和 `bizId` 标识，覆盖当前 8 类地图业务对象。
- 收藏列表返回收藏基础字段和可直接用于前端定位的地图要素详情摘要。
- 同一用户同一 `bizType + bizId` 只能收藏一次。
- 删除收藏只允许删除当前用户自己的收藏。

## 非目标

- 不实现前端“我的收藏”面板、地图定位、高亮或弹窗打开逻辑。
- 不实现用户标注点收藏，标注点能力尚未落地。
- 不实现收藏分组、排序拖拽、公开共享收藏或收藏夹。
- 不实现测距、测面积、周边设施查询和拓扑关系。
- 不新增独立地图收藏管理页面菜单，只在 GIS 一张图下补按钮权限。

## 数据模型

新增表：`gis_map_favorite`

字段：

- `favorite_id`：收藏ID，主键。
- `user_id`：用户ID，来自当前登录用户。
- `biz_type`：业务对象类型，使用 `GisMapBizTypeEnum` 编码。
- `biz_id`：业务对象ID。
- `favorite_name`：收藏名称。前端未传时使用地图要素详情中的 `name`。
- `remark`：备注。
- `create_time`：创建时间。
- `update_time`：更新时间。

约束：

- 唯一索引：`uk_gis_map_favorite_user_biz(user_id, biz_type, biz_id)`。
- 普通索引：`idx_gis_map_favorite_user(user_id)`。
- 普通索引：`idx_gis_map_favorite_biz(biz_type, biz_id)`。

本表是个人偏好数据，不继承部门数据权限；访问边界由 `user_id = currentUserId()` 保证。

## 接口设计

### 查询我的收藏

`GET /gis/map/favorite/list`

权限：`gis:map:query`

返回：`List<GisMapFavoriteVo>`

每条记录包含：

- 收藏基础字段：`favoriteId`、`userId`、`bizType`、`bizId`、`favoriteName`、`remark`、`createTime`。
- 地图定位摘要：`featureId`、`bizTypeName`、`layerCode`、`name`、`code`、`status`、`longitude`、`latitude`、`geometryType`、`geometry`、`located`、`summary`。

如果收藏对应业务对象被删除或当前用户无权访问，列表保留收藏记录并返回 `located=false`，`name` 回退为 `favoriteName`，避免用户看不到脏数据来源。

### 新增收藏

`POST /gis/map/favorite`

权限：`gis:map:favorite`

请求：`GisMapFavoriteBo`

字段：

- `bizType`：必填，必须是现有地图业务对象类型。
- `bizId`：必填。
- `favoriteName`：可选。
- `remark`：可选。

处理：

1. 校验 `bizType` 和 `bizId`。
2. 复用 `queryFeatureDetail` 校验业务对象存在或当前用户可访问。
3. 检查当前用户是否已收藏同一对象，已存在则抛出“地图要素已收藏”。
4. 保存收藏；未传 `favoriteName` 时使用要素详情名称。

### 删除收藏

`DELETE /gis/map/favorite/{favoriteIds}`

权限：`gis:map:favorite`

处理：

- 只删除 `favorite_id in favoriteIds` 且 `user_id = currentUserId()` 的收藏。
- 空 ID 集合返回业务异常。
- 删除不存在或非本人收藏时返回成功但不删除其他用户数据，保持幂等和越权安全。

## 代码结构

新增：

- `domain/GisMapFavorite.java`
- `domain/bo/GisMapFavoriteBo.java`
- `domain/vo/GisMapFavoriteVo.java`
- `mapper/GisMapFavoriteMapper.java`

修改：

- `controller/GisMapController.java`
- `service/IGisMapService.java`
- `service/impl/GisMapServiceImpl.java`
- `script/sql/gis.sql`
- 二期台账和全局设计变更文档

## 验证策略

- 策略测试覆盖收藏接口路径、权限和模型字段。
- 服务测试覆盖：
  - 新增收藏成功并自动补收藏名称。
  - 重复收藏被拒绝。
  - 收藏列表返回可定位地图摘要。
  - 业务对象缺失时收藏列表保留记录并标记不可定位。
  - 删除收藏限定当前用户。
- 最终运行 GIS 地图相关目标测试和 `git diff --check`。

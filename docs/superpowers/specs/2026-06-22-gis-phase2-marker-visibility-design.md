# GIS 二期第 10 步标注可见范围控制后端设计

## 背景

GIS 二期第 7 步已经落地 `gis_marker` 标注点主表，并预留 `visibility_scope`、`enterprise_id`、`dept_id`、`create_user_id` 字段；第 8 步和第 9 步分别补齐处理记录和图片接口。当前剩余风险是标注点详情、列表、地图图层、检索、处理记录和图片入口只校验标注点存在，尚未按可见范围限制访问。

本步只建设后端可见性策略，不修改前端地图、移动端页面或菜单结构。

## 范围

- `PRIVATE`：仅创建人可访问。
- `ENTERPRISE`：创建人可访问；当前用户部门对应的企业可访问同企业标注点。
- `PARK`：创建人可访问；在现有 RuoYi-Plus 部门数据权限范围内可访问。
- `PUBLIC`：登录用户在部门数据权限过滤后可访问。
- 超级管理员不受标注可见范围限制。
- 测试上下文无登录时沿用用户 ID `0L`，只可访问创建人为 `0L` 或公开标注。

## 非范围

- 不新增用户与企业多对多授权表。
- 不新增移动端角色体系、企业用户身份表或跨企业授权能力。
- 不修改 `nanda-gis-web` 前端地图、图层、搜索定位、高亮、弹窗或移动端页面代码。
- 不调整现有菜单权限码和 SQL 表结构。

## 后端设计

### 标注点服务

`GisMarkerServiceImpl` 作为标注点可见性统一入口：

- `queryById` 先走 `GisMarkerMapper.selectVoById` 和部门数据权限，再按标注可见范围做二次判断；不可访问返回 `null`。
- `queryPageList` 和 `queryList` 在原查询条件基础上追加可见范围条件。
- `updateByBo`、`updateStatusDirect` 和 `deleteWithValidByIds(..., true)` 在写入前调用 `ensureMarkerAccessible`，不可访问时报 `ServiceException("标注点不存在或无权访问")`。
- `insertByBo` 默认填充当前用户 ID 和当前部门 ID，测试上下文无登录时仍回退为 `0L` 用户。

### 企业归属判断

当前登录上下文没有独立企业 ID。为避免新增授权模型，本步通过当前用户 `deptId` 查询 `gis_enterprise.dept_id` 对应企业，得到企业 ID 集合后匹配 `gis_marker.enterprise_id`。

该策略延续一期权限隔离口径：部门数据权限仍是外层边界，企业归属只用于 `ENTERPRISE` 标注的进一步匹配。若后续移动端明确企业用户身份来源，再单独扩展企业授权模型。

### 地图接口

`GisMapServiceImpl` 直接使用 `GisMarkerMapper` 查询标注点，因此需要同步应用可见性判断：

- 标注点图层数据过滤不可见标注。
- 全要素检索过滤不可见标注。
- `MARKER` 要素详情不可见时报 `ServiceException("地图要素不存在或无权访问")`。
- 地图收藏列表通过要素详情补全，收藏到不可见标注时按既有脏收藏逻辑降级为 `located=false`。

## 验收

- `GisMarkerServiceImplTest` 覆盖他人私有标注不可访问、修改和状态更新前置访问校验。
- `GisMapServiceImplTest` 覆盖标注点图层、检索和详情在可访问标注下保持原有行为。
- 最终回归覆盖标注点、处理记录、图片、地图图层、搜索、详情、收藏、关联和周边设施接口。

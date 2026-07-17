# GIS 地图检索 Wrapper 过滤优化设计

## 背景

`GET /gis/map/search` 当前会按业务类型查询企业、排口、应急池、河道、水利设施、管网、节点、监测设备和标注点，再在 Java 集合中通过 `filter` 应用关键词、状态、企业、河道、设备健康状态和标注处理状态等条件。该实现功能正确，但在数据量增长后会拉取过多候选数据。

本次只优化地图检索接口 `map/search`，不调整 `/gis/map/layer-data`，不修改前端地图目录。

## 目标

- 将 `map/search` 中可由单表 wrapper 表达的条件下推到 MyBatis-Plus `Wrappers.lambdaQuery(...)`。
- 保持接口协议、返回结构、分组顺序和旧调用兼容。
- 保留无法无损下推或涉及权限判断的内存过滤逻辑。
- 增加单元测试捕获 wrapper，验证关键条件确实进入 SQL 条件。

## 范围

### 包含

- 优化 `GisMapServiceImpl.search(...)` 及其私有搜索方法。
- 下推关键词、通用状态、企业 ID、河道 ID、设备健康状态、标注处理状态。
- 设备按企业过滤通过绑定表先查询设备 ID，再在设备查询 wrapper 中使用 `IN` 条件。
- 标注可见范围 `canAccessMarker` 继续保留在内存判断中。
- 补充 `GisMapServiceImplTest` 的 wrapper 断言。

### 不包含

- 不修改 `/gis/map/layer-data`。
- 不新增 mapper XML 或自定义 SQL。
- 不新增路由、BO/VO 字段、数据库表或索引。
- 不修改前端地图展示、搜索定位、高亮或弹窗代码。

## 设计

每类搜索方法先构建 `LambdaQueryWrapper`，再调用对应 mapper 查询。默认状态逻辑保持现有口径：`statuses` 为空且未显式包含禁用时默认只查启用；`statuses` 非空时以 `statuses` 为准。关键词使用 `and(wrapper -> ... or ... like ...)` 组合各业务名称、编码等字段，避免在 Java 集合中逐条匹配。

设备按企业过滤不能直接读取设备主表字段，因此先从 `gis_device_bind` 查询启用且目标类型为企业的绑定关系，得到设备 ID 集合；如果集合为空，直接返回空结果；否则在设备 wrapper 上追加 `device_id in (...)`。标注可见范围依赖登录用户、部门和当前企业集合，继续在查询后通过 `canAccessMarker` 判断，避免权限语义变化。

## 测试

- 捕获排口搜索 wrapper，验证关键词、企业 ID、河道 ID 和状态条件下推。
- 捕获监测设备搜索 wrapper，验证设备健康状态下推。
- 捕获标注搜索 wrapper，验证标注处理状态和关键词下推，且仍保留可见范围过滤。
- 运行 `GisMapServiceImplTest` 和 `GisMapSearchPolicyTest`。

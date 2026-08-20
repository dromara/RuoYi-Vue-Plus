# 检测记录 queryByBiz 参数契约设计

## 背景

检测记录按关联对象查询接口当前将 `bizType` 和 `bizId` 放在 URL 路径中。为统一查询接口的参数传递方式，改为通过 query param 传递两个参数。

## 设计

- 接口保持 `GET /gis/inspection-record/by-biz`。
- `bizType` 使用 `@RequestParam GisInspectionBizTypeEnum`，继续限制为 `PIPELINE` 和 `PIPELINE_NODE`，Controller 转换为枚举编码后调用既有 Service。
- `bizId` 使用 `@RequestParam Long`。
- Service 的 `queryByBiz(String bizType, Long bizId)` 签名、校验、查询逻辑和数据库结构不变。
- 同步更新 Controller 契约测试，断言 `GetMapping` 不再包含路径占位符，并断言两个参数使用 `RequestParam`。
- 不修改地图相关接口、前端地图目录或其他业务接口；若仓库内存在检测记录 API 调用，统一改为 query 参数格式。

## 验收

- 契约测试通过。
- `rg` 搜索确认检测记录 `queryByBiz` 不再使用 `/{bizType}/{bizId}` 路径模板。
- GIS 聚焦测试通过，`git diff --check` 无输出。

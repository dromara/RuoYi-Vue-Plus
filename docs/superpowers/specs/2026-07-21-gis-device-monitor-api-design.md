# GIS设备监控接口设计

## 背景

三期已有后台管理接口：

- `GET /gis/monitor-device/list`：分页查询监测设备。
- `GET /gis/monitor-data/latest/list`：分页查询最新监测数据。
- `GET /gis/monitor-data/history/list`：分页查询历史监测数据。

这些接口能满足后台列表管理，但实时监控页面通常先分页选择设备，再查看某台设备的实时指标和历史趋势。若前端直接拼接多个后台列表接口，调用语义不够清晰，也容易遗漏设备维度、时间范围和指标过滤口径。

## 目标

新增面向设备监控使用场景的后端接口：

1. 分页获取可监控设备列表。
2. 获取某台设备的最新指标数据，用于实时监控展示。
3. 获取某台设备的历史指标数据，用于每个指标趋势图，支持时间过滤。

## 非目标

- 不新增设备监控专用数据库表。
- 不改变监测数据写入链路。
- 不引入新的权限模型，优先复用已有 `gis:monitorDevice:list`、`gis:monitorData:latest`、`gis:monitorData:history`。
- 不一次性返回无限历史数据；历史接口继续分页，避免趋势图请求拖垮接口。

## 接口设计

### 分页获取监控设备列表

路径：`GET /gis/monitor-device/monitor/list`

权限：`gis:monitorDevice:list`

入参：复用 `GisMonitorDeviceBo` 和 `PageQuery`，支持现有字段：

- `deviceCode`
- `deviceName`
- `deviceType`
- `protocolType`
- `deptId`
- `healthStatus`
- `status`
- `pageNum`
- `pageSize`

返回：`R<PageResult<GisMonitorDeviceVo>>`

说明：该接口语义上服务实时监控入口，内部复用 `monitorDeviceService.queryPageList`，保留当前启用绑定信息补齐能力。

### 获取某台设备最新指标

路径：`GET /gis/monitor-data/device/{deviceId}/latest`

权限：`gis:monitorData:latest`

入参：

- `deviceId`：路径参数，必填。
- `metricCode`：可选；传入时只返回单个指标的最新数据。

返回：`R<List<GisMonitorDataLatestVo>>`

查询口径：

- 固定按 `deviceId` 过滤。
- 可选按 `metricCode` 过滤。
- 按 `metricCode` 升序、`collectTime` 降序、`latestId` 降序稳定排序。
- 返回 VO 继续补齐 `device` 和 `enterprise` 对象。

### 获取某台设备历史指标

路径：`GET /gis/monitor-data/device/{deviceId}/history`

权限：`gis:monitorData:history`

入参：

- `deviceId`：路径参数，必填。
- `metricCode`：可选；传入时只返回单个指标历史。
- `beginTime`：可选，采集开始时间。
- `endTime`：可选，采集结束时间。
- `pageNum`
- `pageSize`

返回：`R<PageResult<GisMonitorDataHistoryVo>>`

查询口径：

- 固定按 `deviceId` 过滤。
- 可选按 `metricCode` 过滤。
- `beginTime/endTime` 写入 `GisMonitorDataHistoryBo.params`，复用现有历史数据时间范围查询。
- 按 `collectTime` 降序、`historyId` 降序返回，便于列表查看；前端趋势图如需时间升序，可在客户端按时间重排。
- 返回 VO 继续补齐 `device` 和 `enterprise` 对象。

## 代码边界

- `GisMonitorDeviceController`：新增 `monitorList(...)`，不改已有 `/list`。
- `GisMonitorDataController`：新增 `deviceLatest(...)` 和 `deviceHistory(...)`。
- `IGisMonitorDataLatestService` / `GisMonitorDataLatestServiceImpl`：新增按设备查询最新指标列表方法。
- `IGisMonitorDataHistoryService` / `GisMonitorDataHistoryServiceImpl`：新增按设备分页查询历史指标方法。
- `GisPhase3ControllerPolicyTest`：补路由和权限契约。
- `GisMonitorDataQueryServiceImplTest`：补设备维度最新/历史查询过滤测试。
- `GisPhase3SqlPolicyTest`：若复用现有权限码，不新增 SQL 断言；只确认新 Controller 方法权限仍能被现有 SQL 覆盖。

## 验收

- 设备监控列表接口返回分页设备，并保留设备当前绑定字段。
- 某台设备最新指标接口只返回该设备最新指标，支持 `metricCode` 过滤。
- 某台设备历史指标接口只返回该设备历史数据，支持 `metricCode` 与 `beginTime/endTime` 过滤。
- 新接口都有 `@SaCheckPermission`。
- 目标测试通过，`git diff --check` 通过。

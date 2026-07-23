# GIS预警记录批量处置与模板变量修复设计

## 背景

GIS 三期预警记录当前只支持单条接收、处置、关闭和标记误报。后台预警记录列表需要对多条记录统一选择处置方式后一次提交，不能由前端循环调用单条接口。

指标预警内容模板已支持 `{deviceName}`、`{deviceCode}`、`{targetName}`、`{targetCode}`、`{enterpriseName}` 等变量，但真实监测写入链路在触发预警评估时传入的历史数据 VO 未补齐设备对象和业务归属名称，导致地图弹窗和后台详情展示的预警内容变量为空。

## 目标

1. 预警记录支持四个动作的统一批量处置：接收、处置、关闭、标记误报。
2. 前端预警记录列表勾选多条后，点击批量处置，弹窗选择处理方式并一次提交批量 ID。
3. 批量处置后端复用现有单条状态流转规则和处置记录写入规则。
4. 指标预警内容模板变量补齐设备名称、设备编码、业务对象名称、业务对象编码和企业名称。
5. 保持现有地图弹窗预警记录面板消费 `warningContent` 的方式不变。

## 非目标

- 不新增预警状态或处置动作枚举。
- 不改 `gis_warning_record` 和 `gis_warning_process_record` 表结构。
- 不修改真实 GIS 一张图、Mars3D/Cesium 或地图组件。
- 不做部分成功的批量处置结果返回；一批中任一记录校验失败时整体回滚。

## 方案比较

### 方案 A：前端循环调用单条接口

实现最少，但会产生多次请求，失败时容易出现部分成功，且不符合本次“一次提交批量 ids”的要求。

### 方案 B：后端提供四个批量接口

接口语义直观，但会重复四套 Controller/API 封装，后续新增动作时扩展成本高。

### 方案 C：后端提供一个统一批量处置接口

请求体传 `warningIds`、`processAction`、`processContent`、`attachmentIds`。后端按动作分派到同一套状态流转规则，前端只维护一个 API 和一个弹窗。

本次采用方案 C。

## 后端设计

新增 `GisWarningBatchProcessBo`，字段包括：

- `warningIds: List<Long>`：预警 ID 集合，不能为空。
- `processAction: String`：处置动作，取值为 `ACCEPT`、`PROCESS`、`CLOSE`、`FALSE_POSITIVE`。
- `processContent: String`：处置内容。
- `attachmentIds: String`：附件 ID 集合，处置动作可传。

`GisWarningRecordController` 新增：

```http
POST /gis/warning-record/batch-process
```

权限复用 `gis:warningRecord:process`，日志仍为“预警记录”更新操作，保留 `@RepeatSubmit`。

`IGisWarningRecordService` 新增：

```java
Boolean batchProcess(GisWarningBatchProcessBo bo);
```

`GisWarningRecordServiceImpl` 内按 `processAction` 映射现有状态机：

- `ACCEPT`：`PENDING -> PROCESSING`
- `PROCESS`：`PENDING/PROCESSING -> PROCESSED`
- `CLOSE`：`PENDING/PROCESSING/PROCESSED -> CLOSED`
- `FALSE_POSITIVE`：`PENDING/PROCESSING/PROCESSED -> FALSE_POSITIVE`

批量方法使用事务包裹，逐条调用共享私有流转方法。若任一记录不存在、动作非法或状态不允许，则抛 `ServiceException` 并整体回滚。

## 模板变量修复

`GisMonitorDataWriteServiceImpl.write()` 已经在写入历史数据前拿到 `GisMonitorDeviceVo device` 和 `GisMonitorTargetContext target`。本次在转换 `GisMonitorDataHistoryVo` 后补齐：

- `vo.device = device`
- `vo.enterprise` 至少包含 `enterpriseId` 和 `enterpriseName`
- `targetName/targetCode` 通过扩展历史 VO 字段传给评估服务

`GisWarningEvaluateServiceImpl.warningVariables()` 改为从 history VO 读取：

- `enterpriseName`
- `targetName`
- `targetCode`
- `deviceName`
- `deviceCode`

缺值仍渲染为空字符串，不中断预警生成。

## 前端设计

`nanda-gis-web/src/api/gis/warning-record` 新增：

```ts
warningRecordBatchProcess(data: GisWarningRecordBatchProcessForm)
```

`GisWarningRecordBatchProcessForm` 包含：

- `warningIds`
- `processAction`
- `processContent`
- `attachmentIds`

`warning-record/index.vue` 增加多选和批量处置弹窗：

- 未选择记录时点击批量处置提示先选择记录。
- 弹窗中用 Select 选择处理方式。
- 接收动作不要求处置内容，其余动作展示处置内容输入框。
- 确认后调用一次统一批量接口，并刷新列表、清理勾选。

## 测试策略

后端：

- 覆盖批量处置一次请求可处理多条记录，并为每条记录写入处置记录。
- 覆盖非法状态时抛错并阻止后续更新。
- 覆盖指标预警模板能渲染 `deviceName/deviceCode/targetName/targetCode/enterpriseName`。

前端：

- 覆盖 API 中存在统一批量接口和请求模型。
- 覆盖预警记录页面开启多选、存在批量处置按钮、调用统一批量接口，不循环调用单条接口。

## 验收标准

- 预警记录列表可勾选多条记录，统一选择接收、处置、关闭或误报后一次提交。
- 后端只新增一个批量处置接口，前端批量操作只调用该接口。
- 批量处置每条记录均生成处置记录，失败时整体回滚。
- 真实监测写入触发的指标预警内容中，`{deviceName}` 不再为空，业务对象和企业变量可按当前设备绑定展示。
- 后端目标测试、前端聚焦测试和 `git diff --check` 通过。

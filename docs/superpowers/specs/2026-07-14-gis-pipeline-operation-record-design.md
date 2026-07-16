# GIS 管网运维记录后端对接设计

## 背景

后台地图弹窗模拟页的管网详情已经展示“运维记录”页签，字段包括运维时间、运维内容、运维单位、负责人和现场图片。当前这些记录由前端 `map-popup-detail-drawer.vue` 根据管网详情临时拼装，缺少真实后端数据源，时间筛选也只在本地模拟数据上执行。

通用附件能力和管网资料附件类型已经具备，`DESIGN_DRAWING`、`ACCEPTANCE_REPORT`、`OPERATION_RECORD` 已在后端枚举、SQL 字典和前端配置中存在。本次不再处理附件类型，只补齐管网运维记录数据模型、后端接口和前端调用。

## 目标

- 新增管网运维记录后端表和标准分层代码。
- 提供管网详情页签可调用的运维记录列表接口。
- 提供地图弹窗可调用的新增和删除接口。
- 支持按运维时间范围筛选。
- 前端移除管网运维记录本地模拟数据，改为打开页签时懒加载后端数据。
- 保持当前管网弹窗卡片式展示和空状态，新增录入使用居中弹窗。

## 非目标

- 不做通用 `bizType + bizId` 运维记录表。
- 不改企业、排口、标注点等非管网业务的处理记录逻辑。
- 不改通用附件上传、下载、删除流程。
- 不新增复杂工作流、派单、审批或运维状态流转。
- 不在本次实现中构建独立管网运维记录管理页面。

## 方案

采用新增管网专用运维记录模块的方案，表名为 `gis_pipeline_operation_record`。该模块与现有 `GisMarkerProcessRecord` 保持相近风格，但字段语义贴合管网运维：

- `record_id`：运维记录 ID。
- `pipeline_id`：管网 ID。
- `operation_time`：运维时间。
- `operation_content`：运维内容。
- `operation_unit`：运维单位。
- `principal`：负责人。
- `remark`：备注。
- 通用审计字段和 `del_flag`。

后端新增 `GisPipelineOperationRecord`、`GisPipelineOperationRecordBo`、`GisPipelineOperationRecordVo`、Mapper、Service、Controller。列表接口挂在管网资源下：

```text
GET /gis/pipeline/{pipelineId}/operation-records
```

接口权限为 `gis:pipeline:operationRecord:list`。查询参数使用 BO 承载，并沿用 `params.beginTime`、`params.endTime` 做时间范围筛选，便于前端 `RangePicker` 对接。排序为 `operation_time desc, record_id desc`。

为了让后续录入能力自然扩展，同步预留新增接口：

```text
POST /gis/pipeline/{pipelineId}/operation-record
```

权限为 `gis:pipeline:operationRecord:add`。保存前校验管网存在、运维内容不为空、运维时间缺省时填充当前时间。

同步提供单条或批量删除接口：

```text
DELETE /gis/pipeline/operation-record/{recordIds}
```

权限为 `gis:pipeline:operationRecord:remove`。删除前校验记录存在，并按项目通用删除模式执行逻辑删除。

## 前端对接

前端新增 `src/api/gis/pipeline-operation-record` API 模块：

- `gisPipelineOperationRecordList(pipelineId, query)`：调用列表接口。
- `gisPipelineOperationRecordAdd(pipelineId, data)`：调用新增接口。
- `gisPipelineOperationRecordRemove(recordIds)`：调用删除接口。
- `GisPipelineOperationRecordVO`：字段与后端 VO 对齐。
- `GisPipelineOperationRecordForm`：新增表单模型，使用 `Partial<GisPipelineOperationRecordVO>`。
- `GisPipelineOperationRecordQuery`：包含 `params.beginTime`、`params.endTime`。

`map-popup-detail-drawer.vue` 中移除 `pipelineOperationRecords` 本地模拟 computed。新增 `pipelineOperationRecords`、`pipelineOperationLoading` 状态和 `loadPipelineOperationRecords()` 方法。

当用户打开管网页签 `history` 时：

1. 若当前详情不是 `PIPELINE` 或缺少 `bizId`，不请求接口。
2. 读取 `pipelineOperationTimeRange`，转换为 `params.beginTime`、`params.endTime`。
3. 调用后端列表接口，结果写入 `pipelineOperationRecords`。
4. `RangePicker` 变化和“重置”按钮重新查询后端。

新增运维记录时，页签内只展示“新增运维记录”按钮，不常驻新增表单，也不展示表单重置按钮。用户点击新增后，在屏幕中间打开 `Modal`，填写运维时间、运维内容、运维单位、负责人、现场图片 OSS ID 和备注。Modal 点击确认时调用新增接口；新增成功后关闭 Modal、清空表单并刷新当前列表。

删除运维记录时，每条记录卡片右上角展示“删除”，使用 `Popconfirm` 二次确认后调用删除接口；删除成功后刷新当前列表，并保留当前时间筛选条件。

展示字段保持不变：

- 运维时间：`operationTime`。
- 运维内容：`operationContent`。
- 运维单位：`operationUnit`。
- 负责人：`principal`。
- 现场图片：新增时先上传到 OSS，提交运维记录时携带 `ossIds`，后端保存运维记录后写入附件表关联。

## SQL 与权限

初始化 SQL `script/sql/gis.sql` 新增 `gis_pipeline_operation_record` 表。升级 SQL 新增 `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`，包含建表和菜单权限补丁。

菜单权限追加在管网菜单下：

- `gis:pipeline:operationRecord:list`：查询管网运维记录。
- `gis:pipeline:operationRecord:add`：新增管网运维记录。
- `gis:pipeline:operationRecord:remove`：删除管网运维记录。

如果环境未导入按钮权限，前端接口会被权限拦截；因此 SQL 是本次后端对接的必要交付物。

## 错误与降级

- 管网不存在或无权访问：后端抛出 `ServiceException("管网不存在或无权访问")`。
- 运维内容为空：后端抛出 `ServiceException("运维内容不能为空")`。
- 删除记录不存在：后端抛出业务异常，不执行删除。
- 列表接口异常：前端保持页签不崩溃，由请求层提示错误。
- 新增接口异常：Modal 保持打开，由请求层提示错误，并在 finally 中恢复确认按钮 loading。
- 删除接口异常：记录仍保留，由请求层提示错误，并在 finally 中恢复删除按钮 loading。
- 列表为空：前端显示“暂无运维记录”。
- 现场图片为空：显示 `-`。

## 测试

后端测试：

- 策略测试验证 controller 路由、权限、模型字段、SQL 表和权限。
- Service 单测验证列表查询前校验管网存在、新增默认运维时间、缺失内容拒绝保存、删除接口校验并逻辑删除。

前端测试：

- API 源码契约测试验证列表、新增、删除接口路径。
- 弹窗源码契约测试验证已调用 `gisPipelineOperationRecordList`、`gisPipelineOperationRecordAdd`、`gisPipelineOperationRecordRemove`，保留 `RangePicker`，新增表单放在居中 Modal 中，不再拼装“例行巡检/资料复核”模拟记录。

验证命令：

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts src/api/gis/pipeline-operation-record/__tests__/index.test.ts
git diff --check
```

## 实施记录

已于 2026-07-14 按本设计落地。

- 后端已新增 `gis_pipeline_operation_record` 表、升级 SQL、权限按钮、Entity/BO/VO/Mapper/Service/Controller。
- 列表接口为 `GET /gis/pipeline/{pipelineId}/operation-records`，新增接口为 `POST /gis/pipeline/{pipelineId}/operation-record`，删除接口为 `DELETE /gis/pipeline/operation-record/{recordIds}`。
- 前端已新增 `src/api/gis/pipeline-operation-record`，地图弹窗管网“运维记录”页签已移除本地模拟数据，改为按页签和时间范围调用后端接口。
- 真实菜单父 ID 使用当前 `gis.sql` 中的管网管理菜单 `1762500000000000130`。

2026-07-16 设计修订：

- 地图弹窗管网“运维记录”页签只展示“新增运维记录”入口，点击后打开居中 Modal 录入。
- Modal 确认后调用新增接口，成功后关闭 Modal、清空表单并刷新列表。
- Modal 中“现场图片”使用点击或拖入上传，支持多文件；上传先走 OSS 接口拿到 `ossIds`，新增运维记录接口提交这些 `ossIds`。
- 后端新增运维记录时先插入 `gis_pipeline_operation_record`，再查询 OSS 信息并批量插入 `gis_attachment`，关联 `bizType=PIPELINE`、`bizId=pipelineCode`、`attachmentType=OPERATION_RECORD`；OSS 必须带有通用附件上传链路写入的 `ext1` 元数据。
- 记录卡片内提供删除入口，确认后调用删除接口并刷新列表。
- 设计文档以本后端仓库文档为准，前端仓库不再新增独立设计文档。

2026-07-16 设计修订二：

- 补齐后端删除接口 `DELETE /gis/pipeline/operation-record/{recordIds}`，权限为 `gis:pipeline:operationRecord:remove`，删除前校验记录存在并执行逻辑删除。
- 现场图片上传时不再传入 `refId`，仅写入 `bizType=gis_attachment`、`refType=OPERATION_RECORD`、`source=gis`、`isTemp=false` 等可校验元数据。
- 系统 OSS 服务新增扩展信息更新能力，支持按 OSS ID 批量合并更新 `ext1` JSON，保留上传阶段写入的 `fileSize`、`contentType` 等字段。
- 新增运维记录保存成功取得 `recordId` 后，GIS 服务调用 OSS 扩展信息更新能力反写 `refId=recordId`，再将现场图片写入 `gis_attachment`，附件 `bizType=OPERATION_RECORD`、`bizId=recordId`、`attachmentType=SITE_IMAGE`。
- 后端校验 OSS 现场图片时允许新增前 `refId` 为空，但不允许绑定到其他记录；反写后再次查询用于写附件的数据。
- 前端上传现场图片的 `ossExt` 移除 `refId` 字段，新增运维记录接口仍提交 `ossIds`。

验证结果：

- 后端聚焦测试通过：`GisPipelineOperationRecordPolicyTest`、`GisPipelineOperationRecordServiceImplTest` 共 7 个用例通过。
- 前端聚焦测试通过：API 契约测试和弹窗契约测试共 8 个用例通过。
- `pnpm typecheck` 当前被项目既有 TypeScript 配置和旧错误阻塞；过滤输出未发现本次新增 API 或弹窗文件相关错误。

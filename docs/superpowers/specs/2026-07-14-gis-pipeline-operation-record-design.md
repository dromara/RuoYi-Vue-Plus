# GIS 管网运维记录后端对接设计

## 背景

后台地图弹窗模拟页的管网详情已经展示“运维记录”页签，字段包括运维时间、运维内容、运维单位、负责人和现场图片。当前这些记录由前端 `map-popup-detail-drawer.vue` 根据管网详情临时拼装，缺少真实后端数据源，时间筛选也只在本地模拟数据上执行。

通用附件能力和管网资料附件类型已经具备，`DESIGN_DRAWING`、`ACCEPTANCE_REPORT`、`OPERATION_RECORD` 已在后端枚举、SQL 字典和前端配置中存在。本次不再处理附件类型，只补齐管网运维记录数据模型、后端接口和前端调用。

## 目标

- 新增管网运维记录后端表和标准分层代码。
- 提供管网详情页签可调用的运维记录列表接口。
- 支持按运维时间范围筛选。
- 前端移除管网运维记录本地模拟数据，改为打开页签时懒加载后端数据。
- 保持当前管网弹窗卡片式展示和空状态。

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
- `site_image_oss_ids`：现场图片 OSS ID 列表，逗号分隔。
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

权限为 `gis:pipeline:operationRecord:add`。保存前校验管网存在、运维内容不为空、运维时间缺省时填充当前时间。该接口本次不接入弹窗 UI，但后端能力完整。

## 前端对接

前端新增 `src/api/gis/pipeline-operation-record` API 模块：

- `gisPipelineOperationRecordList(pipelineId, query)`：调用列表接口。
- `GisPipelineOperationRecordVO`：字段与后端 VO 对齐。
- `GisPipelineOperationRecordQuery`：包含 `params.beginTime`、`params.endTime`。

`map-popup-detail-drawer.vue` 中移除 `pipelineOperationRecords` 本地模拟 computed。新增 `pipelineOperationRecords`、`pipelineOperationLoading` 状态和 `loadPipelineOperationRecords()` 方法。

当用户打开管网页签 `history` 时：

1. 若当前详情不是 `PIPELINE` 或缺少 `bizId`，不请求接口。
2. 读取 `pipelineOperationTimeRange`，转换为 `params.beginTime`、`params.endTime`。
3. 调用后端列表接口，结果写入 `pipelineOperationRecords`。
4. `RangePicker` 变化和“重置”按钮重新查询后端。

展示字段保持不变：

- 运维时间：`operationTime`。
- 运维内容：`operationContent`。
- 运维单位：`operationUnit`。
- 负责人：`principal`。
- 现场图片：先展示 `siteImageOssIds` 文本；若为空显示 `-`。

## SQL 与权限

初始化 SQL `script/sql/gis.sql` 新增 `gis_pipeline_operation_record` 表。升级 SQL 新增 `script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`，包含建表和菜单权限补丁。

菜单权限追加在管网菜单下：

- `gis:pipeline:operationRecord:list`：查询管网运维记录。
- `gis:pipeline:operationRecord:add`：新增管网运维记录。

如果环境未导入按钮权限，前端接口会被权限拦截；因此 SQL 是本次后端对接的必要交付物。

## 错误与降级

- 管网不存在或无权访问：后端抛出 `ServiceException("管网不存在或无权访问")`。
- 运维内容为空：后端抛出 `ServiceException("运维内容不能为空")`。
- 列表接口异常：前端保持页签不崩溃，由请求层提示错误。
- 列表为空：前端显示“暂无运维记录”。
- 现场图片为空：显示 `-`。

## 测试

后端测试：

- 策略测试验证 controller 路由、权限、模型字段、SQL 表和权限。
- Service 单测验证列表查询前校验管网存在、新增默认运维时间、缺失内容拒绝保存。

前端测试：

- API 源码契约测试验证接口路径为 `/gis/pipeline/{pipelineId}/operation-records`。
- 弹窗源码契约测试验证已调用 `gisPipelineOperationRecordList`，保留 `RangePicker`，不再拼装“例行巡检/资料复核”模拟记录。

验证命令：

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest test
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts src/api/gis/pipeline-operation-record/__tests__/index.test.ts
git diff --check
```

## 实施记录

已于 2026-07-14 按本设计落地。

- 后端已新增 `gis_pipeline_operation_record` 表、升级 SQL、权限按钮、Entity/BO/VO/Mapper/Service/Controller。
- 列表接口为 `GET /gis/pipeline/{pipelineId}/operation-records`，新增接口为 `POST /gis/pipeline/{pipelineId}/operation-record`。
- 前端已新增 `src/api/gis/pipeline-operation-record`，地图弹窗管网“运维记录”页签已移除本地模拟数据，改为按页签和时间范围调用后端接口。
- 真实菜单父 ID 使用当前 `gis.sql` 中的管网管理菜单 `1762500000000000130`。

验证结果：

- 后端聚焦测试通过：`GisPipelineOperationRecordPolicyTest`、`GisPipelineOperationRecordServiceImplTest` 共 7 个用例通过。
- 前端聚焦测试通过：API 契约测试和弹窗契约测试共 8 个用例通过。
- `pnpm typecheck` 当前被项目既有 TypeScript 配置和旧错误阻塞；过滤输出未发现本次新增 API 或弹窗文件相关错误。

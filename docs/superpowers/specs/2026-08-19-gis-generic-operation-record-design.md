# GIS 通用要素运维记录重构设计

## 背景

当前运维记录以管网专用模型实现，数据库表、Java 类、接口路径、权限码和前端组件均带有 `pipeline` 命名。表 `gis_pipeline_operation_record` 仅通过 `pipeline_id` 关联管网，无法复用于企业、排口、应急池、河道、水利设施、排水节点、监测设备和用户标注点。

地图弹窗模拟页中，管网已经提供“运维记录”和“附件资料”标签；排水节点仍展示“历史数据”和“现场图片”标签，未接入真实运维记录能力，附件范围也被固定为现场图片。

## 目标

- 将管网专用运维记录重构为面向系统全部现有 GIS 要素的通用能力。
- 数据库表统一命名为 `gis_operation_record`，通过 `biz_type + biz_id` 关联业务要素。
- 后端类、接口、权限和前端 API、类型、组件移除管网专用命名。
- 提供旧管网运维记录到通用表的幂等同步 SQL，保留原 `record_id` 和附件关联。
- 地图弹窗模拟页中，管网和排水节点统一展示“运维记录”和“附件资料”。
- 排水节点移除“历史数据”和独立“现场图片”标签，附件资料改为通用附件能力。

## 非目标

- 本次不新增独立运维记录后台管理菜单或列表页面。
- 本次不新增派单、审批、状态流转、提醒或工单能力。
- 本次不修改真实三维地图弹窗，仅修改后台地图弹窗模拟页。
- 本次不为管网和节点之外的模拟弹窗新增运维标签，但通用后端和前端组件必须支持后续直接接入。
- 本次不保留旧 `/gis/pipeline/**/operation-record*` 接口兼容层。

## 数据模型

新表命名为 `gis_operation_record`，字段如下：

- `record_id bigint`：运维记录 ID，沿用原主键生成与附件关联口径。
- `biz_type varchar(32)`：GIS 要素类型，取值限定为系统现有九类要素。
- `biz_id bigint`：GIS 要素主键。
- `operation_time datetime`：运维时间。
- `operation_content varchar(1000)`：运维内容。
- `operation_unit varchar(128)`：运维单位。
- `principal varchar(64)`：负责人。
- `remark varchar(500)`：备注。
- 通用审计字段和 `del_flag`。

表建立 `(biz_type, biz_id)` 联合索引和 `operation_time` 索引。运维记录不能作为另一条运维记录的目标，允许的 `biz_type` 为：

```text
ENTERPRISE
OUTFALL
EMERGENCY_POOL
RIVER
HYDRAULIC_FACILITY
PIPELINE
PIPELINE_NODE
MONITOR_DEVICE
MARKER
```

## 旧数据迁移

升级脚本新增 `script/sql/update/2026-08-19-gis-generic-operation-record.sql`：

1. 使用 `create table if not exists` 创建 `gis_operation_record`。
2. 从 `gis_pipeline_operation_record` 复制数据，保持原 `record_id`，写入 `biz_type='PIPELINE'`、`biz_id=pipeline_id`。
3. 通过目标表主键不存在条件保证脚本重复执行时不会重复插入。
4. 保留旧表作为上线迁移备份，不在升级脚本中执行删除。
5. 输出旧表有效记录数、通用表中已迁移管网记录数和缺失记录检查结果。
6. 更新既有菜单 ID 的名称和权限码，保留 `sys_role_menu` 中已有角色授权关系。

由于现场图片附件使用 `biz_type=OPERATION_RECORD`、`biz_id=record_id` 关联，迁移保持 `record_id` 不变后无需修改 `gis_attachment`。

全量初始化脚本 `script/sql/gis.sql` 仅定义 `gis_operation_record` 和新权限码，不再创建管网专用运维表。

## 后端设计

原 `GisPipelineOperationRecord*` 分层代码统一重命名为：

- `GisOperationRecord`
- `GisOperationRecordBo`
- `GisOperationRecordVo`
- `GisOperationRecordMapper`
- `IGisOperationRecordService`
- `GisOperationRecordServiceImpl`
- `GisOperationRecordController`

BO 和 VO 使用 `bizType`、`bizId` 替代 `pipelineId`。列表按 `bizType + bizId` 和可选时间范围查询，排序保持 `operation_time desc, record_id desc`。

通用接口为：

```text
GET    /gis/operation-record/list
POST   /gis/operation-record
DELETE /gis/operation-record/{recordIds}
```

列表查询参数包含 `bizType`、`bizId` 和 `params.beginTime/params.endTime`。新增请求体包含目标要素、运维字段和可选 `ossIds`。

`bizType` 取值固定为以下九类 GIS 要素：

| `bizType` | 对应要素 |
| --- | --- |
| `ENTERPRISE` | 企业 |
| `OUTFALL` | 排口 |
| `EMERGENCY_POOL` | 应急池 |
| `RIVER` | 河道 |
| `HYDRAULIC_FACILITY` | 河道水利设施 |
| `PIPELINE` | 管网 |
| `PIPELINE_NODE` | 管网节点 |
| `MONITOR_DEVICE` | 监测设备 |
| `MARKER` | 用户标注点 |

权限统一为：

```text
gis:operationRecord:list
gis:operationRecord:add
gis:operationRecord:remove
```

## 要素解析与校验

抽取可复用的 GIS 要素解析能力，按 `GisMapBizTypeEnum` 支持九类现有要素，并返回要素 ID、编码和名称等绑定上下文。通用附件解析和运维记录服务共同复用该能力，运维记录附件自身的 `OPERATION_RECORD` 分支由附件解析器单独处理，避免服务循环依赖。

列表和新增必须校验：

- `bizType` 非空且属于九类现有 GIS 要素。
- `bizId` 非空。
- 目标要素真实存在且当前用户可访问。
- `operationContent` 非空。

运维时间为空时由后端填充当前时间。删除继续执行逻辑删除，并校验传入记录全部存在。

## 现场图片与事务

运维记录现场图片继续使用通用附件表：

```text
biz_type=OPERATION_RECORD
biz_id=record_id
attachment_type=SITE_IMAGE
```

前端上传阶段尚无 `record_id`，OSS 扩展信息只写入 `bizType=gis_attachment`、`refType=OPERATION_RECORD`、`source=gis` 和 `isTemp=false`。新增运维记录成功后，后端在同一事务中反写 OSS `refId=record_id`，复查 OSS 扩展信息并写入 `gis_attachment`。

目标要素校验、记录写入、OSS 扩展信息反写或附件关联任一步骤失败时，新增事务回滚。

## 前端设计

前端 API 模块由 `src/api/gis/pipeline-operation-record` 重命名为 `src/api/gis/operation-record`，导出：

- `gisOperationRecordList(params)`
- `gisOperationRecordAdd(data)`
- `gisOperationRecordRemove(recordIds)`
- `GisOperationRecordVO`
- `GisOperationRecordForm`
- `GisOperationRecordQuery`

类型中的 `pipelineId` 替换为 `bizType` 和 `bizId`。

地图弹窗模拟组件统一重命名为：

- `operation-record-modal.vue`
- `map-popup-operation-records.vue`

组件只读取详情中的 `bizType/bizId`，不再依赖 `pipelineId/pipelineCode`。同一组件同时服务管网和排水节点，并可供其他要素弹窗后续直接挂载。

## 地图模拟弹窗标签

管网标签保持：

```text
基础信息、管网节点、监测汇总、管网拓扑、运维记录、附件资料
```

排水节点标签调整为：

```text
基础信息、实时监测、上下游拓扑、关联设施、运维记录、附件资料
```

排水节点删除原“历史数据”和独立“现场图片”标签。新的“附件资料”使用与管网一致的通用附件类型范围，不再固定为 `SITE_IMAGE`。运维记录卡片和新增弹窗内部仍保留现场图片上传、预览与空状态。

## 错误处理

- 非法要素类型：返回“运维记录业务类型不支持”。
- 要素 ID 为空：返回“业务ID不能为空”。
- 目标不存在或不可访问：返回对应要素不存在或无权访问异常。
- 运维内容为空：返回“运维内容不能为空”。
- OSS 不存在、已绑定其他记录或扩展信息不合法：拒绝新增并回滚事务。
- 前端列表加载失败：清空当前列表并由统一请求层提示。
- 新增或删除失败：保留当前弹窗或记录状态，并恢复按钮 loading。

## 测试与验收

后端测试覆盖：

- 新表名、字段、联合索引、菜单名称和权限码。
- 旧表管网数据幂等同步并保持 `record_id`。
- Controller 路径和权限。
- 九类要素类型解析与存在性校验。
- 列表按 `bizType + bizId` 和时间范围查询。
- 新增默认时间、内容校验、现场图片反写和事务失败。
- 删除校验与逻辑删除。
- 附件按 `record_id` 查询不受迁移影响。

前端测试覆盖：

- 通用 API 路径和 `bizType/bizId` 契约。
- 源码中不再引用旧管网运维 API 和组件名。
- 管网和排水节点均挂载通用运维组件。
- 排水节点存在“运维记录”“附件资料”，不存在“历史数据”“现场图片”标签。
- 排水节点附件配置与管网一致，不固定为 `SITE_IMAGE`。
- 通用运维列表的加载、时间筛选、新增、删除和现场图片展示。

验证使用 JDK 25 执行后端聚焦测试和 `ruoyi-gis` 模块测试；前端执行相关 Vitest、目录 ESLint 和目标路径类型检查；前后端均执行 `git diff --check`。

## 已确认决策

- 运维记录支持系统全部现有 GIS 要素。
- 不保留旧管网专用接口兼容期。
- 采用新建通用表并复制旧数据的迁移方式，旧表暂时保留。
- 排水节点附件资料改为与管网一致的通用附件能力。
- 运维记录内部继续保留现场图片能力。
- 用户已确认跳过规格文档人工审核等待，直接在当前分支编写实施计划并修改代码。

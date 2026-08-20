# GIS 管网与节点检测信息设计

## 1. 需求范围

为管网和管网节点增加人工维护的检测信息，并在前端提供检测附件查看入口。

- 每个管网或节点最多一条检测记录；再次填写时更新原记录。
- 检测记录独立于 `gis_pipeline` 和 `gis_pipeline_node` 主表。
- 节点检测字段：缺陷类型（漏水/脱落，可多选）、检测时间、检测单位。
- 管网检测字段：结构性缺陷名称、结构性缺陷数量、结构性缺陷级别、功能性缺陷名称、功能性缺陷数量、功能性缺陷级别、检测单位、检测时间。
- 检测图片、检测报告、检测视频使用现有 GIS 通用附件能力。
- 附件最终关联检测记录 ID，不关联管网或节点主表 ID。

## 2. 数据模型

新增 `gis_inspection_record` 表：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `inspection_id` | bigint | 检测记录主键 |
| `biz_type` | varchar(32) | 关联对象类型：`PIPELINE` 或 `PIPELINE_NODE` |
| `biz_id` | bigint | 管网 ID 或节点 ID |
| `node_defect_types` | varchar(500) | 节点缺陷类型编码集合，逗号分隔 |
| `structural_defect_names` | varchar(1000) | 结构性缺陷名称编码集合，逗号分隔 |
| `structural_defect_count` | int | 结构性缺陷数量 |
| `structural_defect_level` | varchar(32) | 结构性缺陷级别 |
| `functional_defect_names` | varchar(1000) | 功能性缺陷名称编码集合，逗号分隔 |
| `functional_defect_count` | int | 功能性缺陷数量 |
| `functional_defect_level` | varchar(32) | 功能性缺陷级别 |
| `inspection_unit` | varchar(200) | 检测单位 |
| `inspection_time` | datetime | 检测时间 |
| `remark` | varchar(500) | 备注 |
| 审计字段 | — | 复用 GIS 业务表的创建、更新和逻辑删除字段 |

约束：

- 主键为 `inspection_id`。
- 唯一索引 `(biz_type, biz_id)`，从数据库层保证一个对象只有一条检测记录。
- `biz_type=PIPELINE_NODE` 时只使用节点字段；`biz_type=PIPELINE` 时只使用管网字段。
- 新增和更新服务校验关联对象存在，并禁止更新时改变 `biz_type`、`biz_id`。
- 管网或节点删除时同步逻辑删除检测记录，避免产生孤儿记录。

多选字段保存稳定编码，不保存中文显示名；前端和 VO 展示时通过字典转换。

## 3. 后端接口

按 RuoYi-Plus 标准分层新增 `GisInspectionRecord` Entity、BO、VO、Mapper、Service 和 Controller，并提供：

```text
GET    /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}
POST   /gis/inspection-record
PUT    /gis/inspection-record
DELETE /gis/inspection-record/{inspectionId}
```

`by-biz` 在无记录时返回空结果；前端据此展示“新增检测信息”。新增成功返回检测记录 ID。

查询接口的 `bizType` 路径参数在 Controller 层显式声明为 `GisInspectionBizTypeEnum`，允许值固定为 `PIPELINE`、`PIPELINE_NODE`；Controller 转换为稳定编码后调用 Service，数据库和内部持久化模型继续保存字符串编码。

新增枚举/字典：

- 检测关联对象类型：`PIPELINE`、`PIPELINE_NODE`。
- 节点缺陷类型：`LEAK`（漏水）、`DETACH`（脱落）。
- 管网缺陷级别和缺陷名称按业务字典维护，具体编码以现有 GIS 字典约定为准。
- 附件业务类型新增 `INSPECTION_RECORD`，用于附件业务校验和查询。

附件查询继续复用 `/gis/attachment/list`，参数固定为：

```text
bizType=INSPECTION_RECORD
bizId=inspectionId
attachmentType=DETECTION_IMAGE | DETECTION_REPORT | DETECTION_VIDEO
```

附件业务解析器必须先解析检测记录，再校验其关联的管网或节点存在及当前用户数据权限。

## 4. 前端交互

在管网和节点详情弹窗新增“检测信息”页签：

- 读取 `GET /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}`。
- 无记录显示空状态和“新增检测信息”按钮。
- 有记录显示只读信息和“编辑检测信息”按钮；保存使用同一条记录更新。
- 节点表单显示缺陷类型多选、检测时间、检测单位。
- 管网表单分“结构性缺陷”和“功能性缺陷”两组，分别显示名称多选、数量、级别，并显示检测时间、检测单位。
- 检测记录保存成功后显示三个附件按钮：检测图片、检测报告、检测视频。
- 三个按钮打开现有通用附件面板，固定使用 `INSPECTION_RECORD` 和当前 `inspectionId`；无附件显示空状态，按钮不隐藏。

附件展示方式：图片进入图片预览，报告支持下载/打开，视频支持视频预览或下载，具体沿用现有附件面板能力和 OSS URL 解析规则。

## 5. 权限与审计

新增检测记录查询、新增、修改、删除权限，命名遵循 `gis:inspectionRecord:*`。检测记录写入、修改和删除接入 GIS 业务变更日志；附件继续使用现有附件权限。

## 6. 验收标准

- 管网和节点主表不新增检测业务字段。
- 同一 `biz_type + biz_id` 第二次新增被唯一约束拒绝，编辑可更新原记录。
- 节点和管网字段按对象类型隔离校验。
- 无权限用户不能读取或修改其他数据范围的检测记录。
- 三类附件只能通过检测记录 ID 查询，不能误查到管网/节点其他附件。
- 前端详情页可新增、编辑检测信息，并分别查看三类检测附件。
- 后端聚焦测试、前端页面/API 契约测试和 SQL 约束检查通过。

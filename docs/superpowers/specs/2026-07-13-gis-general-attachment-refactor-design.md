# GIS 通用附件重构设计

## 背景

现有 `gis_marker_attachment`、`GisMarkerAttachment*` 和 `/gis/marker/.../attachments` 只服务于标注图片，业务关联字段固定为 `Long markerId`，文件校验也固定为标注图片规则。后续管网、企业、排口等业务都需要附件能力，附件用途还包括标注图片、企业附件、内部资料和对外文件，因此需要把现有标注图片模型重构为 GIS 通用附件模型。

## 目标

- 将标注专用附件表重构为 `gis_attachment` 通用附件表。
- 使用 `bizType + bizId` 关联企业、管网、标注、排口等业务对象。
- `bizId` 使用 `String`；同一种 `bizType` 固定使用一种关联键，已有稳定业务编码的 GIS 对象优先使用编码。
- 使用独立的 `attachmentType` 表示附件业务用途，不与文件 MIME 类型或扩展名混用。
- 保留大部分原有文件元数据字段，删除 `uploadUserId/uploadTime`，统一使用 `createBy/createTime`。
- 新增文件扩展名字段，图片保留原图地址和可选缩略图地址。
- 提供通用上传、列表、下载和删除接口，并在所有入口校验关联业务对象访问权限。
- 同步 `script/sql/gis.sql`，并提供可直接执行的存量数据库升级 SQL。

## 非目标

- 本次不实现图片压缩、缩略图生成、水印图片绘制或文件在线预览。
- 本次不新增通用附件后台管理页面。
- 本次不保留旧 `/gis/marker/.../attachments` 接口兼容层。
- 本次不改写历史设计文档；历史文档继续记录当时的标注图片设计，本次变更通过新设计文档和全局变更台账追加说明。

## 方案选择

采用“通用附件服务 + 业务对象解析器”方案。

- `GisAttachmentController` 和 `IGisAttachmentService` 统一处理附件上传、列表、下载和删除。
- 业务对象解析器根据 `bizType` 查询对应业务对象，校验业务编码、部门数据权限和标注可见范围。
- 附件表只保存通用关联信息和文件元数据，不直接依赖某个业务表外键。
- 新增业务类型时扩展解析规则，不复制附件 Controller 和 Service。

未选择以下方案：

- 仅校验 `bizType/bizId` 非空：无法防止脏关联，也会绕过标注可见范围和部门数据权限。
- 每个业务对象各自提供附件接口：权限边界清晰，但会重复上传、下载、删除和 OSS 清理逻辑。

## 数据模型

### 表名与类名

- 表名：`gis_attachment`
- Entity：`GisAttachment`
- BO：`GisAttachmentBo`
- VO：`GisAttachmentVo`
- Mapper：`GisAttachmentMapper`
- Service：`IGisAttachmentService`、`GisAttachmentServiceImpl`
- Controller：`GisAttachmentController`

原 `GisMarkerAttachment*` 类全部删除，不保留类型别名。

### 字段设计

| 字段 | Java 类型 | 数据库类型 | 说明 |
| --- | --- | --- | --- |
| `attachmentId` | `Long` | `bigint` | 附件主键 |
| `bizType` | `String` | `varchar(32)` | 关联业务类型 |
| `bizId` | `String` | `varchar(128)` | 业务编码或按类型约定的主键字符串 |
| `attachmentType` | `String` | `varchar(64)` | 附件业务用途类型 |
| `ossId` | `Long` | `bigint` | 原文件 OSS 对象 ID |
| `fileName` | `String` | `varchar(255)` | 原文件名 |
| `fileExtension` | `String` | `varchar(32)` | 文件扩展名，包含前导点，例如 `.jpg` |
| `fileUrl` | `String` | `varchar(500)` | 原文件地址；图片附件中表示原图地址 |
| `thumbnailUrl` | `String` | `varchar(500)` | 缩略图地址；没有缩略图时为空 |
| `fileSize` | `Long` | `bigint` | 文件大小，单位字节 |
| `contentType` | `String` | `varchar(128)` | 文件 MIME 类型 |
| `watermarkText` | `String` | `varchar(1000)` | 水印文本元数据 |
| `sortOrder` | `Integer` | `int` | 同一业务附件排序号 |
| `status` | `String` | `char(1)` | 通用启停状态 |
| `remark` | `String` | `varchar(500)` | 备注 |
| 标准审计字段 | 继承/响应字段 | 既有类型 | `createDept/createBy/createTime/updateBy/updateTime` |
| `delFlag` | `String` | `char(1)` | 逻辑删除标志 |

删除字段：

- `markerId/marker_id`
- `uploadUserId/upload_user_id`
- `uploadTime/upload_time`

上传人和上传时间分别读取 `createBy`、`createTime`。Entity 继续继承 `BaseEntity`，不重复声明标准审计字段。

### 索引

- `idx_gis_attachment_biz (biz_type, biz_id, attachment_type)`：按业务对象和附件用途查询。
- `idx_gis_attachment_oss_id (oss_id)`：按 OSS 对象查询和排查文件关系。

不为 `create_by` 额外创建“上传人”索引；后续出现明确的上传人检索需求时再增加。

## 类型设计

### 业务对象类型

业务对象类型沿用现有 `GisMapBizTypeEnum` 编码：

- `ENTERPRISE`
- `OUTFALL`
- `EMERGENCY_POOL`
- `RIVER`
- `HYDRAULIC_FACILITY`
- `PIPELINE`
- `PIPELINE_NODE`
- `MONITOR_DEVICE`
- `MARKER`

上述对象当前均具备业务编码，附件 `bizId` 保存对应编码。未来新增没有稳定业务编码的业务类型时，可以在解析器中明确约定使用主键字符串；同一种 `bizType` 不允许同时混用编码和主键。

### 附件业务类型

新增 `GisAttachmentTypeEnum`，第一批值为：

- `MARKER_IMAGE`：标注图片。
- `ENTERPRISE_ATTACHMENT`：企业附件。
- `INTERNAL_MATERIAL`：内部资料。
- `EXTERNAL_FILE`：对外文件。
- `OTHER`：其他附件。

`attachmentType` 只描述附件业务用途。文件是图片、文档、视频或其他格式，由 `contentType + fileExtension` 描述。

`script/sql/gis.sql` 同步新增 `gis_attachment_type` 系统字典，字典值与枚举完全一致。

## 业务对象解析与权限

新增附件业务对象解析组件，输入 `bizType + bizId`，输出已通过访问校验的业务对象引用。解析器承担以下职责：

1. 校验 `bizType` 属于支持范围。
2. 校验 `bizId` 非空。
3. 按 `bizType` 对应的业务编码字段查询对象。
4. 沿用当前业务 Mapper/Service 的部门数据权限。
5. `MARKER` 额外沿用 `IGisMarkerService` 的可见范围逻辑，不能只按 Mapper 直接查询。
6. 查询不到对象时统一返回“业务对象不存在或无权访问”。

权限校验入口：

- 列表和上传：先解析请求中的 `bizType + bizId`。
- 下载和删除：先读取附件记录，再解析附件自身的 `bizType + bizId`。
- 批量删除：每条附件都必须通过访问校验，任意一条失败则整体拒绝。

## 接口设计

### 查询附件列表

`GET /gis/attachment/list`

权限：`gis:attachment:list`

参数：

- `bizType`：必填。
- `bizId`：必填。
- `attachmentType`：可选。

返回：`R<List<GisAttachmentVo>>`。

排序：`sortOrder` 升序、`attachmentId` 升序。每条记录填充鉴权下载地址 `/gis/attachment/{attachmentId}/download`。

### 上传附件

`POST /gis/attachment/upload`

权限：`gis:attachment:upload`

请求类型：`multipart/form-data`。

参数：

- `bizType`：必填。
- `bizId`：必填。
- `attachmentType`：必填且必须属于 `GisAttachmentTypeEnum`。
- `file`：必填。

返回：`R<GisAttachmentVo>`。

处理流程：

1. 校验业务对象可访问。
2. 校验附件类型和文件规则。
3. 上传 OSS，`SysOssExt.bizType` 使用 `gis_attachment`，`refType` 使用 `bizType`，`refId` 使用 `bizId`。
4. 保存附件记录，`fileExtension` 优先使用 `SysOssVo.fileSuffix`。
5. 数据库保存失败时删除已上传 OSS 对象。

### 下载附件

`GET /gis/attachment/{attachmentId}/download`

权限：`gis:attachment:download`

先校验附件存在和关联业务可访问，再通过 `ossId` 调用系统 OSS 下载。

### 删除附件

`DELETE /gis/attachment/{attachmentIds}`

权限：`gis:attachment:remove`

先校验全部附件存在且对应业务可访问，再逻辑删除附件记录并删除对应 OSS 对象。

## 文件规则

### 通用规则

- 文件不能为空。
- 文件扩展名从 OSS 返回值读取；OSS 未返回时再从原文件名提取。
- `fileUrl` 保存 OSS 返回的原文件地址。
- 当前系统没有缩略图生成能力，`thumbnailUrl` 保持为空，不用原图地址伪装缩略图。
- 除标注图片外，不增加附件模块自己的固定大小和格式白名单，继续受系统上传配置约束。

### 标注图片兼容规则

`attachmentType = MARKER_IMAGE` 时保持原有行为：

- 仅允许 JPG、JPEG、PNG。
- 单文件不超过 2 MB。
- 同一标注点最多 9 张。
- `watermarkText` 继续记录标注名称、创建时间和坐标；本次仍不绘制真实水印图片。

标注图片数量按 `bizType = MARKER + bizId + attachmentType = MARKER_IMAGE` 统计。

## SQL 设计

### 全新初始化

`script/sql/gis.sql`：

- 删除 `gis_marker_attachment` 建表段，新增 `gis_attachment` 建表段。
- 删除旧标注附件索引，新增通用业务索引和 OSS 索引。
- 将旧权限码替换为 `gis:attachment:list/upload/download/remove`。
- 通用附件权限挂到 GIS 根菜单下的功能权限节点，不再挂到标注点菜单下。
- 新增 `gis_attachment_type` 字典类型和五个字典值。

### 存量数据库升级

新增：`script/sql/update/2026-07-13-gis-attachment-refactor.sql`。

升级脚本执行顺序：

1. 检查所有 `gis_marker_attachment.marker_id` 均能关联到 `gis_marker.marker_id`，且对应 `marker_code` 非空；不满足时通过 `SIGNAL SQLSTATE '45000'` 终止升级。
2. 将 `gis_marker_attachment` 重命名为 `gis_attachment`。
3. 新增可空的 `biz_type/biz_id/attachment_type/file_extension`。
4. 关联 `gis_marker` 回填：
   - `biz_type = 'MARKER'`
   - `biz_id = marker_code`
   - `attachment_type = 'MARKER_IMAGE'`
   - `file_extension` 从 `file_name` 提取并保留前导点
5. 删除旧索引、`marker_id`、`upload_user_id`、`upload_time`。
6. 将三个业务字段调整为非空，增加新索引并修改表注释。
7. 删除旧附件权限菜单数据，写入通用附件权限数据。
8. 幂等删除并重建 `gis_attachment_type` 字典数据。

脚本不自动为缺失编码的标注生成临时编码，避免破坏业务编码规则或产生同类型混用主键和编码的问题。

## 测试与验收

### 契约测试

- `GisAttachment` 表名、主键、`String bizId`、新增字段和移除字段。
- 通用 Controller 路径、HTTP 方法和权限码。
- `GisAttachmentMapper` 继承 `BaseMapperPlus<GisAttachment, GisAttachmentVo>`。
- `gis.sql` 包含新表、新索引、新权限和附件类型字典，不再包含旧表建表段和旧权限码。
- 升级 SQL 包含重命名、存量编码回填、旧字段删除和迁移前失败保护。

### 服务测试

- 按 `bizType + bizId + attachmentType` 查询并排序。
- 上传保存 OSS 元数据、扩展名和通用关联字段。
- 数据库保存失败时清理 OSS。
- 下载和删除前执行业务对象访问校验。
- 批量删除任一附件无权限时整体失败。
- 标注图片格式、大小、数量限制保持不变。
- 非标注附件不套用标注图片限制。

### 静态检查与回归

- 使用 JDK 25 运行 GIS 附件目标测试和相关标注权限回归测试。
- 静态扫描生产代码、测试和 `gis.sql`，确认没有遗留 `GisMarkerAttachment`、`gis_marker_attachment` 和 `gis:marker:attachment:*`。
- 运行 `git diff --check`。
- 若 Maven 被已知外部 GIS 依赖解析阻塞，记录真实错误，并继续完成策略测试、静态扫描和 SQL 检查。

## 文档与复盘

实施完成后同步：

- `docs/superpowers/GIS-DESIGN-CHANGES.md`
- `docs/superpowers/gis-phase2/README.md`
- `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- `.codex/skills/gis/SKILL.md` 的当前进度和已知问题

## 验收标准

- 新代码和初始化 SQL 只使用 `gis_attachment` 与 `GisAttachment*`。
- `bizId` 在 Java 和数据库中均为字符串类型。
- 附件业务类型和业务对象类型职责独立。
- 标注、企业、管网、排口等附件可通过统一接口按业务编码查询。
- 列表、上传、下载和删除均不能绕过关联业务访问权限。
- `uploadUserId/uploadTime` 已移除，响应通过 `createBy/createTime` 表达上传审计信息。
- `fileExtension` 正确保存，图片原图和缩略图字段语义明确。
- `gis.sql` 可用于全新初始化，独立升级 SQL 可安全迁移存量标注附件。

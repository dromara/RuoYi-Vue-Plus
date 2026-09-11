## Why

系统所有上传文件统一登记在 `sys_oss` 表，业务模块通过保存 `oss_id` 与文件建立关联。当前已知引用点：

| 引用表 | 引用列 | 删除语义 |
| --- | --- | --- |
| `gis_attachment` | `oss_id` | 逻辑删除（`del_flag`） |
| `gis_attachment` | `thumbnail_oss_id` | 逻辑删除（`del_flag`） |
| `gis_layer` | `oss_id` | 物理删除（表内仍有 `del_flag`，默认 `'0'`） |
| `sys_user` | `avatar` | 逻辑删除（`del_flag`） |

> `gis_layer` 当前为物理删除（实体的 `@TableLogic` 被注释），但表中保留 `del_flag` 且默认 `'0'`。为与 ORM 的删除语义一致并防止后续启用逻辑删除后漏判，引用点同样声明 `del_flag`；迁移脚本会把历史 NULL 归一化为 `'0'`。

`oss_id` 与第三方对象存储中的实际文件一一对应。业务数据被删除或替换后，`sys_oss` 中会残留不再被任何业务引用的"游离文件"，既占用存储，又无法在系统文件管理中被识别。同时删除入口 `SysOssServiceImpl.deleteWithValidByIds(ids, isValid)` 的引用校验分支为空（`isValid = true` 时不做任何检查），存在误删在用文件的风险。

需要一套统一的"无引用 ossId"识别与管控能力。

## What Changes

- 新增「OSS 引用点注册表」，集中声明所有引用 `oss_id` 的（表、列、逻辑删除列），后续新增业务引用只需登记一行。
- 文件管理列表支持按引用状态（全部 / 已引用 / 无引用）筛选，并支持仅查询无引用文件。
- 展示引用来源：对已引用文件返回引用点与引用记录摘要，删除被拒时一并返回。
- 落地删除保护：删除 OSS 时校验引用，被业务引用的 `oss_id` 拒绝删除。
- 不做自动清理：仅提供识别与查询，清理由人工在系统文件管理中执行。
- 不改变上传 / 下载 / 绑定链路，不给 `sys_oss` 增加冗余标记字段，不修改业务表结构。

## Capabilities

### New Capabilities

- `oss-file-reference`：系统文件管理中"无引用 ossId"的识别、筛选、引用来源展示与删除保护。

### Modified Capabilities

无。现有 `system:oss:*` 接口仅扩展查询条件与删除校验行为。

## Impact

- 后端：`ruoyi-system`（`SysOssController`、`ISysOssService`、`SysOssServiceImpl`、`SysOssMapper`）+ 新增引用点注册与反查组件；`ruoyi-gis` 贡献 GIS 引用点并提供来源摘要。
- 数据库：补齐引用列索引（若缺失）；不新增表、不新增列。
- 前端：文件管理列表新增"引用状态"列与筛选条件。

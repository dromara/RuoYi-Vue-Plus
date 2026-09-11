## Context

`sys_oss` 是全系统唯一的文件元数据表，`ext1` JSON 中已预留 `bizType`、`refType`、`refId`、`source`、`isTemp`、`md5` 等弱绑定字段。这些字段由上传方写入，可能缺失、过期或与业务数据不一致，**不能作为引用判定依据**。真实引用关系存在于业务表保存的 `oss_id` 中。

当前引用点集中于 4 处（见 proposal）。`sys_oss` 为物理删除；`gis_attachment`、`sys_user` 为逻辑删除（`del_flag`）。`gis_layer` 代码上是物理删除（实体上的 `@TableLogic` 被注释），但表内保留 `del_flag`（默认 `'0'`），因此其引用点同样声明删除列，与 ORM 的删除语义保持一致并防止后续启用逻辑删除后漏判。反查必须按各表实际语义过滤，否则已删除的业务记录会被误判为"仍在引用"。

删除入口 `SysOssServiceImpl.deleteWithValidByIds(ids, isValid)` 已预留 `isValid` 参数，但 `true` 分支当前为空，是删除保护的天然接入点。

**分层约束**：`ruoyi-gis` 与 `ruoyi-system` 之间**没有直接依赖**，两者都依赖 `ruoyi-api`（`OssService` 等跨模块接口所在模块）。因此引用点 SPI（`OssReferencePoint` / `OssReferenceContributor`）必须放在 `ruoyi-api`，注册表与反查实现放在 `ruoyi-system`，具体引用点由各业务模块自行贡献，避免 `ruoyi-system` 反向硬编码业务表名。

## Goals / Non-Goals

**Goals:**

- 提供权威的"某 ossId 是否被业务引用"判定。
- 在系统文件管理中按引用状态查询、筛选无引用文件。
- 展示已引用文件的引用来源（引用点 + 引用记录摘要）。
- 删除 OSS 时阻止删除在用文件，并返回引用来源。
- 引用点可集中维护，新增引用点改动成本最小。

**Non-Goals:**

- **不实现自动清理**：不做定时任务，不自动删除文件；清理动作由人工在文件管理中执行。
- 不改造各业务模块的上传 / 绑定写路径。
- 不在 `sys_oss` 增加 `ref_flag` / `ref_count` 等冗余字段。
- 不实现前端页面（仅约定接口字段）。
- 不引入跨库 / 跨数据源引用扫描。

## Decisions

### D1：实时反查，而非引用计数

采用「实时反查（`NOT EXISTS`）」判定无引用，不采用 `sys_oss.ref_count` 计数方案。

- 理由：引用点少而集中（当前 4 处），反查成本可控；计数方案需要所有业务在绑定 / 解绑时维护计数，任何漏改都会造成漂移，并需回填历史数据，风险高于收益。
- 代价：无引用列表查询需扫描 `sys_oss` 并对引用表做 `NOT EXISTS` 反查，依赖引用列索引。

### D2：判定以业务表为准，`ext1` 仅作辅助

引用判定只查业务表的 `oss_id` 列，`ext1.refId` / `ext1.refType` 不参与判定。

- 理由：`ext1` 是弱绑定，可能在绑定失败或业务删除后残留。

### D3：引用点集中注册，按模块贡献

`ruoyi-api` 提供 SPI，`ruoyi-system` 提供通用实现，各模块贡献引用点：

- `OssReferencePoint`（record，位于 `ruoyi-api`）：`code`、`label`、`table`、`ossColumn`、`deleteColumn`（物理删除表为 null）、`labelColumn`（无摘要能力为 null）。
- `OssReferenceContributor`（接口，位于 `ruoyi-api`）：由业务模块实现，`List<OssReferencePoint> points()`；`ruoyi-system` 自行贡献 `sys_user.avatar`，`ruoyi-gis` 贡献三个 GIS 引用点。
- `OssReferenceRegistry`（`ruoyi-system` 组件）：用 `ObjectProvider` 注入全部 `Contributor`，聚合去重，作为反查的唯一数据来源；编码重复直接启动失败。
- `OssReferenceSqlBuilder`（`ruoyi-system`）：把注册表拼装成 `EXISTS` / `NOT EXISTS` 片段，供分页筛选追加到现有 `LambdaQueryWrapper`。

表名 / 列名全部来自白名单常量，动态拼 SQL 不引入注入风险；新增引用点只需新增一个 `Contributor` 实现 + 补一条契约测试。

### D4：删除保护复用 `isValid` 钩子

在 `SysOssServiceImpl.deleteWithValidByIds(ids, true)` 中实现引用校验：命中任意引用即抛 `ServiceException`，消息中携带引用来源摘要。`isValid = false` 保留"跳过校验"语义，供内部级联清理使用。

- 注意：`GisAttachmentServiceImpl` 删除附件时先物理删除附件记录、再调用 `deleteWithValidByIds(ossIds, true)`，此时附件引用已不存在，校验自然通过，不破坏现有链路。

### D5：引用来源展示

新增 `OssReferenceVo` 作为来源展示载体：

| 字段 | 说明 |
| --- | --- |
| `pointCode` | 引用点编码，如 `gis_attachment.oss_id` |
| `pointLabel` | 引用点展示名，如「GIS通用附件」 |
| `count` | 引用条数 |
| `samples` | 引用记录摘要（可读标识，限量 3 条，如附件文件名、图层名、用户昵称） |

- 摘要能力由引用点在 `labelColumn` 中**声明**（如 `gis_attachment.file_name`、`sys_user.nick_name`），`ruoyi-system` 只按声明读取该列，不耦合任何业务实体；未声明 `labelColumn` 的引用点退化为仅返回引用点与条数。
- 列表与详情分级，避免摘要查询放大（N 个文件 × M 个引用点）：
  - 列表：`GET /resource/oss/list?refStatus=ALL|REFERENCED|UNREFERENCED`，一次 UNION ALL 批量取回「文件 × 引用点」条数；`samples` 固定为空。
  - 详情：`GET /resource/oss/{ossId}/references` 返回完整来源，附 `samples`。
- 删除被拒时，异常信息携带引用点与条数（最多列 5 个文件）。

## Risks / Trade-offs

- [Risk] 新增业务直接存 `oss_id` 但未登记引用点 → 误判无引用 → 误删。→ `OssReferenceRegistry` 集中声明 + 契约测试约束；文档明确"新增 ossId 引用必须登记"。
- [Risk] 反查性能随 `sys_oss` 增长下降。→ 为 4 个引用列建索引；查询先按 `service` / 创建时间缩小候选集。
- [Risk] 逻辑删除表未过滤 `del_flag` 导致游离文件永远清不掉。→ 注册表显式声明 `deleteColumn`，反查 SQL 统一拼接。
- [Risk] 来源摘要查询放大（N 个文件 × M 个引用点）。→ 摘要采用批量查询，列表场景限制条数并可开关。
- [Risk] 校验通过到物理删除之间发生绑定（竞态）。→ 上传即绑定通常在同一事务内；删除前做一次最终校验。

## Migration Plan

1. 发布引用点注册表、反查 Mapper、Service 与 Controller 变更。
2. 执行索引补齐 SQL（`script/sql/update/`，幂等判断）。
3. 测试环境核对无引用列表与人工 `NOT EXISTS` 抽查一致。
4. 打开删除保护，观察是否存在正常删除被误拦截。

## Open Questions

- 列表页是否只对「已引用」文件附带来源摘要（避免无引用文件的冗余查询）？
- `samples` 单点返回条数上限（建议 3 条）与是否需要脱敏处理？

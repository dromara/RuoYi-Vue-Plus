## 1. 引用点注册与契约

- [x] 1.1 新增 `OssReferencePoint`(record)与 `OssReferenceContributor`(接口)，位于 `ruoyi-api`（`ruoyi-system` 与 `ruoyi-gis` 都依赖 `ruoyi-api`，业务模块之间无直接依赖）
- [x] 1.2 新增 `OssReferenceRegistry` 组件：用 `ObjectProvider` 聚合全部 `Contributor` 并去重，编码重复直接启动失败
- [x] 1.3 `SysUserOssReferenceContributor` 贡献 `sys_user.avatar`；`GisOssReferenceContributor` 贡献 `gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`
- [x] 1.4 契约测试：`OssReferenceContractTest`（注册表内容 / 重复编码 / 必填校验）与 `GisOssReferenceContributorTest`（声明表列与实体映射一致、删除列与摘要列齐备）

## 2. 反查与来源查询能力

- [x] 2.1 `SysOssMapper.selectReferenceCounts(ossIds, points)`：按引用点 UNION ALL 聚合，一次查询拿到一组文件在各引用点下的条数（列表场景避免 N+1）
- [x] 2.2 无引用筛选合并进现有分页查询：`OssReferenceSqlBuilder` 生成 `NOT EXISTS` / `EXISTS` 片段，由 `SysOssServiceImpl#applyRefStatus` 追加到既有 `LambdaQueryWrapper`，复用原有 service、创建时间等过滤条件
- [x] 2.3 引用来源查询：列表返回引用点与条数；`selectReferenceSamples` 按引用点声明的 `labelColumn` 取摘要（限量 3 条），仅单文件详情场景调用
- [x] 2.4 索引补齐 SQL：`script/sql/update/2026-09-11-oss-reference-index.sql`（幂等判断），并把 `gis_layer.del_flag` 的历史 NULL 归一化为 `'0'`

## 3. 服务与接口

- [x] 3.1 `ISysOssService` 新增 `isReferenced(Long)` 与 `listReferences(Long)`；批量反查由实现内 `loadReferences(ids, withSamples)` 承担
- [x] 3.2 `SysOssController` 列表接口支持 `refStatus`（ALL / REFERENCED / UNREFERENCED），默认 ALL，行为与现状一致
- [x] 3.3 新增来源详情接口 `GET /resource/oss/{ossId}/references`，权限 `system:oss:query`
- [x] 3.4 列表在 `refStatus != UNREFERENCED` 时批量填充来源摘要（引用点 + 条数）；`UNREFERENCED` 直接置空，省掉无谓查询

## 4. 删除保护

- [x] 4.1 `deleteWithValidByIds(ids, true)` 落地引用校验：命中引用即抛 `ServiceException`，消息含引用点、条数与文件数（最多列 5 个文件）
- [x] 4.2 校验通过后执行物理删除（对象存储 + `sys_oss` 记录），`isValid = false` 保留跳过校验语义；空 ID 集合提前拒绝
- [x] 4.3 核对级联链路：`GisAttachmentServiceImpl` 先物理删除附件记录、再以 `isValid = true` 清 OSS，此时引用已不存在，校验自然通过

## 5. 验证

- [x] 5.1 单测：`OssReferenceContractTest`(10) + `SysOssReferenceDeletePolicyTest`(8) + `GisOssReferenceContributorTest`(4)，覆盖引用判定、逻辑删除过滤、SQL 片段形态、删除保护拦截与来源摘要；既有 `SysOssPolicyTest`(3) 同步适配，全部通过
- [ ] 5.2 集成核对：在真实环境核对无引用列表结果与人工 `NOT EXISTS` 抽查一致（需部署后执行）
- [x] 5.3 运行 `openspec validate add-oss-unreferenced-file-management --strict` 与 `git diff --check`

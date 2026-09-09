---
name: nanda-ai-coding
description: nanda-gis AI 编码规范、关键约束等
---


# nanda-gis AI 编码规范

## 关键约束

1. **开发复盘流程**: 每次完成一个功能模块的开发或完成一轮端到端调试后，必须进行复盘：
    - 将遇到的问题、根因分析、解决方案追加到 [GIS-INTEGRATION-PITFALLS.md](./GIS-INTEGRATION-PITFALLS.md)
    - 格式遵循: **现象 → 根因 → 解决方案 → 相关文件** 四段式
    - 更新本文件 (SKILL.md) 的"当前进度"和"已知问题"章节
    - 确保下次会话能从断点无缝继续
2. 开发gis相关的业务时表的前缀为gis_
    - 例如：gis_enterprise、gis_river、gis_pipeline等
3. GIS相关需求和开发需要再模块ruoyi-gis中进行
4. 所有类注释需要添加@author注解-Liu Hao，属性必须要使用JavaDoc注释，方法必须要使用JavaDoc注释
5. Git提交信息后面的描述必须要使用中文，避免使用英文描述
6. 所有数据库表的注释都需要添加中文注释，所有数据库表的字段注释都需要添加中文注释
7. GIS模块的数据库小数字段除金额或需要高精度计算的字段外，其余应避免使用decimal类型，而应使用float或double类型；日期时间类型字段需要使用java.time.LocalDateTime类型，时间类型字段需要使用java.time.LocalTime类型，日期类型字段需要使用java.time.LocalDate类型。
8. 所有的类型等带枚举性质的字段都需要创建对应的枚举类，枚举类命名以Enum结尾，枚举类的注释需要添加中文注释，枚举类的字段注释也需要添加中文注释。
9. 接到需求后，需要先根据需求进行功能分析设计规格文档和计划文档，执行清单和任务清单使用✅和❌表示是否完成，包含任务进度标注等；规格文档和计划文档等都需要用中文编写（包括但不限于需求文档、功能文档、接口文档等。如superpowers目录下的文档）。
10. 项目使用JDK25版本，Maven测试也需要使用这个版本。
11. GIS 系统所有设计变更必须统一记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，包括不限于需求变更、设计调整、延期、范围收口、撤销、跨阶段决策和验收口径变化；任何设计变动都不能只停留在聊天记录、提交信息或某一期局部 README 中。
12. GIS 各阶段的任务状态、待确认事项和验收记录维护在 `docs/superpowers/gis-phase-期数/README.md` 台账中，例如一期为 `docs/superpowers/gis-phase1/README.md`；如果对应阶段目录不存在，需要先创建。阶段台账必须链接全局设计变更文档，但不能替代全局设计变更记录。
13. 提交代码必须要使用中文，满足提交规范fix、update、feat、docs等
14. 系统涉及到通用的SQL脚本不能直接写入到ry_vue.sql，而是写入到system_ext.sql。GIS相关的写入到gis.sql。
15. 模块如果需要使用到其他模块的能力，需要在api模块中定义接口，其他模块通过调用接口来实现，禁止直接依赖其他模块。

## 当前进度

- 2026-09-09：返回前端经纬度 6 位小数收口完成（0194，最终方案为数据库层）：七张业务表 longitude/latitude 列由 double 改 double(10,6)（全量 gis.sql + 增量 `2026-09-09-gis-coordinate-precision.sql`，开发库已执行），存量 ALTER 时四舍五入、后续写入自动 6 位，应用代码零改动，接口返回即库值。**重要教训**：曾先后尝试 Jackson 2 注解（版本错）、Jackson 3 @JsonSerialize（`JsonValueEnhancer` 响应增强通道逐字段反射渲染绕过 BeanSerializer，注解失效，feature-detail 实测复现）、Service 出口值级截断工具类三轮方案，均被撤销——本项目响应字段级定制**不要用 @JsonSerialize 注解**，字段精度类需求优先数据库层收口（详见 GIS-INTEGRATION-PITFALLS 两条复盘与 GIS-CHANGE-0194）。拓扑固化 result_json 历史缓存需全量重算（force）刷新，开发库 820 条已重算完成。SQL 契约测试 29 个通过。
- 2026-09-09：排口拓扑分析"幽灵节点"污染修复完成（0193）：排查"足堂"排口分析结果混入大量无关管网——根因为 2026-08-31/09-01 批量导入源数据把空节点字段写成字面量 `'<空>'`（587 条 end_node_id、166 条 start_node_id），BFS 未校验节点真实存在，沿 `<空>` 扩散拉进全库无关管网。双层修复：1）算法防御：`GisPipelineNodeMapper.selectExistingNodeCodes`（不带数据权限——上游节点可能跨园区，带权限会把别园节点误判不存在而截断追溯），BFS 每层候选起点经节点表存在性过滤后进入下一层（`expandExistingNodes`）；2）数据治理：增量脚本 `2026-09-09-gis-pipeline-empty-node-cleanup.sql` 占位符节点字段置 NULL（管线编号不动），开发库已执行（753 行备份于 /tmp/gis-pipeline-empty-node-backup.tsv），清理后递归模拟验证足堂追溯范围收敛为 1 个节点。**注意**：导入链路未做占位符清洗，同源数据再导入会复发；部署后需勾选"同时重算已分析成功的排口"全量重算刷新固化结果。聚焦测试 48 个通过（新增防御用例 + 既有测试 resetMock 默认 stub selectExistingNodeCodes）。
- 2026-09-09：详情弹窗表格性能优化完成（0192 优化）：拓扑分析详情弹窗的排水户清单/管网流向线两表由 antdv Table 换为 VxeGrid——固定高度 300 + `scrollY: { enabled: true }` + `showOverflow` 启用虚拟滚动（只渲染可视区行，大数据量 DOM 恒定），`columnConfig: { resizable: true }` 支持列宽拖拉；后端 nodeCodes 瘦身经用户确认不做。schema 测试补虚拟滚动/列宽拖拉契约，9 个通过。
- 2026-09-09：拓扑分析结果详情与全量重算选项完成（0190 优化）：1）新增 `GET /gis/outfall/topology/result/{outfallId}` 详情接口（只读固化 result_json 反序列化返回，不触发计算；未分析报"该排口尚未进行拓扑分析"、FAILED/JSON 不可用报"请重新分析"），前端抽屉行"详情"打开 `topology-result-detail-modal.vue`（汇总 Descriptions：排口/可达节点数/排水户数/流向线数/分析时间 + 排水户清单表 + 管网流向线表，未分析行详情按钮禁用）；2）`POST /gis/outfall/topology/recompute` 增加 `force` 参数（默认 false）——false 时 `recomputeAll` 先查 COMPLETED 状态 outfall_id 集合并过滤跳过，只重算未分析/失败排口，前端全量重算确认框提供"同时重算已分析成功的排口（默认跳过）"Checkbox（h() 渲染 content + ref 回传勾选值）。`selectOutfallIdsByStatus(String)` 抽为复用方法（重算跳过与列表状态筛选共用）。注意：前端 schema 测试的排口模型断言已收窄到 VO/Form/Query 段，model.d.ts 后续追加含 enterpriseId 的新类型不会再误伤。后端聚焦 27 个、前端 schema 9 个测试通过。
- 2026-09-09：全量重算容错机制完成（0190 优化）：解决进程非正常退出后 Redis 标记键 TTL 内阻塞重算的问题——1）标记键 TTL 10 秒，运行期间由专用续期线程（`gis-outfall-topology-recompute-lock-renew`）每 5 秒 `RedisUtils.expire` 续期，进程存活锁不会过期、非正常退出后最长 10 秒自动失效，finally 中 `shutdownNow` 并删除标记键；2）ANALYZING 行陈旧兜底：`analyze` 遇"分析中"记录时判断 `analyzeTime`（分析中标记时间）超过 30 分钟（`ANALYZING_STALE_THRESHOLD`）或为空，视为进程崩溃遗留，不再提示"正在分析中"而是走兜底实时计算并覆盖；`analyzeTime` 在 ANALYZING 标记时即写入（saveResult 统一写当前时间），复用为"分析开始时间"。测试 18 个通过（新增陈旧兜底 2 个用例）。
- 2026-09-09：全量重算并行化完成（0190 优化）：全量重算改为"分发线程 + 4 个固定 worker 线程池"两级结构——外层单线程 `recomputeExecutor` 仍串行分发任务（全量与单排口任务不交错），全量任务内部用 `recomputeWorkerExecutor`（`gis-outfall-topology-recompute-worker` 命名守护线程，PARALLEL_WORKERS=4）并发分析多个排口，`future.get()` 等待全部完成后才释放 Redis 标记键与打"重算结束"日志；注意 `DataPermissionHelper.ignore` 是 ThreadLocal 语义，每个 worker 任务体内各自包 ignore，不能只在分发线程包一层；执行器 `@PreDestroy` 同步关闭两个。测试 16 个通过。
- 2026-09-09：修复后台重算线程数据权限上下文缺失（0191 收尾）：后台单线程 executor 的全量/单排口重算任务体包 `DataPermissionHelper.ignore(...)`——BFS 链路的管网/排水户/节点 Mapper 方法走带 `@DataPermission` 的 `selectVoList`，异步线程无登录上下文会报"数据权限上下文缺失"；重算口径为全量分析不依赖触发人部门范围，忽略数据权限合理。若后续异步任务需按权限过滤，应在请求线程内先解析 ID 集合再传参。聚焦测试 20 个通过。
- 2026-09-09：排口拓扑分析结果列表与进度查看完成（0191，0190 追加）：新增只读分页接口 `GET /gis/outfall/topology/result/list`（权限复用 `gis:topology:query`），以排口为主体左连 `gis_outfall_topology_result`，未分析排口状态为空；支持 outfallId 精确定位、编号/名称关键词、分析状态筛选（`NONE`=未分析用 notIn，具体状态用 in，无匹配用 -1 占位）；排口分页走 `selectVoPage` 保留部门数据权限，结果表合并不带权限。前端排口管理页工具栏"拓扑分析结果"按钮打开 `topology-result-drawer.vue` 抽屉（关键词/状态搜索含"未分析"选项、VXE 分页、`gis_topology_analyze_status` 字典 Tag、失败原因列、行内"重算"复用单排口重算确认），行"更多→拓扑分析进度"按单排口预设过滤打开同一抽屉；新增 `GIS_TOPOLOGY_ANALYZE_STATUS` 字典枚举与懒加载 options。JDK 25 聚焦 50 个测试通过，前端聚焦 Vitest 8 个通过、改动路径 ESLint 无诊断（顺手修复 outfall api 既有 import 排序 error，`model.d.ts` 既有 no-empty-object-type 基线保留），双仓库 `git diff --check` 通过。变更记录 `GIS-CHANGE-0191`。
- 2026-09-09：排口拓扑分析结果固化完成（0190）：新增 `gis_outfall_topology_result` 表按排口整体固化拓扑分析结果 JSON（状态 ANALYZING/COMPLETED/FAILED，唯一键 outfall_id）；`GET /gis/outfall/topology/drainage-users` 改为固化优先——`ANALYZING` 提示"正在分析中"、`COMPLETED` 反序列化直接返回（VO 新增 `analyzeTime`）、无记录/失败兜底实时 BFS 计算并回填；新增 `POST /gis/outfall/topology/recompute`（全量）与 `POST /gis/outfall/topology/recompute/{outfallId}`（单排口）后台异步重算接口（权限 `gis:topology:recompute`，Redis 标记键 `gis:outfall:topology:recompute:lock` TTL 2 小时防重复，全量触发前重置遗留 ANALYZING，全量与单排口共用单线程 executor 串行防写冲突）。BFS 逻辑由 `GisOutfallServiceImpl` 迁入新 `GisOutfallTopologyAnalysisService`，原方法改薄委托。前端排口管理页工具栏"重算拓扑分析"+行"更多→重算拓扑"，大屏 topology.tsx 补 catch（提示走全局错误消息）。SQL：全量 gis.sql + 增量 `2026-09-09-gis-outfall-topology-result.sql`（表、按钮权限 1762500000000000218、gis_topology_analyze_status 字典）。注意：结果表无 dept_id 不接数据权限；后台重算用不带数据权限的 selectList（与设备健康刷新同模式）；测试中 RedisUtils 静态初始化需 Spring 上下文提供 RedissonClient mock bean，mockStatic 前必须保证类可初始化；LambdaUpdateWrapper 的 eq 参数需先调 getSqlSegment() 才进入 paramNameValuePairs。JDK 25 聚焦 51 个测试通过、全量 857 个仅 7+1 既有基线失败，前端聚焦 Vitest 7 个通过，双仓库 `git diff --check` 通过。变更记录 `GIS-CHANGE-0190`，设计见 `docs/superpowers/specs/2026-09-09-gis-outfall-topology-result-cache-design.md`。
- 2026-09-02：gis_attachment 附件删除改物理删除完成（0189）：附件删除 `DELETE /gis/attachment/{attachmentIds}` 由 MyBatis-Plus 逻辑删除（写 del_flag）改为物理删除（直接 DELETE 数据行），仍同步物理清理 OSS 对象。`GisAttachmentMapper` 新增注解 `@Delete`+`<script>` 原生 SQL 的 `physicalDeleteByIds`；`GisAttachmentServiceImpl.deleteWithValidByIds` 改调 physicalDeleteByIds，删除前仍逐个校验附件存在性与关联业务权限；实体保留 `@TableLogic delFlag` 供查询/详情按 del_flag='0' 过滤，存量已逻辑删除历史记录不迁移。测试 `GisAttachmentServiceImplTest` 断言调用 physicalDeleteByIds 且 never deleteByIds，`GisAttachmentPolicyTest` 源码契约锁定物理删除。JDK 25 聚焦 23 个测试通过，`git diff --check` 通过。变更记录 `GIS-CHANGE-0189`。
- 2026-09-02：监测设备附件与地图弹窗精简完成（0188）：1）地图弹窗模拟-监测设备移除"实时监测数据/设备清单/历史数据"三个 Tab，仅保留基础信息+附件资料；2）附件资料 bizId 口径全类型统一改业务主键——地图弹窗模拟页六类要素（ENTERPRISE/MARKER/MONITOR_DEVICE/OUTFALL/PIPELINE/PIPELINE_NODE）附件从业务编码改传各自主键，标注详情弹窗同步 markerCode→markerId；3）监测设备列表详情弹窗新增"附件资料"Tab 支持上传/下载/删除，bizId 传设备主键 deviceId；地图弹窗与详情弹窗设备附件均仅允许现场图片（SITE_IMAGE，固定类型，accept jpg/jpeg/png）。无后端与表结构变更（`GisAttachmentBizResolver` 编码优先、主键兜底已兼容传主键）；存量按编码存储附件不再展示、不做数据迁移。前端 `nanda-gis-web` 聚焦 Vitest 29 个通过（map-popup-simulator 目录仅既有 `detail-by-code` 的 `params:{bizCode,bizType,bizId}` 1 项基线失败），改动文件 ESLint 无诊断，双仓库 `git diff --check` 通过。变更记录 `GIS-CHANGE-0188`。
- 2026-09-01：数据统计接口权限补漏完成（0187）：`GisStatisticsController` 5 个只读统计接口（`/gis/statistics/enterprise|pipeline-length|outfall|river|facility`）统一使用 `gis:statistics:query` 权限码，但全量 `gis.sql` 与全部增量 SQL 均未初始化该按钮权限，导致角色管理无法分配、非管理员账号报无权限。修复：`script/sql/gis.sql` 新增隐藏按钮菜单 `1762500000000000506`（GIS数据统计查询，F 型，挂 GIS 根目录 2065264435655626754，order_num 96，与 0505 `gis:dept:tree` 同模式）；新增幂等增量 SQL `script/sql/update/2026-09-01-gis-statistics-permission.sql`（`insert ignore`）；`GisStatisticsControllerPolicyTest` 增加 SQL 契约断言（全量+增量均须包含权限初始化）。无后端代码、前端、表结构变更；目标环境执行增量 SQL 后需在角色管理为相关角色勾选该按钮。JDK 25 聚焦测试 2 个通过，`git diff --check` 通过。变更记录 `GIS-CHANGE-0187`。

- 2026-08-31：水利设施详情接口瘦身完成（0186）：`GET /gis/hydraulicFacility/{facilityId}/detail` 的 `metrics` 指标项改用新增 `GisMonitorMetricBriefVo`（仅 metricCode/metricName/metricValue/metricUnit/collectTime，去掉 enterprise/enterpriseId/rawDataId/sourceType/targetId/targetType/device/deviceId/dataStatus）；`facility.river` 完整河道对象在该详情接口置空，改经新增 `facility.riverBrief`（`GisRiverBriefVo`：riverId/riverCode/riverName，去掉 boundaryJson/contactPerson/createTime/basinArea/contactPhone/deptId/deptName/endLocation/length/managementUnit/remark/riverLevel/startLocation/status/updateTime）。普通详情 `GET /{facilityId}`、列表、导出等其他接口仍返回完整 `river`。前端 `hydraulic-facility/model.d.ts` 同步 `GisMonitorMetricBriefVO`/`GisRiverBriefVO`。无表结构/SQL 变更。JDK 25 聚焦 40 个测试通过（详情服务/关系装配/监测查询/设施服务），前端 hydraulic-facility schema 测试通过、模型改动路径 typecheck 无新增诊断。变更记录 `GIS-CHANGE-0186`。
- 2026-08-31：图层管理菜单完成（0185）：新增后台"图层管理"菜单（基础数据目录下，C 菜单 `1762500000000000160`，component `gisControl/layer/index`），支持手动登记新增（POST `/gis/layer`）、Excel 导入并发布（`importAndPublish`，dataType 管线/管点 + 井类型）、删除（批量）、发布/取消（`PUT /gis/layer/publish` 状态列 ApiSwitch）、可见性切换（`PUT /gis/layer/visible`）。`GisLayerController` 补齐 `@SaCheckPermission`（add/edit/remove/publish/list，仅注解无业务改动）；地图消费的 `layerInfo/dataList/dataInfo/parseCoordinatesUpdateLonLat/publishPipeline` 保持无权限注解避免影响一张图。SQL：全量 `gis.sql` 与增量 `2026-08-31-gis-layer-management.sql`（delete 后 insert 幂等，161/162/164 按钮改挂 C 菜单下，新增 163/165/166）。前端 `nanda-gis-web` 新增 `src/api/gis/layer` 与 `src/views/gisControl/layer`（原生 VxeGrid+useTableQuery、本地搜索表单、GisNativeForm 弹窗、Descriptions 详情、导入发布弹窗）；未触碰地图组件目录。新增 `GisLayerControllerPolicyTest`；JDK 25 聚焦 15 个测试、前端聚焦 5 个测试通过，改动路径 ESLint/typecheck 无诊断，双仓库 `git diff --check` 通过。变更记录 `GIS-CHANGE-0185`。
- 2026-08-31：设备绑定职责收口完成（0184）：设备新增/修改移除“位置类型/安装位置”字段与 `validOptionalBind/syncOptionalDeviceBind` 顺手绑定逻辑，绑定关系完全由设备绑定管理控制（`GisMonitorDeviceBo` 删 `bindTargetType/bindTargetId`）；设备详情/列表响应由单值绑定改为 `bindTargets` 启用绑定列表（`GisDeviceBindTargetVo`：targetType/targetId/targetName/targetCode，`enrichCurrentBinds` 按 deviceId 分组填全部启用绑定，`targetCode` 由装配器 `targetCodeOf` 按目标 VO 类型解析，导出“当前绑定对象”列删除）；修复设备绑定状态改回启用时 `unbind_time` 不清空——`updateById` 忽略 null 字段，`updateStatus` 改用 `LambdaUpdateWrapper` 显式 set null。前端 monitor-device 表单删两字段、列表“安装位置”列改 `renderBindTargetNames` 顿号拼接、详情改每项“名称(编码)”逗号分隔。无表结构/SQL 变更。JDK 25 聚焦 89 个测试通过，全量 832 个仅 8 个既有基线失败（干净树复核一致：关系导出/管网导入/控制器 send/MqttComment/DeptParkField/ReplyRuleEvaluator）；前端 monitor-device 9 个测试通过、改动路径 typecheck 无诊断、ESLint 仅预存基线。设计见 `docs/superpowers/specs/2026-08-31-gis-device-bind-adjustment-design.md`，变更记录 `GIS-CHANGE-0184`。
- 2026-08-27：设备状态确认指标表达式配置完成（0178）：动作配置新增 `stateConfirmationRule`，Outbox 新增同名字段快照；新增 `GisStateConfirmationRuleEvaluator` 执行 JSON 规则（`combine` AND/OR 默认 AND，条件含标准指标编码/操作符/目标值，操作符 EQ/NE/GT/LT/GTE/LTE/IN/REGEX），指标缺失或为空返回 PENDING 继续等待，规则空/非法返回 REJECTED 禁止误判成功；新增 `METRIC_EXPRESSION_CONFIRM` 适配器读取 Outbox 规则快照判定终态；发送/执行把规则快照到 Outbox；保存动作时仅当需要确认且适配器为表达式时校验规则格式（空/FBOX 等存量适配器不受影响）。前端动作配置表单按 `stateConfirmationRequired === '0' && stateConfirmationAdapterCode === 'METRIC_EXPRESSION_CONFIRM'` 联动显示“状态确认规则(JSON)”文本域，切换适配器离开表达式时清空规则，列表/详情展示。注意：规则同样是快照语义，只能读 Outbox 快照不能回查当前动作配置；GT/LT 等数值操作符数值优先、无法解析按字符串比较。JDK 25 后端聚焦 60 个测试通过；前端聚焦 10 个测试通过、GIS 路径无新增类型诊断；双仓库 `git diff --check` 通过。设计见 `docs/superpowers/specs/2026-08-27-gis-state-confirmation-expression-design.md`，变更记录 `GIS-CHANGE-0178`。
- 2026-08-27：设备状态确认超时判定完成（0179）：设备状态确认阶段单次遥测值不符合目标时不再立即判失败，按动作配置超时时间（如 10s）持续等待，超过超时时间仍未达到目标状态才判定失败。`GisDeviceStateConfirmationService.confirm` 对适配器 `REJECTED` 结果增加超时门槛：未超过 `outbox.timeoutTime`（状态确认阶段已顺延为“状态确认开始时间 + 动作配置超时秒数”）时视为继续等待、不写终态，超过后才写 `FAILED`；新增私有方法 `isExpired` 以 `timeoutTime` 为基准、null 防御性视为未超时。调度器超时兜底（`TIMEOUT`）与 `FBOX_STATE_CONFIRM`/`METRIC_EXPRESSION_CONFIRM` 两个适配器的单次指标判定语义保持不变。测试：新增“未超时 REJECTED 保持等待”，原“REJECTED 立即失败”调整为“已超时 REJECTED 写失败”，`waitingOutbox` 补充 `timeoutTime`。JDK 25 状态确认/适配器/调度器/同步执行聚焦 39 个测试通过；`ruoyi-gis` 全量 853 个测试通过（仅 5 个既有基线失败：管网导入、控制器 `send` 签名、关系导出）；`git diff --check` 通过。设计见 `docs/superpowers/specs/2026-08-27-gis-state-confirmation-timeout-design.md`，变更记录 `GIS-CHANGE-0179`。
- 2026-08-27：通过排水户获取排口接口完成（0177）：新增 `GET /gis/outfall/drainage-user/{enterpriseId}`（权限复用 `gis:outfall:list`），按 `gis_outfall.target_id` 直接关联查询排口，不限制、不校验所属对象类型；`GisOutfallMapper` 新增 `selectByTargetId`（仅 `target_id =` 条件，按排口编号、ID 升序，空 ID 返回空列表），与含企业类类型过滤的 `selectByEnterpriseTarget` 语义区分；`IGisOutfallService.listByDrainageUser` 复用 `GisRelationResponseAssembler.enrichOutfalls` 补全关联响应，排水户不存在或无关联排口时返回空数组。JDK 25 聚焦 `GisOutfallByDrainageUserServiceTest` 5 个、`GisOutfallByDrainageUserControllerPolicyTest` 及既有排口/拓扑回归通过，`ruoyi-gis` 主代码编译与 `git diff --check` 通过。设计见 `docs/superpowers/specs/2026-08-27-gis-outfall-by-drainage-user-design.md`，变更记录 `GIS-CHANGE-0177`。
- 2026-08-27：设备指令回执与状态双阶段确认完成（0176）：动作配置新增 `stateConfirmationAdapterCode`，Outbox 新增八项配置快照字段、回执表补 `response_code`；`GisControlReplyRuleEvaluator` 按 JSON Pointer 执行回执规则（EQ/IN/EXISTS/TRUE/FALSE），动作配置保存时结构校验；新增 `IGisDeviceStateConfirmationAdapter`/注册表/`FBOX_STATE_CONFIRM`（PUMP_STATUS/GATE_ASCENDING_STATE/GATE_DESCENDING_STATE 标准指标）与只读 `GET /gis/state-confirmation-adapter/list`；发送/执行把动作配置快照写入 Outbox 并对同设备 `WAITING_STATE` 并发保护；回执消费者按快照规则判定，成功且需确认进入 `WAITING_STATE`（回执 `REPLIED`）并按阶段时长顺延超时，失败/未判定为 `FAILED`；`GisDeviceStateConfirmationService` 在遥测入库后按快照适配器条件更新终态并 `completeFinal` 通知同步执行；`MqttChan` 增加 TTL 重载，`GisMqttCommandReplyWaiter` 使用 `<messageId>:reply`/`<messageId>:final` 双键两阶段等待；Outbox 调度器超时条件更新防止覆盖终态。前端 `GisAdapterSelector` 增加 `stateConfirmation` 数据源，动作配置表单按 `stateConfirmationRequired` 联动必填并清空编码，列表/详情展示确认适配器，回执规则字段展示示例提示。JDK 25 后端聚焦 111 个、前端聚焦 16 个测试通过，reactor 编译与 ESLint/typecheck 过滤无新增诊断。注意：回执规则执行与状态确认都是快照语义，只能读 Outbox 快照，不能回查当前动作配置；阶段推进必须条件更新。变更记录 `GIS-CHANGE-0176`。
- 2026-08-26：MQTT Topic 路由适配器选择器完成（0175）：`GisMqttProtocolAdapter` 补充 `name()`/`remark()` 默认方法（GENERIC_JSON/FBOX_JSON 显式提供元数据），`GisMqttAdapterRegistry` 新增按名称/编码模糊过滤的 `list()`，新增只读 `GET /gis/mqtt-adapter/list`（权限沿用 `gis:mqttTopicRule:list`）；前端 `GisAdapterSelector` 增加 `source: control|mqtt` 数据源切换，MQTT Topic 路由表单 `adapterCode` 改用选择器（`source: 'mqtt'`）。同时修复两个适配器注册表 `Map.copyOf` 不保证迭代顺序的问题，改为不可变 `LinkedHashMap` 保持注册顺序。注意：动作配置走控制适配器注册表、Topic 路由走遥测解析注册表，两个页面各用各的数据源。JDK 25 后端聚焦 28 个、前端聚焦 38 个测试通过，ESLint/GIS 路径 typecheck 过滤无新增诊断。变更记录 `GIS-CHANGE-0175`。
- 2026-08-26：设备动作配置适配器选择器完成（0174）：`IGisDeviceControlAdapter` 补充 `name()`/`remark()` 默认方法（FBOX_JSON 显式提供元数据），`GisDeviceControlAdapterRegistry` 新增按名称/编码模糊过滤的 `list()`，新增只读 `GET /gis/control-adapter/list`（权限沿用 `gis:deviceControlAction:list`，无新表/菜单/SQL）；前端新增 `GisAdapterSelector` 共享选择器（编码/名称/备注列、名称筛选、编辑回显、行内清除）并注册进 `GisNativeForm`，设备动作配置 `adapterCode` 由 Input 改为选择器。注意：设备动作配置的 `adapterCode` 运行时由控制适配器注册表校验，不能暴露遥测解析用的 `GisMqttProtocolAdapter` 编码。JDK 25 后端聚焦 11 个测试、前端聚焦 32 个测试通过，ESLint/GIS 路径 typecheck 过滤无新增诊断。设计见 `docs/superpowers/specs/2026-08-26-gis-mqtt-adapter-selector-design.md`，变更记录 `GIS-CHANGE-0174`。
- 2026-08-26：前端共享 CRUD/搜索组件迁移完成（0173）：`phase3/shared/phase3-crud-page.vue`、`phase3/shared/types.ts`、`_shared/native-search-form.vue` 已删除；10 个三期 CRUD 页面（device-raw-data/device-collect-task/warning-record/device-control-action/device-access-config/warning-rule/device-metric-config/mqtt-topic-rule/control-command/video-channel）全部内联原生 `Page/Spin/useTableQuery/withDefaultVxeGridOptions`、复选框、详情/编辑、状态切换、批量删除与特殊操作（批量处置、执行日志抽屉、测试/清理上报记录、更多菜单）；26 个 `*-search.vue`（含 dashboard、monitor-data）改为模块本地原生 `Form/FormItem`，时间范围映射统一 `formatDateTime`，默认 `params.beginTime/params.endTime`、看板顶层 `beginTime/endTime`，空范围删除原字段；保留 `GisNativeForm` 作为编辑/写入表单。迁移契约测试先行（`phase3-contract.test.ts` 残留扫描 + `native-search-migration.test.ts` 组件结构/时间映射）。前端提交 `a46c8bbdf`、`0330fed94`、`38ba3bd04`、`6a93cc650`、`29dd36948`；GIS 聚焦 Vitest 166 项中 164 项通过（2 项为既有 enterprise/map-popup 基线失败），改动路径 ESLint/typecheck 无新增诊断，`git diff --check` 通过。设计见 `docs/superpowers/specs/2026-08-26-gis-frontend-native-page-migration-design.md`，变更记录 `GIS-CHANGE-0173`。
- 2026-08-26：监测数据分钟/小时/日均值精度收口完成（0172）：`GisMonitorDataTimeAggregationSupport` 新增 `formatMetricValue` 统一规整数值型指标值为最多 2 位小数（`BigDecimal` 四舍五入、去尾随零，非数值原样返回）；设备历史趋势（`MINUTE` 原始值、`HOUR/DAY` TDengine 聚合值）与设备最新指标（`MINUTE` 原始值、`HOUR/DAY` Java 平均值）返回前统一调用；Java 聚合 `formatAverage` 由 6 位小数改为复用 `formatMetricValue`。JDK 25 聚焦测试 23 个通过，`ruoyi-gis` 主代码编译与 `git diff --check` 通过。设计见 `docs/superpowers/specs/2026-08-26-gis-monitor-data-value-precision-design.md`，变更记录 `GIS-CHANGE-0172`。
- 2026-08-26：管网与节点基础信息字段补充完成（0171）：管线节点新增归属信息（`gis_pipeline_owner_type` 市政）、材质（复用 `gis_pipeline_material`）、井室类型（`gis_pipeline_chamber_type` 三通井）、是否满水（`gis_pipeline_full_water` 满水/不满水）、探测单位、探测日期，节点类型枚举/字典新增 `THREE_WAY_WELL` 三通井；管网新增归属信息、施工方式（`gis_pipeline_construction_method` 明挖/顶管/拖拉管）。新增 `GisPipelineOwnerTypeEnum`、`GisPipelineChamberTypeEnum`、`GisPipelineFullWaterEnum`、`GisPipelineConstructionMethodEnum`，实体/BO/VO 同步字段并接入字典转换；全量 `gis.sql` 与增量 `2026-08-26-gis-pipeline-basic-fields.sql` 同步（列存在性 + `dict_type + dict_value` 幂等）。前端 API 模型、节点/管网表单与详情、地图弹窗（3D 弹窗与模拟器配置）全部接入字典渲染。后端 `GisPipelineBasicFieldsPolicyTest` 7 个及枚举/埋深/导入契约聚焦测试通过（仅 `GisDatabaseSchemaContractTest.pipelineImportAndCoordinateUpdatePersistRegionName`、`GisPipelineExcelImportPolicyTest` 2 个既有基线失败）；前端 5 个聚焦测试文件 20 个通过，修改路径 ESLint 无新增诊断，typecheck 仅既有非 GIS 基线。设计见 `docs/superpowers/specs/2026-08-26-gis-pipeline-basic-fields-design.md`，变更记录 `GIS-CHANGE-0171`。
- 2026-08-26：排口上游排水户拓扑分析完成（0168），返回信息按用户要求收口为精简字段（0169），并补充管网流向线数据（0170）：新增 `GET /gis/outfall/topology/drainage-users`，支持 `outfallId`/`outfallCode`（同时传入 ID 优先且不回退编号）；Service 应用层 BFS 沿启用管网按“终点节点→起点节点”追溯全部上游节点，`LinkedHashSet` 防环去重；排口按节点集合+启用状态+企业类三种类型（`COMPANY`/`PUBLIC`/`RESIDENTIAL`）批量筛选，排水户按 ID 去重并返回精简 `GisEnterpriseBriefVo`（`enterpriseId`/`enterpriseCode`/`enterpriseName`/`enterpriseType`/`deptId`/`deptName`/`coordinateSystem`/`boundaryJson`/`latitude`/`longitude`）；响应新增 `flowLines`（`GisPipelineFlowLineVo`：管网 ID/编号、总长度、管材、起终点埋深、起终点经纬度），BFS 收集全部启用管网后复用 `GisPipelineNodeMapper.selectVoMapByNodeCodes` 批量取节点坐标组装，节点缺失/坐标为空时跳过该线段；`GisPipelineMapper`/`GisOutfallMapper`/`GisEnterpriseMapper` 增加 Lambda Wrapper 批量查询（空集合不触发 SQL），Controller 复用 `gis:topology:query`，不新增表、字段和权限。JDK 25 聚焦 `GisOutfallDrainageUserTopologyServiceTest` 19 个测试、`GisOutfallTopologyControllerPolicyTest` 及既有排口/拓扑回归通过，`ruoyi-gis` 主代码编译与 `git diff --check` 通过。提交：`37989e0a0`、`7b96f1487`、`cd8e1961a`、`526ea56d4`、`63bcfdcf4`、`820f21379`。设计见 `docs/superpowers/specs/2026-08-26-gis-outfall-drainage-user-topology-analysis-design.md`，变更记录 `GIS-CHANGE-0168`、`GIS-CHANGE-0169`、`GIS-CHANGE-0170`。
- 2026-08-25：控制指令回执成功直接置成功（0166）：`GisMqttCommandReplyConsumer` 删除 `stateConfirmationRequired` 的 `WAITING_STATE` 分支，回执 `success()==true` 直接置 `SUCCESS`、`false`/`null` 直接置 `FAILED`；删除 `GisFboxCommandStateConfirmer` 与遥测服务中的状态确认调用；`WAITING_STATE/REPLIED` 枚举保留兼容历史数据。聚焦 36 个测试通过，`git diff --check` 无输出。设计见 `docs/superpowers/specs/2026-08-25-gis-control-command-reply-direct-success-design.md`，变更记录 `GIS-CHANGE-0166`。
- 2026-08-25：执行指令回执同步机制 Redis 化（0165）：`GisMqttCommandReplyWaiter` 由 JVM 内存 `CompletableFuture` 改为 Redis 阻塞队列，新增 `RedisUtils.leftPop/rightPush`（Redisson `RBlockingDeque`）、`ruoyi-common-mqtt` 的 `MqttChan`/`CommonTopicResponse`（`global:chan:resp:{tid}`，rightPush 写入、leftPop 阻塞读取、10 秒过期），回执消费者落库后写入通道、同步执行接口阻塞读取，等待状态可跨实例共享；移除 register/discard 内存等待 API。聚焦 26 个测试通过，`ruoyi-gis` 全量 703 个用例中 701 个通过（2 个为 0163 遗留基线错误）。
- 2026-08-25：控制指令页面交互按测试反馈调整（0164）：操作列收敛为详情/编辑/执行日志/更多（预检、认证、发送）/删除；执行日志改为 1200 宽右侧抽屉，打开时先调详情接口再分页加载日志（`GET /{commandId}/execute-logs` 按分页规范返回 `PageResult`），含“详细日志列表”标题；详细日志列表使用 VXE Grid（`withDefaultVxeGridOptions` + proxy 分页 + `type: 'expand'` 单行展开 + `maxHeight` 表格内滚动），不使用 antd Table；`GisControlCommandVo` 增加 `deviceCode/actionName` 批量回填，详情与日志展示设备名称+SN、动作编码+名称、字典状态；新增 `POST /gis/control-command/outbox/{outboxId}/cancel` 按执行日志撤销。后端聚焦 59 个测试、前端聚焦 19 个测试通过。
- 2026-08-25：设备指令执行链路重构完成（0163）：回退 0162 的 SN 字段方案，新增 `POST /gis/control-command/execute` 同步执行接口（设备SN+动作编码，立即发布并等待回执，10 秒超时返回“执行指令超时”）；send/execute 发送前强制认证状态为 `PASSED`；发布失败直接失败、移除重试；进度查询改为执行日志接口与弹窗（一对多）；`gis_control_command` 增加 `(device_id, action_code)` 联合唯一索引；`GisMqttCommandReplyWaiter` 按 messageId 同步等待回执。后端聚焦 56 个测试、前端聚焦 9 个测试通过，修改路径 ESLint/typecheck 无新增诊断，`git diff --check` 无输出。
- 2026-08-25：设备指令三处调整完成：控制指令新增/预检/发送支持按设备 SN（`deviceCode`）解析并回填设备 ID；修复 MQTT 回执落库 `device_id` 为空报 `Field 'device_id' doesn't have a default value`（入参为空时回退 Outbox 设备 ID）；新增 `GisMqttMessageTypeEnum`（TELEMETRY/SERVER_REPLY/REPLY/CONTROL_REPLY）收口入站分派并校验 Topic 规则保存，前端 Topic 规则消息类型改为枚举下拉、控制指令表单增加“设备SN”输入。后端聚焦 18 个测试、前端聚焦 6 个测试通过，修改路径 ESLint/typecheck 无新增诊断，`git diff --check` 无输出。变更记录 `GIS-CHANGE-0162`。
- 2026-08-25：修复远程控制指令新增报 `Field 'command_type' doesn't have a default value`；动作配置化后前端只提交 `actionCode`，普通新增/修改未将 `actionCode` 回填到非空兼容字段 `command_type`，已在 `toEntity` 统一回填并补充新增/修改回归测试。JDK 25 `GisControlCommandServiceFboxTest` 12 个测试、控制/SQL 聚焦回归共 40 个测试通过。
- 2026-08-25：排口“所属对象类型”独立为 `gis_outfall_target_type` 字典（河道/公建/小区/企业），新增 `GisOutfallTargetTypeEnum`；河道弹河道选择器，公建/小区/企业弹排水户选择器并按 `PUBLIC`/`RESIDENTIAL`/`COMPANY` 过滤，排水户选择器新增“排水户类型”列；导入按新字典名称转 ID 并按类型查排水户/河道；地图关系、拓扑、排水户删除保护按企业类三种编码统一处理，存量 `ENTERPRISE` 归并为 `COMPANY`（增量 SQL `2026-08-25-gis-outfall-target-type.sql`）。JDK 25 `ruoyi-gis` 全量 683 个测试通过；前端 GIS 聚焦 139 个测试通过（仅既有 map-popup 2 个基线失败），修改路径 ESLint/typecheck 无新增诊断，`git diff --check` 无输出。变更记录 `GIS-CHANGE-0161`。
- 2026-08-24：排口导入“所属对象”改为按名称转ID；新增 `GisTargetObjectExcelConverter` 行级转换器读取同行“所属对象类型”列，`GisTargetObjectNameResolver` 按类型查企业/河道/管网/排口/应急池/水利设施/排水节点对应表并全库精确匹配名称；6 个业务 Mapper 补充按名称查询方法；`DefaultExcelListener` 透出转换器具体失败原因；实测点暂不支持按名称导入。JDK 25 `ruoyi-gis` 聚焦 22 个测试、全量 625 个测试通过，`git diff --check` 无输出。设计见 `docs/superpowers/specs/2026-08-24-gis-outfall-import-target-name-to-id-design.md`，变更记录 `GIS-CHANGE-0159`。
- 2026-08-24：修复监测设备列表数据权限缺少 `dept_id` 的部署兼容问题；新增幂等增量 SQL 补充可空 `gis_monitor_device.dept_id` 和索引，历史数据不使用 `create_dept` 猜测回填；前端设备列表增加所属园区 `deptName` 列。JDK 25 后端聚焦 18 个测试、前端监测设备 schema 8 个测试和修改路径 ESLint 通过。
- 2026-08-24：修复设备列表补全绑定关系误触发数据权限的问题；`gis_device_bind` 无 `dept_id` 且绑定查询不需要园区隔离，`GisDeviceBindMapper` 已改为直接继承 `BaseMapperPlus`，设备主表仍保留 `dept_id` 数据权限；JDK 25 绑定/设备权限回归 51 个测试通过。

- 2026-08-24：控制动作编码与远程控制指令编号已收紧为全局唯一；全量/增量 SQL 增加唯一索引，后端 Service 增加保存前查重，控制指令列表和详情回填设备名称；前端动作编码改为动作配置弹窗，控制对象按类型动态选择，`MEASURE_POINT` 复用监测设备选择器。后端聚焦 28 个测试、前端聚焦 5 个测试和修改路径 ESLint 通过；全量前端 typecheck 仍有既有地图/大屏/工作流错误。

- 2026-08-23：修复控制指令发送可靠性；已有控制记录发送时复用原主记录和指令编号，认证通过同步更新待投递 Outbox，自动编号增加随机后缀；MQTT 动作模板支持 `{deviceCode}`、`{uuid}`、`{timestamp}` 并在单次请求内一致替换，FBOX 允许携带动作外的协议辅助参数。JDK 25 控制服务、模板、调度、发布、回执和状态确认聚焦回归通过。
- 2026-08-23：控制载荷来源和进度展示已收口；FBOX 适配器不再自动填充或覆盖 `flexem_*` 字段，最终请求字段只由动作模板决定；新增控制进度聚合接口和前端 Outbox/Reply 详情，列表未终态每 2 秒刷新、进度弹窗未终态每 1 秒刷新，并增加弹窗关闭竞态、同代请求互斥和 KeepAlive 生命周期清理。后端聚焦 41 个测试、前端聚焦 12 个测试通过。
- 2026-08-23：远程控制指令菜单归属调整已完成；保持菜单 ID、路由、权限和按钮不变，将父级从监测预警改为设备管理，并通过独立增量 SQL 兼容已部署环境；JDK 25 SQL 契约测试 13 个通过，`git diff --check` 通过。
- 2026-08-23：设备协议配置管理页面已补齐；后端新增设备控制动作和 MQTT Topic 路由两套 CRUD、菜单权限及幂等增量 SQL，前端新增对应 API、模型和 `Phase3CrudPage` 页面。动作编码保持自由字符串，状态确认使用业务语义选项，旧 `gis_mqtt_command_mapping` 不新增管理页；后端全量 642 个测试、前端聚焦 12 个测试通过，全量 typecheck 仍仅受既有地图/大屏/工作流路径阻塞。提交：后端 `3611b9de6`、前端 `97c37ea18`。
- 2026-08-23：复核设备协议配置页面后修正 MQTT 动态 Topic 运行时边界：监听器使用共享 `#` 兜底订阅并按规则消息类型分派，Topic matcher 保存阶段拒绝未知占位符；页面增量 SQL 自包含创建动作/Topic 配置表，菜单使用 `insert ignore` 保留管理员已有调整；新增回归测试，后端动态路由/SQL 聚焦测试通过。
- 2026-08-22：修复远程控制指令普通新增缺少 `request_time` 导致数据库插入失败的问题；新增链路自动初始化指令编号、发起时间、认证状态和执行状态，并用服务内显式字段映射降低测试与运行时转换器耦合；JDK 25 聚焦 `GisControlCommandServiceFboxTest` 2 个通过。

- 2026-08-22：企业 Excel 导入已按全库企业名称实现幂等更新；名称去除首尾空格后匹配已有企业，命中时保留原 ID 并走带数据权限的更新入口，未命中时复用新增和企业编号生成逻辑；手工新增语义不变，名称查询不依赖数据库 `limit` 方言。JDK 25 聚焦回归 `GisEnterpriseServiceImplTest,GisPermissionIsolationPolicyTest,GisExcelImportServiceTest` 共 24 个通过。
- 2026-08-21：真实 TDengine 历史查询暴露 `collect_time` 结果映射兼容问题；已新增 GIS 局部 `GisTdengineLocalDateTimeTypeHandler`，使用驱动支持的 `getTimestamp` 后转换为 `LocalDateTime`，并在历史明细与聚合 ResultMap 显式绑定。未修改公共 TDengine 模块、未升级 `taos-jdbcdriver 3.2.8`，VO/API 契约保持不变；聚焦测试覆盖 JDBC 调用和 MyBatis ResultMap 实际绑定，真实环境复测待执行。
- 2026-08-21：TDengine 历史读取 SQL 已全部迁移到现有 `GisMonitorDataHistoryTaosMapper` 与 XML，覆盖后台分页/count、设备分钟历史/count、latest 时间桶、小时/日聚合、看板合计/超标/排行和目标查询；Store 已删除 `JdbcTemplate`、动态 SQL 与结果集映射，只保留参数边界、当天范围、初始化和 Mapper 委托。XML 固定表名且无 `${}`，MyBatis 实际解析与 `BoundSql` 测试通过；JDK 25 聚焦回归 89 个、`ruoyi-gis` 全量 577 个测试通过，19 个 reactor 模块编译通过。
- 2026-08-21：历史监测数据已接入 `ruoyi-common-tdengine` 通用模型、Mapper 和 Service，严格未修改公共模块；GIS 实体覆写既有 `collect_time` 超级表契约，Store 写入与初始化委托通用 Service，批次使用 `999` 适配公共边界；已删除 `GisTdengineProperties`、`gis.tdengine.read-enabled` 和线上 MySQL 历史 fallback，历史分页、设备趋势、latest 时间桶、看板和地图固定查询 TDengine。JDK 25 聚焦回归 123 个测试通过，19 个 reactor 模块编译通过；真实 TDengine 部署、回填和数据比对待环境验收。
- 2026-08-21：历史监测数据 TDengine 接入已按 `uav-cloud` 方案调整；dynamic-datasource 注册 `tdengine` lazy 数据源，使用 `jdbc:TAOS-RS` 和 `RestfulDriver`，GIS Store 通过 `@DS("tdengine")` 切换并挂起 MySQL 事务；业务对象转换为携带 `tableName/deviceCode/metricCode` 的 Taos 实体，再由 `insertBatch` 按子表分组、每1000行批量执行原生 `INSERT ... USING ... TAGS ... VALUES`。真实 TDengine 联调仍待部署环境验证。
- 2026-08-21：历史写入口径收紧为只写 TDengine；`GisMonitorDataWriteServiceImpl` 直接转换 Taos 实体并调用 `insertBatch`，已删除旧 `write/writeBatch`、写入模式枚举、`write-mode` 和 MySQL history mapper 写入依赖；TDengine 连接不可用、设备编码为空或写入失败直接报错，MySQL 历史表仅保留存量查询和迁移校验用途。
- 2026-08-21：TDengine 配置职责收口；删除 `gis.tdengine.enabled`、顶层 `datasource.tdengine` 以及后续已无业务语义的整个 `gis.tdengine` 配置对象，TDengine URL、账号、密码、驱动和固定数据库统一由 `spring.datasource.dynamic.datasource.tdengine` 管理。
- 2026-08-21：TDengine 历史日期查询参数必须显式使用 GIS 局部 `GisTdengineLocalDateTimeTypeHandler`；处理器按 `yyyy-MM-dd HH:mm:ss[.SSS...]` 字符串绑定，避免 REST 驱动生成未加单引号的日期条件，并保留毫秒/纳秒精度；历史 Mapper XML 的 14 个 `collect_time` 日期占位符已全部绑定，聚焦 16 个、GIS 全量 610 个测试通过。
- 2026-08-20：水利设施关联设备与多设备最新指标接口完成；新增 `/gis/hydraulicFacility/{facilityId}/detail`，从 `gis_device_bind` 启用关系按泵站、电柜、视频类型分组设备；新增 `/gis/monitor-data/devices/latest`，支持设备 ID/编号合并去重并复用 `MINUTE/HOUR/DAY` 和指标空值占位逻辑。JDK 25 聚焦测试 26 个通过。
- 2026-08-20：水利设施详情关联设备响应增强；泵站、电柜、视频设备统一返回设备对象和 `MINUTE` latest 指标列表，跨多个设备类型的同一设备只查询一次 latest 并复用结果；无指标数据时保留设备项和空指标列表。
- 2026-08-20：检测记录 `queryByBiz` 查询接口由路径参数调整为 query param，现为 `GET /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}`；`bizType` 继续使用 `GisInspectionBizTypeEnum`，Service 逻辑不变，契约测试 2 个通过。
- 2026-08-20：检测信息按关联对象查询接口的 `bizType` 已收紧为 `GisInspectionBizTypeEnum` 路径参数，Controller 转换为编码后复用既有 Service；查询接口契约测试与 SQL 回归测试共 4 个通过。
- 2026-08-20：通用要素运维记录重构完成；`GisPipelineOperationRecord` 生产代码统一更名为 `GisOperationRecord`，新增 `gis_operation_record` 及旧管网数据幂等同步 SQL，接口改为 `/gis/operation-record`，服务按九类 GIS 要素校验目标和权限。前端地图弹窗运维记录组件改为通用命名，节点新增运维记录和附件资料页签并移除历史数据、现场图片页签；运维记录内部继续支持现场图片。后端聚焦测试 24 个、前端聚焦测试 24 个通过，前端目标目录 ESLint 通过，相关路径类型检查无新增诊断。
- 2026-08-21：设备和接入配置上报记录留存开关完成；统一按未知设备默认记录、设备关闭优先、接入配置关闭次之判定，关闭时仅跳过 raw 并让监测数据 `rawDataId` 为空，latest/history/设备采集时间/预警不受影响；新增按设备和按接入配置逻辑删除接口及前端批量删除和无 raw ID 提示。后端聚焦 75 个测试、前端 schema 22 个测试通过；全量前端 typecheck 仍有既有地图/工作流等无关诊断。

- 2026-08-18：MQTT 设备接入计划 Task 1 完成运行配置底座，新增 `GisMqttProperties` 绑定、默认关闭策略和 `gis.mqtt.enabled` 条件客户端 Bean；JDK 25 聚焦测试 11 个通过，`ruoyi-common-mqtt` 与 `ruoyi-gis` reactor 编译通过。
- 2026-08-18：MQTT 设备接入计划 Task 2 完成领域模型底座，补齐 Topic/指标/控制映射、入站消息日志、控制 Outbox 和设备回执六类 Entity/BO/VO/Mapper；入站消息使用 `(device_id, message_id)` 幂等键，Mapper 提供启用规则优选、Outbox 行锁领取和回执按 `message_id` 关联；JDK 25 `GisMqttSqlPolicyTest,GisPhase3SqlPolicyTest` 13 个测试通过，ruoyi-gis 主代码编译和 `git diff --check` 通过。
- 2026-08-19：MQTT 设备接入计划 Task 3 完成 Topic 路由与厂商协议适配；Topic matcher 支持 `{deviceCode}`、`+`、末尾 `#` 和非法模板拒绝，注册表对空/重复/未知适配器编码 fail-closed，通用 JSON 适配器支持两类厂商字段别名、JSON Pointer 指标映射、载荷上限及回执 `messageId` 关联；JDK 25 聚焦测试 11 个通过。
- 2026-08-19：MQTT 设备接入计划 Task 5 完成 EMQX HTTP 认证、设备级 ACL 和连接/LWT 在线状态消费者；认证校验启用设备、MQTT 接入配置、SHA-256 密码摘要和固定客户端 ID，ACL 仅允许设备自身遥测发布与控制订阅，状态日志保留 MQTT 事件时间；JDK 25 聚焦测试 3 个通过，部署约定写入 `docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`。
- 2026-08-19：MQTT 设备接入注释规范补全完成；6 张 MQTT 增量表全部字段补齐中文列注释，MQTT 生产类和测试辅助类补齐 `@author Liu Hao`，公共构造器、服务、控制回执和 record 组件补齐 `@param`；新增 `GisMqttCommentPolicyTest` 并扩展 `GisMqttSqlPolicyTest`，MQTT 聚焦回归 35 个通过，`ruoyi-gis` 完整测试 515 个通过，JDK 25 reactor 编译通过。
- 2026-08-19：MQTT 与 EMQX 认证边界调整完成；删除 GIS HTTP 认证/ACL、`passwordHash` 和固定客户端 ID 约定，保留独立 `/gis/mqtt/status-event`；平台连接统一使用 `mqtt.client.*`，移除 `gis.mqtt` 未生效的 Broker、客户端 ID 和 TLS 属性；新增认证边界与配置职责策略测试，MQTT 聚焦回归 36 个通过，`ruoyi-gis` 完整测试 516 个通过。
- 2026-08-19：MQTT 上报失败审计状态同步完成；非法 JSON、未知设备、未知适配器和指标映射失败会同时写入失败 message_log 与失败 raw，监测写入阶段异常会把已插入 raw 回写为 `FAILED` 并同步错误信息；JDK 25 `GisMqttTelemetryServiceImplTest` 7 个测试通过。
- 2026-08-19：FBOX 品牌型号字典补全完成；全量 `gis.sql` 与 FBOX 增量 SQL 补齐 `FLEXEM`、`FBOX_GATE`、`FBOX_PUMP`、`FBOX_CABINET` 字典值，JDK 25 `GisMqttSqlPolicyTest` 6 个测试通过。
- 2026-08-19：修复 FBOX 字典增量 SQL 将不存在的 `sys_dict_data.status` 用作 upsert 字段的问题，改为实际字段 `is_default`，并补充 SQL 回归断言。
- 2026-08-20：监测指标响应契约精简完成；新增 `GisMonitorDeviceBriefVo`，后台 latest/history 列表保留设备编号和名称，设备维度指标项移除 `device`，多设备与水利设施聚合仅在外层返回一次精简设备；JDK 25 后端 5 个聚焦测试类 46 个通过，前端监测数据 schema 3 个通过，修改文件 ESLint 通过，触达路径类型检查无诊断。

- 2026-06-16：GIS 一期第 1 步按方案 A 实现企业、河道、管网基础主数据后端闭环，包含三张 `gis_` 表 SQL、枚举、Entity/BO/VO/Mapper/Service/Controller、分页/列表/详情/新增/修改/状态修改/逻辑删除和基础校验。
- 2026-06-16：企业基础信息新增/修改完成主数据写入和校验；企业删除前校验排口、应急池、归档资料关联数量。
- 2026-06-16：已将 `docs/superpowers/plans/2026-06-16-gis-phase1-basic-master-data.md` 整理为中文执行清单。
- 2026-06-16：GIS 一期第 2 步完成排口、应急池、河道水利设施、排水节点四类关联数据后端闭环，包含四张 `gis_` 表 SQL、枚举、Entity/BO/VO/Mapper/Service/Controller、分页/列表/详情/新增/修改/状态修改/逻辑删除和基础校验。
- 2026-06-16：删除第 1 步遗留的 `GisEnterpriseOutfallMapper` 预留接口，统一改用真实 `GisOutfallMapper`；企业删除前校验排口/应急池/归档资料，河道删除前校验排口/水利设施，管网删除前校验排水节点。
- 2026-06-16：GIS 一期第 3 步完成监测设备与设备绑定后端闭环，包含 `gis_monitor_device`、`gis_device_bind` 两张表 SQL、5 个设备相关枚举、Entity/BO/VO/Mapper/Service/Controller、设备分页/列表/详情/新增/修改/状态修改/逻辑删除、绑定分页/列表/详情/新增/解除、按设备和按业务点位查询。
- 2026-06-16：设备删除前校验启用绑定，企业删除前追加企业目标启用设备绑定校验；设备绑定解除保留历史记录并更新 `bind_status` 与 `unbind_time`。
- 2026-06-16：GIS 一期第 4 步完成 9 类已落地核心要素的 Excel 模板、导入和导出后端入口，统一路径为 `GET /template`、`POST /import`、`POST /export`，新增 `GisExcelImportService` 聚合解析错误和业务写入错误，导入写入复用各业务服务 `insertByBo` 校验链路。
- 2026-06-16：GIS 一期第 5 步完成业务变更日志、导入日志和导出日志后端闭环，包含 `gis_import_log`、`gis_export_log`、`gis_change_log` 三张表 SQL、3 个日志枚举、Entity/BO/VO/Mapper/Service/Controller、日志分页/详情接口、`GisAuditLogService` 统一写入，以及 9 类核心要素新增/修改/状态/删除、导入和导出日志接入。
- 2026-06-17：GIS 一期前端后台页面在 `nanda-gis-web` 完成，包含 GIS 共享枚举/导入/日志详情能力、9 类核心要素 API 和页面、3 类日志 API 和页面、设备绑定页面、关联查看入口和动态菜单组件路径 README；前端提交范围为 `apps/web-antd/src/api/gis` 与 `apps/web-antd/src/views/gisControl`。
- 2026-06-17：GIS 全局设计变更记录已建立于 `docs/superpowers/GIS-DESIGN-CHANGES.md`，所有阶段、所有模块的设计变更统一在此维护；GIS 一期阶段台账位于 `docs/superpowers/gis-phase1/README.md`，用于维护一期任务状态、待确认事项和验收记录。
- 2026-06-17：GIS 一期后端配置 SQL 补齐动态菜单、按钮权限和 17 组系统字典初始化数据；菜单组件路径对齐 `nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`，权限码对齐 `ruoyi-gis` Controller 和前端 `v-access:code`，字典值对齐 GIS Java 枚举和前端本地选项。
- 2026-06-21：GIS 一期菜单和字典 SQL 台账收口完成；重新核对 `script/sql/gis.sql` 中 13 个 GIS 组件路径、一期页面和地图入口权限码、17 组字典类型，并将一期后端配置任务状态从进行中修正为已完成。
- 2026-06-17：GIS 一期企业新增/修改链路移除历史空间要素同步，`IGisSpatialFeatureService` 不再作为 MyBatis Mapper 扫描；统一空间要素能力确认不属于一期范围。
- 2026-06-17：GIS 一期前端修复操作列整格 tooltip 和详情弹窗可编辑问题；`nanda-gis-web` 所有 GIS 操作列显式关闭 `showOverflow`，业务详情弹窗统一使用只读表单并隐藏 footer。
- 2026-06-17：GIS 一期前端将企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定的查看页拆分为独立详情弹窗文件，详情风格统一参考登录日志 `Descriptions` 组件；列表“详情”入口已改为打开独立只读弹窗，原编辑弹窗仅保留新增/编辑职责。
- 2026-06-17：GIS 一期企业管理列表操作列完成收敛；企业状态列参考角色管理改为 `ApiSwitch` 状态栏，排口、应急池、变更日志合并到悬停展开的“更多”菜单，操作列宽度从 400 收敛到 240。
- 2026-06-17：GIS 一期前端本地枚举切换为后端系统字典数据；`DictEnum` 补齐 17 个 GIS 字典类型，`_shared/options` 同名导出改为 `getDictOptions(DictEnum.GIS_*)`，列表和详情枚举展示复用系统 `DictTag`。
- 2026-06-17：GIS 一期前端新增 `GisRelationSelector` 关联对象选择器，企业/河道 ID 支持弹窗检索选择、单选/多选、完整行对象返回和按 ID/行对象回显；排口、应急池、水利设施搜索区与新增/编辑弹窗已接入。
- 2026-06-17：GIS 关联对象选择器交互修正为单选/多选均显示表格 checkbox，并保留弹窗“确定/取消”；单选内部只保留一个勾选项。
- 2026-06-17：GIS 关联对象选择器新增 `openOnInputClick` 配置，默认仅“选择”按钮打开弹窗；已选值通过输入框内联 `x` 清空，不再显示独立清空按钮。
- 2026-06-17：GIS 关联对象选择器清除和行点击修正完成；清除入口改为输入框内联 `x`，点击表格行可切换 checkbox 临时选中状态，点击 checkbox 本身不会被行点击二次反选。
- 2026-06-17：GIS 关联对象选择器弹窗状态列改为 Tag 展示，状态 `0` 固定显示绿色“正常”，状态 `1` 固定显示灰色“禁用”，不依赖异步字典数组。
- 2026-06-17：GIS 排口、应急池、水利设施查询栏的企业/河道选择改为多选查询；前端查询字段使用 `enterpriseIds`、`riverIds` 数组参数，后端 BO 增加查询专用列表字段并通过 `IN` 条件过滤，新增/编辑弹窗继续使用单值 `enterpriseId`、`riverId`。
- 2026-06-17：GIS 通用业务列表状态修改入口统一到状态列 `ApiSwitch`；河道、管网、排口、应急池、水利设施、排水节点、监测设备操作列已移除启用/禁用按钮，企业管理作为参考实现保持不回退。
- 2026-06-18：GIS 业务列表操作列进一步按企业管理收敛；除详情、编辑、删除外，查看关联、绑定设备、查看绑定、变更日志等动作统一放入悬停展开的“更多”菜单；设备绑定解除绑定随后按用户要求撤销。
- 2026-06-18：GIS 关联选择器完成资源配置拆分，企业、河道、管网、设备、排口、应急池、水利设施、排水节点统一复用通用弹窗选择内核；排水节点和设备绑定查询区支持关联对象多选，设备绑定目标对象通过动态组件随 `targetType` 切换。
- 2026-06-18：GIS 后端关联对象响应补全完成设计和实现；排口、应急池、水利设施、排水节点、设备绑定保留原 ID 字段并额外返回实际业务 VO 对象，设备绑定 `target` 按 `targetType` 动态补全，嵌套对象不递归补全。
- 2026-06-18：GIS 前端列表和详情关联字段已从 ID 展示切换为名称展示，缺关联对象时回退 ID；后端 Excel 导出同样输出关联名称字段，导入模板和导入解析继续使用 ID 字段。
- 2026-06-18：修复排口等关联对象导出时报 `Can not find 'Converter' support class GisEnterpriseVo` 的问题；所有仅用于接口响应的嵌套关联对象字段已显式 `@ExcelIgnore`，避免 Excel 扫描 VO 对象字段。
- 2026-06-18：GIS 二期第 1 步地图底座首轮完成，后端图层配置、用户偏好、地图配置、图层数据接口和 GIS 一张图菜单权限落地；前端 `nanda-gis-web` 已完成 GIS 一张图页面、图层面板、图例、基础摘要和图层偏好保存。
- 2026-06-18：GIS 二期第 2 步地图检索与定位完成，后端新增 `/gis/map/search` 全要素关键词检索接口，前端 GIS 一张图新增搜索面板、分组结果、点击定位、高亮和基础摘要联动。
- 2026-06-18：GIS 二期第 2 步前端评审修复完成，搜索清空和重新搜索会清理旧高亮，河道/管网等线要素检索结果可从 geometry 推导定位点并生成临时高亮。
- 2026-06-18：用户要求回退 GIS 二期前端地图相关修改；`nanda-gis-web` 已通过 6 个 revert 提交回到远端文件树基线。后续地图展示、图层面板、搜索面板、定位和高亮等前端实现由人工手动操作，AI 只处理后端地图接口、SQL、文档和后端验证。
- 2026-06-18：修复 GIS 企业、监测设备及同类新增/编辑表单弹窗关闭一次后再次打开异常；9 个 GIS 表单弹窗统一显式 `destroyOnClose: false`，避免 `onClosed` 中 `formApi.resetForm()` 与表单卸载/下次挂载形成竞态，并新增前端回归测试。
- 2026-06-18：设备绑定管理撤销独立解除绑定功能，绑定状态列改为 `ApiSwitch` 调用 `PUT /gis/device-bind/status` 修改状态；前端移除解除绑定按钮和 DELETE API 封装，后端移除旧 DELETE 解除绑定入口，菜单权限改为 `gis:device-bind:status`。
- 2026-06-18：GIS 关联选择器去掉状态过滤；企业、河道、管网、设备、排口、应急池、水利设施、排水节点弹窗查询不再提交 `status` 参数，弹窗状态下拉已移除，状态列 Tag 展示保留。
- 2026-06-21：GIS 一期第 6 步权限隔离与验收修正完成；9 类核心业务 Mapper 统一按 `dept_id` 接入部门数据权限，状态修改链路改为 `updateById`，导入导出验收约束为导出走 `queryList`、导入走 `insertByBo`，目标测试 17 个通过并完成主代码编译和 diff 检查。
- 2026-06-21：GIS 一期前端台账提交引用收口完成；将字典数据接入、关联对象选择器、企业操作列、通用状态列和更多菜单 5 个已完成任务的提交占位修正为前端仓库与后端文档的实际提交引用。
- 2026-06-21：GIS 一期台账本轮提交占位收口完成；关联对象响应补全、关联字段导出名称化、部门数据权限隔离、关联字段名称展示和设备绑定页面 5 个已完成任务均已回填实际前后端提交引用。
- 2026-06-21：GIS 后端历史目标测试复核完成；修复 `GisMapPolicyTest` SQL 路径和轻量服务测试 MyBatis-Plus 表信息缓存初始化，12 个目标测试类 61 个测试通过，`GisEnterpriseServiceImplTest` 单独复测 8 个测试通过。
- 2026-06-21：GIS 二期第 3 步地图要素详情后端接口完成；新增 `GET /gis/map/feature-detail`，按 `bizType + bizId` 分派 8 类业务 Mapper，返回统一详情壳、`located` 状态和原始业务 VO，目标策略与服务测试 16 个通过。
- 2026-06-21：GIS 二期第 4 步地图收藏定位后端接口完成；新增 `gis_map_favorite` 表、收藏列表、新增收藏和删除收藏接口，收藏列表返回可定位地图摘要，脏收藏降级为 `located=false`，最终地图接口回归 5 个测试类、32 个测试通过。
- 2026-06-21：GIS 二期第 5 步地图关联设施查询后端接口完成；新增 `GET /gis/map/relations`，按 `bizType + bizId` 返回源要素摘要和分组关联要素摘要，支持企业、排口、河道、管网、排水节点、监测设备等直接关联，设备绑定只返回启用绑定并忽略 `MEASURE_POINT`。
- 2026-06-21：GIS 二期第 6 步地图周边设施查询后端接口完成；新增 `GET /gis/map/nearby`，支持源要素或显式经纬度作为中心点，按半径返回企业、排口、应急池、水利设施、排水节点和监测设备等点要素周边结果，最终地图接口回归 7 个测试类、49 个测试通过。
- 2026-06-22：GIS 二期第 7 步移动标注点后端基础接口完成；新增 `gis_marker` 表、标注类型/处理状态/可见范围枚举字典、`/gis/marker` 基础 CRUD 与状态接口，并将标注点纳入地图图层数据、全要素检索和要素详情后端接口；图片上传、处理记录和移动端页面拆到后续步骤。
- 2026-06-22：GIS 二期第 8 步标注处理记录后端接口完成；新增 `gis_marker_process_record` 表、处理记录列表/新增接口，新增记录会写入处理前后状态并同步标注状态，既有 `/gis/marker/status` 保持协议不变并自动写默认处理记录；标注图片和移动端页面继续拆到后续步骤。
- 2026-06-22：GIS 二期第 9 步标注图片后端接口完成；新增 `gis_marker_attachment` 表、标注图片列表/上传/鉴权下载/删除接口，上传和下载复用系统 `ISysOssService`，GIS 侧先校验标注点访问权限；前端和移动端页面、客户端压缩、缩略图和真实图片水印绘制不纳入本步。
- 2026-06-22：GIS 二期第 10 步标注可见范围控制完成；标注点列表、详情、修改、状态、删除和地图标注图层/检索/详情统一按 `PRIVATE`、`ENTERPRISE`、`PARK`、`PUBLIC` 过滤，图片和处理记录入口继续复用标注点访问校验；本步不修改前端地图或移动端页面。
- 2026-06-22：GIS 二期第 11 步地图高级筛选后端能力完成；扩展 `/gis/map/search` 和 `/gis/map/layer-data` 参数，支持按通用状态、企业、河道、设备健康状态和标注处理状态过滤搜索结果和图层数据；本步不新增独立高级筛选路由，不修改前端地图代码。
- 2026-06-22：GIS 二期第 12 步标注点后台 CRUD 页面完成；`nanda-gis-web` 新增标注点 API、后台列表、查询表单、新增/编辑表单、详情弹窗和处理状态操作，复用已有 `/gis/marker` 后端接口和菜单权限；本步不修改 GIS 地图页或地图 API 前端目录。
- 2026-06-22：GIS 二期第 13 步标注点详情子资源页面完成；`nanda-gis-web` 在标注点详情弹窗内增加处理记录和图片附件页签，处理记录支持列表/新增，图片附件支持列表/上传/下载/删除；本步不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
- 2026-06-22：GIS 二期第 14 步标注点详情地图辅助面板完成；`nanda-gis-web` 在标注点详情弹窗内增加关联设施和周边设施只读页签，复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
- 2026-06-22：GIS 二期第 15 步核心业务详情地图辅助面板完成；`nanda-gis-web` 抽出 GIS 共享地图辅助 API 和只读面板，并在企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗内增加关联设施与周边设施页签；本步不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
- 2026-06-23：GIS 二期第 16 步轻量拓扑关系完成；新增 `gis_topology_edge` 拓扑边模型、拓扑边 CRUD、状态修改、只读拓扑查询接口和后台维护页面；仅支持排口、排水节点和管网，不实现复杂拓扑图编辑器，不修改 GIS 地图页或地图 API 前端目录。
- 2026-06-23：修复 `/gis/map/nearby` 周边查询显式中心点被源要素空坐标覆盖的问题；请求传入 `longitude/latitude` 时优先使用显式中心点，河道、管网等无点坐标源要素可配合显式中心点查询周边点设施。
- 2026-06-23：GIS 所属园区字段收口完成；9 类核心业务、标注点、地图摘要和关联选择器统一将“所属区域”调整为“所属园区”，字段继续使用 `deptId/dept_id` 承载部门 ID 和数据权限，前端部门树按 `deptCategory=region` 过滤，后端 111 个目标测试和前端 118 个 GIS 测试通过。
- 2026-06-23：修复 GIS 所属园区下拉接口有数据但组件为空的问题；`/system/user/deptTree?deptCategory=region` 已由后端过滤但返回树节点不含 `deptCategory`，前端过滤函数改为仅在响应节点包含类别字段时二次过滤，否则保留后端过滤结果，前端 GIS 回归 119 个测试通过。
- 2026-06-23：GIS 所属园区组件口径修正为普通下拉；`deptCategory=region` 接口返回扁平园区数组时，前端将节点转为 Select options，并通过已注册的 `GisParkDeptSelect` / `park-dept-select.vue` 供表单和关联选择器查询栏复用，不再按树形部门选择展示，字段继续提交 `deptId`。
- 2026-06-24：修复 GIS 后端 `deptId` 有值但 `deptName` 为空的问题；9 个 GIS 业务 VO 的 `deptName` 字段统一增加 `@Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")`，前端继续展示 `deptName`，并通过策略测试约束后续 VO 不得漏配翻译。
- 2026-06-24：GIS 管网节点与起终点选择调整完成；“排水节点管理”产品口径收口为“节点管理/管网节点管理”，新增“管网端点”节点类型，管网起点和终点改为关联选择器弹窗选择，后端补齐起终点节点存在性、同园区、不同节点和管网归属校验。
- 2026-06-24：修复管网管理列表查询在 `GisPipelineServiceImpl.fillEndpointNode` 空指针问题；兼容历史管网数据起点/终点节点 ID 为空的场景，补齐节点映射前过滤空 ID，无有效端点时不查询节点 Mapper。
- 2026-06-24：节点管理新增/编辑弹窗按节点类型隐藏井类字段；当 `nodeType=PIPELINE_ENDPOINT` 时隐藏井深、管径、井室尺寸、井底高程、地面高程，其他节点类型保持展示，前端节点 schema 回归测试覆盖。
- 2026-06-24：GIS 业务正式编码接入后端新增链路；企业、排口、应急池、河道、水利设施、管网、节点、监测设备和标注点在编码为空时按业务类型取号，未配置编码规则则编码为空，手工编码保留并只做唯一校验。
- 2026-06-24：GIS 前端新增表单接入业务编码预览；9 类 GIS 表单新增模式调用预览接口，有规则返回编码时写入并禁用编码字段，无规则时保持可编辑且可为空，编辑模式不重新预览，正式取号仍由后端新增链路完成。
- 2026-06-25：修复业务编码流水和断号补偿；预览读取当前流水状态展示下一号但不推进，正式取号按步长推进并在启用断号补偿时优先消费断号池，GIS 9 类带编码业务删除成功后回收非空编码用于补偿。
- 2026-06-25：修复 GIS 前端预览编码提交后未推进正式流水的问题；GIS 新增链路在提交编码等于当前预览值时也会调用正式取号，正式生成码若已被历史数据占用则继续取下一号，避免第一次新增后第二次预览仍显示同一编码并触发重复校验。
- 2026-06-25：修复 GIS 删除企业及同类批量逻辑删除 `mpFillEt` 缺参问题；`GisDeptDataPermissionMapper` 不再覆写 MyBatis-Plus 默认 `deleteByIds`，删除前统一用带数据权限的 `selectByIds` 筛出可见记录，再调用默认删除方法。
- 2026-06-25：修复 GIS 多个新增页同时打开时提交旧预览码导致重复的问题；前端新增提交前会清空由预览接口写入并锁定的编码字段，让后端正式新增链路重新取号，编辑和手工编码不受影响。
- 2026-06-25：GIS 编码规则和业务数据选择器收口为只使用启用状态；业务编码预览、正式取号和编码回收读取持久化规则时将禁用规则视为未配置，GIS 关联选择器弹窗不恢复状态下拉但默认提交 `status=0` 只展示启用业务数据。
- 2026-06-25：GIS 前端企业选择联动园区修正完成；选择企业会无校验写入企业 `deptId` 到所属园区，清空企业会同步清空 `deptId`，接入联动的企业选择字段关闭 change/modelUpdate 即时校验，前端 3 个目标测试文件 17 个测试通过。
- 2026-06-25：修正 GIS 前端企业选择联动园区遗留问题；联动写园区改为 `setFieldValue('deptId', value, false)` 单字段无校验写入，标注点查询栏企业选择器恢复为纯查询条件不带出园区，前端 3 个目标测试文件 17 个测试通过。
- 2026-06-25：修复 GIS 水利设施表单 Switch 被公共 `w-full` 拉伸问题；`controlSupported` 字段显式覆盖为固定短宽度，前端关联 schema 测试 6 个通过。
- 2026-06-25：GIS 后台业务页面已迁移到新前端 `nand-gis-web-new` 并按 `src/views/system` 原生编码方式重转；迁移 `src/api/gis`、除 `home` 外的 `src/views/gisControl`、`src/api/system/business-code-rule`，14 个 GIS 列表页改为 `VxeGrid + withDefaultVxeGridOptions + useTableQuery`，查询表单拆为 `*-search.vue`，弹窗表单改为真实 `antdv-next Form` 包装的 `GisNativeForm`，已删除旧 `src/adapter` 兼容层；新前端 GIS 单测 22 个文件 165 个测试通过，GIS 路径过滤 typecheck 无输出，全量 typecheck 仍受非 GIS 既有基线阻塞。
- 2026-06-25：修复 GIS 新前端查询栏样式与 `system` 页面不一致问题；Playwright 复现确认 `display: contents` 方案仍会让字段堆在第一列，最终改为 `GisNativeSearchForm` 按 `Card > Form > tableSeachClass > FormItem` 渲染，`GisNativeForm` 新增 `itemsOnly` 模式只供查询栏渲染 FormItem，14 个 `*-search.vue` 统一改为共享搜索组件薄包装，前端 GIS 目标测试 22 个文件 166 个测试通过。
- 2026-06-25：按用户确认修正 GIS 新前端新增/编辑弹窗表单为左右排版；`GisNativeForm` 保留 `layout` 支持，11 个 GIS 业务弹窗统一使用 `layout="horizontal"`、`:label-width="110"` 和 `grid-cols-1 gap-x-4 lg:grid-cols-2`，不恢复旧 adapter；Playwright 确认 GIS 企业弹窗已为 `ant-form-horizontal`，label 宽 110 且 control 与 label 同行，前端 GIS 目标测试 22 个文件 178 个测试通过。
- 2026-06-26：修复 GIS 企业编辑日期字段运行时报错；`GisNativeForm` 统一将后端日期字符串转为 dayjs 供 `antdv-next DatePicker` 使用，并在提交时格式化回字符串，前端 GIS 目标测试 24 个文件 182 个测试通过，GIS 路径过滤 typecheck 无输出。
- 2026-07-03：GIS 管网节点关系收口完成；`gis_pipeline_node` 移除 `pipeline_id`，节点不再保存所属管网，管网与节点关系只通过 `gis_pipeline.start_node_id/end_node_id` 指向 `gis_pipeline_node.node_code` 表达；节点前端移除所属管网查询、列表、详情和弹窗字段，地图关联改为按端点编号双向查询。
- 2026-07-03：GIS 管网端点查询和节点删除引用校验完成；管网列表和 `/gis/pipeline/info` 支持按起点/终点节点编码过滤，前端管网查询栏新增端点编码条件，节点删除前按 `node_code` 反查管网起终点引用并拒绝删除被引用节点。
- 2026-07-13：GIS 标注附件已重构为 `gis_attachment` 通用附件能力；九类 GIS 业务统一按业务编码使用 `String bizId` 关联，附件业务类型支持标注图片、企业附件、内部资料、对外文件和其他附件，上传审计改用 `createBy/createTime`，初始化 SQL 和存量升级 SQL 已同步；JDK 25 目标回归 5 个测试类、29 个测试通过，主代码编译和旧引用静态扫描通过。
- 2026-07-14：GIS 通用附件前端接入完成；新增通用附件 API、字典和可配置共享面板，标注详情固定使用 `markerCode + MARKER_IMAGE`，地图弹窗模拟页六类业务按 `config.codeField` 使用业务编码接入附件；前端 9 个聚焦测试文件 42 个测试通过，附件路径类型过滤、聚焦 ESLint 和旧协议生产代码扫描无输出。
- 2026-07-14：GIS 通用附件 URL 来源收口完成；`gis_attachment` 移除 `file_url/thumbnail_url` 并新增 `thumbnail_oss_id`，VO URL 只通过 `OSS_ID_TO_URL` 翻译派生，前端附件模型移除 URL/MIME 字段并新增按 OSS ID 查询 URL helper，附件列表移除 MIME 类型列且固定操作列；后端附件目标测试 9 个通过，前端附件聚焦测试 4 个通过，聚焦 ESLint 和 `git diff --check` 通过。
- 2026-07-14：修复管网地图详情节点名称不可点击并按用户反馈调整为嵌套弹窗；antdv-next Table 节点名称列由无效 `customRender` 改为 `render`，父页面新增独立 `NestedMapPopupDetailDrawer` 打开节点详情，主抽屉不关闭、不切换上下文；随后移除会造成实际遮挡的固定 `zIndex: 1100`，由 Drawer 按打开顺序管理层级。
- 2026-07-14：地图弹窗详情业务编码查询改造完成；`/gis/map/feature-detail` 支持 `bizType + bizCode` 且编码非空时优先，保留 `bizType + bizId` 兼容，九类编码解析继续走数据权限查询；模拟弹窗检索、收藏、最近打开、嵌套节点和关联管网首次详情统一使用业务编码，详情后的内部操作继续使用响应主键。JDK 25 后端 7 个测试类 69 个测试通过，前端 3 个测试文件 11 个测试通过，目录级 ESLint 通过，相关路径零新增类型错误。
- 2026-07-14：管网节点、管网、排口和河道上下游拓扑展示改为从原始业务表实时推导；`/gis/topology` 不再注入或读取 `gis_topology_edge`，管网/节点关系以 `gis_pipeline.start_node_id/end_node_id` 和 `gis_pipeline_node.node_code` 为事实来源，排口/河道只展示企业、河道、同河道排口等确定关系；前端详情弹窗和地图弹窗模拟页接入拓扑只读共享面板。后端 9 个目标测试类 90 个测试通过，前端 3 个测试文件 9 个测试通过，聚焦 ESLint 和相关路径类型过滤通过。
- 2026-07-15：GIS 三期实时监测与预警底座已完成 Task 1 表结构/枚举/菜单字典、Task 2 配置管理 CRUD 和 Task 3 监测数据统一写入；手工/模拟入口统一调用 `IGisMonitorDataWriteService`，写入原始数据、历史数据、正常最新值和设备最新采集时间，超范围数据保留历史但不覆盖最新值，预警计算入口暂由 Task 5 接续实现。JDK 25 后端 Task 3 目标测试 2 个测试类、5 个测试通过。
- 2026-07-15：GIS 三期监测数据写入评审修复完成；latest 不再被乱序旧数据回退，设备最新采集时间改为条件前进更新，latest 首条并发唯一键冲突后重查更新，历史/最新 Mapper 接入 `GisDeptDataPermissionMapper`，列表查询补齐 `enterpriseId` 和 `params.beginTime/endTime` 采集时间范围条件。
- 2026-07-15：GIS 三期实时监测与预警后端底座 Task 1-7 已全部完成并收口：表结构/枚举、设备接入配置、监测数据统一写入、设备状态日志、预警规则与处置闭环、视频通道与控制指令记录、监测汇总接口均已落地；最终 JDK 25 三期 9 个目标测试类 29 个测试通过，`ruoyi-gis` 主代码编译、`git diff --check` 和生产代码临时标记扫描通过。本轮仍不连接真实设备、视频平台、通知渠道或控制网关，后续协议适配器必须调用统一监测写入服务。
- 2026-07-15：GIS 三期前端后台管理方案 A 已在 `nanda-gis-web` 完成；新增三期字典接入、10 组 API 模块、三期共享 CRUD 后台页、设备接入配置、指标配置、采集任务、监测数据、预警规则、预警记录、视频通道、远程控制指令和后台式监测看板 9 个菜单页面。不建设大屏，不修改真实一张图或地图组件；三期契约测试 5 个通过，聚焦 ESLint 通过，三期路径 typecheck 过滤无诊断，旧 adapter/地图/大屏边界扫描无输出。
- 2026-07-15：GIS 三期 SQL 发布脚本补漏完成；`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql` 已补齐 `fe57bb49` 后新增控制器权限和三期 20 组字典全集，`script/sql/gis.sql` 同步按控制器实际权限码收口，`GisPhase3SqlPolicyTest` 增加全量 SQL 与 update SQL 的权限/字典同步契约。
- 2026-07-15：修复 GIS 管网和节点导入所属园区写入口径；管网、节点 Excel 导入不再直接使用当前登录部门 ID，而是通过 `GisParkDeptResolver` 从当前部门向上查找最近 `deptCategory=region` 部门作为 `deptId`，目标测试 `GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest` 共 18 个通过。
- 2026-07-15：修复 GIS 管网导入长度写入口径；管网 Excel 导入优先使用 `length`，仅当 `length` 为空时才按起点和终点节点经纬度计算距离并写入 `totalLength`，坐标缺失时保持为空。
- 2026-07-15：修复 GIS 管网导入长度补算非法坐标问题；按节点经纬度计算长度前校验经度 `[-180, 180]`、纬度 `[-90, 90]` 且为有限数，非法坐标不参与补算。
- 2026-07-15：修复 GIS 地图周边设施管网取点口径；管网没有中心点，`/gis/map/nearby` 在未传显式中心点且源要素为管网时改用起点和终点节点坐标作为两个锚点，候选设施按最近端点距离过滤、排序和展示；JDK 25 聚焦回归 4 个测试类、54 个测试通过。
- 2026-07-16：修复 GIS 管网运维记录删除和现场图片反写口径；新增 `DELETE /gis/pipeline/operation-record/{recordIds}` 逻辑删除接口与菜单权限，系统 OSS 增加 ext 批量合并更新能力，新增运维记录后反写现场图片 OSS `refId=recordId` 并写入 `gis_attachment(OPERATION_RECORD/SITE_IMAGE)`；前端现场图片上传阶段不再传 `refId`，后端 3 个目标测试类 17 个测试通过，前端 2 个聚焦测试文件 11 个测试通过。
- 2026-07-16：收口 GIS OSS ext 的 `bizType/source` 字段为枚举；后端公共枚举归属调整到 `common-core` 的 `OssExtBizTypeEnum/OssExtSourceEnum`，通用附件上传和运维记录图片反写均改用公共枚举，前端运维图片上传使用 TS enum，后端 4 个目标测试类 30 个测试通过，前端 1 个聚焦测试文件 9 个测试通过。
- 2026-07-16：GIS 模块边界治理完成，`ruoyi-gis` 移除对 `ruoyi-system` 的 Maven 依赖；表单锁、OSS、部门能力统一通过 `ruoyi-api` service 契约调用，并新增策略测试禁止 GIS 主代码直接引用 system 内部 service/domain 包。
- 2026-07-17：排口地图模拟详情弹窗增强完成并按用户口径收口；撤销新增 `/gis/map/outfall-dashboard/{outfallId}` 专用接口，将排口聚合字段补到 `/gis/map/feature-detail` 的 `OUTFALL` 详情 VO，前端排口详情分支从原详情接口读取统计字段，监测最新/历史、预警、现场图片和排口编辑/删除/导出操作继续复用既有接口。
- 2026-07-17：地图检索接口 `/gis/map/search` 条件下推优化完成；关键词、状态、企业、河道、设备健康和标注处理状态改为进入 MyBatis-Plus wrapper，监测设备企业过滤先查启用绑定得到设备 ID 后再 `IN` 查询，标注可见范围仍保留内存权限判断；后端目标测试 2 个测试类 53 个测试通过，`git diff --check` 无输出。
- 2026-07-17：标注地图模拟详情弹窗增强完成；现场图片复用通用附件 `MARKER + markerCode + MARKER_IMAGE` 倒序预览，处理记录改为弹窗新增和 `Timeline` 时间轴，关联信息改为周边设施卡片，后端 `/gis/map/nearby` 增加 `PIPELINE` 候选并按起终点节点最近距离计算，处理记录 VO 补 `processUserName` 翻译字段。后端 3 个目标测试类 59 个通过，前端地图弹窗模拟 3 个测试文件 18 个通过，路径 ESLint 和前后端 `git diff --check` 通过。
- 2026-07-20：修复地图模拟弹窗排水节点接入/接出管数量为空问题；后端 `/gis/map/feature-detail` 在 `PIPELINE_NODE` 详情 VO 中按节点编码返回 `inletCount/outletCount/nodeInletPipelines/nodeOutletPipelines`，企业、排口和节点详情派生字段均由业务方法通过 VO setter 显式写入，并从详情 VO 中移除 `summary`；前端移除节点专用 relations 与管网详情反查推导，当前详情展示统一消费 `detail` 字段。
- 2026-07-20：地图弹窗检索项 summary 收口完成；`GisMapSearchItemVo` 移除 `summary`，地图项只保留定位和检索元信息，新增 `detail` 对象承载企业、排口、应急池、河道、水利设施、管网、节点、设备、标注等业务 VO，`GisMapFavoriteVo` 继承同一地图项结构；搜索、关联、周边和收藏转换改为直接 `item.setDetail(业务VO)`，周边管网距离计算从 `detail` 中的 `GisPipelineVo.startNode/endNode` 读取坐标，前端地图弹窗模拟模型与展示不再声明或读取 `record.summary` 和顶层业务字段。
- 2026-07-20：SCJ-RTU01 真实设备 HTTP JSON 接入完成；新增免登录固定 `POST /data/upload` 控制器、协议解析服务、`ST` 到 `gis_monitor_device.device_code` 设备匹配、`gis_device_metric_config.source_field` 指标映射，并逐项调用 `IGisMonitorDataWriteService.write(...)` 进入三期统一监测写入链路。ACK 返回普通 JSON，包含 `ST/TM/MARK/SERIAL` 且 `MARK=1`；未知设备、无指标配置、非法 JSON 和部分指标失败记录原始数据但不阻断设备 ACK。JDK 25 聚焦测试 3 个测试类、17 个测试通过，`ruoyi-gis` 主代码编译和 `git diff --check` 通过。
- 2026-07-21：GIS 标注处理记录循环依赖已收口；`GisMarkerProcessRecordServiceImpl` 不再注入 `IGisMarkerService`，标注访问校验、处理前状态填充、处理记录保存后的标注状态同步统一迁入 `GisMarkerServiceImpl`，处理记录 Controller 新增/查询入口改走标注服务聚合方法。标注相关 4 个测试类 27 个测试通过，静态扫描确认无旧反向依赖。
- 2026-07-21：SCJ-RTU01 HTTP 真实联调修正完成；一次上报报文只插入一条 `gis_device_raw_data`，`FLOW`、`PH` 等多指标 history/latest 复用同一个 `raw_data_id`，部分失败时更新同一条 raw 为 `PARTIAL_SUCCESS`。设备免登录 `@SaIgnore` 链路写 latest 改用无登录用户数据权限的 Mapper 专用更新入口，避免数据权限上下文阻断设备数据入库；本机临时 `18080` 实例联调 ACK 和 MySQL 落库验证通过，JDK 25 目标测试 3 个测试类、18 个测试通过。
- 2026-07-21：HTTP 多品牌设备接入兼容完成；`/data/upload` 保持唯一入口，Controller 改依赖 `IGisHttpDeviceUploadService` 门面，内部通过 `IGisHttpDeviceUploadAdapter` 分发。经设备文档口径修正，通用 HTTP JSON adapter 只按顶层 `ST` 匹配设备、顶层 `TT` 解析采集时间，并通过 `source_field` 映射指标，所有数据继续进入统一监测写入服务；JDK 25 目标测试 5 个测试类、21 个测试通过。
- 2026-07-21：HTTP 设备上报已关联设备接入配置；新增 `GisHttpDeviceAccessConfigResolver`，SCJ-RTU01 adapter 使用 `SCJ_RTU01_HTTP`，通用 JSON adapter 使用 `HTTP_GENERIC_JSON`，保存 `gis_device_raw_data` 时写入启用配置的 `access_config_id`。全量 SQL 和三期增量 SQL 初始化两条配置，SQL 契约测试覆盖配置编号和统一 `/data/upload` 入口；JDK 25 目标测试 6 个测试类、27 个测试通过。
- 2026-07-21：SCJ-RTU01 不再保留专用 HTTP adapter；固定 `/data/upload` 入口改名为通用 HTTP 设备上传控制器，删除 `IGisScjRtu01UploadService` 与 `GisScjRtu01UploadServiceImpl`，SCJ 大写字段报文直接由 `GisGenericHttpJsonUploadAdapter` 按 `ST/TT/Q/PH` 和指标 `source_field` 映射处理。SQL 只保留 `HTTP_GENERIC_JSON` 接入配置，三期增量 SQL 按旧 SCJ 配置 ID 清理历史专用配置；JDK 25 目标测试 5 个测试类、22 个测试通过。
- 2026-07-21：GIS 三期设备上报异常记录增强完成；`GisHttpDeviceUploadServiceImpl` 对 JSON 解析失败、空内容、无 adapter 支持和 adapter 运行异常写入 `gis_device_raw_data` 失败记录且不阻断 ACK，新增只读 `/gis/device-raw-data` 后端接口和 `nanda-gis-web` 设备上报记录页面。
- 2026-07-21：GIS 三期多品牌指标作用域映射完成；`gis_device_metric_config` 增加可选 `device_id/access_config_id/device_brand/device_model` 作用域，`GisGenericHttpJsonUploadAdapter` 按设备专属、接入配置、品牌、型号和设备类型默认选择最具体 `source_field` 映射，并把命中的 `metric_config_id` 传入统一写入服务；前端设备指标配置页面已暴露作用域字段。
- 2026-07-21：GIS 三期 HTTP 指标来源字段路径映射完成；`source_field` 保持为设备原始字段或 JSON 点路径，`metric_code` 保持为系统统一标准指标编码，`GisHttpDeviceUploadContext` 支持大小写兼容的扁平字段和点路径读取，例如 `DATA.A -> VT`；门面服务模拟测试已覆盖 A 设备扁平 `VT`、B 设备嵌套 `data.a` 和水质仪 `ST=0032006009` 的 `Q/PH` 上报，前端设备指标配置页文案调整为“来源字段/路径”。
- 2026-07-21：GIS 三期多品牌 HTTP JSON 真实库联调完成；真实开发库写入 `品牌A-模拟设备/GIS-SIM-A-001`、`品牌B-模拟设备/GIS-SIM-B-001`、`品牌C-模拟设备/GIS-SIM-C-001`，三台设备报文顶层设备编码和采集时间统一为 `ST/TT`，每台设备 17 条 `HTTP_GENERIC_JSON` 指标配置。A 使用扁平字段，B/C 使用嵌套点路径字段，经真实 `POST /data/upload` 后三台设备各落 `raw=1/history=17/latest=17`，raw 状态均为 `SUCCESS`。
- 2026-07-21：监测设备新增/修改表单内绑定能力完成；“安装位置”收口为当前启用设备绑定，后端 BO 接收可选 `bindTargetType/bindTargetId`，不传不影响已有绑定，成对传入时同步当前启用绑定，查询响应返回当前绑定供前端回显。前端监测设备表单改为目标类型 + 绑定对象选择器且不必填，列表和详情展示绑定对象名称；原 `installLocation/install_location` 已从前后端模型和 SQL 移除。后端 3 个目标测试类 14 个测试通过，前端聚焦测试 3 个通过。
- 2026-07-21：监测数据最新/历史列表关联对象展示调整完成；后端 `GisMonitorDataLatestVo/GisMonitorDataHistoryVo` 增加 `device` 设备对象和 `enterprise` 企业对象，查询时按 `deviceId/enterpriseId` 批量回填 `GisMonitorDeviceVo/GisEnterpriseVo`；前端列表从设备 ID、企业 ID 改为展示 `device.deviceCode`、`device.deviceName` 和 `enterprise.enterpriseName`。后端聚焦测试 4 个通过，前端聚焦测试 2 个通过。
- 2026-07-21：三期后台关联名称展示和上报记录详情入口完成；设备指标配置 VO 回填 `device/accessConfig`，原始上报记录 VO 回填 `accessConfig`，列表和详情展示设备名称+编码、接入配置名称，不再裸显关键主键。监测数据列表新增操作列，存在 `rawDataId` 时可打开设备上报记录详情，原始内容使用 JSON 预览。后端 2 个目标测试类 7 个通过，前端 3 个聚焦测试文件 9 个通过；本轮触达路径 typecheck 过滤无诊断。
- 2026-07-21：设备指标配置新增/编辑表单交互调整完成；`accessConfigId` 改为 `GisRelationSelector` 选择接入配置，通用关联资源新增 `deviceAccessConfig` 并兼容无园区筛选资源。选择监测设备后自动从设备档案带出 `deviceType/deviceBrand/deviceModel`，设备已选中时锁定这三个字段，清空设备后恢复可编辑。前端 2 个聚焦测试文件 5 个通过，触达路径 typecheck 过滤无诊断。
- 2026-07-21：设备监控接口完成；新增 `/gis/monitor-device/monitor/list`、`/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history`，支持实时监控设备分页、设备维度最新指标和历史趋势分页时间过滤，权限复用已有设备列表和监测数据权限。后端目标测试覆盖 Controller 路由权限、设备维度实时数据、历史数据指标和时间范围过滤。
- 2026-07-21：监测历史数据重复上报直接入库完成；`GisMonitorDataWriteServiceImpl` 不再查询和拦截重复历史数据，`gis_monitor_data_history` 移除同设备同指标同采集时间同来源唯一键，新增 `2026-07-21-gis-monitor-history-no-dedup.sql` 供已有库删除旧索引。后端目标测试 2 个测试类 14 个通过。
- 2026-07-22：GIS 三期预警规则收口为只按标准指标编码匹配；规则模型下线对象类型、对象 ID 和设备类型，前端指标编码通过设备指标配置弹窗选择，真实上报触发预警时由设备启用绑定补齐业务对象和企业归属。
- 2026-07-22：设备维度最新指标接口修复完成；`/gis/monitor-data/device/{deviceId}/latest` 改为按设备配置的启用指标返回完整列表，同一指标编码优先使用设备 ID 专属配置，其次使用品牌+型号配置，最后使用设备类型默认配置；缺采集数据的指标返回空值占位，普通 latest 列表和历史接口不改变。后端 `GisMonitorDataQueryServiceImplTest` 8 个通过。
- 2026-07-22：设备在线离线 Spring 定时刷新完成；`ruoyi-gis` 新增独立 Spring Scheduling 配置和 `GisDeviceHealthStatusScheduler`，默认每 30 秒调用 `IGisMonitorDeviceService.refreshAllHealthStatus()`，设备超过 60 秒无 `lastCollectTime` 或无采集时间刷新为 `OFFLINE`，最近 60 秒内刷新为 `ONLINE`，状态未变化不重复写日志。
- 2026-07-22：GIS 三期预警规则统一范围完成；`ruleScope=METRIC_DATA` 规则按标准指标编码触发，`ruleScope=DEVICE_STATUS` 规则按设备状态触发，设备离线持续分钟和预警内容模板均由规则配置决定。
- 2026-07-23：设备离线判定阈值曾从 60 秒调整为 20 分钟，随后提交 `60cf694ac` 将生产阈值调整为 60 分钟；默认 30 秒扫描频率保持不变，现行测试边界已在 2026-07-24 对齐为 59 分钟仍在线、61 分钟离线。
- 2026-07-23：预警记录批量处置与模板变量修复完成；新增统一 `POST /gis/warning-record/batch-process`，前端预警记录页勾选多条后弹窗选择接收、处置、关闭或误报并一次提交批量 ID；监测写入触发预警评估前补齐 `device/enterprise/targetName/targetCode`，避免 `{deviceName}` 等模板变量为空。
- 2026-07-23：`/system/user/deptTree` 增加 GIS 专用权限码 `gis:dept:tree`；接口与原 `system:user:list` 按 OR 校验，GIS 角色可单独授权园区树查询能力，`script/sql/gis.sql` 和增量 SQL 已同步初始化隐藏按钮权限。
- 2026-07-23：旧地图图层配置 CRUD 下线；删除 `GisMapLayerConfigController` 及其 Service/Mapper/Entity/BO/VO，`GisMapController` 最终只保留 `/gis/map/search`、`/gis/map/feature-detail`、`/gis/map/relations`、`/gis/map/nearby` 四个要素检索和地图模拟弹窗相关查询接口。`gis_user_layer_preference` 保留并由图层发布业务维护；`gis_map_favorite`、`GisMapFavorite*`、地图收藏和图层收藏入口全链路删除，不再保留 `gis:map:favorite` 或 `gis:layer:favorite`。后台“地图弹窗模拟”菜单 `gisControl/map-popup-simulator/index` 必须保留，权限复用 `gis:map:query`。
- 2026-07-23：监测数据设备维度接口支持时间粒度参数；`/gis/monitor-data/device/{deviceId}/latest` 和 `/history` 新增可选 `type=MINUTE/HOUR/DAY`，分钟值保持旧行为，小时值和日均值由历史表按小时/日期数据库侧平均聚合。latest 聚合仍按设备启用指标配置补齐空值占位，history 聚合保留分页和 `metricCode/beginTime/endTime` 过滤。
- 2026-07-23：GIS 后端缓存优化完成；接入配置、指标配置、预警规则、已发布基础图层使用可失效 Spring Cache，看板稳定统计和地图周边候选池使用短 TTL。缓存注解均放在 `service.cache` 专用 Bean 的 public 方法上，图层偏好合并前复制基础 VO，周边候选 key 包含 `userId/includeDisabled/normalizedBizTypes`，`search/feature-detail/relations` 和普通 CRUD 分页不加缓存。
- 2026-07-24：修复 GIS 列表型 Spring Cache 命中 Redis 后 Jackson 反序列化失败；新增 `GisCacheListValue<T>` 包装所有列表型缓存值，看板、指标配置、预警规则、图层基础列表和地图周边候选池缓存名升级为 v2，避免读取旧的根数组缓存格式。
- 2026-07-24：监测数据设备维度 `HOUR/DAY` 聚合从复杂手写 SQL 改为 Service 代码实现；`GisMonitorDataHistoryMapper` 删除两个 `@Select` 聚合方法，普通 `selectVoList` 继续保留部门数据权限，`GisMonitorDataTimeAggregationSupport` 负责数值过滤、小时/日期分桶、平均值、排序、分页和 latest 最近周期选择。
- 2026-07-24：监测数据设备维度 latest 的 `HOUR/DAY` 聚合完成最近桶优化；实时 latest 不再读取设备全部历史，也不再从历史表定位最新记录，而是按启用指标从最新监测表读取快照，再只查询该小时/日期桶范围内历史数据做 Java 平均。
- 2026-07-24：修复监测设备编辑安装位置的绑定更新语义；当前启用绑定按 `bind_time/bind_id` 倒序确定，目标变化时保留原 `bindId` 并直接更新目标类型、目标 ID、启用状态和绑定时间，不再停用原记录后新增；无当前绑定时仍新增。绑定范围目标测试 26 个通过，17 个 Reactor 模块主代码编译通过。
- 2026-07-24：监测设备离线阈值测试已与生产代码的 60 分钟口径对齐；边界用例改为 59 分钟仍在线、61 分钟离线，`GisMonitorDeviceServiceImplTest` 与 `GisDeviceBindServiceImplTest` 共 27 个测试通过。
- 2026-08-17：HJ 212-2017 TCP 接入完成；使用 `gis.hj212.*` 配置控制 Netty 监听，支持 `CN=2011/2051/2061/2031` 四类上报、长度拆帧、CRC、MN/PW 认证、污染物 `source_field` 映射、一帧一条 raw 和统一监测写入。Task 1-6 提交已落地，JDK 25 聚焦回归 90 个测试通过。
- 2026-08-17：HJ212 独立设备模拟器完成；测试源码提供可直接运行的 `main`，默认连接 `127.0.0.1:9021`，每 5 秒持续上报两项实时指标，支持连接和设备参数覆盖，读取 `CN=9014/QnRtn` 应答并脱敏输出密码。HJ212 组合回归 34 个测试通过。
- 2026-08-17：HJ212 未配置污染物编码状态口径完成调整；未匹配 `source_field` 的污染物只记录平台配置提示，raw 保持 `SUCCESS` 且应答继续为 `QnRtn=1`，已配置指标真实写入异常仍按 `PARTIAL_SUCCESS/FAILED` 处理。JDK 25 业务测试 16 个、HJ212 非模拟器聚焦回归 61 个通过。
- 2026-08-18：HJ212 CRC16 已按厂商文档修正；每字节先执行 `(crc >>> 8) ^ byte`，再进行 8 轮低位右移和 `0xA001` 异或。厂商示例 CRC 为 `3480`，现场 277 字节数据段 CRC 为 `8EC1`，HJ212 非模拟器 7 个测试类 62 个测试通过。

- 2026-08-18：完成 `2be84fe3` 数据库模型误删纠正；经 171 `nanda_gis` 实库核对，恢复管线/排水节点 `region_name` 字段链路和图层 `opacity decimal(5,2)` 对应的 `BigDecimal` 类型，并同步 `gis.sql` 与数据库契约测试。
- 2026-08-19：新增独立 GIS 设备类型 `MICRO_WATER_QUALITY=微水质仪`；同步 `GisDeviceTypeEnum`、设备类型 JavaDoc、全量/增量字典 SQL 和设备/SQL 契约测试，JDK 25 目标测试 32 个通过，主代码编译通过。
- 2026-08-24：接入配置关联响应精简完成；监测设备和设备上报记录 VO 保留 `accessConfigId` 并新增 `accessConfigName`，移除完整 `accessConfig` 嵌套对象，前端模型和展示同步改读名称字段。后端全量 657 个测试、19 个 Reactor 模块主代码编译通过，前端聚焦 16 个测试和修改路径 ESLint 通过；前端全量单测 350 个中 348 个通过，仍有既有全局搜索/地图弹窗模拟器 2 个失败，全量 typecheck 仍受既有地图/大屏/工作流错误阻塞。
- 2026-08-24：设备上报记录设备响应完成精简；`GisDeviceRawDataVo.device` 复用监测数据的 `GisMonitorDeviceBriefVo`，只保留设备 ID、编码、名称、类型、健康状态和最新采集时间，前端模型同步复用 `GisMonitorDeviceBriefVO`，页面现有设备编码和名称展示不变。后端全量 657 个测试、19 个 Reactor 模块编译通过，前端 schema 5 个测试和修改路径 ESLint 通过。

## 已知问题

- 2026-08-26：`phase3-crud-page.vue`、`phase3/shared/types.ts`、`_shared/native-search-form.vue` 已删除，后续不要恢复；新建 GIS 页面直接内联原生列表/弹窗逻辑，新建搜索模块直接维护本地 `*-search.vue`。迁移契约测试的残留扫描会读取 `views/gisControl` 生产源码，任何重新引入共享 CRUD/搜索组件的代码都会使契约测试变红；契约扫描已排除 `__tests__` 目录避免自引用。全量前端 typecheck 与 `pnpm test:unit` 仍有既有地图/大屏/workflow 基线错误（含 enterprise `max-h-[300px]` 与 map-popup `params: { bizCode, bizType, bizId }` 两处聚焦用例），三期验收以“改动路径过滤无诊断 + 聚焦 Vitest 通过”为准。
- 2026-08-26：排口上游排水户拓扑分析本功能未新增已知问题；已验证 ID/编号解析、BFS 分叉与环路、启用状态过滤、三类排水户筛选去重、脏关联跳过和空结果返回边界，Mapper 批量方法沿用三个 GIS 业务 Mapper 的部门数据权限。
- 2026-08-25：新增或修改 `ruoyi-common` 公共模块（例如 `ruoyi-common-mqtt` 新增类）后，只用 `mvn -pl ruoyi-modules/ruoyi-gis ... test` 会从本地仓库解析旧版公共构件，导致新类“程序包不存在”编译失败；应先用 `-am` 跑 reactor，或先 `mvn -pl ruoyi-common/<模块> -am -Dmaven.test.skip=true install` 再跑 gis 测试。
- 2026-08-25：排口 `target_type` 已切换为独立字典 `gis_outfall_target_type`（河道/公建/小区/企业）。部署时必须先执行 `script/sql/update/2026-08-25-gis-outfall-target-type.sql`，把存量 `ENTERPRISE` 归并为 `COMPANY`；否则旧编码记录在列表、地图关系、拓扑和删除保护中会按新枚举校验不通过或归属漏查。

- `gis_device_bind` 是设备与业务对象的关系表，不包含 `dept_id`，设备绑定查询和更新不得继承 `GisDeptDataPermissionMapper` 或声明 `dept_id` 数据权限。设备列表的园区可见范围由 `GisMonitorDeviceMapper` 主查询先行过滤，之后仅补全绑定关系。

- 2026-08-24：动作编码唯一索引对已有重复数据采用 fail-fast 迁移策略；执行 `2026-08-24-gis-control-command-unique.sql` 前需先清理存量重复 `action_code`，脚本不会自动删除或合并动作配置。

- 控制请求模板当前由 `FBOX_JSON` MQTT 控制适配器支持 `{deviceCode}`、`{uuid}`、`{timestamp}`；HTTP/HJ212 控制适配器尚未实现，后续接入时需要复用同一模板变量语义，不能各自定义不兼容占位符。
- 历史查询 Mapper XML 已通过 MyBatis 解析、动态 `BoundSql`、聚焦和全量单测；真实 TDengine 已确认默认 `LocalDateTimeTypeHandler` 不兼容，现已改为 `getTimestamp` 局部处理器，但仍需在部署环境复测分页、interval 聚合和排行 SQL，并验证 `cast(... as varchar)`、`partition by ... interval(...)` 和 Java `LocalDateTime` 参数绑定的实际兼容性。
- `ruoyi-common-tdengine` 默认以 `ts` 生成时间列，GIS 既有超级表使用 `collect_time`；GIS Taos 实体必须覆写建表和值列 SQL 并同步 `collectTime` 与基类 `ts`，不能直接采用公共默认 DDL。公共批量实现以严格大于批次数量触发拆批，GIS 当前传入 `999` 保证单条 SQL 不超过 1000 行；禁止为此修改公共模块。
- TDengine 原生批量写入不能直接复用 MySQL 占位符批处理思路；当前参考 `uav-cloud` 生成完整 `INSERT ... USING ... TAGS ... VALUES` SQL，因此任何新增 stable 字段都必须同步更新 Taos 实体、SQL列顺序和值序列化，并保证字符串单引号转义、时间毫秒格式和空值 `NULL` 语义一致。
- MQTT Task 3 只负责 Topic 路由和厂商报文到统一模型的转换；数据库规则热加载、共享订阅消费、原始消息日志和 `IGisMonitorDataWriteService` 调用属于 Task 4，不能在适配器内直接写业务表。通用 JSON 当前兼容 `messageId/id` 与 `collectTime/ts`，其他厂商字段别名应通过独立适配器或后续明确配置扩展，不能无限堆叠硬编码别名。
- MQTT message_log 与 `gis_device_raw_data` 是两层审计，但处理结果必须一致：解析前失败也要写失败 raw，业务写入失败必须回写已插入 raw；重复消息仍只由 `(device_id, message_id)` 幂等键拦截，不能重复生成设备上报记录。
- FBOX 设备表和指标配置使用的品牌/型号编码必须先在 `gis_device_brand/gis_device_model` 字典中初始化；新增现场设备时要同时更新全量 `gis.sql`、对应增量 SQL 和字典契约测试。
- `sys_dict_data` 不含 `status` 字段；字典 upsert 只能按真实表结构更新 `is_default` 等字段，不能照搬 `gis_*` 业务表的状态更新片段。
- GIS 新增设备类型必须同时更新枚举、全量 `gis.sql` 和存量升级 SQL；只改其中一条路径会造成设备校验与字典下拉不一致，增量脚本应按 `dict_type + dict_value` 幂等判重。
- `script/sql/gis.sql` 曾落后于 171 `nanda_gis` 真实结构；涉及字段删除、类型迁移或 ORM 映射调整时，必须先通过 `information_schema` 或 `SHOW CREATE TABLE` 核对目标环境，不能只依据初始化脚本判断。

- 早期 GIS 指定测试曾因 `testCompile` 阶段编译全部测试源码被无关测试阻断；2026-06-21 已修复已知抽象类实例化、SQL 路径和 MyBatis-Plus lambda cache 测试环境问题。后续指定测试仍需以最新 Maven 输出为准，不能沿用历史阻塞结论。
- MapStruct Plus 编译会写入用户目录 `~/.msp/incrementMark`，沙箱内运行 Maven 可能因权限失败；GIS 编译验证需要使用已批准的 JDK 环境命令在沙箱外执行。
- 2026-07-13：本机 Maven 仓库曾只有 `imagen-core:0.9.0`、`utilities:0.9.0`、`jgridshift-core:1.3` 的 JAR 而缺少对应 POM，Reactor 仍会按依赖描述符缺失处理并阻塞测试；已使用 `mvn install:install-file -DgeneratePom=true` 补齐本地元数据。其他环境若复现，应先检查 JAR 与 POM 是否同时存在，再按依赖来源补齐，不能仅凭 JAR 文件判断依赖可用。
- 2026-07-14：只用 `mvn -pl ruoyi-modules/ruoyi-gis` 跑 GIS 测试时可能解析到本地仓库旧版 `ruoyi-system`，导致当前源码已有的方法签名在编译时被误报不存在；涉及当前 reactor 依赖源码的 GIS 测试应使用 `-am`，并在指定单测试类时加 `-Dsurefire.failIfNoSpecifiedTests=false`。
- 2026-07-23：当前环境使用 `-am` 跑 GIS test phase 时会先拉起部分 common 子模块并在 Surefire 侧报 `groups/excludedGroups require TestNG, JUnit48+ or JUnit 5`；本轮 GIS 缓存优化目标测试使用不带 `-am` 的 `mvn -pl ruoyi-modules/ruoyi-gis ... test`，主代码编译仍可按需要使用 `-am -DskipTests compile`。
- 2026-07-24：GIS Spring Cache 使用当前 Redisson/Jackson3 `Object.class` codec 时，缓存 value 根节点不能直接是 `List`；否则 Redis 命中反序列化会报 `Unexpected token START_ARRAY, expected VALUE_STRING`。列表型缓存必须包进普通 Serializable 对象，例如 `GisCacheListValue<T>`，并在变更格式时升级缓存名版本或清理旧 key。
- 2026-07-24：监测数据设备维度 `HOUR/DAY` 时间粒度聚合不要再退回复杂手写 SQL；优先通过 `GisDeptDataPermissionMapper.selectVoList` 获取历史记录，再在 Service/Support 代码里完成数值过滤、分桶、平均、分页和 latest 最近周期选择。测试应断言聚合结果，不要只断言调用某个聚合 Mapper 方法。
- 2026-07-24：实时 latest 与 history 趋势的聚合查询不能混用同一取数范围；latest 只需要最近小时/日期桶，应先查询最新监测表定位最新数值型采集记录，再查历史表桶内数据，避免高频实时接口加载设备全量历史。history 趋势若不传时间范围仍可能扫描较多历史，后续优化应单独设计默认窗口或聚合表。
- 2026-07-24：监测设备表单编辑安装位置的能力已于 2026-08-31（GIS-CHANGE-0184）整体移除，设备新增/修改不再触达 `gis_device_bind`。设备健康状态测试必须同步生产代码的 60 分钟离线阈值，边界使用 59 分钟仍在线、61 分钟离线，不能继续沿用旧 20 分钟断言。
- HJ 212 当前只支持 `CN=2011/2051/2061/2031` 四类上报数据，平台主动反控未实现；CRC 已按当前厂商文档算法确认，其他厂商的 CRC 变体、`Flag` 兼容性、断线重连与现场设备行为仍需联调确认。启用前必须配置 TCP 防火墙/安全组和必要的四层转发，并确认设备 `MN`、协议类型、污染物 `source_field` 映射及可选密码 JSON。
- HJ212 raw 为 `SUCCESS` 时 `error_message` 可能包含“未配置污染物编码”平台配置提示；查询和展示层不能仅凭 `error_message` 非空将其判定为设备上报失败，应以 `parse_status` 为准。
- HJ212 模拟器已有提交将默认密码调整为 `123456789`，但 `GisHj212DeviceSimulatorTest.usesLocalDevelopmentDefaults` 仍断言空密码；包含模拟器的聚焦回归当前会因此出现 1 个既有失败，修正该默认值契约需单独确认。
- GIS Maven 聚焦测试必须显式使用 `-Dmaven.test.skip=false`；根 POM 默认 `maven.test.skip=true`，仅传 `-DskipTests=false` 仍可能得到 `BUILD SUCCESS` 但实际显示 `Tests are skipped`。
- 2026-07-16：管网运维记录现场图片上传阶段没有记录主键，前端不得预填 `ossExt.refId`；新增记录后必须由后端在同一业务事务中反写 OSS ext 并建立 `gis_attachment` 关联。后续类似“先上传文件、后创建业务”的 GIS 子资源，应优先复用系统 OSS ext 更新能力，避免前端猜测临时业务 ID。
- 2026-07-16：GIS 写入 OSS ext 的固定协议字段不能在服务层或前端上传体里直接写裸字符串；`bizType=gis_attachment`、`source=gis` 属于系统公共 OSS 服务协议，应分别走 `common-core` 的 `OssExtBizTypeEnum`、`OssExtSourceEnum` 或前端同名 TS enum，测试需扫描关键服务源码防止回退。
- 2026-07-16：GIS 后端如需复用 system 能力，必须先补 `ruoyi-api` 窄接口和 DTO，再由 `ruoyi-system` 实现；不得在 `ruoyi-gis` 中新增 `org.dromara.system.service`、`org.dromara.system.domain` 或 `ruoyi-system` Maven 依赖。
- 2026-07-17：预警记录按目标对象查询时，前端传 `targetType/targetId` 只是契约一半，后端 `GisWarningRecordServiceImpl` wrapper 必须显式过滤这两个字段；否则排口弹窗会混入其他目标对象预警。
- 预警规则只按标准 `metricCode` 匹配；后续如需按设备品牌、型号、具体设备或业务对象配置差异化阈值，需要重新设计规则作用域，不能把已下线的 `targetType/targetId/deviceType` 临时加回规则表。
- 设备离线、故障等设备本身预警不能伪造成指标规则；必须通过 `DEVICE_STATUS` 规则范围评估，指标规则仍只按 `METRIC_DATA + metricCode` 匹配。
- 2026-07-17：GIS 轻量服务测试新增监测最新、监测历史、预警记录、设备绑定等 wrapper 参与实体时，需要同步 `GisTestMyBatisPlusUtils.initTableInfo(...)` 初始化表信息，不能把 lambda cache 问题误判为业务查询失败。
- 2026-07-17：地图弹窗单对象详情缺展示字段时，应优先扩展 `/gis/map/feature-detail` 对应 `bizType` 的 detail VO；不要默认新增同对象聚合详情接口，否则会造成接口职责重复和前端首开时序问题。
- 2026-07-20：地图弹窗排水节点的接入/接出管数量和列表必须由 `/gis/map/feature-detail` 返回到 `detail` VO；接入管定义为 `gis_pipeline.end_node_id == 当前节点编码`，接出管定义为 `gis_pipeline.start_node_id == 当前节点编码`。地图详情派生字段应通过业务 VO setter 显式写入，不再通过 `Map<String, Object>` 和反射合并；前端不得为了弹窗基础字段再从 `/gis/map/relations` 和管网详情反查推导。
- 2026-07-17：`/gis/map/search` wrapper 下推后，服务单测中的 mock mapper 不会执行 SQL 条件；行为测试应让 mapper 返回已按 wrapper 过滤后的候选，另用 `ArgumentCaptor<LambdaQueryWrapper<...>>` 断言条件下推，避免把 mock 边界误判成业务回归。
- 2026-07-17：标注地图弹窗的“关联设施”不是直接关系页签，而是围绕标注点展示周边要素；前端应消费 `/gis/map/nearby` 并按卡片展示，后端 nearby 的管网候选按端点最近距离处理，不能把标注页签退回普通 `/gis/map/relations` 直接关联。
- GIS 通用附件的同一种 `bizType` 必须固定使用同一种业务标识策略；当前九类对象统一保存业务编码。存量标注附件升级前必须确认关联标注存在且 `marker_code` 非空，升级脚本会使用 `SIGNAL SQLSTATE '45000'` 主动终止异常迁移，不能绕过检查直接把标注主键转成字符串。
- GIS 通用附件业务表不得持久化 OSS 访问 URL；附件原文件 URL 和缩略图 URL 只能通过 `ossId/thumbnailOssId` 的 `OSS_ID_TO_URL` 翻译派生，或前端调用 `/resource/oss/listByIds` 查询。前端附件列表不得恢复 MIME 类型列，操作列保持右侧固定。
- GIS 地图详情的 `detail.bizId` 可能是数字业务主键，不能直接传给通用附件接口；地图弹窗必须通过 `config.codeField` 从业务详情记录读取业务编码，缺失时只允许回退地图摘要 `detail.code`，编码为空则停止附件请求。
- 真实地图和模拟弹窗首次详情查询必须使用 `bizType + bizCode`；只有详情成功返回后，收藏、关联、编辑、删除、导出等内部操作才可以继续使用响应中的 `bizId`。不要把图层业务编码猜测或转换为数据库主键，也不要让首次详情请求回退到摘要主键。
- antdv-next Table 的列自定义单元格必须使用 `render(value, record, index)`；旧版 Ant Design Vue 的 `customRender` 会被忽略并回退为 `dataIndex` 纯文本展示。涉及按钮、链接等交互列时，测试必须约束真实列 API，不能只检查点击处理方法或 emit 字符串存在。
- 同一个 Vben Drawer 已打开时再次调用 `setData(...).open()` 不会触发 `onOpenChange`，因为 `DrawerApi` 只在 `isOpen` 状态变化时回调。需要保留父详情并打开子详情时，应创建独立 Drawer 实例，且不要在当前地图弹窗场景手工指定固定 `zIndex`；只有产品明确要求覆盖当前详情时，才在原抽屉内更新上下文并显式重新加载。
- JDK25 下 Mockito 5 inline mock maker 运行时自附加可能失败；`ruoyi-gis` 模块 Surefire 已显式配置 Mockito javaagent。若后续升级 Spring Boot/Mockito，需要同步核对 `ruoyi-modules/ruoyi-gis/pom.xml` 中的 `mockito.version` 与实际测试依赖版本。
- 最小化 Spring 单元测试上下文中，`MapstructUtils` 静态持有的 `Converter` 可能无法通过 `SpringConverterFactory` 泛型查找到生成 Mapper；GIS 服务单测已新增 `GisTestConverterFactory` 显式注册 BO 到 Entity 转换器。
- `GisEnterpriseServiceImpl` 注入排口、应急池、归档资料、空间要素多个依赖时，曾出现 Lombok `@RequiredArgsConstructor` 生成构造器字节码签名缺包名的问题；该类已改为显式构造器，后续类似类如遇测试编译找不到依赖类，需优先检查 `javap -s` 构造器描述符。
- GIS 一期第 5 步已落地同步日志闭环，但仍暂不实现导入错误清单 Excel 文件生成/下载、预校验后确认导入、导入任务异步化和导出文件持久化到 OSS；这些需要后续增强时单独设计。
- `nanda-gis-web` 当前 `pnpm -F @vben/web-antd run typecheck` 会先被 `tsconfig.json` 的 `baseUrl` TS5101 废弃项阻塞；加 `--ignoreDeprecations 6.0` 后仍存在 map_3d、tree-select-panel、workflow、演示目录、common-ui code-mirror 等既有基线类型错误。本轮操作列/详情修复复现同一基线，GIS 前端验收需同时运行 GIS 相关单测和必要的路径核对。
- GIS 的设计变更和验收口径调整不能只写在聊天或临时 commit 说明里，必须同步维护 `docs/superpowers/GIS-DESIGN-CHANGES.md`；各阶段任务状态、待确认事项和验收记录再同步维护对应 `docs/superpowers/gis-phase-期数/README.md`。
- GIS 后端控制器新增或调整 `@SaCheckPermission` 后，必须同步回查 `script/sql/gis.sql`、对应 `script/sql/update/*.sql` 和控制器/SQL 契约测试；三期监测数据曾在新增 `gis:monitor-data:simulate` 时漏补 SQL 按钮权限。
- GIS 三期后续新增或调整字典时，必须同时同步 `script/sql/gis.sql` 和对应 update SQL 的 `sys_dict_type/sys_dict_data` 删除与初始化清单，并让 `GisPhase3SqlPolicyTest` 覆盖完整字典类型，不只抽样检查代表字典。
- GIS 三期监测数据 latest 表示同设备同指标的最新采集值，`NORMAL/EXCEEDED/ABNORMAL` 均应更新；乱序旧数据不能回退 latest 或设备 `lastCollectTime`。历史/最新监测数据 Mapper 必须继承 `GisDeptDataPermissionMapper` 并覆盖更新入口数据权限，列表查询需保留所属企业和采集时间范围过滤。
- 指标配置的 `historyEnabled` 使用 GIS 通用状态口径，`0=是`、`1=否`，空值按 `0` 处理；关闭历史只允许跳过 TDengine 写入，raw、latest、设备最新采集时间和预警评估必须继续执行，不得把该开关扩大为整条监测写入链路的开关。
- GIS 指标响应不得直接复用完整 `GisMonitorDeviceVo`；后台列表使用 `GisMonitorDeviceBriefVo` 展示设备关系，设备维度 latest/history 的指标项不返回 `device`，多设备和水利设施聚合只在外层保留一次设备对象，避免重复响应和接入配置等设备管理字段外泄。
- GIS 三期历史监测数据必须保留设备重复上报事实，不得再按 `(deviceId, metricCode, collectTime, sourceType)` 做服务层重复判断或数据库唯一约束；只有 `gis_monitor_data_latest` 继续保留同设备同指标唯一键来维护最新值快照。
- GIS 三期 SCJ-RTU01 真实 HTTP 设备接入已落地到 `/data/upload`；后续新增 HTTP、MQTT、WebSocket、Modbus、GB28181 或第三方视频平台适配器不得直接写散表，监测数据必须进入 `IGisMonitorDataWriteService`，视频和控制网关联调不得在无明确平台协议和授权前加入真实调用。
- SCJ-RTU01 或类似主动上报设备的协议 ACK 不能被业务写入异常阻断；除认证失败或明确安全风险外，未知设备、无指标配置、单指标失败等应记录 `gis_device_raw_data` 失败/部分成功状态，并尽量返回设备要求的 `ST/TM/MARK/SERIAL` 普通 JSON ACK。
- SCJ-RTU01 或类似 HTTP 主动上报设备一份报文包含多个指标时，应先保存一条 `gis_device_raw_data`，再让各指标 history/latest 共用同一个 `raw_data_id`；不要按指标重复插入 raw。设备 `@SaIgnore` 上报链路没有登录用户上下文，latest 已有记录更新不能走带部门数据权限的普通 `updateById`，应使用明确按主键更新的无登录权限专用入口。
- HTTP 主动上报设备继续统一走 `/data/upload`；字段扁平、设备编号和指标值能通过候选字段与 `source_field` 直接映射的设备统一走 `GisGenericHttpJsonUploadAdapter`，SCJ-RTU01 也属于该口径。只有嵌套 JSON、签名认证、批量数组或特殊 ACK 等通用 adapter 无法表达的协议差异，才新增专用 `IGisHttpDeviceUploadAdapter`，且不新增品牌专用公网 Controller。
- HTTP adapter 保存 `gis_device_raw_data` 时必须关联 `gis_device_access_config.config_id`；当前通用 HTTP JSON 统一使用 `HTTP_GENERIC_JSON`。新增专用 adapter 时才约定新的稳定 `config_code`，在全量 `script/sql/gis.sql` 和对应增量 SQL 中初始化配置，并补 `GisPhase3SqlPolicyTest` 契约，避免 raw 审计和后台接入配置断开。
- HTTP 上传门面层的早期异常也必须落 `gis_device_raw_data`，不能只打日志；包括 JSON 解析失败、空内容、无 adapter 支持和 adapter 未预期异常。此类失败通常无法识别 `device_id`，但仍应写 `protocol_type=HTTP`、`access_config_id=HTTP_GENERIC_JSON`、`parse_status=FAILED` 和具体 `error_message`，且 raw 落库失败不能影响设备 ACK。
- HTTP JSON 指标映射不能再只按 `deviceType + sourceField` 理解；不同品牌/型号或单设备字段冲突时，应在设备指标配置中维护 `deviceId/accessConfigId/deviceBrand/deviceModel` 作用域。adapter 选择映射后必须把 `metricConfigId` 传给 `IGisMonitorDataWriteService`，避免统一写入服务在同一 `deviceType + metricCode` 存在多条作用域配置时查错配置。
- HTTP JSON 指标映射必须区分 `sourceField` 和 `metricCode`：`sourceField` 是设备原始字段或 JSON 点路径，`metricCode` 是系统统一指标编码。字段扁平或对象嵌套时优先继续走 `GisGenericHttpJsonUploadAdapter`；只有数组型指标、签名认证、批量结构或特殊 ACK 等通用路径无法表达时，才设计新的 adapter 或表达式语法。
- 通用 HTTP JSON adapter 的设备编号字段固定为顶层 `ST`，采集时间字段固定为顶层 `TT`；新增品牌设备如果只是指标字段或嵌套结构不同，应优先维护 `source_field` 或点路径映射，不要扩展设备编码/时间候选字段，也不要新增品牌专用 Controller。真实联调统计 raw/history/latest 时不要在同一 SQL 中直接联三张一对多表计数，需用独立子查询或 `COUNT(DISTINCT ...)`，避免笛卡尔放大。
- 监测设备新增/修改不再处理绑定关系（2026-08-31 GIS-CHANGE-0184 收口）：`GisMonitorDeviceBo` 已删除 `bindTargetType/bindTargetId`，Service 无任何绑定写入逻辑；不要在设备新增/修改链路恢复“顺手绑定”能力，绑定/解绑只能走设备绑定管理（`/gis/device-bind` 状态接口）。设备查询响应用 `bindTargets` 列表（仅启用绑定）展示安装位置，解绑/停用仍走设备绑定状态接口，且启用时 `updateStatus` 会显式清空 `unbind_time`（`LambdaUpdateWrapper` set null，不能用 `updateById`）。
- GIS 三期全文件 `decimal(` 静态扫描会命中既有 `gis_layer_config.opacity` 字段，该字段不属于三期新增表；三期表级不使用 `decimal` 的约束由 `GisPhase3SqlPolicyTest` 按 13 张三期表块校验，除非单独做历史 SQL 类型治理，不要为三期收口修改该既有字段。
- GIS 计划文件步骤全部打勾不等于阶段台账已收口；完成或复核后必须同步检查 `docs/superpowers/gis-phase*/README.md` 是否仍存在提交占位、进行中等滞后状态。
- GIS 阶段 README 中“实现提交”列也会影响下一步任务判断；即使状态已经是“已完成”，如果实现提交仍写提交占位，也需要回查前后端实际 commit 并修正，避免后续误判为未交付任务。
- GIS 阶段 README 的“实现提交”列不要长期保留本轮提交占位；合并后应回填稳定 commit hash，尤其是跨前后端仓库任务，需要分别标明前端仓库和后端提交。
- GIS 菜单 SQL 当前只初始化 `sys_menu` 和 GIS 字典，不默认写入 `sys_role_menu`；目标环境执行脚本后仍需按实际业务角色在角色管理中分配 GIS 菜单权限。
- `GisSpatialFeatureService` 属于历史遗留，不纳入 GIS 一期；企业、河道、管网等一期主数据不要在保存链路中调用 `IGisSpatialFeatureService`，避免触发 MyBatis `Invalid bound statement`。
- 2026-06-21 已修正 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 抽象类/接口实例化、`GisMapPolicyTest` 相对路径、轻量 Service 测试 lambda cache 初始化问题；后续指定测试若仍失败，需要按实际错误重新定位，不能沿用旧限制作为验收结论。
- GIS 二期第 1 步和第 2 步后端目标测试已在 2026-06-21 使用 JDK25 复测通过；阶段台账中的历史受限记录已收口为复测结果。
- GIS 二期第 1 步前端过滤 typecheck 仍输出既有 `src/components/map/map_3d/data.tsx` 基线错误，但本轮新增/修改的 `src/views/gisControl` 与 `src/api/gis` 没有新增类型错误输出；不要声称前端全量 typecheck 已通过。
- GIS 二期第 2 步前端过滤 typecheck 仍输出既有 `src/components/map/map_3d/data.tsx` 基线错误；当前搜索面板已改用 `antdv-next` 和 `@antdv-next/icons`，不要再直接从 `ant-design-vue` 或 `@ant-design/icons-vue` 导入组件。
- GIS 二期前端地图代码已转人工处理；除非用户重新明确授权，不要再修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home` 或任何地图展示、图层、搜索定位、高亮相关前端文件。
- 旧 `gis_map_layer_config` 后端配置 CRUD 已于 2026-07-23 下线；后续不要恢复 `GisMapLayerConfigController`、`IGisMapLayerConfigService`、`GisMapLayerConfigServiceImpl`、`GisMapLayerConfigMapper`、`GisMapLayerConfig`、`GisMapLayerConfigBo`、`GisMapLayerConfigVo` 或 `gis_map_layer_config` 表。`GisMapController`、`IGisMapService` 和 `GisMapServiceImpl` 只保留 `/gis/map/search`、`/gis/map/feature-detail`、`/gis/map/relations`、`/gis/map/nearby`，权限保留 `gis:map:query`；后台“地图弹窗模拟”菜单 `gisControl/map-popup-simulator/index` 必须保留。不要恢复 `/gis/map/config`、`/gis/map/layers`、`/gis/map/layer-data`、`/gis/map/layer-preference`、`/gis/map/favorite/**` 或 `gis:map:favorite`。用户偏好继续接 `GisLayerController` 与 `gis_layer`；不要恢复 `gis_map_favorite`、`GisMapFavorite*`、`/gis/layer/favorite/**` 或 `gis:layer:favorite`。
- GIS 新前端仓库实际路径为 `nand-gis-web-new`；本轮只迁移后台 GIS 业务管理页和 API，不迁移 `src/views/gisControl/home` 或 `components/map`。新前端全量 `pnpm run typecheck` 当前仍失败在非 GIS 基线，包括 `components/tree`、`core/ui`、`layouts`、`dashboard`、`workflow`、`demo` 等，GIS 验收需继续使用 GIS 单测、GIS 路径过滤 typecheck、静态路径检查和 `git diff --check`。
- GIS 新前端后台页面迁移不能再使用 `src/adapter/form.ts`、`src/adapter/vxe-table.ts` 或任何 `useVbenForm/useVbenVxeGrid` 兼容层；必须参考 `src/views/system` 页面，列表页直接使用 `VxeGrid + withDefaultVxeGridOptions + useTableQuery`，查询表单拆成 `*-search.vue` 并通过 `defineExpose` 暴露 `getValues/resetFields`，新增/编辑弹窗使用真实 `antdv-next Form/FormItem` 或 GIS 原生 `GisNativeForm` 包装。
- GIS 新前端查询表单不能再依赖 `form-class="contents"` / `wrapper-class="contents"` 抹平嵌套表单层级；真实浏览器中该方案仍会让 `FormItem` 在嵌套 Form 内单列排列。共享 `native-search-form.vue` 已删除，查询栏必须在各模块本地 `*-search.vue` 中按 `Card > Form > div.table-search-grid > FormItem...` 原生渲染，使用 `SearchButtonGroup`、`tableSeachClass` 和本模块控件；不要恢复共享搜索表单抽象，也不要让 `GisNativeForm` 的 `itemsOnly` 承担查询栏渲染。
- GIS 新前端弹窗表单按用户最终确认使用左右排版；新增/编辑弹窗应传 `layout="horizontal"`、`:label-width="110"` 和 `wrapper-class="grid-cols-1 gap-x-4 lg:grid-cols-2"`。不要恢复旧 adapter，也不要把弹窗表单改回上下 label 的 `layout="vertical"`；查询栏由各模块本地 `*-search.vue` 维护，时间范围映射各自内联（默认 `params.beginTime/params.endTime`，看板顶层 `beginTime/endTime`，空范围删除原字段）。
- GIS 前端详情页已从编辑弹窗中拆出；后续新增业务页时不要再把 `view` 模式塞回 `*-modal.vue`，应直接新增独立 `*-detail-modal.vue` 并复用 `Descriptions` 详情风格。
- GIS 前端关联主数据字段不要继续使用 `InputNumber` 直接输入 ID；企业/河道选择和管网起终点节点选择应复用 `_shared/relation-selector.vue`，提交保留 ID 字段，业务需要对象信息时通过 `change` 或 `update:selectedRows` 获取完整行。
- GIS 节点管理新增/编辑弹窗应按 `nodeType` 控制字段展示；`PIPELINE_ENDPOINT` 是纯管网端点节点，只保留基础经纬度等字段，不能展示井深、管径、井室尺寸、井底高程、地面高程等井类业务字段。
- `GisRelationSelector` 单选/多选都应显示表格 checkbox，并通过 Modal 的“确定/取消”完成提交或放弃；单选通过 `getGisRelationSelectedKeys(false, ...)` 保证只保留一个勾选项。
- `GisRelationSelector` 默认不要点击输入框打开弹窗，除非显式传 `openOnInputClick: true`；清空交互应使用输入框内联 `x`，不要额外放一个“清空”按钮。
- `GisRelationSelector` 的已选清除入口不要依赖只读输入框的 `allowClear` 渲染；当前实现使用输入框内联 `x` 覆盖展示，点击清除时需要 `stopPropagation`，避免在 `openOnInputClick=true` 时同时打开弹窗。
- `antdv-next` 的 Table 行点击回调使用 `on-row`/`onRow` 属性，不使用旧 Ant Design Vue 常见的 `custom-row`；GIS 关联选择器点击行选择必须绑定 `:on-row="customRow"`。
- `GisRelationSelector` 弹窗状态列应使用 Table 的 `#bodyCell` 插槽渲染 Tag；GIS 通用状态 `0` 固定显示绿色“正常”，`1` 固定显示灰色“禁用”，不要依赖异步字典即时值或列 `customRender` 导致退回 `0/1`。
- `GisRelationSelector` 只展示状态列，不恢复状态下拉；资源查询构建器必须默认提交 `status=0`，选择器只展示启用业务数据，避免选择禁用对象建立新关联。
- GIS 查询栏如果使用 `GisRelationSelector` 多选，字段名不要继续沿用单值 `enterpriseId`、`riverId`；应提交 `enterpriseIds`、`riverIds` 数组参数，并在后端 BO/Service 中配套查询专用 List 字段和 `IN` 条件，否则前端多选会落到单值字段导致查询无效。
- GIS 通用启停状态列表应参考企业管理，在 `data.tsx` 的 `status` 列使用 `slots: { default: 'status' }` 并在页面里渲染 `ApiSwitch`；不要再把“启用/禁用”按钮放回操作列。设备绑定状态列也使用 `ApiSwitch`，但字段为 `bindStatus`，接口为 `/gis/device-bind/status`。
- GIS 业务列表操作列只保留详情、编辑、删除三类基础按钮；查看关联、绑定设备、查看绑定、变更日志等非基础动作应通过 `Dropdown` 的“更多”菜单承载。
- 设备绑定页面已不再保留解除绑定动作；后续不要恢复 `gis:device-bind:remove`、`deviceBindRemove`、批量解除按钮或行内解除菜单。绑定状态只能通过状态列 `ApiSwitch` 调用 `/gis/device-bind/status` 修改。
- GIS 后端关联对象响应补全只在顶层查询响应调用 `GisRelationResponseAssembler`；嵌套 VO 不递归补全内部关联，避免设备绑定 `target` 等动态对象把响应体无限展开。`MEASURE_POINT` 一期无对应 VO 时保持 `target=null`。
- GIS 地图周边设施查询当前只基于业务表点坐标计算球面距离，不引入 PostGIS、空间索引或线要素距离计算；河道、管网等线要素不作为周边结果。管网作为源要素且未传显式中心点时，使用关联起点和终点节点坐标作为两个查询锚点，候选点距离取最近端点距离；其他无点坐标线要素仍按缺少中心点处理。
- GIS 地图周边设施查询若同时传 `bizType + bizId` 和 `longitude/latitude`，应保持显式中心点优先；不要回退成只要有源要素就固定使用源要素坐标，否则河道、管网等线要素详情页会再次误报中心点为空。
- GIS 标注处理记录服务不得再注入 `IGisMarkerService`。处理记录新增、标注访问校验、`beforeStatus` 填充和标注状态同步属于 `GisMarkerServiceImpl` 聚合业务；`GisMarkerProcessRecordServiceImpl` 只做处理记录持久化，避免用 `@Lazy` 掩盖双向构造器依赖。
- GIS 标注可见范围当前不新增企业授权模型：`PRIVATE` 按创建人，`ENTERPRISE` 按当前用户部门对应的 `gis_enterprise.dept_id` 企业集合，`PARK` 仍依赖部门数据权限外层边界，`PUBLIC` 对登录用户开放。后续若出现一人多企业、跨企业授权或移动端独立角色，需要单独设计授权模型，不要在当前 wrapper 中临时堆条件。
- GIS 轻量服务测试如果生产实现调用 `MapstructUtils.convert(Entity, Vo.class)`，`GisTestConverterFactory` 需要显式注册对应的 Entity 到 VO 生成 mapper；只注册 BO 到 Entity 会导致 Spring 测试上下文内转换器找不到映射。
- GIS 关联字段展示和导出不要再直接展示 ID；前端列表/详情应通过嵌套关联对象名称渲染并保留 ID 回退，后端 VO 导出字段使用名称字段，BO 导入字段继续使用 ID，避免导入模板被名称字段误改。
- GIS 后端批量补齐关联对象时必须先过滤空关联 ID；如果历史数据允许关联字段为空，不能把 `null` 透传给 Mapper 或再用空 ID 调用映射 `get`，否则列表/分页查询可能在补齐 VO 时抛 NPE。
- GIS VO 中仅用于接口响应的嵌套对象字段必须显式 `@ExcelIgnore`；不要只依赖“不写 `@ExcelProperty`”，否则 Excel 导出可能扫描对象字段并因缺少 Converter 报错。
- 监测数据页不是 `Phase3CrudPage`；需要在列表增加上报记录、预警记录等详情入口时，应在本页单独注册独立 modal/drawer，并复用 `buildGisDetailItems` 和 `Descriptions` 详情风格，不要把监测数据页强行塞回共享 CRUD 内核。
- GIS 前端设备指标配置的 `accessConfigId` 不能再用 `InputNumber` 手输，应通过 `GisRelationSelector` 选择 `deviceAccessConfig`；选择监测设备后通过 selector 的 `change` payload 自动带出 `deviceType/deviceBrand/deviceModel`，联动写值使用 `setFieldValue(..., false)` 避免即时校验噪音。
- `GisRelationSelector` 资源不一定都有园区字段；新增接入配置等无 `deptField/deptSearchField` 的资源时，选择器应隐藏园区筛选和园区列，并可用 `extraField/extraLabel` 展示协议类型等扩展列。
- GIS 三期实时监控页面需要设备维度数据时，优先使用 `/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history`；不要让前端直接拼多个后台列表接口，也不要让历史趋势接口一次性返回无限历史数据。
- `/gis/monitor-data/device/{deviceId}/latest` 是监控展示接口，应以设备启用指标配置为基准补齐空值占位；同一 `metricCode` 的配置选择优先级为设备 ID、品牌+型号、设备类型默认，不要退回只查 `gis_monitor_data_latest` 或仅按 displayOrder 取第一条。历史接口本轮明确不补占位，仍只返回真实历史数据分页。
- GIS 新增/编辑表单弹窗如果在 `onClosed` 中调用 `formApi.resetForm()`，必须显式设置 `destroyOnClose: false`；否则 Vben Modal 默认销毁内容后，关闭遗留的 reset 可能等待到下一次表单挂载并干扰再次打开。
- `/gis/topology/{bizType}/{bizId}` 只读拓扑展示已改为从业务表实时推导，不再读取 `gis_topology_edge`；历史拓扑边 CRUD 和维护页面可暂留，但不能作为管网节点、管网、排口、河道上下游展示的事实来源。后续如需下线拓扑表需单独设计；如需排口到管网/节点精确连接，必须新增明确字段或关系模型，不能用坐标贴近、名称匹配或文本猜测。
- GIS 拓扑查询返回的业务表推导边可能没有持久化 `edgeId`；前端 Table 必须使用函数型 row key 组合 `edgeId/source/target/direction/index`，不能只依赖 `row.edgeId`，否则虚拟边会出现 key 冲突或空 key。
- GIS 轻量 MyBatis-Plus 单测读取 wrapper SQL 或参数前，可能需要先调用 `GisTestMyBatisPlusUtils.initTableInfo(...)` 初始化表信息，并通过 `wrapper.getSqlSegment()` 触发参数构建；不要把测试环境的 lambda cache 问题误判为业务查询逻辑问题。
- GIS 轻量单测校验 MyBatis-Plus `updateById` 时，如果使用 Mockito `argThat` 或无参 `any()`，需要显式写出实体泛型，例如 `ArgumentMatchers.<GisDeviceCollectTask>argThat(...)`，否则可能因 Mapper 重载签名产生编译歧义。
- GIS 所属园区不是完整部门树选择；`/system/user/deptTree?deptCategory=region` 当前作为扁平园区选项来源，前端应使用已注册的 `GisParkDeptSelect` 自定义表单组件，将 `id/label/disabled` 转为 `value/label/disabled`，提交字段仍为 `deptId`。不要因“参考新增用户所属部门”而恢复 `TreeSelect`，也不要用 `Select + async componentProps` 承载园区数据加载。
- GIS 后端导入链路如果需要默认写入所属园区，不能直接用 `LoginHelper.getDeptId()`；当前登录部门可能是企业或下级部门，应复用 `GisParkDeptResolver.resolveCurrentParkDeptId()` 查找当前部门或上级链路中最近的 `deptCategory=region` 部门 ID。
- GIS 管网导入长度补算只是兜底逻辑：Excel `length` 非空时必须保留原值；只有 `length == null` 才查询起点/终点节点并按经纬度计算，节点不存在或任一经纬度为空时不要写入推测长度。
- GIS 涉及经纬度计算时不能只校验非空：经度必须是有限数且在 `[-180, 180]`，纬度必须是有限数且在 `[-90, 90]`；非法坐标应跳过计算或按业务错误处理，不能进入 Haversine 等距离公式。
- GIS 所属园区名称字段 `deptName` 是响应展示字段，不是数据库字段；只要 VO 保留 `deptId` 和 `deptName`，`deptName` 必须标注 `@Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")`，不要指望 MapStruct 或前端根据 `deptId` 自动补名称。
- GIS 正式业务编码由后端新增链路生成，前端最多做预览；后续新增带编码的 GIS 业务表时，应复用 `GisBusinessCodeSupport.generateWhenBlank`，空编码调用正式取号，提交值等于当前预览值时也调用正式取号推进流水，正式生成码若已被历史业务数据占用则继续取下一号，无规则或规则禁用返回空，真正的非预览手工编码不覆盖且唯一校验只在非空时执行。
- GIS 前端新增表单如果接入编码预览，只能调用 `/system/business-code-rule/preview`，不能调用正式取号接口；预览返回非空才禁用编码字段，返回空必须恢复可编辑并允许提交空编码，编辑模式不重新预览。
- GIS 前端预览编码只作为展示值；新增提交前如果编码字段仍是本次预览写入的锁定值，应清空该字段交给后端正式取号，避免多个新增页同时打开后提交相同旧预览码。编辑模式和未锁定的手工编码不能清空。
- GIS 带编码业务删除成功后应调用 `BusinessCodeService.recycleCode` 回收编码；只有启用规则开启断号补偿且编码匹配规则时才会入断号池，规则禁用、未启用补偿、未配置规则或手工编码不匹配规则时返回 `false` 且无副作用。
- GIS 核心业务 Mapper 不要覆写 MyBatis-Plus `BaseMapper.deleteByIds(Collection)` 或 `deleteByIds(Collection, boolean)`；逻辑删除自动填充依赖默认方法传入 `mpFillEt`。需要删除权限时，应先通过带 `@DataPermission` 的 `selectByIds(ids)` 筛选当前用户可见记录，再对筛出的主键调用默认 `deleteByIds`。
- GIS 前端表单通过 `GisRelationSelector` 选择单个企业时，如页面同时有 `deptId` 所属园区字段，应复用 `enterpriseParkFillComponentProps(formApi)` 和 `enterpriseParkFillFormFieldProps`；选择企业要无校验写回园区，清空企业要同步清空园区，避免旧 `deptId` 残留和选择时触发表单即时校验。多选 `enterpriseIds` 查询栏不要推导单个园区，schema 测试需要先解析函数型 `componentProps` 再断言。
- GIS 前端企业带出园区只允许用于新增/编辑表单，不允许接入查询栏；联动写值应使用 `formApi.setFieldValue('deptId', value, false)` 单字段无校验写入，不要用 `setValues` 合并整张表单，避免扩大字段变更面。
- GIS 前端弹窗表单的 `commonConfig.componentProps.class = 'w-full'` 会传给所有字段；Switch 这类短控件不能继承整行宽度，应在字段 schema 上用固定短宽度覆盖，例如 `componentProps: { class: 'w-[44px]' }`。
- GIS 复用系统接口时不能让业务角色被迫授予过宽系统菜单权限；`/system/user/deptTree` 作为所属园区选项来源时，应同时接受 `gis:dept:tree` 和原系统权限，并同步 `script/sql/gis.sql`、对应 update SQL 与系统侧策略测试。
- GIS 新前端 `DatePicker/RangePicker` 默认使用 dayjs 值；后端返回的日期字符串不能直接写入表单模型，提交给后端前也不能把 dayjs 对象原样传出。共享 `GisNativeForm` 已在 `setValues/setFieldValue/getValues` 统一转换，后续新增自定义日期控件时需要保持同一边界协议。
- `nanda-gis-web` 的 `pnpm test:unit -- <file>` 在本轮环境会触发更大的测试集合并暴露既有非三期失败；三期前端聚焦测试使用 `pnpm exec vitest run --dom <test-file>`。全量 typecheck 即使加 `--ignoreDeprecations 6.0` 仍失败于 workflow 等既有非 GIS 基线，三期验收需报告“三期路径过滤无诊断”，不能声称全量 typecheck 通过。
- 普通 Spring `@Scheduled` GIS 任务不能依赖 SnailJob 配置类里的 `@EnableScheduling`；当前 dev/prod 配置中 `snail-job.enabled=false`，若只把调度开关放在 SnailJob 条件配置下，GIS 定时任务不会启动。需要在 `ruoyi-gis` 模块提供独立 scheduling 配置，并按业务任务自身属性提供可关闭开关。
- 设备在线离线刷新要区分“扫描频率”和“离线判定阈值”：当前默认仍每 30 秒扫描一次，但只有设备 60 分钟未上报数据才刷新为 `OFFLINE`；不要通过修改 `gis.device-health-scheduler.fixed-delay` 表达离线阈值。
- 预警内容模板变量是否为空不能只检查 `GisWarningEvaluateServiceImpl.warningVariables()`；真实监测写入链路需要在 `GisMonitorDataWriteServiceImpl.write()` 转换 history VO 后补齐设备对象、企业对象和业务对象名称/编码上下文，再传入预警评估服务。
- 预警记录批量处置不要让前端循环调用单条接收、处置、关闭或误报接口；后端应提供统一批量接口接收 `warningIds/processAction/processContent/attachmentIds`，事务内复用单条状态机，任一失败整体回滚。
- 监测数据 `type=HOUR/DAY` 聚合只能在后端按历史表数据库侧查询，不能让前端拉原始历史自行平均；latest 聚合也必须继续以设备启用指标配置为展示基准补齐空值占位。聚合平均只纳入数值型 `metricValue`，非数值采集值不参与平均。
- GIS 缓存必须区分静态配置、短 TTL 聚合和数据权限敏感查询：普通 `queryPageList/queryById` 不做全局缓存；涉及当前用户、部门数据权限或偏好的结果，缓存 key 必须包含用户/权限范围，或只缓存不含用户语义的基础配置数据。Spring Cache 注解需放在其他 Bean 调用的 public 方法上，避免 self-invocation 失效。
- FBOX MQTT 接入已完成配置、FBOX_JSON 适配器、共享订阅和控制映射；2026-08-25 起（GIS-CHANGE-0166）回执命中成功码直接置 `SUCCESS`，不再等待遥测状态确认；`flexem_error_code` 成功值由 `fbox-success-error-codes` 配置；不得自动发送真实设备命令。
- 控制指令状态治理：主表/回执使用 `GisControlExecuteStatusEnum`，Outbox 使用 `GisControlOutboxStatusEnum`；设备启用/健康状态、设备类型、控制类型和 FBOX 品牌判断使用对应枚举编码，保持 API、数据库编码及 MQTT Topic/payload 不变。
- 设备反控动作编码不再使用平台标准动作枚举或固定字典，统一由设备/接入配置提供；控制服务只依赖动作解析器和协议适配器注册表。Outbox 必须保存协议类型、适配器、端点、元数据和请求载荷，MQTT 调度器不得发送 HTTP/HJ212 记录；未注册适配器必须 fail-closed。动作配置启用 `parameterSchema` 时，发送前校验必填字段和未知字段。
- FBOX 控制请求的协议辅助字段不由适配器隐式补写；需要 `flexem_message_id`、`flexem_timestamp` 等字段时，必须在动作配置模板中显式声明。进度查询使用主指令、最新 Outbox 和 `message_id` 关联 Reply 的只读聚合，前端轮询必须具备终态停止、请求互斥、关闭/卸载清理和 KeepAlive 页面停用处理。

# GIS 集成问题复盘

## 2026-10-12 create table if not exists 不会补列，存量库要靠守卫式 alter

**现象**：`gis_warning_popup` 表在早前版本已建立，后续版本才新增 `trigger_warning_id`、`latest_warning_id` 两列及其索引。在已经建过表的库上重跑增量脚本，两列没有出现，运行期查询/写入直接报 `Unknown column 'trigger_warning_id'`；而在全新环境执行同一个脚本一切正常。

**根因**：脚本里该表只有 `create table if not exists gis_warning_popup (...)`。这条语句的语义是「表不存在才建」，**表已存在时整句跳过**，包括里面新加的列——它既不做列比对，也不做迁移。于是「建表语句升级」这件事在存量库上完全失效，且失败形态是运行期 SQL 报错而不是脚本报错，非常容易漏。

**解决方案**：为每个后加的列单独写守卫式迁移语句：先查 `information_schema.columns` 判断列是否存在，不存在才 `alter table ... add column`；索引同理查 `information_schema.statistics` 再 `add key`；全部走既有的 `prepare stmt from @ddl / execute / deallocate` 幂等范式。本例已补上 `trigger_warning_id`、`latest_warning_id` 与 `idx_gis_warning_popup_trigger_warning`。

**相关文件**：`script/sql/update/2026-10-10-gis-warning-popup-window.sql`、`script/sql/gis.sql`、`GisWarningPopupSqlPolicyTest.java`（`laterPopupColumnsAreAddedGuardedForExistingTables`）。

**预防**：①**只要一张表可能已经存在，就不能靠 `create table if not exists` 来加列**——建表 DDL 只服务全新安装，存量库一律另写守卫式 `alter`；②把「每个后加列都要有守卫式补列」做成测试断言，而不是靠人记得；③改动既有表结构时，验证必须覆盖「旧库升级」路径，不能只在全新库上跑通。

## 2026-10-10 报警提示窗：入窗判据不能只看 warning_level，水位/设备健康的级别同样是 LEVEL_1

**现象**：按《风险预警提示窗》的需求，只有「一级/二级/三级风险」进入提示窗，「水位较低」与「设备健康状况（含重视/留意）」只留在预警历史。若按「规则 `warning_level ∈ LEVEL_1/2/3`」做白名单，水位较低（`WATER_LEVEL_ABNORMAL`）与设备健康（`DEVICE_VALUE_ABNORMAL`）会被一并纳入——它们入库的 `warning_level` 同样是 `LEVEL_1`，且设备健康与水位按需求根本不入窗。

**根因**：需求表里的「报警级别」是**业务展示级别**，与规则的 `warning_level` 不是一一对应：`gis_warning_rule` 里 `wq_water_level_abnormal` 与 `wq_cod_device_abnormal` 的 `warning_level` 都是 `LEVEL_1`。判据只取级别，就等于把「级别」当成了「是否入窗」的充要条件，而实际充要条件还要叠加条件类型。

**解决方案**：入窗判据固定为「`warning_level ∈ {LEVEL_1, LEVEL_2, LEVEL_3}` **且** `condition_type ∈ {SEVERE_EXCEED, LEVEL2_BREACH, RISING_RISK}`」，实现在纯函数 `GisWarningPopupStateMachine#isPopupAlarm`；由 `GisWarningPopupStateMachineTest#onlyRiskConditionTypesEnterPopup` 与 `GisWaterQualityWarningServiceImpl` 里的接线断言共同守住。

**相关文件**：`GisWarningPopupStateMachine.java`、`GisWaterQualityWarningServiceImpl.java`（`createWarning`）、`GisWarningPopupStateMachineTest.java`、`script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql`（规则级别取值）。

**预防**：凡「按级别筛选」的规则，先核对数据里该级别的实际分布，不要假设级别与业务分类一一对应；筛选条件优先写成「分类枚举的白名单」而不是「序数级别的大小比较」。

## 2026-10-10 报警提示窗：推送口径需求文档自相矛盾，且入窗后不能再逐条推送

**现象**：需求文档对「升级是否新增推送」有三处互相冲突的写法——§3 状态流（首次一级推、升二级不推、升三级推）、§4 操作表「是否新增推送」列（开窗不推、升二级推、升三级推）、§5 确认规则（未确认前同一轮只推一次、升级不追加）。若照某处实现，另两处就对不上；同时既有引擎对每条记录都写一条 `gis_notification_log`，同轮升级会产生多条推送。

**根因**：文档把「提示窗内容刷新」与「对外的推送」混用同一个「推送」词；而引擎是「一条规则一条记录一条通知」，天然没有「本轮」这一层聚合。

**解决方案**：取 §3 与 §4 的共同点——**开窗推送一次、升级到三级补推一次**；升二级、同级持续与回落只刷新内容；确认后再触发开新轮再推一次。实现上把「是否推送」收敛到状态机返回的 `push` 一个布尔，入窗的一/二/三级记录不再写逐条 `gis_notification_log`，改由提示窗统一写 `biz_type='WARNING_POPUP'` 的一轮一条；非入窗规则维持逐条通知。

**相关文件**：`GisWarningPopupStateMachine.java`、`GisWarningPopupServiceImpl.java`、`GisWaterQualityWarningServiceImpl.java`（`createWarning` 的分支）、`openspec/changes/add-warning-popup-window/design.md`（D5）。

**预防**：需求里同一个词（如「推送」）出现两种含义时，先把口径写成可判定的表并让需求方确认，再把判定收敛到**唯一一处**可切换的实现；聚合类能力落地时必须同时清理被聚合对象原有的「逐条副作用」。

## 2026-08-27 回执成功但未完成状态确认时不能直接置成功

**现象**：设备回执 `flexem_error_code=200` 只代表设备已受理指令，不代表水泵已启动、闸门已到位；早期实现把回执成功直接映射为最终 `SUCCESS`，用户无法区分“指令受理”和“设备达到目标状态”，且回执后超时未顺延导致已受理指令被误判为超时。

**根因**：回执判定依赖协议适配器返回的全局成功码，消费者直接把 `reply.success()` 当作业务终态；状态确认开关与适配器编码只有字段没有运行时参与，遥测到达后也没有确认链路，历史 FBOX 专用状态确认器曾因超时竞态被移除。

**解决方案**：回执判定改为按动作配置快照规则执行（`GisControlReplyRuleEvaluator`，JSON Pointer + `EQ/IN/EXISTS/TRUE/FALSE`），成功且 `stateConfirmationRequired='0'` 时回执落 `REPLIED`、主指令/Outbox 落 `WAITING_STATE`，并按“回执时间 + 原执行阶段时长”顺延 `timeout_time`；遥测入库后由 `GisDeviceStateConfirmationService` 按 Outbox 快照适配器调用确认逻辑，`CONFIRMED` 才写最终 `SUCCESS`，`REJECTED` 写 `FAILED`，`PENDING` 保持等待；终态写入使用旧状态条件更新，超时调度器同样条件更新，互不覆盖。同步执行按 `:reply`/`:final` 两个 Redis 通道两阶段等待。

**相关文件**：`GisControlReplyRuleEvaluator.java`、`GisMqttCommandReplyConsumer.java`、`GisDeviceStateConfirmationService.java`、`GisMqttCommandOutboxScheduler.java`、`GisControlCommandOutboxMapper.java`、`GisControlCommandServiceImpl.java`、`GisMqttCommandReplyWaiter.java`。

**预防**：回执与状态确认必须分阶段建模，任何回执成功都不应越过确认开关直接落终态；阶段推进必须携带旧状态条件，超时/确认/重复回执三者不能互相覆盖。

## 2026-08-27 回执进入状态确认阶段后必须顺延超时

**现象**：指令已收到成功回执并进入 `WAITING_STATE` 等待遥测确认，但 Outbox 截止时间仍是发送时的原始值；确认尚未到达时调度器已按旧截止时间把指令覆盖为 `TIMEOUT`，随后确认成功又尝试写终态，出现“已成功指令被标记超时”的历史缺陷。

**根因**：超时时间只在发送时按动作超时计算一次，回执消费者进入等待确认阶段没有重新计算截止时间；调度器按 `timeout_time <= now` 扫描并直接 `updateById` 覆盖状态，没有任何旧状态条件。

**解决方案**：回执成功且需要状态确认时，`timeout_time` 重置为“回执时间 + 原执行阶段超时时长”（由 `published_time→timeout_time` 推导，无法推导时保留原截止时间）；Outbox Mapper 新增 `markTimedOutIfActive`，仅当当前状态仍为 `PENDING/SENT/WAITING_STATE` 才写 `TIMEOUT`，影响行数为 0 时不更新主指令；状态确认写入同样只匹配 `WAITING_STATE`。

**相关文件**：`GisMqttCommandReplyConsumer.java`（`extendTimeout`）、`GisControlCommandOutboxMapper.java`、`GisMqttCommandOutboxScheduler.java`、`GisControlCommandServiceImpl.java`。

**预防**：每次状态阶段切换都必须重新审视截止时间语义；所有终态写入（确认、超时、回执）使用条件更新而不是无条件的 `updateById`。

## 2026-08-27 在途指令的规则与确认配置必须以发送时快照为准

**现象**：动作配置的 `reply_rule`、`stateConfirmationRequired` 和确认适配器编码若在指令发出后被修改，在途指令的回执判定和状态确认会使用最新配置，出现“同一批指令前后语义漂移”或历史指令被新规则误判。

**根因**：回执消费者和确认流程若重新解析当前动作配置，就把“配置变更”与“在途指令”耦合在一起；动作配置是可变主数据，而执行语义必须绑定到发送那一刻。

**解决方案**：发送/执行时把 `action_config_id/action_code/reply_rule/state_confirmation_required/state_confirmation_adapter_code` 复制到 Outbox 快照，回执、遥测确认和超时流程只读快照；存量未终结且无快照的 Outbox 由增量 SQL 统一收口为 `TIMEOUT` 并记录 `last_error='升级前未保存配置快照'`，不使用当前动作配置反向解释历史指令。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisControlCommandOutbox.java`、`GisMqttCommandReplyConsumer.java`、`GisDeviceStateConfirmationService.java`、`script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql`。

**预防**：发送类业务必须把执行所需配置快照化；消费端禁止回查可变配置解释在途数据，历史数据迁移必须显式收口而不是反向推导。

## 2026-08-26 前端共享 CRUD/搜索组件迁移需按契约测试分批落地

**现象**：三期 10 个 CRUD 页面全部通过 `Phase3CrudPage :config` 承载列表生命周期，14 个 GIS 搜索组件只是 `GisNativeSearchForm` 的透传包装；任何页面新增按钮、弹窗或特殊动作都要改共享页面组件，搜索时间范围映射、序列化集中在共享层，页面无法独立演进，还残留“监测数据页不是 Phase3CrudPage”这类特判。

**根因**：早期为快速交付把 CRUD 生命周期、复选框、状态切换、详情/编辑弹窗统一收敛到单一共享页面组件，搜索表单统一走 schema 驱动的共享包装。页面自身职责被共享组件接管，模块边界消失，新增需求不得不在共享组件上堆分支。

**解决方案**：先写迁移契约测试（全仓 `views/gisControl` 残留扫描、10 个三期页面本地搜索引用断言、12 个新搜索组件结构断言），确认失败后再逐组实现；26 个搜索组件各自用原生 `Form/FormItem` + `SearchButtonGroup` + `tableSeachClass` 直接维护表单模型与时间映射，范围字段统一 `formatDateTime` 映射 `params.beginTime/params.endTime`（看板为顶层 `beginTime/endTime`），空范围删除原字段；10 个 CRUD 页面内联 `Page/Spin/useTableQuery/withDefaultVxeGridOptions`、复选框合并与清理、详情/编辑、状态切换、批量删除和特殊操作；最后残留扫描后删除 `phase3-crud-page.vue`、`phase3/shared/types.ts`、`_shared/native-search-form.vue`，保留 `GisNativeForm` 作为编辑/写入表单。

**相关文件**：`nanda-gis-web/src/views/gisControl/phase3/shared/phase3-crud-page.vue`（已删）、`nanda-gis-web/src/views/gisControl/_shared/native-search-form.vue`（已删）、`nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`、`nanda-gis-web/src/views/gisControl/_shared/__tests__/native-search-migration.test.ts`、10 个三期 `index.vue`、26 个 `*-search.vue`、`docs/superpowers/specs/2026-08-26-gis-frontend-native-page-migration-design.md`。

**预防**：GIS 新页面不得重新引入共享 CRUD 页面或共享搜索表单抽象；每个模块独立维护 `*-search.vue` 与时间映射；时间范围空值必须删除原字段，范围映射目标按页面约定（默认 `params`，看板顶层）；残留扫描契约测试必须排除 `__tests__` 目录，否则测试自身的负面断言会造成自引用假失败；聚焦验证使用 `pnpm exec vitest run --dom <test-file>`，`pnpm test:unit -- <file>` 会触发更大测试集合并暴露既有非 GIS 基线失败。

## 2026-08-26 监测数据精度口径分散需统一收口

**现象**：监测数据按分钟值、小时值、日均值查询时返回精度不一致：历史趋势分钟值直出 TDengine 原始字符串，历史趋势小时/日均值直出 TDengine `avg()` 聚合结果，最新指标小时/日均值 Java 聚合却按 6 位小数格式化，页面和图表出现一长串小数。

**根因**：`MINUTE/HOUR/DAY` 三种时间粒度分别走 TDengine 原始查询、TDengine SQL 聚合和 Java 内存聚合三条链路，指标值精度在各链路内各自决定，没有统一的响应精度收口点。

**解决方案**：在 `GisMonitorDataTimeAggregationSupport` 新增 `formatMetricValue`（`BigDecimal.setScale(2, HALF_UP).stripTrailingZeros()`）作为唯一精度收口，历史趋势与最新指标服务在返回前统一调用；Java 聚合的 `formatAverage` 复用该方法；TDengine SQL 保持原样，不动存储与数据库层精度。详见 `GIS-CHANGE-0172`。

**相关文件**：`GisMonitorDataTimeAggregationSupport.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisMonitorDataLatestServiceImpl.java`、`docs/superpowers/specs/2026-08-26-gis-monitor-data-value-precision-design.md`。

## 2026-08-25 修改公共模块后不带 -am 会解析到本地仓库旧构件

**现象**：在 `ruoyi-common-mqtt` 新增 `MqttChan`/`CommonTopicResponse` 后，仅用 `mvn -pl ruoyi-modules/ruoyi-gis -Dgroups=local,dev test` 编译 GIS 测试源码报 `程序包 org.dromara.common.mqtt.core 不存在`。

**根因**：不带 `-am` 时 Maven 不从当前 reactor 取 `ruoyi-common-mqtt` 源码，而是解析本地仓库已安装的旧版 JAR；新增类不会出现在旧构件里，GIS 模块测试编译自然找不到。根 POM 默认 `maven.test.skip=true`，还必须显式 `-Dmaven.test.skip=false`。

**解决方案**：涉及当前 reactor 公共模块源码的 GIS 测试必须用 `-am` 重建公共模块，或先执行 `mvn -pl ruoyi-common/ruoyi-common-redis,ruoyi-common/ruoyi-common-mqtt -am -Dmaven.test.skip=true install` 更新本地仓库，再单独跑 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dgroups=local,dev test`。

**相关文件**：`ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/core/MqttChan.java`、`ruoyi-common/ruoyi-common-mqtt/pom.xml`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyWaiterTest.java`。

## 2026-08-25 同步执行指令不能持事务等待回执

**现象**：同步执行接口按设备 SN 与动作编码发送指令后需要等待设备回执，直接复用发送链路的事务会导致回执消费者无法更新同一 Outbox/指令记录，出现等待超时或行锁阻塞。

**根因**：原发送链路带 `@Transactional`，同步执行时若在事务内插入 Outbox 并阻塞 10 秒等待回执，MQTT 回调线程更新同一 Outbox 行会被事务锁挡住；同时新增执行接口若复用 SN 字段方案，会把设备编码错误地混入指令实体。

**解决方案**：执行接口不开启事务，插入 Outbox 后立即自动提交再发布，随后通过 `GisMqttCommandReplyWaiter` 按 `messageId` 同步等待回执（回执消费者落库后完成等待）；10 秒超时回写指令与 Outbox 超时状态。SN 只作为执行接口入参，指令表按设备 ID + 动作编码联合唯一。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisMqttCommandReplyWaiter.java`、`GisMqttCommandReplyConsumer.java`、`GisControlCommandExecuteBo.java`、`script/sql/update/2026-08-25-gis-control-command-device-action-unique.sql`。

## 2026-08-25 MQTT回执落库必须兜底设备ID

**现象**：测试发起控制指令后收到设备回执时后台报错 `Field 'device_id' doesn't have a default value`，回执插入 `gis_control_command_reply` 失败。

**根因**：MQTT 回执 Topic 只携带设备编码，不携带平台设备 ID，`GisFboxMqttInboundListener` 以 `deviceId=null` 调用回执消费者；消费者把 null 写入回执实体后，MyBatis-Plus 默认 NOT_NULL 策略不生成 `device_id` 列，而该列非空且无默认值，数据库直接拒绝。

**解决方案**：回执消费者在按 `messageId` 关联到 Outbox 后，插入回执时设备 ID 使用入参，入参为空则回退 `outbox.deviceId`（校验已保证非空入参与 Outbox 一致）。控制指令新增/预检/发送同时支持按设备 SN 解析设备，回填设备 ID 后再落主表与 Outbox。

**相关文件**：`GisMqttCommandReplyConsumer.java`、`GisFboxMqttInboundListener.java`、`GisControlCommandServiceImpl.java`、`GisControlCommandBo.java`、`nanda-gis-web/src/views/gisControl/control-command/index.vue`。

## 2026-08-25 远程控制指令新增必须回填兼容字段 command_type

**现象**：后台新增远程控制指令时报错 `Field 'command_type' doesn't have a default value`。

**根因**：动作编码配置化后，前端新增表单只提交 `actionCode`，不再提交旧 `commandType`；`gis_control_command.command_type` 仍是 `not null` 的兼容字段，但普通新增/修改接口的 BO→Entity 转换没有把 `actionCode` 回填到 `commandType`，只有发送接口显式同步。

**解决方案**：在 `toEntity` 转换时，当 `commandType` 为空且 `actionCode` 非空时，将 `actionCode` 回填到 `commandType`。新增和修改共用同一保存链路，既满足非空约束，也保持兼容字段与动作编码一致；发送链路原有显式同步保持不变。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisControlCommandServiceFboxTest.java`、`nanda-gis-web/src/views/gisControl/control-command/index.vue`。

## 2026-08-24 关联展示接口不应复用完整设备对象

**现象**：设备上报记录接口返回完整 `GisMonitorDeviceVo`，页面只使用设备编码和名称，却同时收到部门、品牌型号、接入配置、绑定对象、经纬度、地址和运维信息等无用字段。

**根因**：上报记录关联回填直接把设备管理接口使用的完整 VO 写入响应，没有复用监测数据接口已经定义的精简设备响应边界。

**解决方案**：`GisDeviceRawDataVo.device` 改为 `GisMonitorDeviceBriefVo`；服务保持批量查询完整设备信息，但在响应组装阶段调用统一转换方法，只保留设备 ID、编码、名称、类型、健康状态和最新采集时间。前端 raw data 模型同步复用 `GisMonitorDeviceBriefVO`。

**相关文件**：`GisDeviceRawDataVo.java`、`GisDeviceRawDataServiceImpl.java`、`GisMonitorDeviceBriefVo.java`、`nanda-gis-web/src/api/gis/device-raw-data/model.d.ts`、设备上报记录前后端契约测试。

## 2026-08-24 关联响应不应返回完整接入配置对象

**现象**：监测设备和设备上报记录接口返回完整 `accessConfig` 对象，前端实际只使用 `configName` 展示；响应还携带认证配置、地址和运行参数等无展示需求的内部字段。

**根因**：关联查询沿用了接入配置管理接口的完整 `GisDeviceAccessConfigVo`，没有按“管理接口”和“关联展示响应”区分返回模型边界。

**解决方案**：监测设备和设备上报记录响应保留 `accessConfigId`，新增 `accessConfigName`，服务仍批量查询配置但只建立 ID 到名称的映射；前端模型和页面改读名称字段并保留 ID 回退。接入配置管理自身接口、协议适配器、缓存和写入链路继续使用完整配置对象。

**相关文件**：`GisMonitorDeviceVo.java`、`GisDeviceRawDataVo.java`、`GisMonitorDeviceServiceImpl.java`、`GisDeviceRawDataServiceImpl.java`、`nanda-gis-web/src/api/gis/monitor-device/model.d.ts`、`nanda-gis-web/src/api/gis/device-raw-data/model.d.ts`、监测设备/设备上报记录/监测数据页面。

## 2026-08-21 历史留存开关不能阻断最新值和预警链路

**现象**：部分高频指标只需要保留最新值，不需要持续写入 TDengine；同时旧实现仅在数据状态为 `NORMAL` 时更新 latest，导致超限和异常值无法成为设备当前快照。

**根因**：历史持久化、latest 更新、设备采集时间和预警评估被放在同一写入流程中，但缺少独立的历史留存策略；latest 又被误当成“最新正常值”，而不是“最新采集值”。

**解决方案**：指标配置新增 `historyEnabled`，默认 `0=是`；仅当值为 `1=否` 时跳过 TDengine 历史写入，raw、latest、设备最新采集时间和预警评估保持执行。`NORMAL/EXCEEDED/ABNORMAL` 均更新 latest，且继续复用采集时间比较、并发插入冲突处理和设备采集时间只前进逻辑，旧数据不能覆盖新快照。

**相关文件**：`GisDeviceMetricConfig.java`、`GisDeviceMetricConfigBo.java`、`GisDeviceMetricConfigVo.java`、`GisDeviceMetricConfigServiceImpl.java`、`GisMonitorDataWriteServiceImpl.java`、`2026-08-21-gis-device-metric-history-retention.sql`、前端设备指标配置页面及聚焦测试。

## 2026-08-21 上报记录开关不能阻断监测数据写入

**现象**：设备或接入配置关闭上报记录后，仍需保留 latest、历史监测数据、设备采集时间和预警；但监测数据不能再反查不存在的原始报文。

**根因**：原始报文保存和统一监测写入共用一个 raw ID 生命周期，若仅跳过 raw 插入而继续传递临时 ID，会产生悬空关联；若在入口层直接丢弃整条消息，又会误伤监测数据链路。

**解决方案**：统一策略按“未知设备默认记录、设备关闭优先、配置关闭次之”判定；关闭时不创建/复用 raw，并向 history/latest 传 `null` raw ID，其他写入和预警流程不变。前端监测数据操作列始终保留入口，无 ID 时明确提示“未开启数据上报记录”。删除接口按设备和接入配置使用逻辑删除并保持幂等成功。

**相关文件**：`GisReportLogPolicySupport.java`、`GisMonitorDataWriteServiceImpl.java`、HTTP/HJ212/MQTT 入站服务、`GisDeviceRawDataController.java`、前端监测数据/设备/接入配置页面。

## 2026-08-20 聚合查询不能猜测设备安装位置字段或复制 latest 算法

**现象**：水利设施详情需要关联泵站、电柜和视频设备，需求沟通过程中一度考虑直接按监测设备“安装位置”字段查询；批量 latest 如果简单循环已有 public 方法，又会为每台设备重复查询设备基础信息。

**根因**：当前 `gis_monitor_device.install_location` 已移除，安装位置事实来源仍是 `gis_device_bind` 当前启用关系；单设备 latest 的指标配置补齐、分钟值和最近小时/日期聚合已经集中在 `GisMonitorDataLatestServiceImpl`，另写批量算法容易产生口径漂移。

**解决方案**：设施聚合详情只查询 `target_type=HYDRAULIC_FACILITY`、`bind_status=0` 的绑定，再批量读取设备并按逗号分隔类型分类；批量 latest 先批量解析设备 ID/编号，在 Service 内使用已加载设备调用同一私有查询流程，继续复用指标占位和 `MINUTE/HOUR/DAY` 聚合。输入先归一化，空条件与全部未匹配设备分别返回明确异常。

**相关文件**：`GisHydraulicFacilityDetailService.java`、`GisHydraulicFacilityDetailVo.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDeviceLatestQueryBo.java`、`GisMonitorDeviceLatestGroupVo.java`、`GisHydraulicFacilityDetailServiceTest.java`、`GisMonitorDataQueryServiceImplTest.java`。

## 2026-08-19 MQTT指标映射必须复用设备指标配置

**现象**：MQTT 使用独立 `gis_mqtt_metric_mapping`，HTTP 和 HJ212 使用 `gis_device_metric_config.source_field`，同一设备指标需要维护两套映射；MQTT 原始上报记录也未写入设备默认接入配置 ID。

**解决方案**：Topic 规则只负责设备和适配器路由，MQTT 遥测按设备品牌型号读取启用指标配置，用 `sourceField` 匹配报文字段并传递 `metricConfigId`；删除 `gis_mqtt_metric_mapping` 表和 Java 模型。写入 `gis_device_raw_data` 时同步写入设备 `accessConfigId`，沿用现有查询回填接入配置名称。

## 2026-08-19 MQTT 认证职责与连接配置不能重复

**现象**：GIS 同时提供 EMQX HTTP 认证/ACL 回调，并在 `gis.mqtt` 声明 Broker、客户端 ID 和 TLS 配置；实际平台连接却由 mica MQTT Starter 的 `mqtt.client.*` 创建。

**根因**：把 EMQX 基础设施安全职责和 GIS 业务校验混在一起，导致 `passwordHash`、固定客户端 ID 和设备级 ACL 约定重复实现，且未生效的配置项容易误导部署人员。

**解决方案**：删除 GIS `/auth`、`/acl`、认证服务和固定凭据约定；保留独立 `/status-event` 状态回调。平台连接统一从 `mqtt.client.*` 读取，凭据和 TLS 是否启用由 EMQX 部署决定；GIS 只负责 Topic 路由、设备业务校验、消息处理和控制闭环。匿名 EMQX 仅允许在可信封闭网络使用。

**相关文件**：`GisMqttStatusController.java`、`GisMqttProperties.java`、`application.yml`、`application-dev.yml`、`mqtt-emqx-deployment.md`、`GisMqttAuthBoundaryPolicyTest.java`

## 2026-08-18 MQTT领域模型不能只停留在已有SQL

**现象**：MQTT 增量 SQL 已包含六张表，但只有入站消息日志实体，后续服务无法稳定复用 Topic 规则、指标映射、控制映射、Outbox 和设备回执模型；原始契约测试也只验证 SQL 文本存在。

**根因**：基础 MQTT 提交先落了 SQL 和协议适配器，Task 2 的领域分层尚未跟进；测试没有约束 Entity/BO/VO/Mapper 的成套产物，也没有验证 Outbox 行锁领取和回执 messageId 关联边界。

**解决方案**：按六张表补齐 GIS Entity/BO/VO/Mapper，入站消息日志统一使用 `BaseMapperPlus` 并提供设备与 `message_id` 重复检查；规则 Mapper 按启用状态和优先级查询，Outbox Mapper 以 `for update skip locked` 领取待投递行，回执 Mapper 按 `message_id` 关联。SQL 契约测试同时验证六类分层文件和三个运行时查询方法。

**相关文件**：`GisMqttTopicRule`、`GisMqttMetricMapping`、`GisMqttCommandMapping`、`GisMqttMessageLog`、`GisControlCommandOutbox`、`GisControlCommandReply` 及对应 BO/VO/Mapper、`GisMqttSqlPolicyTest`

## 2026-07-23 GIS复用系统部门树接口不能要求系统用户列表权限

**现象**：GIS 所属园区下拉复用 `/system/user/deptTree?deptCategory=region` 获取园区部门选项，但该接口只校验 `system:user:list`。业务角色如果只分配 GIS 菜单权限，进入 GIS 表单或查询栏时会因缺少系统用户列表权限无法加载园区选项。

**根因**：`deptTree` 是系统用户管理页的筛选辅助接口，历史上挂在 `system:user:list` 下；GIS 后续复用该只读接口作为园区选项来源后，没有同步补充 GIS 专用权限码和菜单初始化项，导致 GIS 角色必须被额外授予过宽的系统用户管理权限。

**解决方案**：`SysUserController.deptTree` 增加 `gis:dept:tree` 并与 `system:user:list` 按 `SaMode.OR` 校验；`script/sql/gis.sql` 和增量 SQL 同步初始化 `GIS园区树查询` 隐藏按钮权限；系统侧新增策略测试约束注解和 SQL 权限项，避免接口回退为单一系统权限。

**相关文件**：`SysUserController.java`、`SysUserPermissionPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-23-gis-dept-tree-permission.sql`

## 2026-07-15 监测最新值不能被乱序数据回退

**现象**：GIS 三期监测数据统一写入已能落原始数据、历史数据和最新数据，但评审发现乱序补传的旧采集时间数据会覆盖 `gis_monitor_data_latest`，同时设备 `last_collect_time` 也会被旧时间回退；首条最新数据并发插入唯一键冲突时，还可能让 raw/history 与 latest 一起回滚。

**根因**：最新值写入只按 `device_id + metric_code` 查到即覆盖，没有比较采集时间；设备最新采集时间通过普通 `updateById` 写入，缺少“只前进不回退”条件；latest 首次插入没有处理唯一键冲突后的重查更新路径。此外历史/最新数据 Mapper 仍继承通用 `BaseMapperPlus`，查询和更新入口未显式接入 GIS 部门数据权限。

**解决方案**：latest 更新前比较 `collectTime`，旧数据只保留 raw/history，不覆盖 latest；设备采集时间改为 Mapper 条件更新，仅在当前为空或不晚于新时间时写入；latest 插入捕获 `DuplicateKeyException` 后重查，再按采集时间决定是否更新。历史/最新 Mapper 统一继承 `GisDeptDataPermissionMapper` 并为 `updateById` 声明 `dept_id` 数据权限；列表查询同步补齐 `enterpriseId` 与 `params.beginTime/endTime` 采集时间范围条件。

**相关文件**：`GisMonitorDataWriteServiceImpl.java`、`GisMonitorDeviceMapper.java`、`GisMonitorDataHistoryMapper.java`、`GisMonitorDataLatestMapper.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataWriteServiceImplTest.java`、`GisMonitorDataQueryServiceImplTest.java`、`GisPhase3DataPermissionPolicyTest.java`

## 2026-06-23 所属园区字段收口要同时覆盖静态清理和类型检查

**现象**：GIS 业务归属从“所属区域”改为“所属园区”后，后端目标测试和前端 Vitest 已通过，但最终静态搜索仍能命中旧字段字面量，前端过滤 `vue-tsc` 也暴露 `parkDeptTreeSelectSchema` 推断成宽泛 schema、`Tabs.TabPane` / `Form.Item` 静态属性类型不可见等 GIS 路径错误。

**根因**：字段语义收口不是单纯改展示文案。测试里的迁移保护断言也会被静态清理命令命中；前端新增共享 schema 如果不显式标注 `VbenFormSchema`，TypeScript 会把 `component` 推断为普通 `string`；`antdv-next` 组件的静态子组件写法在运行时可用，但 `vue-tsc` 下不能保证类型可见。

**解决方案**：旧字段迁移保护断言保留运行时检查，但把旧字段和旧中文标签拆成拼接常量，避免源码静态搜索误判；`parkDeptTreeSelectSchema` 显式返回 `VbenFormSchema`，关联选择器的园区树 ref 使用 `DeptTree[]`；详情弹窗和处理记录面板改为直接导入 `TabPane`、`FormItem`。最终以后端目标测试、前端 GIS 回归、过滤 typecheck、旧字段静态搜索和 `git diff --check` 同时作为验收口径。

**相关文件**：`GisDeptParkFieldPolicyTest.java`、`GisMapFeatureAssemblerTest.java`、`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`apps/web-antd/src/views/gisControl/**/*detail-modal.vue`、`apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/gis-phase2/README.md`

## 2026-06-23 所属园区下拉接口有数据但组件为空

**现象**：GIS 新增/编辑表单中的“所属园区”下拉展开后没有数据，但浏览器网络请求可看到 `/system/user/deptTree?deptCategory=region` 接口返回了部门树数据。

**根因**：后端 `SysDeptServiceImpl.buildDeptTreeSelect` 返回的是 Hutool `Tree`，只设置了 `id/name/label/weight/disabled`，没有把 `deptCategory` 放进树节点 extra；接口参数已经按 `deptCategory=region` 过滤后，前端 `filterRegionDeptTree` 又按 `node.deptCategory === 'region'` 二次过滤，导致所有不带 `deptCategory` 的有效节点被过滤成空数组。

**解决方案**：前端过滤函数先检测返回树中是否存在 `deptCategory` 字段；存在时继续按 `region` 做前端过滤并剔除非 region 下级，不存在时认为后端已经完成过滤，直接保留接口返回树。新增回归测试覆盖“后端已过滤但树节点不带 deptCategory”的真实响应形态。

**相关文件**：`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts`、`SysDeptServiceImpl.java`

## 2026-06-23 所属园区下拉应按扁平园区选项渲染

**现象**：`/system/user/deptTree?deptCategory=region` 过滤后实际返回的是园区扁平数组，例如只包含 `id`、`parentId`、`label`、`weight`、`disabled` 的“测试园区一/测试园区二”。前端继续使用 `TreeSelect` 时，交互仍按树形部门选择处理；改成 `Select + async componentProps` 后，接口虽然返回数据，但 Vben 表单下拉仍没有选项。

**根因**：此前需求“参考新增用户的表单-所属部门”被理解为复用 TreeSelect 组件；但 GIS 的所属园区接口已经由 `deptCategory=region` 收口到可直接选择的园区列表，不需要展示部门树和下级部门。同时 Vben schema 中的 `componentProps` 不能作为所属园区数据加载的可靠异步入口，否则表单组件渲染时拿不到已解析的 options。

**解决方案**：保留接口和提交字段 `deptId` 不变，将 GIS 共用 `parkDeptTreeSelectSchema` 兼容导向已注册的 `GisParkDeptSelect` 自定义表单组件；新增独立 `park-dept-select.vue` 封装园区下拉加载和 `{ label, value, disabled }` options 转换，并在 `adapter/component/index.ts` 注册组件。关联对象选择器只绑定业务查询字段，不直接耦合园区下拉实现。新增回归测试覆盖真实扁平 region 响应转普通下拉 options 和表单组件注册。

**相关文件**：`apps/web-antd/src/adapter/component/index.ts`、`apps/web-antd/src/views/gisControl/_shared/park-dept.ts`、`apps/web-antd/src/views/gisControl/_shared/park-dept-select.vue`、`apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts`、`apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

## 2026-06-24 GIS 所属园区名称需要从 deptId 翻译

**现象**：GIS 后端响应中 `deptId` 有值，但 `deptName` 返回 `null`；前端列表和详情按 `deptName` 展示“所属园区”，导致界面无法显示园区名称。

**根因**：GIS VO 中虽然增加了 `deptName` 字段，但该字段不是数据库字段，也没有配置 RuoYi Plus 翻译注解；MapStruct 从 Entity 转 VO 时只能复制 `deptId`，不会自动把部门 ID 转成部门名称。

**解决方案**：在 9 个 GIS 业务 VO 的 `deptName` 字段上增加 `@Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")`，并补充策略测试约束所有带 `deptName` 的 GIS VO 必须从 `deptId` 翻译，避免后续新增模块漏配。

**相关文件**：`GisEnterpriseVo.java`、`GisRiverVo.java`、`GisPipelineVo.java`、`GisOutfallVo.java`、`GisEmergencyPoolVo.java`、`GisHydraulicFacilityVo.java`、`GisPipelineNodeVo.java`、`GisMonitorDeviceVo.java`、`GisMarkerVo.java`、`GisDeptParkFieldPolicyTest.java`

## 2026-06-24 管网起终点不能继续手工输入节点 ID

**现象**：管网新增/编辑页面虽然已有 `startNodeId` 和 `endNodeId` 字段，但原交互是手工输入 ID；同时“排水节点管理”的产品文案会让用户按排水井业务理解节点，而本轮确认节点主要用于标识管网头尾坐标点。

**根因**：`gis_pipeline_node` 同时承担管网端点坐标和后续节点扩展能力，但前端把基础关联字段暴露成数字输入，后端保存链路也缺少起终点节点存在性、同园区、不同节点和唯一归属校验，容易形成不存在节点、跨园区节点或一个端点被多个管网复用的数据。

**解决方案**：保留底层表名和接口路径不做破坏性迁移，产品文案收口为节点管理；新增“管网端点”节点类型用于标识纯经纬度端点；管网起点和终点改用 `GisRelationSelector` 弹窗选择节点；后端保存时统一校验起终点非空、不同、存在、同园区且未绑定其他管网；列表、详情和导出返回/展示起终点节点名称。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineVo.java`、`GisPipelineNodeTypeEnum.java`、`GisPipelineNodeMapper.java`、`script/sql/gis.sql`、`apps/web-antd/src/views/gisControl/pipeline/data.tsx`、`apps/web-antd/src/views/gisControl/pipeline/pipeline-modal.vue`、`apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`、`apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`、`docs/superpowers/gis-phase1/README.md`

## 2026-06-24 管网列表补齐端点节点要兼容历史空 ID

**现象**：管网管理列表查询时报 `java.lang.NullPointerException`，堆栈定位到 `org.dromara.gis.service.impl.GisPipelineServiceImpl.fillEndpointNode(GisPipelineServiceImpl.java:105)`。

**根因**：管网起点/终点节点改为必选后，新保存数据会有 `startNodeId/endNodeId`，但历史数据可能仍为空。列表查询补齐端点节点时直接把每条记录的起点和终点 ID 加入批量查询集合，导致 `[null, null]` 或 `[有效ID, null]` 继续传入节点 Mapper；随后填充单条 VO 时也没有对空端点 ID 和空节点映射做防御。

**解决方案**：`GisPipelineServiceImpl.enrichEndpointNodes` 收集节点 ID 时过滤 `null`，没有任何有效端点 ID 时直接返回，不再调用节点 Mapper；`fillEndpointNode` 对空管网对象、空端点 ID 和空节点映射做空值保护。新增回归测试覆盖历史管网无端点 ID、只有部分端点 ID 和正常双端点补齐三类场景。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineServiceImplTest.java`

## 2026-06-24 管网端点节点不应录入井类业务字段

**现象**：节点管理新增/编辑时，即使节点类型选择“管网端点”，表单仍展示井深、管径、井室尺寸、井底高程、地面高程等井类字段，容易让端点节点被误填成排水井业务数据。

**根因**：`gis_pipeline_node` 已被确认同时承载管网端点坐标和后续节点扩展能力，但前端 `modalSchema` 对所有节点类型使用同一组字段，没有根据 `nodeType` 区分纯端点节点和具备井类业务属性的节点。

**解决方案**：在节点新增/编辑 schema 中增加 `PIPELINE_ENDPOINT` 类型判断，给五个井类字段统一配置依赖 `nodeType` 的显示条件；当节点类型为管网端点时隐藏这些字段，其他节点类型保持原展示。新增前端 schema 单测覆盖隐藏条件和触发字段，避免后续改 schema 时回归。

**相关文件**：`apps/web-antd/src/views/gisControl/pipeline-node/data.tsx`、`apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-schema.test.ts`

## 2026-06-25 企业选择联动园区要处理清空和即时校验

**现象**：GIS 前端表单选择企业后出现表单校验提示；清空企业选择后，原先自动带出的“所属园区”仍保留旧值，没有同步清空。

**根因**：`GisRelationSelector` 单选确认时会通过 `change` / `update:selectedRows` 发出完整企业行对象，清空时会发出 `undefined`；原 `enterprise-park-fill` helper 只在企业行存在非空 `deptId` 时写回园区，清空分支直接返回，导致旧 `deptId` 留在表单模型里。同时 Vben 表单字段在 `update:value` / `change` 时会进入字段校验链路，企业选择这种“联动填园区”的变更不应触发即时校验提示。

**解决方案**：`enterprise-park-fill.ts` 在选择企业时调用 `formApi.setValues({ deptId }, true, false)` 写园区，在清空企业时调用 `formApi.setValues({ deptId: undefined }, true, false)` 清园区，显式关闭本次联动写值校验；同时导出 `enterpriseParkFillFormFieldProps`，让接入联动的企业选择字段设置 `validateOnChange=false`、`validateOnModelUpdate=false`，避免选择企业时触发表单校验。回归测试覆盖清空、无校验写值和 schema 配置。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/enterprise-park-fill.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/enterprise-park-fill.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

## 2026-06-25 企业选择联动不能污染查询栏或整表写值

**现象**：上一轮企业选择带出园区后，选择企业仍可能触发表单校验；标注点查询栏选择企业也会自动带出“所属园区”，导致查询条件产生不需要的联动。

**根因**：`enterprise-park-fill` 使用 `formApi.setValues` 写入 `deptId`，该 API 会合并整张表单值后写回，联动场景只需要改一个字段时容易扩大字段变更面；同时标注点查询 schema 误用了表单联动 helper，把新增/编辑表单的“企业带出园区”行为带到了查询条件。

**解决方案**：`enterprise-park-fill` 改用 `formApi.setFieldValue('deptId', value, false)` 单字段无校验写入或清空园区，避免整表写值；标注点查询栏企业选择器恢复为纯 `GisRelationSelector`，不传 `formApi/onChange/formFieldProps`，只有新增/编辑表单保留联动。回归测试约束查询企业不联动园区，表单企业选择继续关闭即时校验。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/enterprise-park-fill.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/enterprise-park-fill.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

## 2026-06-25 表单 Switch 不能继承整行输入宽度

**现象**：水利设施新增/编辑表单中“支持远程控制”开关随着表单项宽度被拉伸成整行宽度，交互观感不符合 Switch 应保持短固定宽度的控件特征。

**根因**：GIS 弹窗表单在 `commonConfig.componentProps` 中统一设置了 `class: 'w-full'`，用于让 Input、Select、关联选择器等输入控件占满表单列宽；Vben 表单会把公共组件属性传给所有字段，`Switch` 也继承了 `w-full`。

**解决方案**：在水利设施 `controlSupported` 字段 schema 上单独设置 `componentProps.class = 'w-[44px]'`，覆盖公共 `w-full`，让 Switch 保持固定短宽度。回归测试约束表单 Switch 字段必须显式配置固定短宽度。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`

## 2026-06-26 节点名称字段不能用 @TableField 兼容旧列

**现象**：节点管理接口字段从 `nodeName` 改为 `pipelineNodeName` 后，后端实体仍通过 `@TableField("node_name")` 映射旧数据库列；用户明确指出这种做法不符合要求，应直接调整表结构。

**根因**：`nodeName` 是 DOM 标准属性，前端节点对象继续使用该名称容易和 DOM 属性语义冲突；如果后端只改 Java 字段并用 `@TableField` 兼容旧列，会让接口字段、实体字段和数据库字段语义不一致，后续建表或迁移仍保留冲突来源。

**解决方案**：前后端协议统一使用 `pipelineNodeName`；`gis_pipeline_node` 建表字段同步改为 `pipeline_node_name`；移除 `GisPipelineNode.pipelineNodeName` 上的 `@TableField("node_name")`，让 MyBatis-Plus 默认驼峰下划线映射生效。使用 `rg` 约束 GIS 后端、SQL 和前端目录不再出现节点管理旧字段 `nodeName/node_name/getNodeName/setNodeName`。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java`、`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`、`nanda-gis-web/src/api/gis/pipeline-node/model.d.ts`、`nanda-gis-web/src/views/gisControl/pipeline-node/data.tsx`、`nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`

## 2026-07-13 通用附件迁移不能直接把标注主键转为字符串

**现象**：标注专用附件重构为通用附件后，`bizId` 需要统一为 `String` 并优先保存业务编码；如果仅把历史 `marker_id` 转成字符串写入，接口虽然能够落库，但后续按标注编码查询、权限校验和跨业务统一调用都会出现标识语义不一致。

**根因**：通用附件的关联标识不仅是字段类型调整，还要求同一种 `bizType` 固定使用同一种查询策略。历史附件只保存标注主键，而新模型对 `MARKER` 固定使用 `gis_marker.marker_code`；同时历史数据可能存在标注已删除、关联标注不存在或标注编码为空的异常记录，无法安全映射为业务编码。

**解决方案**：升级脚本先联查 `gis_marker` 校验每条历史附件均能找到标注且 `marker_code` 非空，发现异常立即通过 `SIGNAL SQLSTATE '45000'` 终止；校验通过后再将 `biz_type='MARKER'`、`biz_id=marker_code`、`attachment_type='MARKER_IMAGE'` 回填并删除旧关联字段。运行时由 `GisAttachmentBizResolver` 按九类业务编码调用现有 Service 校验对象存在性和访问权限，避免通用附件服务自行复制各业务权限规则。

**相关文件**：`script/sql/update/2026-07-13-gis-attachment-refactor.sql`、`GisAttachmentBizResolver.java`、`GisAttachmentServiceImpl.java`、`GisAttachmentBizResolverTest.java`、`GisAttachmentPolicyTest.java`

## 2026-07-13 本地 Maven 仓库只有 JAR 没有 POM 仍会阻塞构建

**现象**：`imagen-core:0.9.0`、`utilities:0.9.0` 和 `jgridshift-core:1.3` 的 JAR 已存在于本地 Maven 仓库，但运行 GIS 目标测试时仍提示依赖描述符缺失或依赖无法解析。

**根因**：Maven 解析 Reactor 依赖时不仅需要制品 JAR，还需要对应 POM 元数据来构建传递依赖图；本地目录只有 JAR 或保留失败下载标记时，不能视为一个完整可解析的本地制品。

**解决方案**：先核对三个坐标的 JAR 和 POM 是否同时存在；确认 JAR 可用但 POM 缺失后，使用 `mvn install:install-file -DgeneratePom=true` 为每个坐标补齐本地 POM，再重新运行 JDK 25 目标测试和主代码编译。该处理只补全本机 Maven 元数据，不修改项目依赖版本或仓库配置。

**相关文件**：本地 Maven 仓库中的 `org/eclipse/imagen/imagen-core/0.9.0`、`org/eclipse/imagen/utilities/0.9.0`、`it/geosolutions/jgridshift/jgridshift-core/1.3`，以及 `ruoyi-modules/ruoyi-gis/pom.xml`

## 2026-07-14 地图详情主键不能直接作为通用附件业务标识

**现象**：地图弹窗详情接口同时返回 `detail.bizId` 和业务详情记录。若附件页签直接把 `detail.bizId` 传给 `/gis/attachment`，标注、企业、排口、管网、管网节点和监测设备可能使用数字主键查询附件，而后端通用附件固定按业务编码解析，最终出现对象存在但附件列表为空或权限校验失败。

**根因**：地图详情协议中的 `bizId` 面向地图要素详情、收藏和关联查询，允许承载业务主键；通用附件协议中的 `String bizId` 则要求同一种 `bizType` 固定使用同一种业务标识策略，当前九类 GIS 对象统一使用业务编码。两个字段名称相同，但业务语义不同，不能直接复用。

**解决方案**：地图弹窗配置为每类业务声明 `codeField`，附件页签优先读取 `detailRecord[config.codeField]`，缺失时才回退地图摘要的 `detail.code`，最后统一转为字符串；业务编码为空时由共享附件面板显示提示并停止请求。测试必须约束抽屉存在 `attachmentBizId` 计算逻辑，且不得将数字 `detail.bizId` 传给附件面板。

**相关文件**：`nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`、`nanda-gis-web/src/views/gisControl/_shared/attachment-panel.vue`

## 2026-07-14 通用附件不要持久化 URL 字段

**现象**：通用附件表和前端模型仍保留 `fileUrl`、`thumbnailUrl`，附件列表展示 MIME 类型列；如果直接把 OSS 返回 URL 落到 `gis_attachment`，后续 OSS 域名、访问策略或签名策略变化时，附件数据会保存过期 URL。

**根因**：上一轮通用附件重构把标注附件迁移为通用模型时，沿用了旧标注附件表的 URL 字段；但系统已有 `OSS_ID_TO_URL` 翻译组件和 `/resource/oss/listByIds` 查询接口，URL 应由 OSS 当前配置实时派生，而不是由业务表冗余保存。

**解决方案**：`gis_attachment` 删除 `file_url`、`thumbnail_url`，新增 `thumbnail_oss_id`；`GisAttachmentVo.fileUrl`、`thumbnailUrl` 仅作为 `@Translation(type = TransConstant.OSS_ID_TO_URL)` 派生字段，附件列表前端模型不再声明 URL 字段，下载继续走 GIS 鉴权下载接口，预览类 URL 通过 `ossInfo` 查询。附件列表移除 MIME 类型列，操作列固定在右侧。

**相关文件**：`GisAttachment.java`、`GisAttachmentVo.java`、`GisAttachmentServiceImpl.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-14-gis-attachment-url-ossid.sql`、`nanda-gis-web/src/api/gis/attachment/index.ts`、`nanda-gis-web/src/api/gis/attachment/model.d.ts`、`nanda-gis-web/src/views/gisControl/_shared/attachment-panel.vue`

## 2026-07-14 单模块 Maven 测试可能解析到本地旧依赖

**现象**：运行 `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisAttachmentServiceImplTest test` 时，GIS 主代码编译报 `ISysFormLockService.checkOwned(String, String)` 不存在；但源码中的 `ISysFormLockService` 和实现类已经包含该方法。

**根因**：只指定 `-pl ruoyi-gis` 时，Maven 会从本地仓库解析 `ruoyi-system` 依赖，可能拿到旧构建产物，而不是当前工作区 reactor 源码。当前 GIS controller 编译依赖的是最新接口签名，旧本地产物会造成假性编译失败。

**解决方案**：涉及 GIS 模块且依赖当前工作区内 `ruoyi-system`、`ruoyi-common-*` 最新源码的目标测试，应使用 `-pl ruoyi-modules/ruoyi-gis -am` 纳入依赖模块；同时指定单测试类时加 `-Dsurefire.failIfNoSpecifiedTests=false`，避免上游无匹配测试模块失败。

**相关文件**：`ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/*Controller.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`

## 2026-07-14 antdv-next Table 自定义单元格不能使用 customRender

**现象**：管网地图详情的“管网节点”页签虽然已声明点击节点名称打开节点模拟地图详情，但页面仍把节点名称显示为普通文本，无法点击。

**根因**：节点名称列沿用了旧版 Ant Design Vue 的 `customRender({ record })` 写法；当前项目使用 antdv-next，其 Table 列配置只识别 `render(value, record, index)`，因此 Table 回退按 `dataIndex: 'name'` 渲染纯文本。初次修复又把节点详情理解为在同一个抽屉内切换上下文，与用户确认的“父管网详情保留、节点详情作为第二层弹窗打开”交互不一致。

**解决方案**：将节点名称列改为 `render(_value, record)` 返回 link 类型 Button；点击处理只向父页面 emit 节点业务标识，父页面使用独立 `NestedMapPopupDetailDrawer` 打开节点详情，主抽屉保持原管网状态。子 Drawer 不手工设置 `zIndex`，由组件按打开顺序管理叠放。回归测试明确要求使用 `render`、禁止 `customRender` 和固定 `zIndex: 1100`，同时约束节点处理函数不得修改父抽屉 `context` 或调用 `loadDetail()`。

**相关文件**：`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

## 2026-07-14 拓扑展示不能再以 gis_topology_edge 为事实来源

**现象**：管网节点、管网、排口和河道详情需要展示上下游拓扑；如果继续读取 `gis_topology_edge`，业务表变化后还要同步维护拓扑边，且该表后续可能删除。

**根因**：上一版轻量拓扑把人工维护边作为 `/gis/topology` 查询来源，适合维护页面，但不适合作为本轮“管网节点和排口上下游展示”的事实来源。当前确定的管网关系已经存在于 `gis_pipeline.start_node_id/end_node_id` 和 `gis_pipeline_node.node_code`，排口与企业、河道关系也已经在原始业务字段中表达。

**解决方案**：`GisTopologyServiceImpl` 移除 `GisTopologyEdgeMapper` 依赖，保留 `/gis/topology/{bizType}/{bizId}` 路径但实时查询业务表。管网/节点按起终点节点编号递归推导上游接入和下游接出；排口只展示企业、河道和同河道排口；河道展示关联排口。前端共享拓扑面板使用函数型 row key，兼容这些虚拟拓扑边没有 `edgeId` 的情况。

**相关文件**：`GisTopologyServiceImpl.java`、`GisPipelineMapper.java`、`GisTopologyServiceImplTest.java`、`topology-panel.vue`、`pipeline-node-detail-modal.vue`、`pipeline-detail-modal.vue`、`outfall-detail-modal.vue`、`river-detail-modal.vue`、`map-popup-detail-drawer.vue`

## 2026-07-14 轻量 MyBatis-Plus 单测读取 wrapper 参数前需要初始化表信息

**现象**：在轻量单元测试中直接断言 MyBatis-Plus `Wrapper` 条件或参数时，可能出现表信息、lambda 列缓存或 SQL 片段尚未初始化，导致测试不是验证业务逻辑，而是被测试环境基础设施阻塞。

**根因**：这些测试没有完整 Spring/MyBatis 上下文，MyBatis-Plus 的表元信息和 lambda column cache 不一定像运行时一样自动准备好；仅 mock Mapper 后立即读取 wrapper 内部参数，容易触发延迟初始化问题。

**解决方案**：涉及 GIS 轻量 Service 测试时，先用 `GisTestMyBatisPlusUtils.initTableInfo(...)` 初始化相关 Entity 表信息；需要断言 wrapper SQL 或参数前调用 `wrapper.getSqlSegment()` 触发条件构建，再读取参数映射。测试应覆盖“业务表推导”契约本身，避免被拓扑表或测试基础设施偶然状态影响。

**相关文件**：`GisTopologyServiceImplTest.java`、`GisPipelineServiceImplTest.java`、`GisTestMyBatisPlusUtils.java`

## 2026-07-15 Mockito 校验 updateById 时需要显式实体泛型

**现象**：GIS 三期配置管理服务测试在编译阶段报 `对updateById的引用不明确`，失败位置出现在 `verify(collectTaskMapper).updateById(argThat(...))`。

**根因**：MyBatis-Plus 的 Mapper 存在多个 `updateById` 候选签名，Mockito 的 `argThat` 未声明目标泛型时，Java 编译器无法从 lambda 推断应匹配实体对象参数还是集合参数。

**解决方案**：对 Mockito matcher 显式指定实体泛型，例如 `ArgumentMatchers.<GisDeviceCollectTask>any()` 和 `ArgumentMatchers.<GisDeviceCollectTask>argThat(...)`。后续涉及 `BaseMapperPlus.updateById` 的轻量单测，如果不用 `ArgumentCaptor`，应显式限定 matcher 类型。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceConfigServiceImplTest.java`

## 2026-07-15 新增控制器权限必须同步补 SQL 按钮权限

**现象**：GIS 三期监测数据控制器新增 `/gis/monitor-data/simulate` 接口并声明 `@SaCheckPermission("gis:monitorData:simulate")`，但 `script/sql/gis.sql` 只初始化了 latest、history、write 三个监测数据按钮权限，SQL 契约测试补充断言后失败。

**根因**：Task 1 先落菜单和字典时还没有真实控制器实现，后续 Task 3 增加模拟写入接口后没有同步回查初始化 SQL 和存量升级 SQL，导致接口权限与菜单按钮权限漂移。

**解决方案**：控制器新增或调整 `@SaCheckPermission` 后，需要同步检查 `script/sql/gis.sql`、对应 `script/sql/update/*.sql` 和控制器契约测试。监测数据本轮已补充 `gis:monitorData:simulate` 按钮，并在增量 SQL 中补齐 latest、history、write、simulate 四个监测数据按钮权限。

**相关文件**：`GisMonitorDataController.java`、`GisPhase3ControllerPolicyTest.java`、`GisPhase3SqlPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

## 2026-07-15 GIS三期无设备阶段业务底座

**现象**：真实设备、视频平台和控制网关尚未到场或未提供联调账号时，监测汇总、预警闭环、视频控制和远程控制业务仍需要先完成后端开发与演示。

**根因**：协议接入、视频平台调用和控制网关下发属于外部适配边界；监测数据落库、最新值维护、设备状态、预警处置、通知日志、控制指令记录和看板汇总属于业务边界。如果等待真实设备到场后再建立业务表和服务，会推迟预警、看板和处置闭环开发，也容易让协议适配器直接写散表绕过统一业务链路。

**解决方案**：先实现三期业务表、统一监测写入服务、手工/模拟数据入口、设备状态日志、预警规则与处置闭环、视频通道配置、控制指令记录和看板汇总接口；无设备阶段的接入测试、采集任务运行、云台和远程控制只记录业务请求或返回未执行状态，不连接真实协议、不调用真实视频平台、不下发真实控制指令。后续 HTTP、MQTT、WebSocket、Modbus、GB28181 或第三方视频平台适配器接入时，监测数据必须调用 `IGisMonitorDataWriteService`，不要绕过原始数据、历史数据、最新数据、设备状态和预警计算链路。

**相关文件**：`GisMonitorDataWriteServiceImpl.java`、`GisWarningEvaluateServiceImpl.java`、`GisDashboardServiceImpl.java`、`GisVideoChannelServiceImpl.java`、`GisControlCommandServiceImpl.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

## 2026-07-15 三期 decimal 静态扫描存在既有字段例外

**现象**：执行 `rg -n "decimal\\(" script/sql/gis.sql script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql` 时，会命中 `script/sql/gis.sql` 中 `gis_layer_config.opacity decimal(5, 2)`。

**根因**：`gis_layer_config.opacity` 是二期前已存在的图层透明度字段，不属于三期新增业务表。三期 SQL 契约测试已经按三期表块校验新增表不使用 `decimal`，但全文件文本扫描无法区分历史表和本轮新增表。

**解决方案**：三期验收以 `GisPhase3SqlPolicyTest` 对 13 张三期表的表块级 `decimal` 禁止规则为准；全文件 `decimal(` 扫描保留 `gis_layer_config.opacity` 为既有例外。除非后续单独规划历史 SQL 类型治理，不要在三期收口中修改该既有图层字段。

**相关文件**：`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`、`GisPhase3SqlPolicyTest.java`

## 2026-07-15 三期前端聚焦测试不要使用 pnpm test:unit -- 文件参数

**现象**：在 `nanda-gis-web` 中执行 `pnpm test:unit -- src/views/gisControl/_shared/__tests__/business-detail-topology.test.ts src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts` 时，Vitest 实际运行了 38 个测试文件，并暴露既有 `map-popup-simulator` 与 `global-search` 测试失败；直接调用 `pnpm exec vitest run --dom ...` 才能只跑指定文件。

**根因**：项目 `package.json` 中 `test:unit` 脚本为 `vitest run --dom`，通过 pnpm 脚本转发参数时，本轮环境下没有按预期限制测试文件集合；而仓库当前已有非本轮三期范围的失败测试，使用该命令会把既有基线误判为三期变更问题。

**解决方案**：三期前端验收使用 `pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`；类型检查使用 `pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0` 后过滤三期路径；同时记录全量 typecheck 仍失败于 workflow 等既有非 GIS 基线，不能声称全量 typecheck 通过。

**相关文件**：`nanda-gis-web/package.json`、`nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`

## 2026-07-15 三期 update SQL 必须同步字典全集

**现象**：提交 `fe57bb49` 后三期继续新增权限、字典和菜单，`script/sql/gis.sql` 已包含三期全量内容，但 `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql` 只保留了 3 组字典，缺少设备接入、采集、指标、预警处置、通知、视频和控制等字典初始化。

**根因**：三期 Task 1 先落基础 SQL，后续 Task 2-7 扩展控制器、枚举和前端字典时只补了全量 SQL 或局部权限，没有把同一批 `sys_dict_type/sys_dict_data` 初始化完整同步到存量升级脚本。原 SQL 契约测试只检查全量 SQL 的少量代表字典，未约束 update SQL 的三期字典全集。

**解决方案**：将三期 20 组字典的删除清单、`sys_dict_type` 和 `sys_dict_data` 初始化同步写入 update 脚本，并扩展 `GisPhase3SqlPolicyTest`：从三期控制器反射 `@SaCheckPermission` 校验全量 SQL 与 update SQL 均包含权限；用三期字典清单校验两份 SQL 均包含字典类型和值初始化。

**相关文件**：`GisPhase3SqlPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

## 2026-07-15 管网和节点导入不能直接使用当前部门作为所属园区

**现象**：企业用户或非园区部门用户导入管网、节点 Excel 时，导入记录的 `deptId` 写成了当前登录人的部门 ID，而不是其上级园区部门 ID，导致所属园区和数据权限边界不符合“所属园区”口径。

**根因**：`GisPipelineServiceImpl.importExcelRows` 和 `GisPipelineNodeServiceImpl.importExcelRows` 直接调用 `LoginHelper.getDeptId()`。GIS 的 `deptId/dept_id` 字段语义已经收口为“所属园区 ID（部门 ID）”，当前用户部门可能是企业或其他下级部门，不能直接作为园区 ID。

**解决方案**：新增 `GisParkDeptResolver`，当前登录部门类别为 `region` 时直接使用当前部门，否则通过 `ISysDeptService.selectDeptById` 沿父级部门链查找最近 `deptCategory=region` 的部门；未能解析园区时抛业务异常，避免继续写入错误归属。管网和节点导入统一调用该解析器，并补充两个服务回归测试。

**相关文件**：`GisParkDeptResolver.java`、`GisPipelineServiceImpl.java`、`GisPipelineNodeServiceImpl.java`、`GisPipelineServiceImplTest.java`、`GisPipelineNodeServiceImplTest.java`

## 2026-07-15 管网导入长度补算不能覆盖Excel长度

**现象**：管网 Excel 中已经填写 `length` 时，如果导入链路仍按起点和终点节点经纬度重新计算，会覆盖人工维护或外部系统提供的管段长度；但当 `length` 为空时，导入后的管网长度又缺少可用默认值。

**根因**：管网导入原先只执行 `pipeline.setTotalLength(bo.getLength())`，没有按节点坐标补算空长度；新增补算能力时如果不先判断 Excel 值，会把“补缺省值”误做成“统一重算长度”。

**解决方案**：导入时优先返回 Excel 的 `length`；仅对 `length == null` 的导入行收集起点和终点节点编码，批量调用 `GisPipelineNodeMapper.selectVoMapByNodeCodes` 查询节点表。起终点节点均存在且经纬度完整时按 Haversine 球面距离计算并四舍五入到 0.1 米；节点缺失或坐标不完整时保持长度为空，避免写入臆测值。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineNodeMapper.java`、`GisPipelineServiceImplTest.java`

## 2026-07-15 管网导入长度补算必须校验经纬度范围

**现象**：测试导入数据中出现非法经纬度后，管网长度补算得到数百万米级别的异常距离，写入 `totalLength` 后会污染管网长度数据。

**根因**：管网导入补算逻辑只判断节点经纬度是否非空，没有校验经度范围 `[-180, 180]`、纬度范围 `[-90, 90]`，也没有排除非有限数。Haversine 公式本身不会识别业务非法坐标，输入越界值仍会计算出一个数学距离。

**解决方案**：将补算前置条件升级为合法坐标校验：经度必须为有限数且在 `[-180, 180]`，纬度必须为有限数且在 `[-90, 90]`。起点或终点任一坐标非法时，不执行距离计算，导入长度保持为空；Excel `length` 非空时仍按 Excel 值优先。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineServiceImplTest.java`

## 2026-07-15 管网周边设施不能按中心点查询

**现象**：管网详情页或地图辅助面板以 `bizType=PIPELINE&bizId=...` 调用 `/gis/map/nearby` 查询周边设施时，后端按源要素中心点解析，最终抛出“周边查询中心点不能为空”。

**根因**：管网是线要素，`pipelineDetail` 明确将地图详情的 `longitude/latitude` 置空；但 `queryNearby` 原实现只支持单中心点，没有针对管网起点和终点节点建立距离锚点。

**解决方案**：周边查询内部从单中心点升级为锚点列表。显式传入 `longitude/latitude` 时继续优先；未传显式中心点且源要素为管网时，复用详情中补齐的 `startNode/endNode`，把起点和终点节点合法坐标作为两个锚点，候选点按到两个端点的最小距离过滤和排序。响应字段保持兼容，`centerLongitude/centerLatitude` 返回第一个有效锚点。

**相关文件**：`GisMapServiceImpl.java`、`GisMapServiceImplTest.java`、`docs/superpowers/specs/2026-07-15-gis-map-nearby-pipeline-endpoints-design.md`

## 2026-07-16 GIS 模块不能直接依赖 system 模块

**现象**：`ruoyi-gis` 直接依赖 `ruoyi-system`，并在 Controller 和 Service 中引用 `ISysFormLockService`、`ISysOssService`、`ISysDeptService`、`SysOssVo`、`SysOssExt`、`SysDeptVo` 等 system 内部类型。

**根因**：早期 GIS 为了快速复用系统能力，绕过 `ruoyi-api` 直接注入 system 内部 Service，导致模块边界被打穿，system 内部 VO/Entity 变动会影响 GIS 编译。

**解决方案**：跨模块能力必须先在 `ruoyi-api` 暴露窄接口和 DTO，再由 `ruoyi-system` 实现。GIS 主代码只允许引用 `org.dromara.system.api` 与 `org.dromara.system.api.domain`，并通过策略测试禁止 `org.dromara.system.service` 和 `org.dromara.system.domain` 回流。

**相关文件**：`ruoyi-api/src/main/java/org/dromara/system/api/*`、`ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/*`、`ruoyi-modules/ruoyi-gis/pom.xml`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java`

## 2026-07-17 预警记录列表必须按目标对象过滤

**现象**：排口地图弹窗按 `targetType=OUTFALL`、`targetId=排口ID` 查询预警记录时，如果后端查询 wrapper 不使用这两个字段，可能返回同企业或全局范围的其他预警，弹窗“排口预警记录”与当前排口不一致。

**根因**：`GisWarningRecordServiceImpl` 的查询构造只覆盖了预警状态、企业、设备等常用列表条件，没有同步纳入三期预警模型中的目标对象字段，导致前端传参存在但服务层未过滤。

**解决方案**：在预警记录查询 wrapper 中加入 `targetType`、`targetId` 条件，并补充服务测试覆盖同一企业下不同目标对象的隔离查询。后续新增目标对象维度查询时，前后端参数和 Service wrapper 必须一起验证。

**相关文件**：`GisWarningRecordServiceImpl.java`、`GisWarningServiceImplTest.java`、`map-popup-detail-drawer.vue`

## 2026-07-17 轻量测试新增实体时需要初始化 MyBatis-Plus 表信息

**现象**：排口弹窗聚合服务测试新增监测最新、监测历史、预警记录和设备绑定 wrapper 断言后，轻量单测可能因 Lambda 列缓存或表信息未初始化而失败，错误看起来像业务查询构造失败。

**根因**：该类测试没有启动完整 MyBatis 上下文，新增参与 wrapper 的实体类不会自动进入 MyBatis-Plus `TableInfoHelper` 缓存；读取 lambda wrapper SQL 或参数时会触发列缓存解析。

**解决方案**：在测试初始化中显式调用 `GisTestMyBatisPlusUtils.initTableInfo(...)` 注册新增实体，并通过测试覆盖排口聚合接口所需的最新读数、历史排放、超标次数和预警统计。后续轻量服务测试只要新增 wrapper 实体，就同步初始化表信息。

**相关文件**：`GisMapServiceImplTest.java`、`GisMonitorDataLatest.java`、`GisMonitorDataHistory.java`、`GisWarningRecord.java`、`GisDeviceBind.java`

## 2026-07-17 地图弹窗详情缺字段不能默认新增同对象接口

**现象**：排口地图弹窗增强时新增了 `/gis/map/outfall-dashboard/{outfallId}` 聚合接口，前端打开排口详情时需要先拿 `/gis/map/feature-detail` 再请求 dashboard。用户确认口径为“不新增接口，缺什么字段就在原接口上加”，专用接口需要撤销。

**根因**：把“排口弹窗需要更多展示字段”误判为“需要新的排口聚合详情接口”，导致同一个排口详情存在两个读取入口。前端首开时多一次请求也扩大了时序问题，和地图弹窗统一详情入口的设计不一致。

**解决方案**：删除 dashboard Controller/Service/VO 和前端 API 封装，将 `latestReadings`、`currentRealtimeFlow`、`onlineStatus`、`warningStatus`、`historicalDischargeTotal`、`exceedCount`、`warningCount`、`openWarningCount` 等字段补到 `/gis/map/feature-detail` 的 `OUTFALL` 详情 VO。后续地图弹窗单对象详情缺展示字段时，优先扩展对应 `bizType` 的 detail VO；只有跨对象大屏聚合或独立权限缓存需求才设计新接口。

**相关文件**：`GisMapServiceImpl.java`、`GisMapController.java`、`IGisMapService.java`、`map-popup-detail-drawer.vue`、`src/api/gis/map-popup-simulator/index.ts`

## 2026-07-20 地图弹窗节点接入接出管信息必须由详情接口返回

**现象**：地图模拟弹窗打开排水节点详情时，基础信息里的“接入管信息”“接出管信息”能展示关联管网，但核心信息区的“接入管数量”“接出管数量”显示为空。

**根因**：节点核心数量字段读取 `/gis/map/feature-detail` 返回的业务详情 VO，而基础信息中的接入/接出管列表曾由前端调用 `/gis/map/relations` 后再查询每条管网详情，并通过 `startNodeId/endNodeId` 实时分类推导。前端推导绕过了详情接口契约，且派生字段只放 `summary` 会让弹窗详情字段来源分裂。

**解决方案**：在后端 `PIPELINE_NODE` 的 `/gis/map/feature-detail` 中按节点编码查询启用管网：`end_node_id == 当前节点编码` 作为接入管，`start_node_id == 当前节点编码` 作为接出管；通过 `GisPipelineNodeVo` 的 setter 显式写入 `inletCount/outletCount/nodeInletPipelines/nodeOutletPipelines`。企业、排口等详情派生字段同样直接写入对应 detail VO，`/gis/map/feature-detail` 详情 VO 中移除 `summary` 字段，不再使用 Map 与反射合并详情字段。前端地图模拟弹窗移除节点专用的 `/gis/map/relations` 与管网详情反查推导，当前详情基础信息和核心数量统一消费 `detail` VO 字段。

**相关文件**：`GisMapServiceImpl.java`、`GisEnterpriseVo.java`、`GisOutfallVo.java`、`GisPipelineNodeVo.java`、`GisMapServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/*.test.ts`

## 2026-07-20 地图弹窗检索项不能继续暴露 summary 字段

**现象**：`/gis/map/feature-detail` 已移除 `summary` 后，`GisMapSearchItemVo` 仍保留 `Map<String, Object> summary`，导致地图检索、关联设施、周边设施和收藏项仍可能返回嵌套摘要，前端模拟弹窗也保留了 `record.summary` 读取兜底。

**根因**：地图弹窗的接口收口只先处理了详情壳对象，未同步收口复用 `GisMapSearchItemVo` 的搜索、关联、周边结果项；原 Service 通过 `searchSummary(...)` 构造 Map 后写入 VO，使展示字段无法形成显式接口契约。

**解决方案**：从 `GisMapSearchItemVo` 移除 `summary`，地图项只保留定位和检索元信息，新增 `detail` 对象承载企业、排口、应急池、河道、水利设施、管网、节点、设备、标注等业务 VO；`GisMapFavoriteVo` 继承同一地图项结构。`GisMapServiceImpl` 改为按业务 VO 类型直接 `item.setDetail(业务VO)`，周边管网距离计算从 `detail` 中的 `GisPipelineVo.startNode/endNode` 读取坐标。前端地图弹窗类型删除 `summary?: Record<string, unknown>` 和顶层业务字段，关联卡片和节点格式化统一读取 `record.detail`。

**相关文件**：`GisMapSearchItemVo.java`、`GisMapFavoriteVo.java`、`GisMapServiceImpl.java`、`GisMapFeatureDetailPolicyTest.java`、`GisMapServiceImplTest.java`、`nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`

## 2026-07-20 SCJ-RTU01设备上传不能用业务异常阻断ACK

**现象**：SCJ-RTU01 真实设备按固定 `POST /data/upload` 上报 JSON 后，如果服务端因为未知设备、无指标配置、单个指标重复或超范围等业务问题直接返回错误，设备会按协议认为响应异常并重发，导致现场重复请求持续堆积。

**根因**：设备协议 ACK 和 GIS 业务入库结果属于不同边界。设备只需要收到包含 `ST`、`TM`、`MARK`、`SERIAL` 的协议响应确认链路可达，而设备编号维护、`source_field` 指标映射、监测数据合法性和预警计算属于服务端业务处理，不能用业务异常影响设备传输确认。

**解决方案**：`/data/upload` 控制器返回普通 JSON ACK，不使用 `R<T>` 包装；`MARK` 固定返回 `1`，`ST/SERIAL` 尽量沿用请求值，`TM` 使用服务端时间。解析服务通过 `ST` 匹配 `gis_monitor_device.device_code`，按设备类型读取启用指标配置并用 `source_field` 匹配上报字段，逐项调用 `IGisMonitorDataWriteService.write(...)`；未知设备、无指标配置、非法 JSON 和部分指标写入失败只记录 `gis_device_raw_data` 的失败或部分成功状态，不阻断 ACK。

**相关文件**：`GisScjRtu01DataUploadController.java`、`GisScjRtu01UploadServiceImpl.java`、`GisMonitorDeviceMapper.java`、`GisDeviceMetricConfigMapper.java`、`GisScjRtu01UploadServiceImplTest.java`

## 2026-07-21 SCJ-RTU01 HTTP真实联调原始数据粒度和latest更新问题

**现象**：SCJ-RTU01 真实 HTTP 报文一次上报同时包含 `Q`、`PH` 等多个指标时，原实现会按指标分别调用统一写入服务并各自插入一条 `gis_device_raw_data`；真实联调还发现 `/data/upload` 免登录入口没有当前登录上下文，已有 latest 更新时使用带部门数据权限的 `latestMapper.updateById(...)` 可能更新不到记录或触发权限上下文异常。

**根因**：协议适配器和统一写入服务都默认自己负责保存原始数据，缺少“外部已保存 raw 后复用 `raw_data_id`”的入参边界，导致同一份上报报文被拆成多条原始数据。latest Mapper 已接入 `GisDeptDataPermissionMapper`，普通 `updateById` 适合后台登录用户操作，但设备主动上报链路使用 `@SaIgnore`，不能依赖登录用户部门数据权限。

**解决方案**：`GisMonitorDataWriteBo` 新增 `rawDataId`，统一写入服务在传入已有 `rawDataId` 时只复用该原始数据主键，不再重复插入 raw；`GisScjRtu01UploadServiceImpl` 改为一次报文先插入一条 raw，多指标写入 history/latest 时共用同一个 `raw_data_id`，部分指标失败时把同一条 raw 更新为 `PARTIAL_SUCCESS`。`GisMonitorDataLatestMapper` 增加按主键更新且不应用登录用户数据权限的专用入口，设备上报写 latest 统一改用该入口。

**相关文件**：`GisMonitorDataWriteBo.java`、`GisMonitorDataWriteServiceImpl.java`、`GisMonitorDataLatestMapper.java`、`GisScjRtu01UploadServiceImpl.java`、`GisMonitorDataWriteServiceImplTest.java`、`GisScjRtu01UploadServiceImplTest.java`

## 2026-07-21 HTTP设备接入不能按品牌扩散公网接口

**现象**：SCJ-RTU01 已占用固定 `POST /data/upload` 后，后续如果每接入一个 HTTP 品牌就新增一个公网接口，会导致 Nginx 转发规则、控制器权限豁免、ACK 规则和原始数据落库逻辑重复，且同一协议设备的接口冲突会越来越难治理。

**根因**：入口层和品牌协议解析层职责没有拆开。SCJ 首版服务同时承担 HTTP 入口、JSON 解析、协议识别、设备匹配、指标映射和 ACK 生成，导致“新增品牌”容易被误判成“新增接口”。

**解决方案**：保留单一 `/data/upload`，Controller 只依赖 `IGisHttpDeviceUploadService` 门面；门面解析 JSON 后按 `IGisHttpDeviceUploadAdapter` 分发。字段扁平或点路径可表达的设备统一走通用 HTTP JSON adapter；经后续设备文档口径修正，通用 adapter 只按顶层 `ST` 识别设备、顶层 `TT` 解析采集时间，并继续通过 `gis_device_metric_config.source_field` 写入 `IGisMonitorDataWriteService`。新增复杂品牌时只新增 adapter，不新增公网入口，不绕过 raw/history/latest/预警链路。

**相关文件**：`GisScjRtu01DataUploadController.java`、`IGisHttpDeviceUploadService.java`、`GisHttpDeviceUploadServiceImpl.java`、`IGisHttpDeviceUploadAdapter.java`、`GisHttpDeviceUploadContext.java`、`GisScjRtu01UploadServiceImpl.java`、`GisGenericHttpJsonUploadAdapter.java`、`GisHttpDeviceUploadServiceImplTest.java`、`GisGenericHttpJsonUploadAdapterTest.java`

## 2026-07-21 HTTP原始上报数据必须关联接入配置

**现象**：HTTP 多品牌入口统一到 `/data/upload` 后，`gis_device_raw_data` 虽然能记录设备、协议、原始报文和解析状态，但无法直接追溯本次上报命中了哪一条 `gis_device_access_config`。后续排查同协议多品牌、同品牌多配置或配置停用问题时，只靠 raw 内容和 deviceId 不够稳定。

**根因**：设备接入配置首版只服务于后台配置管理和采集任务，HTTP 主动上报 adapter 没有读取 `gis_device_access_config`，也没有把配置 ID 写入 raw。这样配置表、协议适配器和原始数据审计形成了断层。

**解决方案**：新增 HTTP 接入配置解析器，按固定 `config_code + protocol_type=HTTP + enabled=0 + status=0` 解析配置 ID。SCJ-RTU01 adapter 使用 `SCJ_RTU01_HTTP`，通用 JSON adapter 使用 `HTTP_GENERIC_JSON`，保存 raw 时写入 `accessConfigId`。全量 SQL 和三期增量 SQL 初始化这两条配置，并由 `GisPhase3SqlPolicyTest` 校验两份脚本都包含配置编号、`DIRECT/HTTP` 和统一 `/data/upload` 入口。

**相关文件**：`GisHttpDeviceAccessConfigResolver.java`、`GisDeviceAccessConfigMapper.java`、`GisScjRtu01UploadServiceImpl.java`、`GisGenericHttpJsonUploadAdapter.java`、`GisPhase3SqlPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

## 2026-07-21 字段扁平的HTTP设备不应保留品牌专用adapter

**现象**：SCJ-RTU01 报文字段虽然是大写 `ST/TT/Q/PH`，但结构仍是扁平 JSON，和通用 HTTP JSON adapter 的设备编号候选字段、采集时间候选字段、指标 `source_field` 映射能力完全匹配。继续保留 SCJ 专用 adapter 会让同一种通用格式出现两套处理链路。

**根因**：最初先按真实设备文档快速接入，SCJ 服务承担了协议 ACK、设备匹配、指标映射和 raw 记录。后续多品牌兼容完成后，通用 adapter 已覆盖这些能力，但没有及时撤销 SCJ 专用 adapter 和 `SCJ_RTU01_HTTP` 配置，导致设计上仍有品牌分叉。

**解决方案**：删除 `IGisScjRtu01UploadService`、`GisScjRtu01UploadServiceImpl` 和对应测试，固定入口控制器改名为通用 HTTP 设备上传控制器。SCJ 报文由 `GisGenericHttpJsonUploadAdapter` 通过 `ST` 识别设备、`TT` 解析采集时间，并按指标配置 `source_field=Q/PH/...` 写入统一监测数据。SQL 只保留 `HTTP_GENERIC_JSON` 接入配置，增量 SQL 按旧配置 ID 清理历史 SCJ 专用配置。

**相关文件**：`GisHttpDeviceDataUploadController.java`、`GisGenericHttpJsonUploadAdapter.java`、`GisGenericHttpJsonUploadAdapterTest.java`、`GisPhase3ControllerPolicyTest.java`、`GisPhase3SqlPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`

## 2026-07-21 监测设备安装位置应映射当前启用绑定

**现象**：监测设备新增/编辑表单中的“安装位置”原来是普通文本输入，但实际业务语义是设备绑定到企业、排口、河道、管网节点等业务点位。用户希望在新增和修改设备时顺手绑定，但该绑定不必填，可后续再维护。

**根因**：`gis_monitor_device.install_location` 和 `gis_device_bind` 当前启用绑定同时表达位置相关信息，前端把安装位置作为独立文本字段会让数据来源分裂；如果只改前端而不移除后端字段、SQL 和地图弹窗字段映射，接口仍会继续暴露旧概念。

**解决方案**：监测设备 BO 新增可选 `bindTargetType/bindTargetId`，保存时两者都不传则不处理绑定，两者同时传入才维护该设备当前启用绑定，只传一项抛业务异常；修改时传入不同目标会把旧启用绑定置为解除并插入新启用绑定。设备查询响应补当前启用绑定字段供编辑回显和列表展示，前端新增/编辑将“安装位置”改为目标类型 + `GisDeviceBindTargetSelector`，字段不必填；原 `installLocation/install_location` 已从 Entity、BO、VO、前端模型、列表/详情、地图弹窗字段映射和全量 SQL 移除。轻量单测中新增 `GisDeviceBind` 的 LambdaQueryWrapper 时，需要用 `GisTestMyBatisPlusUtils.initTableInfo(GisDeviceBind.class)` 初始化表信息。

**相关文件**：`GisMonitorDeviceBo.java`、`GisMonitorDeviceVo.java`、`GisMonitorDeviceServiceImpl.java`、`GisMonitorDeviceServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`、`nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`、`nanda-gis-web/src/api/gis/monitor-device/model.d.ts`

## 2026-07-21 监测数据列表不应直接展示关联主键

**现象**：监测数据最新/历史列表原来只展示 `deviceId` 和 `enterpriseId`，现场查看数据时无法直接判断来自哪个设备编码、设备名称和企业；如果只在前端改列名，接口仍没有稳定的关联对象展示数据来源。

**根因**：`GisMonitorDataLatestVo` 和 `GisMonitorDataHistoryVo` 首版只保留设备和企业主键，没有像其他 GIS 关联响应一样补齐关联对象。前端列表只能消费主键字段，展示体验和关联对象口径不一致。

**解决方案**：最新/历史监测数据 VO 增加 `device` 设备对象和 `enterprise` 企业对象字段；查询分页和列表时收集当前结果集 `deviceId/enterpriseId`，分别批量调用 `GisMonitorDeviceMapper.selectVoByIds` 与 `GisEnterpriseMapper.selectVoByIds` 回填关联 VO。前端监测数据模型增加 `device?: GisMonitorDeviceVO` 和 `enterprise?: GisEnterpriseVO`，列表展示 `device.deviceCode`、`device.deviceName` 和 `enterprise.enterpriseName`，不再把设备 ID、企业 ID 作为主展示列。

**相关文件**：`GisMonitorDataLatestVo.java`、`GisMonitorDataHistoryVo.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisMonitorDataQueryServiceImplTest.java`、`nanda-gis-web/src/api/gis/monitor-data/model.d.ts`、`nanda-gis-web/src/views/gisControl/monitor-data/index.vue`

## 2026-07-21 HTTP设备上报早期异常不能只打日志

**现象**：设备上报非法 JSON、空内容、无适配器支持或 adapter 未预期异常时，协议 ACK 仍会返回 `MARK=1`，但后台只能从应用日志排查，`gis_device_raw_data` 没有对应失败记录；现场联调时日志滚动后很难追溯具体原始报文和失败原因。

**根因**：早期异常发生在 HTTP 上传门面解析和 adapter 分发阶段，尚未进入通用 adapter 的 `saveRaw(...)` 逻辑。原设计只覆盖了设备不存在、无指标配置、部分指标写入失败等 adapter 内业务异常，没有把门面层失败纳入 raw 审计边界。

**解决方案**：`GisHttpDeviceUploadServiceImpl` 注入 `GisDeviceRawDataMapper` 和 `GisHttpDeviceAccessConfigResolver`，在 JSON 解析失败、payload 为空、无 adapter 支持和 adapter 抛出运行时异常时写入一条 `gis_device_raw_data`，`protocol_type=HTTP`、`access_config_id=HTTP_GENERIC_JSON`、`parse_status=FAILED`、`error_message` 写具体原因；raw 落库自身异常只打 warn，不影响设备 ACK。新增只读 `/gis/device-raw-data` 后台查询接口和前端“设备上报记录”页面，方便按设备、协议、解析状态、错误信息和接收时间追溯。

**相关文件**：`GisHttpDeviceUploadServiceImpl.java`、`GisDeviceRawDataController.java`、`GisDeviceRawDataServiceImpl.java`、`GisDeviceRawDataVo.java`、`GisHttpDeviceUploadServiceImplTest.java`、`GisDeviceRawDataServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/device-raw-data/index.vue`、`script/sql/gis.sql`

## 2026-07-21 HTTP指标映射不能只按设备类型判断

**现象**：A 品牌水质仪可能用 `BAT` 表示电池电量，B 品牌可能用 `POWER` 表示电池电量，甚至 B 品牌的 `BAT` 可能代表其他指标。如果通用 HTTP JSON adapter 只按 `deviceType + sourceField` 映射，同一设备类型下的品牌字段会互相冲突。

**根因**：`gis_device_metric_config` 首版只有 `device_type` 和 `source_field`，且 SQL 使用 `device_type + metric_code` 唯一键，等价于同一设备类型只能有一套指标字段映射。品牌、型号、接入配置和单设备差异都无法表达，统一写入服务再按 `deviceType + metricCode` 校验时也会遇到多条配置歧义。

**解决方案**：指标配置增加可选作用域 `device_id/access_config_id/device_brand/device_model`。通用 HTTP JSON adapter 查询当前设备作用域下的候选配置，同一 `sourceField` 多条命中时按设备专属、接入配置、品牌、型号、默认配置打分选择最具体映射，并把命中的 `metricConfigId` 传给统一写入服务。SQL 去掉旧 `device_type + metric_code` 唯一键，改为作用域索引；同一作用域下重复指标编码由服务层校验。

**相关文件**：`GisDeviceMetricConfig.java`、`GisDeviceMetricConfigMapper.java`、`GisGenericHttpJsonUploadAdapter.java`、`GisMonitorDataWriteBo.java`、`GisMonitorDataWriteServiceImpl.java`、`nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`、`script/sql/gis.sql`

## 2026-07-21 HTTP指标来源字段和系统指标编码必须分层

**现象**：水质仪等设备在系统内已经约定标准指标编码，例如 `VT` 表示电压；但不同设备可能上报 `VT`、`A` 或 `DATA.A`。如果代码把设备原始字段直接当作系统指标编码，历史数据、最新数据、预警规则和看板会出现同一指标多套编码。

**根因**：`sourceField` 是设备协议层字段，可能是扁平字段，也可能是 JSON 路径；`metricCode` 才是系统统一指标编码。早期 `GisHttpDeviceUploadContext.valueAsText` 只按扁平大写字段取值，无法表达嵌套 JSON 结构，也容易让后续适配误以为需要为每种结构新增 adapter。

**解决方案**：保持 `gis_device_metric_config.source_field` 表示设备原始字段或点路径，`metric_code` 表示系统标准指标编码。通用 HTTP JSON 上下文支持大小写兼容的扁平字段和点路径读取，例如 `DATA.A`，adapter 取到值后仍按配置的 `metricCode` 写入统一监测数据服务。数组型或更复杂结构暂不预设表达式，拿到真实报文后再扩展路径语法和测试。

**相关文件**：`GisHttpDeviceUploadContext.java`、`GisGenericHttpJsonUploadAdapterTest.java`、`nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`、`nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`

## 2026-07-21 多品牌真实库联调不能只测单测mock

**现象**：真实联调需要模拟 3 台品牌设备进入数据库；设备编码字段和采集时间字段经用户修正后统一固定为顶层 `ST/TT`，三台设备分别使用扁平字段、嵌套对象和短字段嵌套对象上报同一组指标。如果只跑 adapter 单测，无法证明设备档案、指标配置、raw、history、latest 和接入配置 ID 在真实库中能形成闭环。

**根因**：前序需求描述曾把 B/C 的设备编码字段理解为 `SN/NO`，但真实协议固定使用 `ST` 表示设备编码、`TT` 表示采集时间；品牌差异只应体现在指标来源字段或 JSON 点路径上。真实数据库中的指标配置必须按设备作用域维护 `source_field -> metric_code`，否则多品牌字段差异不会真正参与落库链路。

**解决方案**：通用 HTTP JSON adapter 收口为只识别 `ST` 设备编码和 `TT` 采集时间，并补充单测约束 `SN/NO/DEVICECODE/COLLECTTIME` 不再作为通用协议字段。真实开发库中写入 `品牌A-模拟设备/GIS-SIM-A-001`、`品牌B-模拟设备/GIS-SIM-B-001`、`品牌C-模拟设备/GIS-SIM-C-001`，每台设备各维护 17 条 `HTTP_GENERIC_JSON` 指标配置。通过真实 `POST /data/upload` 上报 A 扁平字段、B 嵌套字段、C 嵌套短字段，三份报文顶层均使用 `ST/TT`，最终数据库复核三台设备各 `raw=1/history=17/latest=17`，raw 状态均为 `SUCCESS` 且 17 个系统标准 `metric_code` 完整。

**相关文件**：`GisGenericHttpJsonUploadAdapter.java`、`GisGenericHttpJsonUploadAdapterTest.java`、`gis_monitor_device`、`gis_device_metric_config`、`gis_device_raw_data`、`gis_monitor_data_history`、`gis_monitor_data_latest`

## 2026-07-21 后台展示关联名称不能只改前端列字段

**现象**：设备指标配置、设备上报记录和监测数据列表如果直接把 `deviceId/accessConfigId/rawDataId` 改成更友好的列名，页面仍然只能展示主键；监测数据页还不是 `Phase3CrudPage`，不能直接复用共享详情弹窗配置。

**根因**：接口响应中缺少指标配置的 `device/accessConfig` 对象和上报记录的 `accessConfig` 对象，前端没有稳定的名称数据源；同时 GIS VO 嵌套对象如果不加 `@ExcelIgnore`，后续导出可能被 Excel 扫描为对象字段并缺少 converter。

**解决方案**：后端在 `GisDeviceMetricConfigServiceImpl`、`GisDeviceRawDataServiceImpl` 查询分页、列表和详情时批量回填关联对象，先过滤空 ID 再调用 `selectVoByIds`。VO 嵌套响应对象统一标注 `@ExcelIgnore`。前端指标配置用单列组合设备名称和设备编码，接入配置展示 `accessConfig.configName` 并保留 ID 回退；监测数据页单独注册 `RawDataDetailModal`，点击操作列后按 `rawDataId` 调 `/gis/device-raw-data/{id}`，详情原始内容继续使用 JSON 预览。

**相关文件**：`GisDeviceMetricConfigVo.java`、`GisDeviceMetricConfigServiceImpl.java`、`GisDeviceRawDataVo.java`、`GisDeviceRawDataServiceImpl.java`、`nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`、`nanda-gis-web/src/views/gisControl/device-raw-data/index.vue`、`nanda-gis-web/src/views/gisControl/monitor-data/index.vue`

## 2026-07-21 指标配置表单关联字段不能手输主键

**现象**：设备指标配置新增和编辑时，`accessConfigId` 如果继续用数字输入框，操作人员需要先去接入配置页面查主键；选择监测设备后如果不自动带出设备类型、品牌和型号，仍可能录入与设备档案不一致的指标作用域。

**根因**：`GisRelationSelector` 早期资源默认都有所属园区字段和园区筛选，接入配置这类无园区字段的资源无法直接注册；设备选择器只负责回填 `deviceId`，没有利用 `change` 事件中的完整设备行对象同步其他表单字段。

**解决方案**：将 `deviceAccessConfig` 注册为通用关联选择资源，资源级别允许 `deptField/deptSearchField` 为空，并支持 `extraField/extraLabel` 展示协议类型。设备指标配置表单中 `accessConfigId` 改用 `GisRelationSelector`；监测设备选择器通过 `onChange` 接收完整设备对象，使用 `formApi.setFieldValue(..., false)` 无校验写入 `deviceType/deviceBrand/deviceModel`。选择设备后锁定这三个字段，清空设备后恢复可编辑，兼容不绑定单设备的通用指标配置。

**相关文件**：`nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`、`nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`、`nanda-gis-web/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts`、`nanda-gis-web/src/views/gisControl/_shared/__tests__/relation-resources.test.ts`

## 2026-07-21 实时监控接口不应让前端拼后台列表语义

**现象**：实时监控页面需要先选择设备，再展示该设备实时指标和历史趋势；如果直接让前端拼 `/monitor-device/list`、`/monitor-data/latest/list`、`/monitor-data/history/list`，接口调用能工作但业务语义分散。

**根因**：后台列表接口按管理页面设计，缺少“设备维度监控”的稳定入口；历史数据量也不能一次性全量返回给趋势图。

**解决方案**：在既有 Controller 上新增设备监控语义接口，设备分页复用 `queryPageList`，设备最新指标复用 latest 查询能力，设备历史趋势复用 history 分页查询并注入 `beginTime/endTime` 时间范围。权限复用已有权限码，避免新增菜单 SQL。

**相关文件**：`GisMonitorDeviceController.java`、`GisMonitorDataController.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryServiceImpl.java`

## 2026-07-21 监测历史数据去重不能只删服务判断

**现象**：用户要求监测数据无需判断是否重复，直接入库。如果只删除 `GisMonitorDataWriteServiceImpl` 中的重复查询和 `ServiceException`，真实数据库仍可能因为 `gis_monitor_data_history` 的旧唯一键拦截同设备、同指标、同采集时间、同来源的数据。

**根因**：三期底座首版在服务层和数据库层都按 `(device_id, metric_code, collect_time, source_type)` 设计了去重边界。后续真实设备联调时，重复上报本身也是需要留存的事实记录，历史表应表达完整上报流水，而不是幂等后的唯一采样点。

**解决方案**：统一写入服务删除历史重复判断，`GisMonitorDataHistoryMapper` 删除 `existsDuplicate` 辅助方法；全量 SQL 和三期初始化 SQL 不再创建历史唯一键，仅保留 `idx_gis_monitor_data_history_device_metric_time` 查询索引；已有库通过 `script/sql/update/2026-07-21-gis-monitor-history-no-dedup.sql` 安全删除旧唯一索引。最新表 `gis_monitor_data_latest` 的同设备同指标唯一键保留，因为它表达最新值快照，不是历史流水。

**相关文件**：`GisMonitorDataWriteServiceImpl.java`、`GisMonitorDataHistoryMapper.java`、`GisMonitorDataWriteServiceImplTest.java`、`GisPhase3SqlPolicyTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-21-gis-monitor-history-no-dedup.sql`

## 2026-07-22 预警规则指标匹配与业务归属

**现象**：预警规则原模型同时包含对象类型、对象 ID、设备类型和指标编码。真实设备上报已通过 `sourceField -> metricCode` 标准化，但规则配置仍暴露多余作用域，容易造成规则命中和展示归属口径混淆。

**根因**：三期底座首轮为未来扩展预留了规则对象范围字段，但真实设备联调后确认当前业务只需要按标准指标编码触发规则；企业、排口等对象维度应来自设备绑定关系，而不是规则配置。

**解决方案**：预警规则下线对象类型、对象 ID 和设备类型，只按启用状态、规则状态和指标编码查询规则；统一监测写入服务按设备启用绑定补齐历史数据、最新数据和预警记录的业务对象归属；前端预警规则指标编码改为设备指标配置弹窗选择。

**相关文件**：`GisWarningRuleMapper.java`、`GisWarningEvaluateServiceImpl.java`、`GisMonitorDataWriteServiceImpl.java`、`script/sql/gis.sql`、`nanda-gis-web/src/views/gisControl/warning-rule/index.vue`、`nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`

## 2026-07-22 设备最新指标必须按配置补齐占位

**现象**：设备维度最新指标接口只查询 `gis_monitor_data_latest` 时，如果某些配置指标当天还没有采集数据，前端拿到的结果会直接少一行指标，导致监控面板无法稳定展示完整指标集合。

**根因**：设备最新接口把 `latest` 表当成主表，忽略了“指标配置才是展示基准”。没有采集数据的指标在 latest 表里本来就不存在，因此单查 latest 只能得到已采集指标，不能表达“已配置但当前值为空”。

**解决方案**：设备维度最新接口先按设备类型、设备 ID、品牌和型号查询启用指标配置；同一 `metricCode` 命中多条配置时，优先使用设备 ID 专属配置，其次使用品牌+型号配置，最后使用设备类型默认配置。随后按 `metricCode` 回填 latest 数据；命中不到 latest 时仍返回一条占位记录，保留设备和指标配置字段，`metricValue/collectTime/dataStatus/rawDataId` 等采集字段为空。历史接口和普通列表本轮不改，避免扩大语义变化面。

**相关文件**：`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataQueryServiceImplTest.java`、`docs/superpowers/gis-phase3/README.md`

## 2026-07-22 设备状态预警不能伪造成指标预警

**现象**：设备离线由定时任务根据 `lastCollectTime` 判断，和具体指标编码无关。如果强行把离线塞进指标规则，会导致规则页面展示指标编码和阈值等无关字段，且离线持续时间无法按规则配置。

**根因**：预警规则最初只围绕监测数据写入后的指标评估设计，设备健康状态刷新链路只写状态日志，没有进入规则评估模型。

**解决方案**：预警规则增加 `ruleScope` 区分指标数据和设备状态。指标数据规则继续按 `metricCode` 匹配；设备离线按 `DEVICE_STATUS + OFFLINE` 规则和 `durationMinutes` 判断。两类规则共用预警记录、内容模板、通知和处置闭环。

**相关文件**：`GisWarningRuleMapper.java`、`GisWarningEvaluateServiceImpl.java`、`GisDeviceStatusWarningEvaluateServiceImpl.java`、`GisMonitorDeviceServiceImpl.java`、`warning-rule/index.vue`

## 2026-07-23 设备离线阈值和扫描频率不要混为一谈

**现象**：用户要求“设备离线状态刷新修改为 20 分钟，如果 20 分钟还没有上报数据则修改为离线状态”。如果把调度扫描频率也改成 20 分钟，设备满 20 分钟未上报后可能还要等待下一轮 20 分钟扫描才落离线。

**根因**：设备健康状态刷新包含两个不同参数：调度器多久扫描一次，以及服务按 `lastCollectTime` 判定离线的阈值。业务要求表达的是离线判定阈值，不是扫描间隔。

**解决方案**：保持 `GisDeviceHealthStatusScheduler` 默认 30 秒扫描不变，当时只将 `GisMonitorDeviceServiceImpl` 的离线阈值改为 `20 * 60` 秒。该阈值后续由提交 `60cf694ac` 调整为现行 60 分钟，当前测试必须覆盖 59 分钟仍刷新为 `ONLINE`、61 分钟未上报刷新为 `OFFLINE`，调度扫描频率仍保持 30 秒。

**相关文件**：`GisMonitorDeviceServiceImpl.java`、`GisDeviceHealthStatusScheduler.java`、`GisMonitorDeviceServiceImplTest.java`、`GisDeviceHealthSchedulerPolicyTest.java`

## 2026-07-23 预警模板变量不能只看规则评估服务

**现象**：预警内容模板中 `{deviceName}`、`{targetName}`、`{targetCode}`、`{enterpriseName}` 等变量在真实监测写入触发的预警记录里为空；同时预警记录批量处置如果让前端循环调用单条接口，会出现多请求和部分成功风险。

**根因**：`GisWarningEvaluateServiceImpl` 只消费 `GisMonitorDataHistoryVo`，但 `GisMonitorDataWriteServiceImpl.write()` 从历史实体转换 VO 后没有把已查询到的设备对象和业务归属上下文重新挂到 VO 上；`targetName/targetCode` 也只是评估阶段写死空字符串。批量处置如果不在后端提供统一接口，就无法用同一个事务表达整批一致性。

**解决方案**：监测写入服务在调用预警评估前显式补齐 `device`、`enterprise`、`targetName` 和 `targetCode`，预警变量渲染只读取这个完整 VO；测试同时覆盖写入链路传参和模板内容生成。预警记录新增 `POST /gis/warning-record/batch-process`，请求体传 `warningIds/processAction/processContent/attachmentIds`，四个动作统一走现有状态机并由后端事务保证整体回滚，前端只调用一次批量接口。

**相关文件**：`GisMonitorDataWriteServiceImpl.java`、`GisWarningEvaluateServiceImpl.java`、`GisWarningRecordServiceImpl.java`、`GisWarningBatchProcessBo.java`、`GisMonitorDataWriteServiceImplTest.java`、`GisWarningServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/warning-record/index.vue`

## 2026-07-23 下线旧图层配置时 GisMapController 只保留弹窗查询接口

**现象**：下线 `GisMapLayerConfigController` 相关业务时，`GisMapController` 的保留范围多次变化；一度误删全部 map 聚合能力，随后又保留了地图底座、图层数据和收藏入口，均不符合最终口径。

**根因**：`GisMapLayerConfigController` 是旧图层配置 CRUD，而 `GisMapController` 里同时存在底图配置、图层数据、检索、详情、关联、周边和收藏等不同能力。最终业务只需要要素检索和地图模拟弹窗相关查询；`gis_user_layer_preference` 需要继续和 `gis_layer` 图层发布业务联动，`gis_map_favorite` 则按用户最新确认全链路下线。

**解决方案**：删除 `gis_map_layer_config` CRUD 全链路、旧 `/gis/map/layer-preference`、`/gis/map/config`、`/gis/map/layers`、`/gis/map/layer-data` 和 `/gis/map/favorite/**`。`GisMapController` 只保留 `/gis/map/search`、`/gis/map/feature-detail`、`/gis/map/relations`、`/gis/map/nearby`，权限统一为 `gis:map:query`；删除 `gis_map_favorite` 表、`GisMapFavorite*` 代码、`/gis/layer/favorite/**` 和 `gis:layer:favorite`。`gis_user_layer_preference` 继续按 `layer_code` 关联 `gis_layer`，图层偏好只由 `/gis/layer/**` 承接。

**相关文件**：`GisMapController.java`、`IGisMapService.java`、`GisMapServiceImpl.java`、`GisLayerController.java`、`GisLayerServiceImpl.java`、`GisLayerVo.java`、`GisUserLayerPreferenceMapper.java`、`GisMapPolicyTest.java`、`GisLayerPreferencePolicyTest.java`、`GisMapServiceImplTest.java`、`GisLayerServiceImplTest.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-23-gis-map-layer-integration.sql`

## 2026-07-23 地图弹窗模拟菜单不能随收藏一起删除

**现象**：下线旧地图配置和收藏业务后，全量 SQL 与增量 SQL 同时删除了 `1762500000000010060` 菜单，导致后台“地图弹窗模拟”页面入口消失。

**根因**：误把“删除地图收藏入口”和“删除地图弹窗模拟页面入口”混在同一批菜单清理里。地图弹窗模拟页面依赖的是保留的 `/gis/map/search`、`/gis/map/feature-detail`、`/gis/map/relations`、`/gis/map/nearby` 查询接口，不依赖收藏表。

**解决方案**：恢复 `gisControl/map-popup-simulator/index` 菜单，权限复用 `gis:map:query`；增量 SQL 不再删除该菜单，并对已执行旧脚本的环境追加幂等插入。收藏表、收藏 API、收藏按钮权限仍保持删除。

**相关文件**：`script/sql/gis.sql`、`script/sql/update/2026-07-23-gis-map-layer-integration.sql`、`GisMapPolicyTest.java`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`

## 2026-07-23 监测数据时间粒度不能让前端自行聚合

**现象**：实时监控页面需要在同一设备维度接口切换分钟值、小时值和日均值。如果继续只提供原始 latest/history 数据，前端要么拉大量历史记录自行平均，要么无法保持 latest 指标占位和 history 趋势分页口径一致。

**根因**：`/gis/monitor-data/device/{deviceId}/latest` 已经以设备启用指标配置为展示基准补齐空值占位，而 `/history` 是真实历史分页接口。小时值和日均值属于历史数据聚合视图，直接在前端聚合会绕过后端数据权限、逻辑删除、数值过滤和分页边界。

**解决方案**：两个设备维度接口新增可选 `type` 参数，`MINUTE` 或不传保持旧行为；`HOUR/DAY` 在 `GisMonitorDataHistoryMapper` 中按小时/日期数据库侧分组求平均。latest 聚合查询每个指标最近有数据的小时或日期平均值，并继续按设备启用指标配置补齐空值占位；history 聚合查询保留分页和 `metricCode/beginTime/endTime` 过滤。

**相关文件**：`GisMonitorDataController.java`、`GisMonitorDataTimeTypeEnum.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisMonitorDataHistoryMapper.java`、`GisMonitorDataQueryServiceImplTest.java`

## 2026-07-23 GIS缓存不能忽略 Spring 代理和数据权限边界

**现象**：如果直接在 `GisDashboardServiceImpl.mapStatus()` 调用的同类 `summary()` 上加 `@Cacheable`，实际调用会绕过 Spring Cache 代理；如果给普通 `queryPageList/queryById` 或地图周边候选池使用不含用户维度的全局 key，不同数据权限用户可能复用同一份结果。

**根因**：Spring Cache 注解只有通过 Spring 代理从其他 Bean 调用 public 方法时才生效，同类 self-invocation 不会进入缓存切面。GIS 多数业务列表和详情受部门数据权限、当前用户标注可见范围或用户图层偏好影响，不能用全局 ID/page key 直接缓存；短 TTL 也不能替代权限隔离。

**解决方案**：把可缓存读取拆到专用 `service.cache` Bean：接入配置、指标配置、预警规则、已发布基础图层、看板统计和周边候选池均由其他 Service 调用 public 缓存方法。图层只缓存基础发布列表，返回前复制 VO 后再合并当前用户偏好；看板拆 `GisDashboardCacheService`，实时动态不缓存；地图周边只缓存候选池，key 包含 `userId/includeDisabled/normalizedBizTypes`，搜索、详情和关联接口保持实时。普通 CRUD 分页和数据权限敏感详情不加 `@Cacheable`，写操作成功后显式 `CacheUtils.clear(...)`。

**相关文件**：`GisCacheNames.java`、`GisDashboardCacheService.java`、`GisMapNearbyCandidateCacheService.java`、`GisLayerCacheService.java`、`GisCachePolicyTest.java`、`GisMapNearbyPolicyTest.java`、`GisLayerServiceImplTest.java`

## 2026-07-24 GIS列表型缓存不能直接把 List 作为 Redis value 根节点

**现象**：`/gis/dashboard/map-status` 首次查询可正常返回，第二次命中 Redis 缓存时报 `Unexpected token (JsonToken.START_ARRAY), expected JsonToken.VALUE_STRING: need String, Number of Boolean value that contains type id`。同批新增的图层、预警规则、指标配置和地图周边候选池列表缓存也存在同类风险。

**根因**：当前 Redisson 使用 `TypedJsonJackson3Codec(Object.class, jsonMapper)`，并在 mapper 上启用 Jackson 默认类型信息。普通对象作为根节点时可以带类型 id 正常读回；但 `List` 作为缓存 value 根节点时会写成 JSON 数组，按 `Object.class` 读取时 Jackson 期望数组第一个元素是类型 id 字符串，实际读到的是列表元素数组或对象，导致反序列化失败。

**解决方案**：新增 `GisCacheListValue<T>`，所有 GIS 列表型 Spring Cache 方法返回包装对象，业务 Service 对外继续拆出 `items` 返回原 `List` 协议。列表型缓存名升级为 v2，避免部署后读取旧的根数组缓存值；策略测试补充 Redisson mapper 口径下包装对象可按 `Object.class` 反序列化的断言。后续新增列表型 Redis/Spring Cache 时不能直接返回裸 `List`。

**相关文件**：`GisCacheListValue.java`、`GisCacheNames.java`、`GisDashboardCacheService.java`、`GisDeviceMetricConfigCacheService.java`、`GisWarningRuleCacheService.java`、`GisLayerCacheService.java`、`GisMapNearbyCandidateCacheService.java`、`GisCachePolicyTest.java`

## 2026-07-24 监测数据时间粒度聚合不要堆复杂手写 SQL

**现象**：`/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 支持 `type=HOUR/DAY` 后，聚合逻辑集中在 `GisMonitorDataHistoryMapper` 的两个 `@Select` 中，包含日期格式化、正则过滤、分组平均和最近周期子查询，后续维护和数据库兼容成本高。

**根因**：时间粒度聚合最初为了保留分页和最近周期查询，直接在 Mapper SQL 中完成计算。但该逻辑属于业务视图计算，且本项目 GIS 代码约定优先使用 MyBatis-Plus wrapper 和 Service 编排，复杂 SQL 会让测试只能验证“调用了 SQL 方法”，难以覆盖分桶、过滤和分页细节。

**解决方案**：删除 `selectDeviceAveragePage` 和 `selectDeviceLatestAverage` 两个复杂 SQL 方法；Service 通过普通 `selectVoList` 查询已受数据权限保护的历史记录，再由 `GisMonitorDataTimeAggregationSupport` 完成数值过滤、小时/日期分桶、平均值格式化、排序、分页和 latest 最近周期选择。测试改为直接验证聚合结果，而不是验证调用聚合 Mapper。

**相关文件**：`GisMonitorDataTimeAggregationSupport.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryMapper.java`、`GisMonitorDataQueryServiceImplTest.java`

## 2026-07-24 实时 latest 聚合不能加载设备全量历史

**现象**：将 `HOUR/DAY` 从 SQL 聚合改成 Service 代码聚合后，`/gis/monitor-data/device/{deviceId}/latest` 在不传时间范围时会读取设备全部历史记录，再按指标取最近时间桶平均值。实时监控页面频繁请求时，历史数据越多接口越慢。

**根因**：latest 只需要每个指标最近小时或最近日期的平均值，不需要完整趋势序列。直接复用 history 的全量代码聚合路径，虽然避免了复杂 SQL，但没有按 latest 的“最近桶”语义收窄查询范围。

**解决方案**：latest 的 `HOUR/DAY` 分支按设备启用指标逐个处理：先从 `gis_monitor_data_latest` 查询该指标最新监测快照，找到最新数值型采集值并计算小时/日期桶，再只查询历史表该桶 `[beginTime, endTime)` 范围内历史记录用于 Java 平均。history 趋势接口暂保持原聚合口径，后续如需优化应增加默认时间窗口或聚合表。

**相关文件**：`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataTimeAggregationSupport.java`、`GisMonitorDataQueryServiceImplTest.java`

## 2026-07-24 监测设备编辑安装位置不应停用原绑定后新增

**现象**：编辑监测设备更换安装位置后，原绑定被置为解除，同时新增一条启用绑定，一次普通编辑产生两条关系记录。

**根因**：`syncOptionalDeviceBind` 把安装位置变更实现为“解除所有启用绑定再新增”，测试也把替换记录作为预期行为，没有约束保留当前绑定主键；启用绑定查询也没有稳定排序，无法保证更新记录与页面回显的当前绑定一致。

**解决方案**：启用绑定查询按绑定时间和主键倒序确定当前记录；目标变化时直接按原 `bindId` 更新目标类型、目标 ID、启用状态和绑定时间，只有没有当前启用绑定时才新增。测试通过 RED/GREEN 明确断言不调用新增、不写解除状态，并补充无当前绑定和目标未变化场景。

**相关文件**：`GisMonitorDeviceServiceImpl.java`、`GisDeviceBindMapper.java`、`GisMonitorDeviceServiceImplTest.java`、`GisDeviceBindServiceImplTest.java`

## 2026-07-24 设备离线阈值测试必须同步生产常量

**现象**：生产代码已按 60 分钟判定设备离线，但 `GisMonitorDeviceServiceImplTest` 仍使用 19 分钟和 21 分钟作为在线、离线边界，导致完整监测设备测试预期变更 2 台、实际只变更 1 台。

**根因**：离线阈值调整后只更新了生产常量，旧测试的方法名和边界数据没有同步，测试继续表达已经过时的 20 分钟业务口径。

**解决方案**：保留生产代码 60 分钟阈值不变，将测试方法名改为 60 分钟语义，并用 59 分钟仍在线、61 分钟离线覆盖阈值两侧。修改前确认 27 个测试中该用例单独失败，修改后两个相关测试类 27 个测试全部通过。

**相关文件**：`GisMonitorDeviceServiceImpl.java`、`GisMonitorDeviceServiceImplTest.java`、`GisDeviceBindServiceImplTest.java`

## 2026-08-17 GIS Maven 测试必须覆盖 maven.test.skip

**现象**：运行 `mvn ... -DskipTests=false test` 时构建显示成功，但 Surefire 输出 `Tests are skipped`，新增 HJ212 测试实际没有执行。

**根因**：根 POM 使用 `maven.test.skip=true` 作为默认属性；`skipTests=false` 只控制 Surefire 跳过执行，不能覆盖 Maven 编译和测试阶段使用的 `maven.test.skip`。

**解决方案**：GIS 聚焦测试显式传入 `-Dmaven.test.skip=false`，并以 Surefire 的实际测试数量、失败数和错误数作为通过证据，不能只看 `BUILD SUCCESS`。

**相关文件**：`pom.xml`、`GisHj212DeviceSimulatorTest.java`、`GisHj212TcpServerPolicyTest.java`

## 2026-08-19 MQTT Topic 与厂商适配器必须在协议边界 fail-closed

**现象**：初版 Topic matcher 只按字符串层级循环，非法 `#`/`+` 模板、重复适配器编码和缺少 `messageId` 的 JSON 报文仍可能进入后续业务链路；测试也只覆盖一个厂商报文结构。

**根因**：Topic 模板、适配器编码和 JSON 必填字段属于协议边界约束，若延迟到监测写入或控制服务才校验，会把厂商差异和坏消息传播到统一模型；同时不同厂商常用不同的消息 ID 和采集时间字段名称。

**解决方案**：Topic matcher 在构造时编译并校验分段模板，仅允许末尾 `#` 和独占层级 `+`，通过 `{deviceCode}` 提取设备身份；适配器注册表对空/重复编码和未知编码直接拒绝；通用 JSON 适配器在解析前校验 UTF-8 载荷大小，兼容 `messageId/id` 与 `collectTime/ts`，缺少 ID、无指标或非法 JSON 统一抛出 `GisMqttProtocolException`。测试使用两个不同 Topic/JSON 结构 fixture 验证统一模型未改变。

**相关文件**：`GisMqttTopicMatcher.java`、`GisMqttAdapterRegistry.java`、`GisMqttProtocolException.java`、`GenericJsonMqttProtocolAdapter.java`、`GisMqttTopicMatcherTest.java`、`GenericJsonMqttProtocolAdapterTest.java`

## 2026-08-18 MQTT 运行配置测试必须覆盖条件 Bean

**现象**：MQTT 配置类和默认值测试可以通过，但无法证明 `gis.mqtt.*` 已绑定，也无法证明 GIS MQTT 开关关闭时不会创建客户端。

**根因**：仅实例化 `GisMqttProperties` 会绕过 Spring Boot Binder 和 `@ConditionalOnProperty`，测试没有覆盖运行时配置边界。

**解决方案**：使用 Spring Boot `Binder` 验证配置绑定，并使用 `ApplicationContextRunner` 分别验证 `gis.mqtt.enabled=false/true` 时条件客户端 Bean 不存在或唯一存在；客户端 Bean 初始化只保存配置，不主动建立网络连接。

**相关文件**：`GisMqttPropertiesTest.java`、`GisMqttProperties.java`、`GisMqttConfiguration.java`、`GisMqttClient.java`
# 2026-08-19 MQTT EMQX 认证与在线状态

现象：EMQX HTTP 回调需要认证、设备级 ACL 和连接/LWT 状态同步，但直接复用登录认证或客户端 Topic 会造成跨设备授权风险。

根因：设备接入配置与设备主数据是现有唯一可信边界，客户端提交的 Topic、通配符和状态内容均不能直接作为授权或设备身份。

解决方案：历史实现曾按启用设备、MQTT 接入配置、SHA-256 密码摘要和固定 `mqtt-{deviceCode}` 校验认证；该方案已由 `GIS-CHANGE-0126` 撤销。当前 EMQX 认证/ACL 由部署配置决定，GIS 仅保留连接和 LWT 事件状态同步，并保存 MQTT 来源与事件时间。

相关文件：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/status`、`GisMonitorDeviceServiceImpl`、`docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`。

## 2026-08-19 MQTT 控制 Outbox 必须区分传输成功与设备执行成功

**现象**：MQTT 客户端返回发布成功只能证明消息已交给传输层，不能直接把控制指令标记为设备执行成功；如果只扫描 `PENDING`，已发布但没有设备回执的指令也不会超时。

**根因**：控制业务状态和 MQTT 传输状态属于不同状态机。设备执行结果只能来自合法回执，发布失败需要重试，发布成功后则必须等待回执或业务超时。

**解决方案**：控制请求与 Outbox 在同一事务写入；发布成功将 Outbox 标记为 `SENT`，回执消费者按 `messageId` 只保存一次并推进命令状态；发布失败按有限次数退避，`PENDING/SENT` 超过 `timeoutTime` 统一进入 `TIMEOUT`，取消操作将待发布 Outbox 标记为 `CANCELED`。当前实现仍使用通用默认 Topic/载荷，接入具体厂商时必须再通过命令映射和协议适配器生成 Topic 与报文。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisControlCommandOutboxMapper.java`、`GisMqttCommandPublisher.java`、`GisMqttCommandReplyConsumer.java`、`GisMqttCommandOutboxScheduler.java`、`GisMqttCommand*Test.java`。

## 2026-08-19 MQTT 200台验收不能只统计设备编号或依赖普通日志

**现象**：验收环境可以生成200个设备编号，但如果只验证设备集合大小，没有并发发布、重复消息、畸形报文、LWT和控制状态流转，无法证明接入链路在目标规模下可重复运行；若把完整payload写入普通日志，又会放大磁盘压力并暴露设备数据。

**根因**：规模、协议兼容、幂等和故障恢复是不同验收维度，单一成功计数或人工查看日志不能覆盖；真实EMQX和双实例共享订阅又依赖部署环境，不能由纯单元测试伪装成现场联调结果。

**解决方案**：提供线程安全的200台逻辑设备回环模拟器，两个厂商使用不同Topic，覆盖并发上报、重复、畸形、连接/LWT、控制发布、回执、重试和超时；生产侧提供不带payload维度的进程内计数快照。自动化测试与真实EMQX验收分层记录，生产上线前仍需按部署清单验证集群健康、共享订阅成员、凭据轮换、原始日志保留和消费者停机恢复。

**相关文件**：`GisMqttDeviceSimulator.java`、`GisMqttLoopbackTest.java`、`GisMqttMetrics.java`、`GisMqttMetricsTest.java`、`mqtt-emqx-deployment.md`、`application.yml`。
## 2026-08-19 MQTT 注释规范遗漏

**现象**：2026-08-18 MQTT 设备接入增量 SQL 的部分字段没有中文列注释，部分 MQTT Java 类型缺少 `@author Liu Hao`，部分构造器、服务和回执处理方法没有逐参数 JavaDoc。

**根因**：Task 1-6 先完成了运行配置、领域模型、协议适配、消费、认证和控制闭环，但注释规范没有作为独立契约纳入实现验收；原有 SQL 策略测试只校验表、索引和幂等键，未校验字段注释，Java 测试也未覆盖作者和参数文档。

**解决方案**：补齐 6 张 MQTT 表全部字段的中文 `comment`，为 MQTT 生产类和测试辅助类统一补充 `@author Liu Hao`，为公共构造器、服务、发布/消费入口和 record 组件补充 `@param`。新增 `GisMqttCommentPolicyTest`，扩展 `GisMqttSqlPolicyTest`，固定范围校验 SQL 中文列注释、类型作者和全部重载公共 API 参数说明。

**相关文件**：`script/sql/update/2026-08-18-gis-mqtt-device-access.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttCommentPolicyTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`。

## 2026-08-19 MQTT 消息日志与设备 raw 失败状态必须同步

**现象**：非法 JSON、未知设备、未知适配器或监测数据写入异常时，`gis_mqtt_message_log` 能看到 `FAILED` 和错误信息，但“设备上报记录”对应的 `gis_device_raw_data` 只有成功数据，现场排障需要跨表且无法从统一 raw 页面看到失败报文。

**根因**：原处理顺序只在设备和协议解析成功后创建 raw，解析前失败会直接返回；raw 已插入后的业务写入异常也只更新 message_log，没有回写 raw 的 `parse_status/error_message`。

**解决方案**：消息幂等登记成功后统一构建 MQTT raw；解析前失败直接插入 `FAILED` raw，未知设备允许 `device_id` 为空；后续监测写入异常将已插入 raw 更新为 `FAILED` 并同步截断后的错误信息。重复消息仍在 message_log 唯一键处返回，不重复生成 raw。

**相关文件**：`GisMqttTelemetryServiceImpl.java`、`GisMqttTelemetryServiceImplTest.java`、`gis_mqtt_message_log`、`gis_device_raw_data`。

## 2026-08-22 远程控制指令创建必须初始化发起时间和生命周期状态

**现象**：后台创建远程控制指令时报错 `Field 'request_time' doesn't have a default value`。

**根因**：`gis_control_command.request_time` 是非空字段，但普通新增接口 `insertByBo` 只将 BO 转换后直接插入，没有像发送接口一样补齐发起时间、指令编号、认证状态和执行状态。

**解决方案**：新增接口统一生成缺失的指令编号，写入当前发起时间，并默认设置 `PENDING` 认证状态和 `PENDING` 执行状态；同时使用服务内显式字段映射，避免该链路依赖未初始化 Spring 上下文的静态转换器。发送接口保持原有 MQTT Outbox 下发流程不变。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisControlCommandServiceFboxTest.java`、`script/sql/gis.sql`。

## 2026-08-19 FBOX设备字段值必须同步初始化品牌型号字典

**现象**：FBOX 设备初始化 SQL 已将设备品牌写为 `FLEXEM`、型号写为 `FBOX_GATE/FBOX_PUMP/FBOX_CABINET`，但后台设备和指标配置页面无法通过 `gis_device_brand/gis_device_model` 正常显示或选择这些值。

**根因**：FBOX 增量 SQL 只补了设备类型 `ELECTRIC_CABINET` 字典，遗漏了与设备和指标配置作用域直接对应的品牌、型号字典数据；全量 `gis.sql` 也没有同步新增值。

**解决方案**：全量和增量 SQL 同时补充 `FLEXEM` 品牌及三个 FBOX 型号，保持字典值与 `gis_monitor_device`、`gis_device_metric_config` 字段完全一致，并由 `GisMqttSqlPolicyTest` 同时校验两份 SQL。

**相关文件**：`script/sql/gis.sql`、`script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`、`GisMqttSqlPolicyTest.java`。

## 2026-08-19 sys_dict_data 不能使用业务表 status 字段

**现象**：执行 FBOX 增量 SQL 时提示 `Unknown column 'status' in 'field list'`，设备配置和字典初始化被中断。

**根因**：`sys_dict_data` 的默认标记字段是 `is_default`，没有通用业务表常见的 `status` 字段；字典 upsert 误复用了 GIS 业务表的状态更新片段。

**解决方案**：FBOX 品牌、型号和设备类型字典 upsert 统一更新 `is_default = values(is_default)`；新增 SQL 契约断言禁止字典 upsert 使用 `status`，以后新增字典 SQL 先按 `script/sql/ry_vue.sql` 或目标库表结构核对字段。

**相关文件**：`script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`。

## 2026-08-19 新增设备类型必须同步枚举与双路径字典

**现象**：新增“微水质仪”后，如果只修改后端枚举，设备校验虽然能够通过，但后台字典下拉和存量数据库仍无法选择该类型；如果只修改全量 SQL，已部署环境也不会自动获得新选项。

**根因**：GIS 设备类型同时受 `GisDeviceTypeEnum` 合法值校验和 `gis_device_type` 系统字典约束，全量初始化 SQL 与存量升级 SQL 是两条独立发布路径。

**解决方案**：新增类型时同时更新枚举、设备类型 JavaDoc、全量 `script/sql/gis.sql` 和日期命名的增量 SQL；增量脚本按 `dict_type + dict_value` 使用 `where not exists` 幂等写入，并由设备服务测试和 SQL 契约测试覆盖单值、多类型组合及重复执行边界。

**相关文件**：`GisDeviceTypeEnum.java`、`GisMonitorDeviceBo.java`、`script/sql/gis.sql`、`script/sql/update/2026-08-19-gis-micro-water-quality-device-type.sql`、`GisMonitorDeviceServiceImplTest.java`、`GisPhase3SqlPolicyTest.java`。

## 2026-08-20 检测页签必须使用 Antdv Next Descriptions items 契约

**现象**：检测信息组件初版使用 `Descriptions.Item` 子组件，Vue 类型检查报 `Descriptions` 没有 `Item` 属性。

**根因**：当前项目使用的 Antdv Next Vue 组件只提供 `items` 属性契约，不能沿用旧 antd 组件的子组件写法。

**解决方案**：将检测信息展示统一转换为 `Descriptions` 的 `items` 数组，并为数量字段显式转字符串；附件业务类型同步扩展前端联合类型，保证 `INSPECTION_RECORD` 可传入通用附件面板。

**相关文件**：`nanda-gis-web/src/views/gisControl/_shared/inspection-record-panel.vue`、`nanda-gis-web/src/api/gis/attachment/model.d.ts`。

## 2026-08-20 检测记录服务测试不能依赖未生成的 MapStruct 转换器

**现象**：检测记录服务测试调用 `MapstructUtils.convert` 时，测试转换器工厂找不到 `GisInspectionRecordBo -> GisInspectionRecord` 转换器。

**根因**：新增领域模型的注解处理器生成转换器尚未进入测试工厂配置，测试环境与生产编译生成路径不一致。

**解决方案**：检测记录字段数量固定且无派生逻辑，服务内使用显式字段映射方法，保留 BO/VO 的 AutoMapper 元数据供正常生产转换链路使用，并用服务行为测试校验节点字段隔离。

**相关文件**：`GisInspectionRecordServiceImpl.java`、`GisInspectionRecordServiceImplTest.java`。

## 2026-08-20 设施关联设备指标需要按设备缓存组装结果

**现象**：设施详情同时按泵站、电柜、视频类型分组时，同一设备可能出现在多个分组；如果在每个分组过滤过程中直接查询 latest，会对同一设备重复读取指标。

**根因**：设备类型字段支持逗号分隔，一个设备可以拥有多个类型；分组是对同一设备列表的多个投影，而不是独立设备集合。

**解决方案**：先对去重后的启用设备逐个组装“设备 + latest 指标”包装对象，再从包装对象列表按类型投影到泵站、电柜、视频分组。latest 固定复用 `MINUTE` 口径，返回 `null` 时转换为空列表。

**相关文件**：`GisHydraulicFacilityDeviceVo.java`、`GisHydraulicFacilityDetailVo.java`、`GisHydraulicFacilityDetailService.java`、`GisHydraulicFacilityDetailServiceTest.java`。

## 2026-08-21 TDengine TIMESTAMP 不能依赖 MyBatis 默认 LocalDateTime 映射

**现象**：真实 TDengine 历史查询已成功执行 SQL，但 MyBatis 读取 `collect_time` 时抛出 `SQLFeatureNotSupportedException: this operation is NOT supported currently!`。

**根因**：`collect_time` 是 TDengine `TIMESTAMP`，目标 VO 字段是 `LocalDateTime`。MyBatis 默认处理器会调用 `ResultSet.getObject(column, LocalDateTime.class)`，当前 `taos-jdbcdriver 3.2.8` 的 REST 驱动不支持该 JDBC 接口；驱动只保证 `getTimestamp` 等基础读取方法。

**解决方案**：在 GIS 模块新增局部 `GisTdengineLocalDateTimeTypeHandler`，通过 `getTimestamp` 读取并调用 `Timestamp.toLocalDateTime()`；在历史明细和聚合 ResultMap 的 `collectTime` 映射上显式指定处理器。保留 VO/API 的 `LocalDateTime` 类型，不修改公共 TDengine 模块，也不在本次修复中升级驱动。

**相关文件**：`GisTdengineLocalDateTimeTypeHandler.java`、`GisMonitorDataHistoryTaosMapper.xml`、`GisTdengineLocalDateTimeTypeHandlerTest.java`、`GisTdengineSqlPolicyTest.java`。

## 2026-08-20 指标响应复用完整设备对象

**现象**：指标 latest/history 响应中的 `device` 复用了完整 `GisMonitorDeviceVo`；设备维度指标项已经由路径参数提供 `deviceId`，多设备和水利设施聚合又在外层和每条指标内层重复返回同一设备对象，响应体包含大量设备管理字段。

**根因**：后台列表为了展示设备编号和名称而补齐完整设备 VO，未按接口场景区分“关系展示对象”和“设备管理对象”；组装 latest 指标时无条件执行 `item.setDevice(device)`，导致聚合响应重复嵌套。

**解决方案**：新增 `GisMonitorDeviceBriefVo`，仅保留设备 ID、编号、名称、类型、健康状态和最新采集时间。后台 latest/history 列表回填精简设备，设备维度指标项不再填充 `device`，多设备和水利设施只在分组外层返回精简设备；通用设备管理接口继续使用完整 `GisMonitorDeviceVo`。

**相关文件**：`GisMonitorDeviceBriefVo.java`、`GisMonitorDataLatestVo.java`、`GisMonitorDataHistoryVo.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryServiceImpl.java`、`GisHydraulicFacilityDetailService.java`、`nanda-gis-web/src/api/gis/monitor-data/model.d.ts`。

## 2026-08-22 控制指令状态必须区分主表与 Outbox

控制主表和回执表的执行状态统一使用 `GisControlExecuteStatusEnum`，Outbox 投递状态统一使用 `GisControlOutboxStatusEnum`；设备启用/健康状态、设备类型、控制类型和 FBOX 品牌判断使用对应枚举编码。API 字段、数据库编码以及 MQTT Topic/payload 协议保持不变，禁止在控制服务和 MQTT 控制闭环中直接比较业务状态字符串。

## 2026-08-23 设备反控必须配置化并按协议路由

**现象**：原控制发送链路按FBOX设备类型推断 `START/STOP/OPEN/CLOSE` 和 MQTT报文，HTTP、HJ212等协议无法接入。

**根因**：动作身份、协议端点和载荷被平台标准枚举及FBOX工厂硬编码，Outbox只有MQTT Topic/payload字段，缺少适配器和协议上下文。

**解决方案**：动作编码改为设备/接入配置的透明字符串，由动作解析器按设备、接入配置、品牌型号和设备类型作用域选择；控制服务只经过协议适配器注册表。Outbox补充协议类型、适配器、接入配置、关联ID、端点、元数据和请求载荷；MQTT调度器跳过非MQTT记录，未注册HTTP/HJ212适配器明确失败；动作参数按配置Schema校验，并删除标准动作字典、枚举和固定FBOX映射。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisDeviceControlActionResolver.java`、`GisDeviceControlActionParameterValidator.java`、`IGisDeviceControlAdapter.java`、`GisControlCommandOutbox.java`、`GisMqttCommandOutboxScheduler.java`、`2026-08-23-gis-device-control-neutral-outbox.sql`。

## 2026-08-23 设备协议配置页面必须与运行时配置边界分离

**现象**：运行时已经具备设备控制动作和 MQTT Topic 规则模型，但后台没有可维护入口；直接复用旧 MQTT 指令映射页面会把出站控制重新绑定到单一 MQTT 配置来源。

**根因**：前期只完成协议运行时和数据库模型，未同步补齐配置 CRUD、菜单权限、增量 SQL 与前端动态路由页面；同时动作编码的语义被误认为可以使用平台标准动作字典。

**解决方案**：新增设备控制动作配置和 MQTT Topic 路由两个独立 CRUD 模块。动作编码、适配器、端点、请求/回执模板全部保持自由配置；Topic 模板复用 matcher 校验 `{deviceCode}`、`+` 和末尾 `#`。旧 `gis_mqtt_command_mapping` 不新增管理页，Java SPI 适配器注册也不下沉为数据库配置。全量 `gis.sql` 与日期增量脚本同步菜单、按钮权限和 `remark` 字段迁移。

**相关文件**：`GisDeviceControlActionController.java`、`GisDeviceControlActionServiceImpl.java`、`GisMqttTopicRuleController.java`、`GisMqttTopicRuleServiceImpl.java`、`2026-08-23-gis-device-protocol-config-pages.sql`、`nanda-gis-web/src/views/gisControl/device-control-action/index.vue`、`nanda-gis-web/src/views/gisControl/mqtt-topic-rule/index.vue`。

## 2026-08-23 MQTT动态Topic必须覆盖订阅和运行时分派

**现象**：后台可以保存任意 Topic 路由规则，但 MQTT 监听器只订阅固定的 `osd` 和 `server_reply`，自定义 Topic 收不到；未知 `{...}` 占位符也能保存，运行时永远匹配不到。

**根因**：注解订阅在应用启动时固定注册，数据库规则只能参与收到消息后的匹配；Topic matcher 保存校验没有复用运行时占位符白名单。

**解决方案**：监听入口改为共享 `#` 兜底订阅，收到消息后统一按数据库规则解析，再按 `TELEMETRY`、`SERVER_REPLY/REPLY/CONTROL_REPLY` 分派，其他消息类型 fail-closed；matcher 保存阶段只允许 `{deviceCode}`、`+` 和末尾 `#`。同步将 `receive-topic-filters` 配置改为共享 `#`。

**相关文件**：`GisFboxMqttInboundListener.java`、`GisMqttTopicMatcher.java`、`GisFboxMqttInboundListenerTest.java`、`GisMqttRouteServiceTest.java`、`application.yml`、`application-dev.yml`。

## 2026-08-23 页面增量SQL必须自包含且不覆盖菜单

**现象**：单独执行页面增量脚本时可能因动作表或 Topic 表尚未创建而失败；重复执行脚本会覆盖管理员已调整的菜单名称、排序、权限和可见状态。

**根因**：脚本只补 Topic 备注字段并假定前置建表脚本已执行，菜单使用了会更新已有行的 `ON DUPLICATE KEY UPDATE`。

**解决方案**：页面增量脚本内置两张配置表的 `create table if not exists` 和备注兼容迁移，菜单改为 `insert ignore`，重复执行只补缺失菜单，不修改已有菜单配置；SQL 契约测试覆盖自包含和不覆盖边界。

**相关文件**：`2026-08-23-gis-device-protocol-config-pages.sql`、`GisPhase3SqlPolicyTest.java`。

## 2026-08-24 控制编码唯一约束必须同时覆盖数据库和应用层

**现象**：设备控制动作编码原只有普通索引，远程控制指令虽然已有查重方法，但动作配置和指令写入仍可能依赖数据库异常才能暴露重复值；控制指令列表只返回设备 ID，新建表单允许手填动作编码和控制对象 ID。

**根因**：唯一性只在部分链路存在，缺少动作配置全局唯一索引和一致的保存前校验；前端关系选择器资源未覆盖动作配置，控制对象选择器也未接入远程控制表单；列表 VO 没有设备名称派生字段。

**解决方案**：动作编码和指令编号采用数据库唯一索引加 Service 排除当前记录查重；控制指令查询批量加载设备并回填 `deviceName`；新增动作配置关系资源，以 `actionCode` 作为选择值，控制对象按类型复用既有 GIS 选择器，`MEASURE_POINT` 映射监测设备。增量 SQL 用 information_schema 检查索引后幂等创建。

**相关文件**：`GisDeviceControlActionMapper.java`、`GisDeviceControlActionServiceImpl.java`、`GisControlCommandServiceImpl.java`、`GisControlCommandVo.java`、`relation-resources.ts`、`device-bind-target-selector.vue`、`control-command/index.vue`、`2026-08-24-gis-control-command-unique.sql`。

## 2026-08-24 监测设备数据权限字段必须同步已部署数据库

**现象**：监测设备列表查询触发部门数据权限后，SQL 按 `dept_id` 过滤，但已部署的 `gis_monitor_device` 表缺少该字段，列表查询报数据库字段不存在；设备列表也没有展示所属园区名称。

**根因**：全量 `gis.sql` 和 Java/前端模型已经使用 `dept_id/deptName`，但历史部署库缺少对应增量迁移；同时列表列配置没有消费 VO 返回的 `deptName`。不能把 `create_dept` 当作所属园区，因为创建部门与业务归属可能不同。

**解决方案**：新增幂等增量 SQL，使用 `information_schema` 检查并补充可空 `dept_id` 及 `idx_gis_monitor_device_dept_id`，不自动回填历史数据；前端设备列表增加 `deptName` 园区列并复用 `renderDeptName`，后端继续沿用 `dept_id` 数据权限语义。新增后端 SQL 契约测试和前端 schema 测试覆盖字段、索引、权限边界与列表展示。

**相关文件**：`script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql`、`GisMonitorDeviceParkSqlPolicyTest.java`、`GisMonitorDeviceMapper.java`、`nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`、`monitor-device-schema.test.ts`。

## 2026-08-24 设备列表补全绑定关系不得套用绑定表数据权限

**现象**：设备列表主查询已经补齐 `gis_monitor_device.dept_id` 后，列表在补全当前设备绑定关系时仍报绑定表不存在 `dept_id`。

**根因**：`GisDeviceBindMapper` 误继承 `GisDeptDataPermissionMapper`，导致 `selectVoList`、`selectVoPage`、`selectById` 等绑定查询和更新入口自动注入部门数据权限；但 `gis_device_bind` 是关系表，没有 `dept_id` 字段，绑定关系查询本身也不需要园区数据权限。

**解决方案**：`GisDeviceBindMapper` 改为直接继承 `BaseMapperPlus`，保留关系查询、唯一性校验和绑定状态维护，不再声明或继承 `dept_id` 数据权限。设备主表 `GisMonitorDeviceMapper` 仍继续按所属园区隔离，设备列表先完成主表权限过滤，再无权限注入地补全绑定关系。

**相关文件**：`GisDeviceBindMapper.java`、`GisMonitorDeviceServiceImpl.java`、`GisPermissionIsolationPolicyTest.java`、`GisMonitorDeviceServiceImplTest.java`。

## 2026-08-24 Excel 转换器抛出的具体错误被默认监听器吞掉

**现象**：排口导入新增“所属对象名称转ID”转换器后，转换器抛出“企业不存在：某某公司”等业务错误，导入回执只显示“第X行-第Y列-表头所属对象: 解析异常”，用户看不到具体失败原因。

**根因**：FastExcel 会把 Converter 抛出的异常包装成 `ExcelDataConvertException`（携带 cause），而 `DefaultExcelListener.onException` 对这类异常只格式化行号、列号和表头，没有拼接 `cause.getMessage()`，导致部门、字典、对象名称等 Converter 业务错误全部丢失。

**解决方案**：`DefaultExcelListener` 对 `ExcelDataConvertException` 拼接 `cause.getMessage()`（无 cause 时回退 `exception.getMessage()`），统一输出“解析异常：具体原因”；并新增策略测试断言“企业不存在：某某公司”能出现在错误列表中。排口所属对象转换器通过 `ReadConverterContext.getAnalysisContext()` 读取同行“所属对象类型”列，按类型查对应业务表名称转ID。

**相关文件**：`DefaultExcelListener.java`、`GisTargetObjectExcelConverter.java`、`GisTargetObjectNameResolver.java`、`GisOutfallExcelImportPolicyTest.java`。

## 2026-08-24 本仓库 Maven 默认跳过全部测试

**现象**：执行 `mvn test` 时提示 `Tests are skipped` 且 `Not compiling test sources`，新增测试类未执行。

**根因**：根 `pom.xml` 默认设置 `<maven.test.skip>true</maven.test.skip>`，且 surefire 按 `@Tag` 分组执行（`<groups>${profiles.active}</groups>`）；`-Dtest` 限定测试名时，上游模块没有匹配测试会直接报 `No tests matching pattern ... were executed`。

**解决方案**：跑测试显式关闭跳过并激活分组：`mvn -pl ruoyi-modules/ruoyi-gis -am test -Plocal -Dmaven.test.skip=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest='目标测试类'`；只改 `ruoyi-gis` 但改动了 `ruoyi-common-*` 时仍要带 `-am`，否则 GIS 测试会链接到本地仓库里未更新的旧公共模块。

**相关文件**：根 `pom.xml`、`ruoyi-modules/ruoyi-gis/pom.xml`。

## 2026-08-25 排口所属对象类型换字典后旧编码判断点未同步

**现象**：把排口“所属对象类型”从 `gis_device_bind_target_type` 切到独立字典 `gis_outfall_target_type`（河道/公建/小区/企业）后，排水户删除保护、企业地图关系/详情排口数、排口拓扑上下游突然失效，聚焦测试报“所属对象类型不合法”或组数据缺失。

**根因**：`targetType` 不只被排口表单和导入使用，`GisEnterpriseServiceImpl`、`GisMapServiceImpl`、`GisTopologyServiceImpl`、`GisRelationResponseAssembler` 以及多个测试桩仍按旧编码 `ENTERPRISE`/`RIVER` 判断排口归属；新编码 `COMPANY`/`PUBLIC`/`RESIDENTIAL` 均不满足 `ENTERPRISE` 判断，导致企业类排口被漏查；同时 `GisOutfallServiceImplTest` 等夹具仍填旧编码，被新枚举校验拦截。

**解决方案**：新增 `GisOutfallTargetTypeEnum`（含 `isEnterpriseType`/`enterpriseCodes`），`GisOutfallMapper` 增加 `selectByEnterpriseTarget/countByEnterpriseTarget`，地图、拓扑、删除保护统一按企业类三种编码处理，`GisRelationResponseAssembler` 对三种编码都补全排水户对象；测试夹具和桩同步切换到新编码/新方法。存量 `ENTERPRISE` 数据在增量 SQL 中归并为 `COMPANY`。

**相关文件**：`GisOutfallTargetTypeEnum.java`、`GisOutfallMapper.java`、`GisTargetObjectNameResolver.java`、`GisMapServiceImpl.java`、`GisTopologyServiceImpl.java`、`GisEnterpriseServiceImpl.java`、`GisRelationResponseAssembler.java`、`script/sql/update/2026-08-25-gis-outfall-target-type.sql`。

## 2026-08-25 控制指令回执 success 但最终状态为超时

**现象**：设备回执 `flexem_error_code=200`（命中成功码 `fbox-success-error-codes`）、reason 为 `success`，回执记录状态为 `REPLIED`，但指令最终状态被写成 `TIMEOUT`，表现为“回执成功但指令超时”。

**根因**：FBOX 双阶段确认中，成功回执只把指令置为 `WAITING_STATE`（等待遥测状态确认），`timeout_time` 未在回执后顺延；遥测状态未在截止时间前确认到位时，Outbox 调度器把 `WAITING_STATE` 且已过期的记录覆盖为 `TIMEOUT`。

**解决方案**：回执判定收口为二元终态——`success()==true` 直接置 `SUCCESS`，`false`/`null` 直接置 `FAILED`；删除遥测状态确认调用与 `GisFboxCommandStateConfirmer`；`WAITING_STATE/REPLIED` 枚举保留兼容历史数据。详见 `GIS-CHANGE-0166`。

**相关文件**：`GisMqttCommandReplyConsumer.java`、`GisMqttTelemetryServiceImpl.java`、`GisMqttCommandOutboxScheduler.java`、`docs/superpowers/specs/2026-08-25-gis-control-command-reply-direct-success-design.md`。

## 2026-08-26 排口上游排水户拓扑分析

**现象**：TDD 实施过程中出现三类测试问题：1) Mapper wrapper 契约测试断言 `end_node_id IN (?,?)` 等占位符数量失败，实际 SQL 片段是 `#{ew.paramNameValuePairs.MPGENVAL1}` 形式；2) 对 `CALLS_REAL_METHODS` mock 用 `when(mapper.selectVoList(any()))` 打桩默认方法后，`verify(mapper).selectVoList(...)` 报 TooManyActualInvocations（期望 1 次实际 2 次）；3) 测试桩 `List.of(" ", null, "")` 直接抛 NPE。

**根因**：1) `LambdaQueryWrapper.getCustomSqlSegment()` 在未绑定真实 SQL 会话时返回 MyBatis-Plus 参数占位符引用（`#{ew.paramNameValuePairs.MPGENVALn}`），不会渲染成 JDBC 的 `?`；2) `when(...)` 打桩会先真实执行一次默认方法，该次调用也被 Mockito 记录，叠加默认方法内部调用 `selectVoList` 的一次，verify 统计到 2 次；3) `List.of` 不允许任何 null 元素。

**解决方案**：wrapper SQL 断言只匹配列名与关键字（如 `end_node_id IN`、`status =`、`target_type IN`、排序列），不依赖占位符数量；默认方法打桩改用 `doReturn(...).when(mapper).selectVoList(any(Wrapper.class))`，避免打桩阶段产生额外调用计数；含 null 的桩数据改用 `Arrays.asList(...)`。最终服务 BFS（`LinkedHashSet` 防环）、启用状态/三类企业编码过滤、排水户按 ID 去重与脏关联跳过均通过 18 个服务测试验证。

**相关文件**：`GisOutfallDrainageUserTopologyServiceTest.java`、`GisPipelineMapper.java`、`GisOutfallMapper.java`、`GisEnterpriseMapper.java`、`GisOutfallServiceImpl.java`、`GisOutfallController.java`、`docs/superpowers/specs/2026-08-26-gis-outfall-drainage-user-topology-analysis-design.md`。

## 2026-08-27 通过排水户获取排口

**现象**：新增“通过排水户获取排口”接口的 TDD 实施中，发现仓库已有 `GisOutfallMapper.selectByEnterpriseTarget/countByEnterpriseTarget` 会按企业类三种类型（`COMPANY`/`PUBLIC`/`RESIDENTIAL`）过滤，直接复用会导致河道等非企业类 `target_type` 的关联排口被漏查，与“只按 `targetId` 直接关联、不做类型判断”的需求口径不符。

**根因**：`selectByEnterpriseTarget` 是为排水户删除保护、地图企业关系、拓扑分析等场景设计的，携带 `target_type IN (...)` 条件；新接口需要的是纯 `target_id =` 关联语义，复用旧方法会引入未确认的类型过滤。

**解决方案**：新增 `GisOutfallMapper.selectByTargetId(Long targetId)`，只追加 `target_id =` 条件并按排口编号、排口 ID 升序，空 ID 直接返回空列表不触发 SQL；`IGisOutfallService.listByDrainageUser` 复用 `GisRelationResponseAssembler.enrichOutfalls` 补全关联响应；Controller 新增 `GET /gis/outfall/drainage-user/{enterpriseId}`，权限复用 `gis:outfall:list`。通过 Mapper wrapper 契约测试断言 SQL 片段不含 `target_type`，防止未来误加类型过滤。未发现新增集成陷阱。

**相关文件**：`GisOutfallMapper.java`、`GisOutfallServiceImpl.java`、`IGisOutfallService.java`、`GisOutfallController.java`、`GisOutfallByDrainageUserServiceTest.java`、`GisOutfallByDrainageUserControllerPolicyTest.java`、`docs/superpowers/specs/2026-08-27-gis-outfall-by-drainage-user-design.md`。

## 2026-08-31 设备绑定状态启用后解绑时间残留

**现象**：设备绑定管理把绑定状态从解绑切回启用后，列表/详情中 `unbind_time` 仍是历史解绑时间，没有被清空。

**根因**：`GisDeviceBindServiceImpl.updateStatus` 计算了 `unbindTime = 启用 ? null : now` 并放入实体后调用 MyBatis-Plus `updateById`；`updateById` 默认忽略实体中的 null 字段，`unbind_time` 的置空意图永远不会下发到 UPDATE 语句。另注意新 VO 上误标类级 `@ExcelIgnore`（仅支持字段级）会导致整个模块 Lombok 注解处理中断、大量无关类报“找不到符号 getter”，属级联假象。

**解决方案**：状态更新改用 `LambdaUpdateWrapper` 显式 `set(GisDeviceBind::getUnbindTime, unbindTime)`，启用时 set null、解绑时 set 当前时间；断言用 `getSqlSet()`（SET 子句）+ `getParamNameValuePairs().containsValue(null)` 而不是 `getSqlSegment()`（只含 WHERE）。类级 Excel 排除字段不存在，字段级 `@ExcelIgnore` 只能标在字段上。

**相关文件**：`GisDeviceBindServiceImpl.java`、`GisDeviceBindServiceImplTest.java`、`GisDeviceBindTargetVo.java`、`docs/superpowers/specs/2026-08-31-gis-device-bind-adjustment-design.md`。

## 2026-09-22 预警记录的「触发值」在报警期间被覆盖成末次读数

**现象**：预警记录列表出现自相矛盾的行——「【二级风险】电导率破阈」的触发值显示 678，而同列的阈值描述写着「二级阈值 T2=714」。678 < 714 不构成触发条件，运维按列表复核阈值时无法解释，进而怀疑预警误报。另有一条报警的「最近触发时间」显示 09-21 12:15，与其正文里的「于 2026-09-20 17:15…」相差近 19 小时，同样无法解释。

**根因**：两处叠加，都是「同一字段承载了两个语义」。
1. `GisWaterQualityWarningServiceImpl#refreshOpenWarning` 在每个仍处于 FIRING 的采样点上都执行 `update.setMetricValue(本点读数)`，把「首次触发值」滚动改写为「末次读数」。首次值此后只存在于 `warning_content` 正文里（开单时渲染的快照，不再改写）。全库 2963 条中 2864 条被这样覆盖过。
2. 列表页只有「最近触发时间」列（对应 `latest_trigger_time`，即末次刷新时刻），没有「触发时间」列（对应 `trigger_time`，即首次触发时刻）。恢复条件未凑满前状态仍是 FIRING、仍会刷新，于是 `latest_trigger_time` 停在「最后一个仍在报警中的点」，而非闭环点，更不是触发点。

**解决方案**：语义拆成两列，各司其职。
1. 后端：`metric_value` 改为恒为首次触发值、写入后不再改写；`refreshOpenWarning` 改写成 `latestMetricValue`；新增 `latest_metric_value` 列（实体/VO/BO/建表脚本 + 增量脚本）。实测计数 77 与「17:15→12:15 的采样点数」严格吻合，可反证刷新是逐点发生的。
2. 存量回填：从 `warning_content` 的「监测值：」之后解析首次值写回 `metric_value`，并把被覆盖的原值挪到 `latest_metric_value`（245 条二者确实不同，其余因读数恒定恰好相同）。
3. 前端：列表补「触发时间」列、原「最近触发时间」正名为「末次刷新时间」、新增「最新值」列；详情同步成对呈现。用测试断言「最近触发时间」这个措辞不得再出现。
4. 防复发：新增 `GisWarningRecordTriggerValuePolicyTest`（源码契约，断言 `refreshOpenWarning` 不得再出现 `setMetricValue`）+ 前端 schema 测试。已做红绿校验：注入覆盖缺陷与改回旧列名，两侧各自变红。

**相关文件**：`GisWaterQualityWarningServiceImpl.java`、`GisWarningRecord.java`、`GisWarningRecordVo.java`、`GisWarningRecordBo.java`、`script/sql/gis.sql`、`script/sql/update/2026-09-22-gis-warning-record-first-trigger-value.sql`、`GisWarningRecordTriggerValuePolicyTest.java`、前端 `warning-record/index.vue`、`warning-record/model.d.ts`、`warning-record-schema.test.ts`。

**预防**：① 「首次值」与「滚动值」不得共用一列——一旦某字段会被反复刷新，就不该同时承担「触发时刻的快照」这个语义；② 页面列名必须与它绑定的字段语义严格对齐，「最近触发时间」这类含混措辞会把末次刷新时刻读成触发时刻；③ 离线回填脚本的幂等护栏要与线上真实状态对齐——本次护栏若写成 `latest_metric_value is null`，在旧版本进程未重启、持续覆盖 PENDING 行的情况下会漏修（实测 17 条被写回），改用「与正文文本比对」后才自愈；**重启新版本后需再跑一遍脚本做最终对齐**。

## 2026-09-22 契约测试在测试内重建被测对象，导致假绿

**现象**：为「跨周期关闭未闭环报警」新增的契约测试，把实现里的目标状态从 `EXPIRED` 注入改成 `CLOSED`（明显错误的注入），测试**依然全绿**。也就是说这条测试对实现是否被改坏毫无感知。

**根因**：测试为了断言 MyBatis-Plus 生成的 SQL 片段，在测试方法内**自行 `new LambdaUpdateWrapper(...)` 并照抄了一遍条件与写入值**，然后断言这个自己构造的对象。它验证的是「我在测试里写的这份条件是对的」，而不是「实现里的那份条件是对的」——两者只在测试作者抄写的那一刻相同。首轮还误以为通过了红绿校验（当时注入的是另一处缺陷、恰好被别的断言抓到），直到单独针对这一处注入才暴露。

**解决方案**：把条件从实现中抽成可被测试直接调用的静态方法，测试断言的必须是**真实实现产出的对象**：

```java
// 实现
default int expireOpenWarningsBefore(LocalDateTime cutoff) {
    if (cutoff == null) { return 0; }
    return update(null, expireOpenWarningsWrapper(cutoff));
}

static LambdaUpdateWrapper<GisWarningRecord> expireOpenWarningsWrapper(LocalDateTime cutoff) { ... }

// 测试：调用真实实现，而不是重建一份
LambdaUpdateWrapper<GisWarningRecord> wrapper =
    GisWarningRecordMapper.expireOpenWarningsWrapper(cutoff);
assertThat(wrapper.getParamNameValuePairs().values())
    .contains(GisWarningStatusEnum.EXPIRED.getCode())
    .doesNotContain(GisWarningStatusEnum.CLOSED.getCode());
```

这与仓库既有手法一致（`GisWarningRuleMapper#enabledMetricRulesWrapper` 就是 static 抽取）。改完后三处注入全部变红：目标状态写成 `CLOSED`、条件里混入 `AUTO_RECOVERED`（会覆盖终态）、漏掉 `PROCESSED`（已处置未关闭的会漏关）。

**相关文件**：`GisWarningRecordMapper.java`、`GisWarningExpiredStatusPolicyTest.java`。

**预防**：① 契约测试**禁止复制被测逻辑**——断言的对象必须来自实现（static 抽取、或直接调用 default 方法）；② 红绿校验必须**逐条缺陷单独注入**，批量注入会让「恰好被别的断言抓到」掩盖掉某条断言的无效；③ 看到「注入明显错误却依然全绿」时，第一反应应是「断言测的不是实现」，而不是「这个缺陷不重要」。

## 2026-09-22 字典 dict_code 取「类型内递增」位置的段位已被别的字典类型占用

**现象**：新增预警状态字典「已过期」时，按读到的最大值取 `dict_code = 2089535733654782008`（紧邻 `AUTO_RECOVERED` 的 `...007`），脚本执行后**不报任何错**，但 `sys_dict_data` 的行数没有增加，列表上该状态仍显示原始码 `EXPIRED`。

**根因**：该 ID 段**不是某个字典类型独占**的。`2089535733654782001~...2010` 这一段被同时分配给两类字典：`...001~...006` 是 `gis_warning_condition_type`、`...007` 是 `gis_warning_status`、而 `...008~...010` 已属于 `gis_water_quality_threshold_status`。用 `dict_code = ...008` 插入时主键与既有行冲突，`insert ... select ... where not exists` 的判重条件只看 `(dict_type, dict_value)` 是否已存在、并不拦主键冲突，于是语句失败却不影响脚本继续执行——从执行器输出看只是少一行 `affected 1`。

**解决方案**：取号前先**按 `dict_code` 精确查占用**，而不是按本字典类型的最大值 +1：

```sql
select '011~020 占用情况' q, dict_code from sys_dict_data
where dict_code between 2089535733654782011 and 2089535733654782020 order by dict_code;
```

实测 `...011` 起空闲，改用 `...011` 并在脚本注释里写明「该 ID 段非本类型独占，`...008~...010` 已被 `gis_water_quality_threshold_status` 占用」，避免后人再把号取回去。

**相关文件**：`script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`（5.3 节）。

**预防**：① 新增字典取号要按「**全表该 ID 段**」查占用，不能只按本 `dict_type` 的 `max(dict_code)+1`；② 幂等插入脚本的判重条件要与主键约束一起看——只判业务键不能防止主键冲突，执行后应**核对行数变化**而不是只看「没报错」；③ 脚本执行器逐条打印 `affected` 值，出现「预期应影响 1 行却全是 0」时必须追查，本次正是靠这个信号发现的。

## 2026-09-22 用固定基准日展开等间隔周期时，非整日倍数的边界会逐周期轮转

**现象**：为「5 小时重置周期」写测试时，预期边界落在 `00:00 / 05:00 / 10:00 / 15:00 / 20:00 / 次日 01:00`，实测 `2026-09-22` 当天的边界却是 `04:00 / 09:00 / 14:00 / 19:00 / 次日 00:00`，测试首轮直接失败。

**根因**：周期网格从**固定基准日** `2026-01-01 00:00` 起算（`基准日 + k × 周期小时`）。当周期不是 24 的因数或倍数时，每天 24 小时与周期长度不可整除，边界必然相对钟点逐周期漂移：5 小时周期经过若干天后，边界从 `00:00` 漂到 `04:00`、`09:00`……这不是实现缺陷，而是等间隔网格的固有结果。

**解决方案**：保留实现（固定基准日是刻意的，见 design D3——若改用「参数生效日」做基准，运维每改一次参数重置日就整体平移，历史重放对不上同一条边界），**修正测试断言为实测行为**，并在用例里写明这是设计已记录的风险形态：

```java
assertThat(cutoffBeforeReset(at(2026, 9, 22, 4, 59), 5)).isEqualTo(at(2026, 9, 22, 4, 0));
assertThat(cutoffBeforeReset(at(2026, 9, 22, 9, 0), 5)).isEqualTo(at(2026, 9, 22, 9, 0));
```

同时确认常客取值（`12`/`24`/`48`）全部落在整点或半天边界，且 `48` 小时跨月时边界稳定（`09-20/22/24/26/28/30`、`10-02/04`）——已由专门用例钉住。

**相关文件**：`GisWarningResetPeriodSupport.java`、`GisWarningResetPeriodSupportTest.java`、`openspec/changes/add-warning-reset-interval/design.md`（D1、Risks）。

**预防**：① 用「固定锚点 + 等间隔」表达周期时，**不要假设边界会落在整日钟点上**——只有周期能整除 24 才成立；② 参数备注必须向运维写明该行为，否则现场会按「每天零点」的直觉去等重置；③ 写这类时间网格的测试时，**先用脚本把边界序列实算出来再写断言**，不要凭直觉写预期值（本次若凭直觉写，会误把正确实现判成缺陷）。

## 2026-10-12 只跑 SQL 不重启后端时，新增算法参数在页面上没有「出厂默认值」

**现象**：新增两条算法参数 `manual_calc_max_devices`、`manual_calc_max_window_days` 并执行了幂等脚本后，算法参数页能列出这两行、也能编辑，但「出厂默认值」一列是空白；其它既有参数的默认值正常。

**根因**：`出厂默认值` 一列来自后端 `GisWaterQualityWarningParamServiceImpl#toVo`，取值自 `GisWaterQualityAlgorithmParams.defaultValues()`（`static` 静态默认清单）。这份清单在 JVM 启动时初始化一次，运行中的后端进程启动时间早于本次代码编译时间，内存里根本没有这两个键，`defaults.get(key)` 返回 `null`，前端按 null 显示为空白。数据库里参数行存在、页面能编辑，是因为列表与更新走的是参数表，与代码静态清单无关——两者表现不一致正是「代码没重载」的特征信号。同时，若某参数键没有在代码默认清单里注册，`GisWaterQualityParamCacheService#loadStoredValues` 还会把它当「未声明键」忽略，参数改了也不生效。

**解决方案**：把新增的参数键同时补进代码默认清单（`GisWaterQualityAlgorithmParams.DEFAULT_VALUES`）与幂等增量脚本，**并重启后端**让静态清单重新加载；脚本只负责写入表数据，不能替代进程重载。新增 `GisWaterQualityWarningParamDefaultValueTest` 钉住「新增参数必须能回填出厂默认值、改过值也仍能回填、`customized` 能区分默认与已调整」。

**相关文件**：`GisWaterQualityAlgorithmParams.java`（`DEFAULT_VALUES`）、`GisWaterQualityWarningParamServiceImpl.java#toVo/resetToDefault`、`GisWaterQualityWarningParamDefaultValueTest.java`、`script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`。

**预防**：① 判断「参数页面异常」时先对齐**代码编译时间与后端进程启动时间**（`ps -o lstart= -p <pid>` 对比 class 文件 mtime），进程比 class 旧就是没重载；② 新增算法参数是「代码 + SQL + 重启」三件事，缺一不可；③ 参数在页面上「有值但无出厂默认」只可能是代码静态清单没加载，不会是数据库问题，排查时不要先去翻表数据。

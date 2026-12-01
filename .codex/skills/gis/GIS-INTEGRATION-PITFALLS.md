# GIS 集成问题复盘

## 2026-10-22 分页列表“默认排序”不能只做前端当前页

**现象**：提示窗列表需要“活动中优先、等级从高到低”。若只在 VXE 表格对已加载数据排序，当页看起来正确，
但翻页后每页各自重排，全局仍是时间顺序，高等级但较旧的活动窗可能落在后面的分页。

**根因**：列表数据由后端 `selectVoPage` 分页返回，前端只能看到当前页记录；任何跨页业务优先级都必须在
数据库 `order by` 中表达。此外本项目 `LEVEL_3` 是最高等级（状态机 `levelRank` 也是 3 级权重最大），
但不能按字典显示顺序或字符串 `LEVEL_3 DESC` 直接推断业务权重。

**解决方案**：在 `GisWarningPopupServiceImpl#buildQueryWrapper` 使用 `case when` 映射状态和等级：
活动 `ACTIVE` 权重 0 在前、其他状态权重 1 在后；当前 `warning_level` 映射为 `LEVEL_3=3`、`LEVEL_2=2`、
`LEVEL_1=1` 后降序，再用 `latest_update_time desc, popup_id desc` 保证分页稳定。新增
`GisWarningPopupQueryOrderPolicyTest` 对 wrapper SQL 顺序做契约断言。

**相关文件**：`GisWarningPopupServiceImpl.java`、`GisWarningPopupQueryOrderPolicyTest.java`。

## 2026-10-08 动作模板没引用参数：填了「自动关闭时间」只启泵、参数被静默丢弃

**现象**：水泵「启动」入口提供「自动关闭时间（分）」输入，填 60 后点击启动，泵确实起来了，但设备侧延迟关闭时间没有任何变化；控制指令页「执行指令」弹窗选「水泵启动」时，连一个参数输入框都看不到。因为上一个需求里 `PUMP_SET_DELAYED_STOP` 用同样的 `actionParams` 是能下发的，直觉上以为 `PUMP_START` 也能带上参数。

**根因**：`PUMP_START` 的动作配置只实现了「开关」语义，参数通道两端都没接上，而且是**两处静默**叠加：

1. `request_template` 是 `{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}`，**没有任何 `{param.*}` 占位符**。`GisMqttDeviceControlAdapter#renderTemplate` 的插值能力再全，模板不引用就等于没接——`actionParams` 走到适配器后无人消费，直接消失。
2. `parameter_schema` 为 `null`。`GisDeviceControlActionParameterValidator#validate` 的第一句就是 `if (action == null || StringUtils.isBlank(action.getParameterSchema())) return;`，**空 Schema 直接放行**，连「多传了一个未声明字段」都不会报错。于是前端传 `{"delayed_pump_stop_time":60}` 一路畅通，最后被丢掉，全程无异常、无日志。
3. 前端 `control-command-execute-modal.vue` 是按 `parameter_schema` 决定要不要渲染参数控件的——Schema 为空 ⇒ 没有参数输入框，操作者连填的地方都没有。

**解决方案**：需求方裁定不新增动作码，直接扩展既有 `PUMP_START`。

1. `parameter_schema` 声明 `delayed_pump_stop_time`：可选 `integer`、`minimum=0`、不设 `maximum`、`additionalProperties=false`；前端弹窗据此自动渲染「延迟关闭时间（分钟）」数字输入（该弹窗本来就是 Schema 驱动的，生产代码零改动）。
2. `request_template` 引入**可选参数成员**占位符 `{#param.<名>}`（本次为该占位符新增的形态）：有值展开为 `"名":<JSON字面量>,`，缺失/`null` 时整段省略。**不能直接复用 `{param.<名>}`**——它的既定语义是「缺失渲染为 `null`」，留空启动就会下发 `"delayed_pump_stop_time":null`，而设备对 `null` 的行为未确认，不能赌。
3. 组合报文不需要动 FBOX 校验：`FboxJsonMqttProtocolAdapter#buildCommand` 是**条件触发**的，只要求报文含且仅含一个值为 1 的 `remote_*`；`remote_open:1` 已满足，多带一个 `delayed_pump_stop_time` 照常放行。

**可复用教训**：

- **「参数没生效」优先查动作模板有没有引用参数，而不是查参数有没有传到。** 配置驱动链路里，`actionParams` 能被拿到 ≠ 能被消费；模板不写 `{param.*}` 就等于静默丢弃，且不报错、不记日志。
- **空 `parameter_schema` 是校验链路的静默旁路**：校验器对空 Schema 直接 return。给动作加参数时，**`parameter_schema` 与 `request_template` 必须同批加**，只加一个都是「看起来配好了但没用」。
- **给既有动作加可选参数时，不要改既有占位符的语义。** `{param.x}` 的「缺失→`null`」已被规范和测试固化（`add-pump-delayed-stop-control` 的 Scenario 与 `rendersMissingActionParameterAsNull`），改它会让「模板引用了不存在的参数」从可观测的 `null` 变成静默消失。正确做法是新增一种显式语法（本次 `{#param.x}`），让「我要可选」成为模板作者的显式选择。同理，用「渲染后删掉 null 字段」也是隐式魔法——模板里任何字面量 `null` 也会被一并删除。
- **留空与「显式填 0」必须是两种语义**：`0` 落在下限上，不能被当成空值吞掉。前端组装 `actionParams` 的空值判定要写 `value === undefined || value === null || value === ''`，**不能写 `!value`**——后者会把合法的 `0`/`false` 一起丢掉。
- **测试要断言「报文里没有这个字段」，而不只是断言「有值的场景正确」。** 留空场景少一条断言，`null` 字段就会静默上线。

**相关文件**：`GisMqttDeviceControlAdapter.java`（`{#param.*}` 可选成员渲染）、`GisDeviceControlActionParameterValidator.java`（空 Schema 快速返回）、`FboxJsonMqttProtocolAdapter.java`（条件校验）、`script/sql/update/2026-10-08-gis-pump-start-delayed-stop.sql`、`script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`（`PUMP_START` 原模板）、`control-command-execute-modal.vue`、`execute-param-schema.ts`（空 Schema ⇒ 不渲染参数区）、`GisMqttDeviceControlAdapterTest.java`、`GisPumpStartDelayedStopSqlPolicyTest.java`、`execute-param-schema.test.ts`。

## 2026-09-23 列表状态开关复用全量修改接口：轻量操作撞上完整表单校验

**现象**：设备指标配置列表「状态」列开关切换启用/禁用时报错「设备品牌/设备型号/指标编码/指标名称不能为空」，数据未发生任何变更。按同样条件排查后发现 device-access-config、device-collect-task、video-channel 三个模块的同一开关有完全相同的故障。

**根因**：CRUD 模块存在两类写入，`PUT`（全量表单）与列表行开关（只提交主键+状态），但前端把后者直接委托给前者——`xxxChangeStatus` 的实现体就是 `xxxUpdate(data)`。而全量接口按「完整表单」建模：要么在 Bo 字段上标 `@NotBlank(groups={AddGroup, EditGroup})` 由 Bean Validation 拦（指标配置、接入配置、采集任务），要么在 Service `validEntityBeforeSave` 里兜同轴校验（视频通道）。只传两个字段时请求根本进不到 Service。项目里 warningRule、deviceControlAction、mqttTopicRule 等 12 个模块本来就有独立 `PUT /status`，属于「成熟形态已有，这 4 个模块漏做」，而不是设计缺失。

**解决方案**：四个模块统一补 `PUT /gis/<module>/status` + Service `updateStatus(id, status)`，只写状态列。三个容易踩空的点：①接口**不能**加 `@Validated(EditGroup.class)`，否则把原问题原样搬过来；②权限复用既有 `:edit` 而不新增权限码，因此**不需要任何菜单/权限 SQL**（重蹈 GIS-CHANGE-0187「接口有权限码、SQL 未初始化」的反面教训）；③指标配置与接入配置的 `updateStatus` 成功后**必须清对应缓存**——两者分别按「品牌型号」和「配置编号+协议」缓存启用集合，不清则状态改禁用后监测数据写入与上报解析仍按旧的启用集合匹配，出现「页面已禁用、数据照收」的幽灵行为。视频通道的 `updateStatus` 刻意绕开 `validEntityBeforeSave`，只校验状态值；采集任务开关写的是 `status` 而不是 `enabled`，两个字段语义不同不可混用。

**相关文件**：`GisDeviceMetricConfigController/ServiceImpl`、`GisDeviceAccessConfigController/ServiceImpl`、`GisDeviceCollectTaskController/ServiceImpl`、`GisVideoChannelController/ServiceImpl`、前端 `src/api/gis/{device-metric-config,device-access-config,device-collect-task,video-channel}/index.ts`

## 2026-09-09 经纬度精度收口：响应增强通道绕过字段级 Jackson 注解（第二层根因）

**现象**：经纬度 `@JsonSerialize` 注解已切到 Jackson 3（`tools.jackson`）版本、单测用 `JsonMapper` 验证通过，但 `/gis/map/feature-detail` 等接口实测经纬度仍未截断（`118.28070747200002` 原样返回）。

**根因**：项目响应序列化有**两条通道**。当响应包含翻译/脱敏字段（如 VO `deptName` 的 `@Translation`）时，`ruoyi-common-json` 的 `JsonValueEnhancer` 会对整个响应走"增强通道"：`renderPojo` 逐字段**反射取值 + `jsonMapper.valueToTree()` 按运行时类型序列化**重新渲染成 JsonNode，该通道不经过 Jackson BeanSerializer，**字段级 `@JsonSerialize(using=...)` 注解完全失效**（类型级序列化器如 Long→BigNumberSerializer 仍生效，所以 `bizId` 变字符串是误导性证据）。单测直接用 `JsonMapper` 走的是标准通道，再次形成"测试绿、生产红"。

**解决方案**：最终按用户裁决**应用代码零改动，数据库层收口**——七张业务表 longitude/latitude 列由 `double` 改 `double(10, 6)`（全量 `gis.sql` + 增量 `2026-09-09-gis-coordinate-precision.sql`，开发库已执行），存量数据 ALTER 时由 MySQL 四舍五入到 6 位，后续写入（Excel 导入、SHP 导入发布）超过 6 位自动四舍五入，接口返回值即数据库存储值。拓扑固化 result_json 历史缓存不受列变更影响，需全量重算（force）刷新（开发库 820 条已完成）。验证方法注意：double 列用 `longitude <> ROUND(longitude, 6)` 判断会有二进制浮点比较噪声误报，应按 `CAST` 后字符串小数位数判断。**教训：本项目响应字段级定制不要用 @JsonSerialize 注解（enhance 通道会绕过）；字段精度类需求优先考虑数据库层收口，代码零改动最稳。**

**相关文件**：`script/sql/gis.sql`、`script/sql/update/2026-09-09-gis-coordinate-precision.sql`、`ruoyi-common-json` 的 `JsonValueEnhancer`（根因载体）

## 2026-09-09 经纬度精度收口注解挂错 Jackson 通道

**现象**：为 VO 经纬度字段挂 `@JsonSerialize` 限制 6 位小数后，契约测试全部通过，但 `/gis/map/feature-detail` 等接口实际响应经纬度未被截断，注解在生产链路完全不生效。

**根因**：本项目响应序列化走 **Jackson 3（`tools.jackson`，`spring-boot-starter-jackson` + `ruoyi-common-json` 的 `JacksonConfig`/`JsonMapper`）**，而注解误用了 Jackson 2 databind 的 `com.fasterxml.jackson.databind.annotation.JsonSerialize`——Jackson 3 不识别 Jackson 2 databind 注解，序列化静默跳过。测试用 Jackson 2 `ObjectMapper` 验证恰好命中错误通道，形成"测试绿但生产无效"的假象。

**解决方案**：序列化器改为继承 Jackson 3 `tools.jackson.databind.ValueSerializer`（`serialize(T, JsonGenerator, SerializationContext)`），注解换 `tools.jackson.databind.annotation.JsonSerialize`；契约测试改用 `JsonMapper.builder().build()` 验证生产真实通道，并新增源码扫描断言 VO 不得出现 `com.fasterxml.jackson.databind.annotation.JsonSerialize`。注意 Jackson 3 输出差异：字段按字母序、整数 BigDecimal 输出 `116` 而非 `116.0`（数值语义等价）；`BigDecimal.stripTrailingZeros()` 对整数值产生负 scale 时需 `setScale(0)` 兜底。判断项目 Jackson 版本先看 `ruoyi-common-json` 的 import（`tools.jackson` 即 3）。

**相关文件**：`GisCoordinateSerializer`、13 个含经纬度字段的 VO（`GisMapFeatureDetailVo`/`GisEnterpriseVo`/`GisPipelineFlowLineVo` 等）、`GisCoordinatePrecisionPolicyTest`、`ruoyi-common-json` 的 `JacksonConfig`

## 2026-08-22 企业 Excel 导入按名称更新

**现象**：企业 Excel 重复导入时，已有企业没有被识别，导入链路持续执行新增，导致同一企业名称产生多条企业记录。

**根因**：企业 Controller 的 Excel 导入直接复用 `enterpriseService::insertByBo`，企业 Service 只按企业编号和统一社会信用代码校验，没有把企业名称作为导入匹配键；同时简单使用数据库方言限制语句会给多数据库脚本带来兼容风险。

**解决方案**：新增企业专用 `importByBo`，对企业名称去除首尾空格后执行全库精确查询；命中时保留原企业 ID 并复用带数据权限的 `updateById`，未命中时复用现有新增和编号生成逻辑；名称查询使用排序后的 `selectList` 取首条，不拼接 `limit` 方言。企业手工新增保持原语义，历史重复数据和数据库唯一索引不在本次范围内。

**相关文件**：`GisEnterpriseController`、`IGisEnterpriseService`、`GisEnterpriseServiceImpl`、`GisEnterpriseMapper`、`GisEnterpriseServiceImplTest`、`GisPermissionIsolationPolicyTest`

## 2026-08-21 TDengine 配置职责收口

**现象**：TDengine 连接信息同时存在于顶层 `datasource.tdengine` 和 `spring.datasource.dynamic.datasource.tdengine`，并通过 `gis.tdengine.enabled` 控制业务 Bean 注册，导致连接配置和业务开关重复表达，Store 是否存在与数据源生命周期耦合。

**根因**：旧实现沿用了独立数据源配置和可选 Bean 的兼容层；本次已确定参考 `uav-cloud` 统一使用 dynamic-datasource 的 `tdengine` 数据源，且历史写入不再保留 MySQL 回退路径。

**解决方案**：删除 `gis.tdengine.enabled` 与顶层 `datasource.tdengine`；TDengine URL、账号、密码和驱动直接配置在 `spring.datasource.dynamic.datasource.tdengine`，Store 始终注册，`lazy=true` 仅延迟连接池初始化；`gis.tdengine` 只保留 database、stable-name 和 read-enabled。启动建库/建超级表前必须确认环境可访问 TDengine。

**相关文件**：`GisTdengineProperties`、`GisTdengineMonitorDataHistoryStore`、`application-dev.yml`、`application-prod.yml`、`GisTdengineSqlPolicyTest`、`GIS-DESIGN-CHANGES.md`

## 2026-08-19 FBOX MQTT 控制闭环

**现象**：FBOX 控制回执包含未知的 `flexem_error_code`，设备不会返回独立执行成功回执。

**根因**：回执只能证明设备收到/处理请求，实际动作必须由后续 `osd` 的状态字段确认；在现场首次联调前不能硬编码成功码。

**解决方案**：控制请求统一生成 UUID 和毫秒时间戳并写入 Outbox；FBOX 回执进入 `REPLIED/WAITING_STATE`，成功码命中后仍等待状态；水泵和闸门目标状态由 `GisFboxCommandStateConfirmer` 按采集时间确认，早于发布时间的遥测不参与确认。

**相关文件**：`FboxJsonMqttProtocolAdapter`、`GisFboxMqttCommandFactory`、`GisMqttCommandReplyConsumer`、`GisFboxCommandStateConfirmer`、FBOX SQL 和 MQTT 聚焦测试。

## 2026-06-16 GIS 一期第 1 步基础主数据

**现象**：本轮按方案 A 新增企业、河道、管网基础主数据时，`ruoyi-gis/src/test/java` 已存在大量后续阶段测试，但 `src/main/java` 只应实现第 1 步范围；若直接运行指定测试，Maven 仍会先编译全部测试源码，导致被范围外类缺失阻塞。

**根因**：仓库测试基线包含地图展示、弹窗、拓扑、用户标注等后续模块用例，而本轮验收目标是企业、河道、管网基础 CRUD；Maven Surefire 的 `-Dtest` 过滤发生在测试编译之后，无法绕开历史测试源码编译。

**解决方案**：本轮严格收敛到第 1 步，新增三张 `gis_` 主数据表和对应后端 CRUD 分层；补齐中文 SQL 注释、枚举、JavaDoc、企业关联删除校验和企业空间要素同步；验收以 `ruoyi-gis` 主代码 `clean compile`、`git diff --check` 和 SQL 规则核查为准，不为通过后续阶段测试而扩大实现范围。

**相关文件**：`script/sql/gis.sql`、`docs/superpowers/plans/2026-06-16-gis-phase1-basic-master-data.md`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`

## 2026-06-16 GIS 一期第 2 步关联数据

**现象**：第 2 步实现统一排口时，第 1 步遗留了 `GisEnterpriseOutfallMapper` 预留接口，企业删除校验已经依赖该接口；如果继续新增 `GisOutfallMapper` 而不收敛旧接口，会形成“企业排口 Mapper”和“统一排口 Mapper”两套概念。

**根因**：第 1 步为提前完成企业删除保护，先用预留 Mapper 表达未来排口关联数量；第 2 步正式落地 `gis_outfall` 后，真实表已经统一承载企业排口和河道排口，旧接口不再代表独立业务边界。

**解决方案**：删除 `GisEnterpriseOutfallMapper`，新增真实 `GisOutfallMapper extends BaseMapperPlus<GisOutfall, GisOutfallVo>`，并提供 `countByEnterpriseId`、`countByRiverId`；企业服务改注入 `GisOutfallMapper`，河道删除保护也复用同一个 Mapper。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`

**现象**：第 2 步目标测试第一次进入执行阶段后，服务测试里的 `MapstructUtils.convert(bo, Entity.class)` 抛出 `ConvertException: cannot find converter from ...Bo to ...`，连既有 `GisEnterpriseServiceImplTest` 也出现同类失败。

**根因**：`MapstructUtils` 静态持有 `SpringUtils.getBean(Converter.class)` 返回的 MapStruct Plus `Converter`；最小化 Spring 测试上下文手工注册生成 Mapper 时，`SpringConverterFactory` 按 `BaseMapper<源类型, 目标类型>` 泛型查找转换器，测试上下文无法稳定暴露这些泛型转换器，导致 Converter 找不到 mapper。生产编译产物中的生成 Mapper 实际存在。

**解决方案**：新增测试专用 `GisTestConverterFactory`，显式注册服务单测需要的 BO 到 Entity 转换器；服务测试继续通过真实生成 Mapper 转换对象，但不依赖 Spring 泛型查找机制。目标测试 27 个用例通过，GIS 模块 `clean compile` 通过。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

**现象**：第 2 步提交前执行 `clean test` 时，`GisEnterpriseServiceImplTest` 编译失败，报 `无法访问GisEnterpriseArchiveMapper，找不到GisEnterpriseArchiveMapper的类文件`；检查 `GisEnterpriseServiceImpl.class` 后发现 Lombok 生成的构造器签名把 `GisEnterpriseArchiveMapper` 和 `IGisSpatialFeatureService` 编成了未带包名的描述符。

**根因**：该类使用 `@RequiredArgsConstructor` 生成构造器，在当前 Maven/注解处理环境中产出的构造器字节码签名异常，导致测试编译阶段解析 `new GisEnterpriseServiceImpl(...)` 时找不到默认包下的依赖类型。

**解决方案**：移除 `GisEnterpriseServiceImpl` 上的 Lombok 构造器生成，改为显式编写带 JavaDoc 的构造器；重新执行指定 `clean test` 后 27 个目标测试通过。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-16 GIS 一期第 3 步监测设备与设备绑定

**现象**：第 3 步先写服务测试和枚举策略测试后，目标测试在 `ruoyi-gis` 的 `testCompile` 阶段失败，报 `GisMonitorDevice`、`GisDeviceBind`、设备相关枚举、Mapper 和 Service 类不存在。

**根因**：这是本步 TDD 的预期 RED 状态；第 1、2 步尚未实现监测设备和设备绑定生产分层，新增测试先明确了设备编号唯一、设备枚举、坐标成对、有效绑定删除保护、重复绑定禁止和解除绑定状态更新等行为。

**解决方案**：新增 `gis_monitor_device`、`gis_device_bind` 两张表，补齐设备类型、协议类型、健康状态、绑定对象类型、绑定状态枚举，以及 Entity/BO/VO/Mapper/Service/Controller；重新运行目标测试后 18 个用例通过。

**相关文件**：`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java`

**现象**：第 3 步需要让企业删除前校验“企业目标的启用设备绑定”，但 `GisEnterpriseServiceImpl` 已因第 2 步 Lombok 构造器字节码问题改为显式构造器。

**根因**：显式构造器规避了 Lombok 构造器签名异常，但也意味着后续新增依赖时必须同步更新字段、JavaDoc、构造器参数和单测配置；只加字段或只加测试 Bean 都会导致编译或 Spring 测试上下文失败。

**解决方案**：在企业服务中显式注入 `GisDeviceBindMapper`，`hasAssociatedData` 追加 `ENTERPRISE` 目标类型的有效绑定计数；`GisEnterpriseServiceImplTest` 同步新增 mock Bean 和删除保护用例。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java`

## 2026-06-16 GIS 一期第 4 步 Excel 导入导出

**现象**：第 4 步需要给 9 类已落地要素补 Excel 模板、导入和导出入口，但导入导出日志、错误清单下载和确认导入流程属于后续第 5 步及增强范围；如果一次性混做，会把批量维护能力和审计闭环耦合在一起。

**根因**：一期需求把“Excel 导入导出”和“导入导出日志”拆成连续两个交付步骤；当前 `ruoyi-gis` 已具备单行 `insertByBo` 校验链路，但尚未落 `gis_import_log`、`gis_export_log` 等审计表，不能在第四步伪造半成品日志。

**解决方案**：本步先补 `GET /template`、`POST /import`、`POST /export` 同步接口，导入解析后统一进入 `GisExcelImportService`，逐行复用业务服务 `insertByBo` 并聚合错误；导出继续复用 `queryList` 和 `ExcelBuilder`。日志与错误清单下载保留到第 5 步。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisExcelImportService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`

**现象**：批量为 BO/VO 补 `@ExcelProperty` 时，第一次 Perl 机械替换把 `@ExcelProperty` 中的 `@ExcelProperty` 误当成 Perl 数组变量，导致字段上出现非法的 `(value = "...")` 片段。

**根因**：Perl 双引号替换串会解释 `@name` 数组变量；机械化批量改写 Java 注解时如果没有转义 `@`，会生成不可编译代码。

**解决方案**：立即用 `rg` 和 `git diff` 抽查发现异常，再用定向替换恢复为 `@ExcelProperty(...)`；后续批量替换注解时应使用 `\@` 或单引号/脚本变量安全构造，并在编译前用 `rg -n "^\s*\(value ="` 扫描残留。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`

## 2026-06-16 GIS 一期第 5 步日志审计

**现象**：第 5 步需要导入失败也记录 `gis_import_log`，但导入服务本身使用事务回滚业务写入；如果日志写入与导入业务处于同一个事务，失败日志会随导入异常一起回滚。

**根因**：第 4 步 `GisExcelImportService#importData` 通过抛出 `ServiceException` 聚合失败并触发事务回滚，适合保证业务数据一致性，但不适合直接在同一事务内保存失败审计记录。

**解决方案**：新增 `GisAuditLogService`，导入、导出、业务变更日志写入统一使用 `Propagation.REQUIRES_NEW` 独立事务；`GisExcelImportService` 在解析失败、空数据、业务失败和全部成功四类路径中都调用审计服务记录导入结果。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAuditLogService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisExcelImportService.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisExcelImportServiceTest.java`

**现象**：业务变更日志要求记录新增、编辑、删除、启用、禁用的 before/after 内容；如果直接把日志逻辑塞进 9 个业务 Service，会导致大量已有服务单测构造器和依赖配置一起扩散修改。

**根因**：当前 GIS 业务 Service 大多保持单表 CRUD 与校验职责，测试里直接构造 Service 并 mock Mapper；给每个 Service 注入审计依赖会扩大变更面，且部分 Service 已因 Lombok 构造器问题存在显式构造器维护成本。

**解决方案**：第 5 步将业务变更日志编排放在 Controller 层：写操作前后调用既有 `queryById` 获取快照，成功后通过 `GisAuditLogService` 写日志；这样复用已有读写接口，不改业务 Service 构造器和单测上下文。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAuditLogService.java`

## 2026-06-17 GIS 一期前端后台页面

**现象**：GIS 一期后端完成 9 类核心要素、导入导出和 3 类日志接口后，前端仓库仍缺少对应 Vben V5 后台管理页面和 API 模块；动态菜单即使配置权限，也没有可加载的页面组件。

**根因**：前后端仓库分离，后端一期计划不会自动生成 `nanda-gis-web` 的 Vben V5 页面；同时 GIS 后端接口包含驼峰路径、短横线路径和只读日志接口，不能直接套用旧 RuoYi Element 页面或生成模板的 `/changeStatus` 等默认约定。

**解决方案**：在 `nanda-gis-web` 按 Vben Admin V5 模式补齐 GIS 前端能力：新增共享枚举/渲染/导入/日志详情组件，封装 9 类核心要素和 3 类日志 API，落地企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定、导入日志、导出日志、变更日志页面；状态接口统一调用后端 `/status`，设备绑定不伪造编辑/状态接口，导入/导出日志只用列表行数据展示详情，变更日志调用真实详情接口。验证时 `pnpm -F @vben/web-antd run typecheck` 受仓库 `baseUrl` TS5101 基线阻塞，已用 `vue-tsc --ignoreDeprecations 6.0` 过滤确认 GIS 新增路径无类型错误，并执行 `pnpm build:antd` 构建通过。

**相关文件**：`apps/web-antd/src/api/gis`、`apps/web-antd/src/views/gisControl`、`apps/web-antd/src/views/gisControl/README.md`、`apps/web-antd/src/views/gisControl/_shared/options.ts`、`apps/web-antd/src/views/gisControl/_shared/import-modal.vue`、`apps/web-antd/src/views/gisControl/_shared/log-detail-modal.vue`

## 2026-06-17 GIS 一期前端操作列与详情只读修复

**现象**：企业列表操作列鼠标移入时，提示内容会把同一单元格内的“详情、编辑、禁用、查看排口、查看应急池、变更日志、删除”等所有操作文案一起显示；企业详情弹窗仍可编辑，且详情模式保留“取消/确定”按钮语义。检查后发现 GIS 其他核心要素页和日志页也都有操作列，多个业务弹窗复用同一详情模式。

**根因**：`nanda-gis-web` 的 VxeGrid 全局配置开启了 `showOverflow: true`，操作列没有显式关闭单元格溢出提示，导致操作列被当作整格内容展示 tooltip；GIS 弹窗只用 `mode === 'view'` 改标题和拦截提交，没有同步禁用表单控件，也没有隐藏 Modal footer。

**解决方案**：为 GIS 下所有 `action` 列显式设置 `showOverflow: false`，新增操作列回归测试覆盖 9 类核心要素、设备绑定和 3 类日志页面；新增 `modal-mode` 共享工具，在详情模式下统一设置表单禁用并隐藏 footer，新增模式状态单测，并在企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定弹窗打开时应用该状态。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/modal-mode.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/modal-mode.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/*/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/*/*-modal.vue`

## 2026-06-17 GIS 全局设计变更记录

**现象**：GIS 进入持续维护后，需求变更和设计调整不一定明确属于某一期；如果只记录在 `gis-phase1/README.md` 这类阶段台账中，跨阶段设计历史仍然会分散，后续二期或全局调整难以回溯。

**根因**：原有 `specs/` 与 `plans/` 更偏一次性设计和实施，阶段 README 更适合维护任务状态、验收和待确认项，不适合作为所有阶段设计变更的唯一入口。

**解决方案**：新增 `docs/superpowers/GIS-DESIGN-CHANGES.md` 作为 GIS 全局设计变更记录，所有阶段、所有模块的设计变更统一追加到该文档；`docs/superpowers/gis-phase1/README.md` 保留为一期任务状态、验收和待确认事项台账，并链接全局变更文档。`SKILL.md` 同步改为两层约束：全局设计变更进全局文档，阶段状态进阶段 README。

**相关文件**：`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`、`.codex/skills/gis/SKILL.md`

## 2026-07-03 管网节点移除所属管网字段

**现象**：`gis_pipeline_node.pipeline_id` 移除后，除了节点 CRUD 的 Entity/BO/VO/前端表单外，地图要素摘要、地图关联设施、管网删除校验和响应关联补全仍可能隐式读取节点所属管网。

**根因**：历史实现把“排水节点属于管网”和“管网起终点引用节点”两种关系同时存在，后续地图详情和关联设施查询复用了节点 `pipelineId` 反查管网；当 `start_node_id/end_node_id` 改为节点编号后，真实关系边界应只由管网表端点字段表达。

**解决方案**：删除节点表 `pipeline_id` 字段、索引、BO/VO/Entity 字段、查询条件和所属管网前端字段；管网保存只校验端点节点存在及园区一致；地图关系改为管网按端点 `node_code` 查询节点，节点按自身 `node_code` 反查起点或终点等于该编号的管网；地图节点摘要不再输出“所属管网”。

**相关文件**：`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`、`nanda-gis-web/src/views/gisControl/pipeline-node/data.tsx`

## 2026-06-17 GIS 一期菜单和字典 SQL

**现象**：GIS 一期前端页面、API 和权限码已经完成，但目标环境如果只执行 GIS 业务表 SQL，后台动态菜单不可见，前端本地枚举也无法通过后端系统字典统一维护。

**根因**：一期前后端开发先落业务表、接口和 Vben 页面，动态菜单、按钮权限和系统字典属于 `sys_menu`、`sys_dict_type`、`sys_dict_data` 初始化配置，不会随业务 CRUD 自动生成；同时 GIS 权限前缀存在驼峰、短横线两类命名，不能凭文件名手写猜测。

**解决方案**：在 `script/sql/gis.sql` 追加 GIS 一期菜单和字典初始化段。菜单组件路径以 `nanda-gis-web/apps/web-antd/src/views/gisControl/README.md` 为准，权限码以 `ruoyi-gis` Controller 的 `@SaCheckPermission` 和前端 `v-access:code` 为准，字典值以 GIS Java 枚举 code/info 和前端共享选项为准；脚本只提供菜单/字典数据，目标环境的具体角色授权仍需按业务角色分配菜单。

**相关文件**：`script/sql/gis.sql`、`docs/superpowers/plans/2026-06-17-gis-phase1-menu-dict-sql.md`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

## 2026-06-17 企业新增报错 Invalid bound statement

**现象**：新增企业信息时报 `Invalid bound statement (not found): org.dromara.gis.service.IGisSpatialFeatureService.upsertByBusiness`。

**根因**：`IGisSpatialFeatureService` 是历史遗留接口，却被标成了 `@Mapper`，被 MyBatis 扫成了 Mapper 代理；企业新增/修改又在保存后调用 `upsertByBusiness(...)`，于是 MyBatis 按接口方法名去找 statement，最终找不到对应 SQL 映射。

**解决方案**：确认空间要素同步不属于一期后，移除 `IGisSpatialFeatureService` 上的 `@Mapper`，并从 `GisEnterpriseServiceImpl` 的新增/修改链路中删除历史空间要素同步逻辑；企业保存只保留主数据写入和原有校验。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-17 GIS 一期前端详情页独立拆分

**现象**：GIS 一期前端最初把“详情”直接挂在新增/编辑弹窗里，通过 `mode='view'` 控制只读状态；需求变更后要求查看页面必须单独新建文件，且视觉风格参考登录日志的 `Descriptions` 详情组件。

**根因**：把查看逻辑和表单编辑逻辑放进同一个弹窗，会让详情页职责不纯，容易继续复用可编辑表单和 footer 行为；同时多个页面共享同一模式分支，后续需求变化时容易漏改某些业务页。

**解决方案**：为企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定新增独立 `*-detail-modal.vue`，详情页统一用 `Descriptions` 展示；原 `*-modal.vue` 只保留新增/编辑职责，列表页“详情”按钮切换到独立详情弹窗。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/detail.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/device-bind-detail-modal.vue`

## 2026-06-17 GIS 一期企业操作列收敛

**现象**：企业管理列表操作列同时平铺详情、编辑、禁用/启用、排口、应急池、变更日志、删除，列宽达到 400；用户希望禁用/启用参考角色管理状态栏展示，排口、应急池、变更日志组合到“更多”，鼠标聚焦自动展开。

**根因**：企业列表早期为快速补齐关联入口，把状态切换和关联入口都放在 action 插槽内；VxeGrid 操作列虽然关闭了整格 tooltip，但平铺按钮仍占用过多横向空间，不符合系统已有角色/用户管理中“状态列 + 更多菜单”的交互模式。

**解决方案**：企业 `status` 列改为命名插槽并在页面中接入 `ApiSwitch`，状态权限通过 `hasAccessByCodes(['gis:enterprise:status'])` 控制；操作列保留详情、编辑、删除，将排口、应急池、变更日志放入 Ant Design Vue `Dropdown`，使用 `trigger=['hover']` 和 `bottomRight` 实现鼠标悬停展开；新增操作列单测约束企业状态插槽和紧凑宽度。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`

## 2026-06-17 GIS 一期前端字典数据接入

**现象**：后端 `script/sql/gis.sql` 已生成 17 组 GIS 系统字典，但前端搜索表单、业务表单、列表列和详情弹窗仍通过 `_shared/options.ts` 中的本地数组维护枚举选项。

**根因**：前端页面先于后端菜单/字典初始化 SQL 完成，当时为了页面可用临时维护本地枚举；后端字典补齐后，如果继续保留本地数组，会造成标签、颜色、默认项和后端配置分裂。

**解决方案**：在 `DictEnum` 中补齐 17 个 GIS 字典类型；保留 `gisCommonStatusOptions` 等同名导出以减少页面改动，但其值统一改为 `getDictOptions(DictEnum.GIS_*)`；`renderGisOption` 改用系统 `DictTag` 渲染，继承后端字典 `listClass` 样式；测试中 mock `getDictOptions`，避免导入表格列配置时依赖 Pinia 实例。

**相关文件**：`nanda-gis-web/packages/constants/src/dict-enum.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/render.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

## 2026-06-17 GIS 企业/河道弹窗选择器

**现象**：排口、应急池、水利设施的搜索区和新增/编辑弹窗仍要求用户直接输入企业 ID 或河道 ID；用户明确要求改为弹窗选择，并且选择器要组件化，支持企业/河道检索、单选/多选、返回完整行对象和后续回显。

**根因**：前端一期早期按后端字段快速生成表单，直接把 `enterpriseId`、`riverId` 做成 `InputNumber`；此方式只满足接口提交，不满足业务用户按名称/编号查找主数据的操作习惯，也没有为后续其他关联字段预留通用回显和完整对象返回能力。

**解决方案**：新增 `_shared/relation-selector.ts` 和 `_shared/relation-selector.vue`，通过 `target='enterprise' | 'river'` 切换资源配置，复用现有企业/河道列表和详情接口；组件注册为 Vben 表单组件 `GisRelationSelector`，支持 `multiple` 参数、`update:value`、`update:selectedRows` 和 `change` 事件。回显优先使用传入行对象，其次按 ID 调详情接口补齐，查不到时显示 ID，保证旧数据仍能提交。排口、应急池、水利设施的查询 schema 和弹窗 schema 已统一替换为该组件。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`、`nanda-gis-web/apps/web-antd/src/adapter/component/index.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/data.tsx`

## 2026-06-17 GIS 关联选择器确认交互

**现象**：企业/河道选择弹窗打开后，用户反馈“点击企业后还是无法选择，也没有选择框，需要有 checkbox 选择框，也需要有确定和取消按钮”。此前单选场景没有展示 checkbox，且一度改成点击行立即回填，仍不符合用户对“勾选后确认”的操作预期。

**根因**：组件最初只在 `multiple=true` 时启用 Ant Design Vue Table 的 `rowSelection`，单选时依赖行点击或行内动作，缺少 checkbox 视觉反馈；后续单选立即回填又和用户明确要求的“确定/取消”流程冲突。

**解决方案**：表格始终启用 `rowSelection`，默认展示 checkbox；单选模式通过 `getGisRelationSelectedKeys(false, nextKeys, previousKeys)` 将勾选结果收敛为最多一个 key；单选/多选都保留 Modal 默认“确定/取消”，确定时统一 `emit update:value`、`update:selectedRows`、`change`，取消不回填。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

## 2026-06-17 GIS 关联选择器打开和清空方式

**现象**：用户要求点击弹窗需要通过配置决定是否点击输入框也弹出；默认只能点击“选择”按钮弹出。同时清空不应做成独立按钮，而应在输入框后面显示 `x` 清除。

**根因**：选择器初版把输入框点击和“选择”按钮点击都绑定为打开弹窗，并额外渲染了“清空”按钮；这种交互扩大了误触范围，也和 Ant Design 输入框内置 `allowClear` 的清空模式不一致。

**解决方案**：新增 `openOnInputClick` 组件参数，默认 `false`，只有显式为 `true` 时点击输入框才打开弹窗；保留“选择”按钮作为默认打开入口。删除独立“清空”按钮，清除入口最终改为输入框内部右侧 `x`，避免只读输入框 `allowClear` 渲染不稳定。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

## 2026-06-17 GIS 关联选择器清除图标和行点击选择

**现象**：用户反馈关联选择器输入框后面仍看不到清除 `x`，并要求弹窗内点击企业/河道所在行即可选择。

**根因**：只读输入框使用派生 `value` 时，Ant Design Vue 的 `allowClear` 在当前封装里渲染不稳定；同时行点击最初按旧 Ant Design Vue 习惯绑定为 `custom-row`，但当前项目使用的 `antdv-next` Table 从 `onRow` 读取行事件，导致行点击回调未触发；checkbox 单元格点击还需要避免冒泡后二次反选。

**解决方案**：新增 `isGisRelationClearVisible`、`getGisRelationRowClickKeys` 和 `on-row` 绑定回归测试；组件改为在输入框内部右侧渲染明确的 `x` 清除入口，并在点击时阻止冒泡；表格行点击改用 `:on-row="customRow"` 绑定，通过 helper 切换临时选中 key，checkbox 区域点击由 `rowSelection` 自己处理，不再触发行点击二次反选。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

## 2026-06-17 GIS 关联选择器状态 Tag 展示

**现象**：关联选择器弹窗中的企业/河道状态列仍按纯文本展示，用户要求使用 Tag 渲染，正常为绿色、禁用为灰色。

**根因**：选择器弹窗列配置最初只复用 `getGisOptionLabel` 输出字典文本，没有复用列表页的状态标签展示；`getDictOptions` 是异步填充数组，弹窗首次渲染时可能还没有字典项，导致标签文本回退为 `0/1`。后续仅在 columns 上增加 `customRender` 仍没有生效，因为当前 `antdv-next` Table 主要通过 `bodyCell` 插槽链路覆盖单元格。

**解决方案**：新增 `getGisRelationStatusTagColor` 和 `getGisRelationStatusLabel`，固定将 `0` 显示为绿色“正常”，`1` 显示为灰色“禁用”；弹窗状态列移除 columns `customRender`，改用 Table `#bodyCell` 插槽在 `column.dataIndex === 'status'` 时返回 Ant Design `Tag`，并保留非状态列默认渲染。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

## 2026-06-17 GIS 查询栏企业/河道多选查询

**现象**：查询栏中的企业和河道选择器虽然配置了 `multiple: true`，但仍使用 `enterpriseId`、`riverId` 单值字段名；后端 BO 也只有单值 ID 字段，导致多选数组无法形成有效查询条件。

**根因**：组件层支持单选/多选，但查询表单参数和新增/编辑表单参数混用了同一组单值字段；后端查询 wrapper 只按 `eq` 处理单个 ID，没有接收数组参数并转换为 `IN` 条件。

**解决方案**：查询栏统一使用 `enterpriseIds`、`riverIds` 复数字段提交数组；新增/编辑弹窗继续使用 `enterpriseId`、`riverId` 单值字段。后端 `GisOutfallBo`、`GisEmergencyPoolBo`、`GisHydraulicFacilityBo` 增加查询专用 List 字段，Service 在单值 ID 为空且列表非空时追加 `IN` 条件。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/data.tsx`、`nanda-gis-web/apps/web-antd/src/api/gis/outfall/model.d.ts`、`nanda-gis-web/apps/web-antd/src/api/gis/emergency-pool/model.d.ts`、`nanda-gis-web/apps/web-antd/src/api/gis/hydraulic-facility/model.d.ts`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisHydraulicFacilityBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java`

## 2026-06-17 GIS 通用状态列切换统一

**现象**：企业管理已按角色管理模式在状态列用 `ApiSwitch` 切换状态，但河道、管网、排口、应急池、水利设施、排水节点、监测设备仍在操作列平铺“启用/禁用”按钮。

**根因**：GIS 前端页面分批生成和修正，企业操作列先单独完成收敛，其余页面仍保留早期快速生成的状态 `Popconfirm` 按钮；这会造成同一类状态修改入口不一致，也让操作列宽度难以收敛。

**解决方案**：扩展 `action-column.test.ts`，先断言所有通用状态业务的 `status` 列必须使用命名插槽并观察 7 个页面失败；随后将 7 个页面统一改为状态列 `ApiSwitch`，使用 `EnableStatus.Enable/Disable` 提交现有 `changeStatus` 接口，权限仍用各自 `gis:*:status`，操作列移除启用/禁用按钮。设备绑定解除绑定不是通用启停状态，不纳入本次范围。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/river/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/index.vue`、各页面同目录 `data.tsx`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`

## 2026-06-18 GIS 操作列更多菜单收敛

**现象**：除企业管理外，河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定仍把查看关联、绑定设备、查看绑定、变更日志、解除绑定等非基础动作平铺在操作列。

**根因**：状态列切换收敛后，操作列仍残留早期补齐关联入口时的平铺按钮；不同页面按钮数量不同，导致操作列宽度和交互不一致。设备绑定的解除绑定虽然是危险动作，但用户要求除详情、编辑、删除外都进入“更多”，因此不能继续作为直接操作按钮。

**解决方案**：扩展 `action-column.test.ts` 静态读取各业务 `index.vue`，断言非基础动作不再出现在直接 `action-button` 中，并要求页面存在 `moreMenuItems` 和 `Dropdown`；各页面复用企业管理的 `Dropdown` 悬停菜单模式，原动作函数只迁移入口。设备绑定的“解除绑定”改为更多菜单项，点击后用 `window.modal.confirm` 保留二次确认。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/river/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/index.vue`、各页面同目录 `data.tsx`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`

## 关联选择器资源化扩展与设备绑定动态目标选择

**现象**：企业/河道选择器继续扩展会把每类资源的 API、字段、检索条件和展示列都堆到通用组件中；设备绑定 `targetId` 还需要随 `targetType` 切换目标资源。

**根因**：原实现只面向企业和河道，资源差异与弹窗交互混在同一个模块里；设备绑定目标类型是业务枚举，不适合在页面 schema 中散落复杂条件。

**解决方案**：拆出 `relation-resources.ts` 管理资源配置，通用选择器只消费抽象资源；新增 `GisDeviceBindTargetSelector` 根据 `targetType` 动态映射资源，不支持的 `MEASURE_POINT` 保持禁用提示；后端为查询区数组字段补齐 `IN` 查询。

**相关文件**：`relation-resources.ts`、`relation-selector.vue`、`device-bind-target-selector.vue`、`device-bind/data.tsx`、`pipeline-node/data.tsx`、`GisPipelineNodeBo.java`、`GisDeviceBindBo.java`、`GisPipelineNodeServiceImpl.java`、`GisDeviceBindServiceImpl.java`

## 关联对象响应补全避免递归膨胀

**现象**：前端需要企业、河道等关联对象字段，但如果直接把嵌套 VO 继续递归补全，会导致设备绑定 target 为排口时继续展开企业、河道，响应体不可控。

**根因**：GIS 一期多个 VO 互有关联，响应增强如果没有边界，容易从“展示关联对象”演变为无限层级聚合。

**解决方案**：只在顶层业务响应中调用 `GisRelationResponseAssembler`，嵌套对象使用 Mapper 直接映射出的 VO，不递归补全内部关联字段；不存在或暂未落地的 target 类型返回 `null`。

**相关文件**：`GisRelationResponseAssembler.java`、`GisDeviceBindVo.java`、`GisOutfallVo.java`。

## 关联对象前端展示和 Excel 导出名称化

**现象**：后端已经为排口、应急池、水利设施、排水节点、设备绑定补齐关联对象响应，但前端列表和详情仍展示企业、河道、管网、设备、绑定对象等关联 ID；同时业务要求导出也展示名称，但导入模板和导入解析仍继续使用 ID。

**根因**：前端早期按后端单值 ID 字段生成列和详情项，后端导出也直接复用 VO 上的关联 ID `@ExcelProperty`；新增嵌套关联对象后，展示层和导出注解没有同步切换到名称字段。导入链路复用 BO 字段，不能为了导出改名而破坏导入 ID 入参。

**解决方案**：前端新增关联名称 formatter，并在列表列和详情弹窗中优先读取嵌套对象名称，缺对象时回退 ID；后端 VO 将关联 ID 标记为 `@ExcelIgnore`，新增 `enterpriseName`、`riverName`、`pipelineName`、`deviceName`、`targetName` 等导出名称字段并由 `GisRelationResponseAssembler` 填充，缺对象时回退 ID 字符串；BO 不改名，导入模板和导入解析继续使用 ID。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/render.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/*/data.tsx`、`nanda-gis-web/apps/web-antd/src/views/gisControl/*/*-detail-modal.vue`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`。

## 关联对象 VO 导出 Converter 报错

**现象**：排口导出时报错 `Can not find 'Converter' support class GisEnterpriseVo`，导出器尝试把 `GisEnterpriseVo` 写入 Excel 单元格。

**根因**：GIS VO 没有统一使用 `@ExcelIgnoreUnannotated`，因此只要字段没有显式 `@ExcelIgnore`，Excel 导出仍可能扫描到该字段。此前只把关联 ID 改为 `@ExcelIgnore`，但 `enterprise`、`river`、`pipeline`、`device`、`target` 等嵌套关联对象字段只是不带 `@ExcelProperty`，没有显式忽略，导致导出器按对象类型查找 Converter。

**解决方案**：所有仅用于接口响应的嵌套关联对象字段都显式加 `@ExcelIgnore`；`GisRelationObjectVoPolicyTest` 增强为断言关联对象字段既没有 `@ExcelProperty`，也必须有 `@ExcelIgnore`。后续新增 VO 响应对象字段时，若该字段不参与导入导出，必须同步标记 `@ExcelIgnore`。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`。

## 二期地图底座与图层框架首轮开发

**现象**：GIS 二期完整需求覆盖地图底座、图层、弹窗、检索、测量、收藏、周边设施、拓扑和移动标注；如果一次性开发，会把地图底座、业务数据可见性和交互增强混在一起，验收边界不清晰。

**根因**：一期数据模型已经落地，但真实地图展示还依赖底图 token、默认中心点、坐标质量和图层配置；移动标注、检索定位、完整业务弹窗等能力又会引入额外状态流转和 UI 复杂度，不适合作为第 1 步的前置条件。

**解决方案**：二期首轮收敛为地图底座、底图接入、图层配置、用户偏好、一期 8 类业务对象图层数据接口和 GIS 一张图展示；后端新增 `/gis/map/config`、`/gis/map/layers`、`/gis/map/layer-data`、`/gis/map/layer-preference`，前端复用现有 `map_3d_globe` / Mars3D 能力，不新增地图依赖。目标环境 token、默认中心点、正射影像服务和真实坐标质量继续作为待确认项。

**相关文件**：`docs/superpowers/gis-phase2/README.md`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapLayerConfigController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`、`nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-layers.ts`

## 二期地图检索与定位首轮开发

**现象**：地图底座已能展示图层，但用户无法通过关键词快速找到企业、排口、河道、管网、节点或设备；如果前端分别调用 8 类业务接口，会重复业务字段差异和权限边界。

**根因**：第 1 步只解决地图要素展示，没有提供搜索结果协议；一期业务对象名称、编号和空间字段各不相同，需要后端统一聚合后才能稳定复用。

**解决方案**：新增 `/gis/map/search` 后端聚合检索接口，按业务类型返回统一分组结果和 `located` 状态；前端新增搜索面板和 composable，点击结果后定位、高亮并联动基础摘要。缺坐标结果保留展示但禁用定位，作为数据治理提示。

**相关文件**：`GisMapController.java`、`GisMapServiceImpl.java`、`GisMapSearchBo.java`、`GisMapSearchResultVo.java`、`nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-search.ts`

## 二期地图搜索面板类型导入兼容

**现象**：前端 GIS 单测通过后，过滤 typecheck 仍输出 `src/views/gisControl/home/components/map-search-panel.vue` 中 `ant-design-vue` 和 `@ant-design/icons-vue` 模块类型无法解析，以及 `InputSearch` 旧插槽 `enterButton` 不存在的问题。

**根因**：当前前端项目使用 `antdv-next` 和 `@antdv-next/icons` 作为 Ant Design Vue 适配入口，直接从 `ant-design-vue`、`@ant-design/icons-vue` 导入会绕开项目依赖和类型声明；同时 `antdv-next` 的 `InputSearch` 类型暴露 `searchIcon` 插槽，不支持旧的 `enterButton` 插槽签名。

**解决方案**：搜索面板改用 `antdv-next` 导入 `InputSearch`、`Empty`、`Spin`、`Tag`，改用 `@antdv-next/icons` 导入 `SearchOutlined`，并将搜索图标插槽切换为 `#searchIcon`；过滤 typecheck 重新确认仅剩既有 `src/components/map/map_3d/data.tsx` 基线错误。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`、`nanda-gis-web/apps/web-antd/types/global-components.d.ts`、`nanda-gis-web/apps/web-antd/src/views/workflow/task/taskWaiting.vue`

## 二期地图搜索高亮清理和线要素定位

**现象**：搜索结果点击后可以生成临时高亮，但清空搜索或重新搜索时旧高亮不会被清理；河道、管网等线要素后端返回 `located=true` 和 geometry，前端却只按经纬度定位，点击线要素结果时可能不移动地图也不显示搜索高亮。

**根因**：搜索面板事件直接绑定 `mapSearch.clearSearch` 和 `mapSearch.search`，没有经过页面级地图清理逻辑；`locateSearchItem` 和 `createSearchHighlight` 只消费点要素的 `longitude`、`latitude`，没有复用已有 `parseLinePositions` 从 GeoJSON 线坐标推导定位点。

**解决方案**：新增 `handleSearchClear` 和 `handleMapSearch` 包装搜索事件，清空或重新搜索前统一调用 `clearSearchHighlight`；新增 `getSearchLocation` 和 `getPositionCenter`，点要素优先使用经纬度，线要素从 geometry 坐标均值生成定位点，定位和临时高亮共用同一位置。源码断言测试补充清理 wrapper 和定位点函数约束。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts`

## 二期前端地图实现回退

**现象**：GIS 二期前端地图页、图层面板、搜索面板、定位和高亮已实现后，用户明确要求“回退前端关于地图的修改，前端地图不要碰，由人工手动操作，关于地图展示等实现只管后端”。

**根因**：地图展示前端涉及人工手动操作和项目侧页面实现边界，继续由 AI 修改 `nanda-gis-web` 地图相关文件会干扰人工接管；后端地图配置、图层数据和检索接口仍可作为稳定接口供人工前端对接。

**解决方案**：在 `nanda-gis-web` 对 `58950dd97`、`fe851fb07`、`ca36abf6b`、`6e8437a79`、`a75abba83`、`66142c06b` 生成对应 revert 提交，使文件树回到远端 `muniu/gis-v1.0.0` 基线；后端保留二期地图接口和文档。后续除非用户重新明确授权，AI 不再修改前端地图展示、图层、搜索定位和高亮相关文件。

**相关文件**：`nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`、`nanda-gis-web/apps/web-antd/src/api/gis/map/model.d.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase2/README.md`

## GIS 表单弹窗关闭后无法再次打开

**现象**：企业和监测设备的新增/编辑表单弹窗打开并关闭一次后，再次点击新增或编辑时弹窗无法正常打开；同类 GIS 表单页存在相同生命周期风险。

**根因**：GIS 新增/编辑弹窗通过 `useVbenModal` 默认启用 `destroyOnClose`，关闭动画结束后内部 `BasicForm` 会卸载；但这些弹窗的 `onClosed` 仍执行 `await formApi.resetForm()`。`FormApi.resetForm()` 在表单已卸载时会等待下一次挂载，导致上一次关闭遗留的 reset 在下一次打开时介入刚挂载的表单，形成打开/重置竞态。

**解决方案**：凡是 `onClosed` 中需要重置 Vben 表单的 GIS 新增/编辑弹窗，显式设置 `destroyOnClose: false`，让表单实例保持挂载直到 reset 完成；新增回归测试约束 9 个 GIS 表单弹窗必须保持该配置。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/device-bind-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts`

## 设备绑定解除入口与状态列口径冲突

**现象**：设备绑定页面先前按独立业务动作保留“解除绑定”入口，后来用户明确要求去掉解除绑定功能，改为在绑定状态列通过 `ApiSwitch` 修改状态。

**根因**：早期设计把设备绑定的解除动作排除在通用状态列改造之外，导致页面交互和后端权限仍围绕 `gis:device-bind:remove` 与 DELETE 接口组织；需求澄清后，这个口径已不再适用。

**解决方案**：设备绑定页面移除批量/行内解除绑定入口和前端 DELETE API 封装；绑定状态列改用 `ApiSwitch` 调用 `PUT /gis/device-bind/status`；后端新增状态接口、审计变更日志，并移除旧 DELETE 解除绑定入口；菜单权限 SQL 从 `gis:device-bind:remove` 改为 `gis:device-bind:status`。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/index.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/data.tsx`、`nanda-gis-web/apps/web-antd/src/api/gis/device-bind/index.ts`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`、`script/sql/gis.sql`、`docs/superpowers/GIS-DESIGN-CHANGES.md`

## GIS 关联选择器状态过滤口径

**现象**：企业、设备、河道等关联选择器弹窗带有状态筛选，实际选择时容易只看到正常/未禁用记录，不符合用户要求的“可选择全部状态记录”口径。

**根因**：关联选择器资源查询模型沿用了业务列表的 `status` 查询字段，弹窗搜索区也暴露了状态下拉；共享资源配置扩展到设备、管网、排口等对象后，这个状态过滤能力被所有关联选择器继承。

**解决方案**：关联选择器弹窗移除状态下拉，`relation-resources.ts` 的企业、河道、管网、设备、排口、应急池、水利设施、排水节点查询构建器不再提交 `status` 参数；状态列 Tag 展示保留，仅用于识别记录状态。新增回归测试约束即使传入遗留 `status` 值，资源查询也不会带出状态过滤。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`

## GIS 一期部门数据权限接入不能只改列表查询

**现象**：一期权限验收策略测试最先发现核心业务 Mapper 的 `selectVoList` 缺少 `@DataPermission`；继续核对后，状态修改链路仍有 `lambda().update()` 和 `update(null, LambdaUpdateWrapper)`，即使列表查询加了权限，状态修改仍可能绕过 Mapper 方法上的数据权限注解。

**根因**：GIS 早期 CRUD 按生成器风格实现，列表、分页、详情、删除和更新入口分散在 `BaseMapperPlus` 默认方法、业务 Mapper 和 Service wrapper 更新中；只给某个查询方法补注解无法覆盖写入入口。RuoYi-Plus 数据权限主要依赖 Mapper 方法拦截，Service 直接构造 wrapper 更新不会经过带注解的 `updateById` 方法。

**解决方案**：新增 `GisDeptDataPermissionMapper` 统一覆写 `selectVoPage`、`selectVoList`、`selectById`、`selectByIds`、`deleteByIds` 并声明 `@DataPermission(@DataColumn(key = "deptName", value = "dept_id"))`；9 类核心业务 Mapper 继承该基础接口并各自覆写 `updateById` 加同一权限注解；所有状态修改改为构造只含主键和状态字段的实体后调用 `updateById`。策略测试同时约束导出复用 `queryList`、导入复用 `insertByBo`。

**相关文件**：`GisDeptDataPermissionMapper.java`、`GisEnterpriseMapper.java`、`GisDeviceBindMapper.java`、`GisEnterpriseServiceImpl.java`、`GisDeviceBindServiceImpl.java`、`GisPermissionIsolationPolicyTest.java`

## Maven 指定测试仍会先编译全部测试源码

**现象**：运行 `-Dtest=GisPermissionIsolationPolicyTest` 时，Maven 仍先在 `testCompile` 阶段编译 `ruoyi-gis/src/test/java` 下全部测试源码，目标测试会被无关测试的抽象类/接口实例化问题阻塞。

**根因**：Surefire 的 `-Dtest` 只筛选执行阶段的测试类，不会限制 Maven test-compile 的源码范围；此前 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 测试配置中实例化接口或抽象实现，导致目标测试还没执行就失败。

**解决方案**：按真实实现类修正两个既有测试的 Bean 构造，并把 `GisExcelImportServiceImpl` 依赖收敛到 `GisAuditLogService` 接口，避免测试配置依赖具体抽象类。后续遇到指定测试被 testCompile 阻塞，先看完整编译错误，不要误判为目标测试本身失败。

**相关文件**：`GisAuditLogServiceTest.java`、`GisExcelImportServiceTest.java`、`GisExcelImportServiceImpl.java`

## GIS 阶段台账状态不能只看计划文件

**现象**：GIS 一期菜单和字典 SQL 计划文件中 Task 1-3 已全部标记完成，`script/sql/gis.sql` 也已包含菜单、权限和字典初始化数据，但 `docs/superpowers/gis-phase1/README.md` 的后端配置任务仍显示“提交占位 / 进行中”。

**根因**：计划文件记录的是实施步骤，阶段 README 才是对外可读的任务台账；如果只更新计划和全局变更记录，不同步阶段 README，就会在后续“下一步任务”判断时把已完成事项误判为待做。

**解决方案**：复核 SQL 实际覆盖前端 README 的 13 个组件路径、一期页面和地图入口权限码、17 组 GIS 字典类型后，将一期后端配置任务状态修正为已完成，并追加 2026-06-21 验收记录。后续完成任务时必须同时扫描阶段 README 中的“提交占位”、“进行中”、“未开始”状态，避免计划和台账分裂。

**相关文件**：`docs/superpowers/plans/2026-06-17-gis-phase1-menu-dict-sql.md`、`docs/superpowers/gis-phase1/README.md`、`script/sql/gis.sql`、`nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

## GIS 阶段台账已完成任务也不能保留提交占位

**现象**：GIS 一期前端台账中，字典数据接入、关联对象选择器、企业操作列、通用状态列和更多菜单 5 个任务状态均为“已完成”，但“实现提交”列仍写“提交占位”，扫描下一步任务时容易把这些历史前端事项误判为尚未交付。

**根因**：前端实现提交在 `nanda-gis-web` 仓库，后端仓库阶段 README 只同步了任务状态和验收结果，没有同步回填跨仓库提交号；后端文档提交和前端实现提交分散后，单看状态列不足以判断台账是否真正收口。

**解决方案**：回查 `nanda-gis-web` 与后端仓库历史提交，将 5 个已完成任务的“实现提交”列补齐为实际前端仓库提交和后端文档提交；后续扫描阶段 README 时，除了状态列，也要检查“实现提交”列是否还残留提交占位。

**相关文件**：`docs/superpowers/gis-phase1/README.md`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/index.vue`

## GIS 阶段台账不能长期保留本轮提交占位

**现象**：GIS 一期阶段 README 中还有 5 个已完成任务的“实现提交”列写“本轮提交”，包括关联对象响应补全、关联字段导出名称化、部门数据权限隔离、关联字段名称展示和设备绑定页面。合并后继续保留该占位会让后续阅读者无法判断具体落在哪些前后端提交。

**根因**：实施过程中为了先完成任务闭环，阶段 README 使用了相对语义“本轮提交”；任务随后经过多次提交、合并和前后端仓库拆分后，该语义失去稳定指向，尤其前端任务的实际提交并不在后端仓库历史里。

**解决方案**：回查后端仓库和 `nanda-gis-web` 历史，将 5 个占位替换为稳定 commit hash；跨仓库任务显式区分“前端仓库”和“后端”提交。后续合并后扫描台账时，除提交占位外也要扫描本轮提交占位。

**相关文件**：`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/index.vue`

## GIS 后端目标测试复测不能沿用历史阻塞结论

**现象**：阶段台账曾记录后端目标测试受 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 抽象类或接口实例化的 `testCompile` 问题阻塞；2026-06-21 修复该历史阻塞后重新运行目标测试，失败点已变成 `GisMapPolicyTest` 读取 `script/sql/gis.sql` 的相对路径错误，以及排口、应急池、水利设施轻量 Service 测试中 MyBatis-Plus lambda wrapper 找不到实体缓存。

**根因**：Surefire 执行指定测试时工作目录在 `ruoyi-modules/ruoyi-gis` 模块下，不能假设相对路径从仓库根目录开始；同时这些轻量 Spring 测试没有启动完整 MyBatis-Plus Mapper 扫描流程，直接展开 `LambdaQueryWrapper` 时缺少 `TableInfoHelper` 缓存。

**解决方案**：`GisMapPolicyTest` 改为向上查找仓库根目录后读取 `script/sql/gis.sql`；新增 `GisTestMyBatisPlusUtils` 在轻量测试 `@BeforeAll` 中初始化实体表信息缓存。随后使用 JDK25 复跑 12 个后端目标测试类，61 个测试通过；单独复跑 `GisEnterpriseServiceImplTest`，8 个测试通过。阶段 README 和 GIS skill 已同步把历史阻塞口径改为复测结果。

**相关文件**：`GisMapPolicyTest.java`、`GisTestMyBatisPlusUtils.java`、`GisOutfallServiceImplTest.java`、`GisEmergencyPoolServiceImplTest.java`、`GisHydraulicFacilityServiceImplTest.java`、`.codex/skills/gis/SKILL.md`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/gis-phase2/README.md`

## GIS 地图要素详情不能假设对象一定可定位

**现象**：二期第 3 步新增 `/gis/map/feature-detail` 时，企业详情首个用例通过后，缺坐标企业、管网线要素、不支持业务类型、空业务 ID 和查无数据场景都会在临时实现中退化为 `NullPointerException`，不能给人工前端提供稳定错误语义和详情数据。

**根因**：地图图层接口只返回可定位要素，而详情接口的职责不同：点击或搜索详情需要返回原始业务 VO，即使点位缺经纬度或线要素缺 geometry，也应返回 `located=false` 的详情壳；同时 8 类业务对象必须按 `GisMapBizTypeEnum` 分派到对应 Mapper，不能默认走企业 Mapper。

**解决方案**：`queryFeatureDetail` 先校验 `bizType` 和 `bizId`，再按 8 类业务类型查询对应 Mapper 的 `selectVoById`；存在业务对象时复用 `GisMapFeatureAssembler` 生成地图字段，无法生成地图要素时保留基础名称、编码、状态、经纬度或 geometry，并返回 `located=false`；查无数据统一抛出 `地图要素不存在或无权访问`。

**相关文件**：`GisMapController.java`、`IGisMapService.java`、`GisMapServiceImpl.java`、`GisMapFeatureDetailBo.java`、`GisMapFeatureDetailVo.java`、`GisMapServiceImplTest.java`、`GisMapFeatureDetailPolicyTest.java`

## GIS 地图收藏列表不能只返回收藏表字段

**现象**：二期第 4 步新增地图收藏接口时，最小实现只把 `gis_map_favorite` 记录原样返回，服务测试发现收藏列表没有 `featureId`、`layerCode`、经纬度、geometry 和 `located` 等定位摘要；新增收藏也会把空白收藏名直接写入数据库。

**根因**：地图收藏是用户偏好表，但前端“我的收藏”需要点击后直接定位地图要素；如果列表只返回收藏表字段，人工前端还要逐条再调用详情接口或自行拼 8 类业务详情，重复了第 3 步已经收敛的 `bizType + bizId` 详情能力。

**解决方案**：收藏新增和列表统一复用 `queryFeatureDetail`。新增收藏先校验业务类型和业务对象存在，空白收藏名使用地图要素名称补齐，并按 `userId + bizType + bizId` 拒绝重复收藏；收藏列表逐条补全地图定位摘要，若业务对象已删除或无权访问，则保留收藏记录并降级为 `located=false`，名称回退为收藏名。

**相关文件**：`GisMapFavorite.java`、`GisMapFavoriteBo.java`、`GisMapFavoriteVo.java`、`GisMapFavoriteMapper.java`、`GisMapController.java`、`IGisMapService.java`、`GisMapServiceImpl.java`、`GisMapServiceImplTest.java`、`GisMapFavoritePolicyTest.java`、`script/sql/gis.sql`

## JDK25 下 Mockito inline 自附加失败不是业务测试失败

**现象**：GIS 地图收藏最终组合回归中，`GisMapServiceImplTest` 单跑曾通过，但与策略测试组合执行时 18 个用例全部报 `ApplicationContext failure threshold exceeded`。查看 surefire 首个根因后，实际失败发生在测试配置创建 `Mockito.mock(...)` Mapper bean 时：`Could not initialize inline Byte Buddy mock maker`，并提示 JDK25 当前进程无法 self-attach。

**根因**：Spring Boot 4.1 测试依赖使用 Mockito 5.23.0，默认 inline mock maker 在 JDK25 下需要 agent；如果未显式配置 javaagent，Mockito 会尝试运行时自附加，受 JDK/进程环境影响可能失败。后续的 Spring `ApplicationContext failure threshold exceeded` 只是同一上下文加载失败后的连锁错误，不是收藏服务逻辑回归。

**解决方案**：不要根据二级上下文错误修改业务代码；先读取 surefire 报告中的第一个 `Caused by`。本次在 `ruoyi-gis` 模块 Surefire 配置中显式添加 Mockito javaagent：`-javaagent:${settings.localRepository}/org/mockito/mockito-core/${mockito.version}/mockito-core-${mockito.version}.jar`，并固定当前 effective Mockito 版本 `5.23.0`。随后 JDK25 组合回归 5 个测试类、32 个测试通过，Mockito 自附加警告消失。

**相关文件**：`ruoyi-modules/ruoyi-gis/pom.xml`、`GisMapServiceImplTest.java`、`docs/superpowers/gis-phase2/README.md`

## GIS 地图关联设施查询不要复用业务列表拼装前端逻辑

**现象**：二期第 5 步需要地图弹窗查看关联设施，如果前端按企业、排口、河道、管网、设备等业务类型分别调用后台管理接口，会在人工地图实现中重复关联规则、定位字段拼接和缺坐标降级逻辑。

**根因**：一期业务对象的直接关联分散在不同表字段和设备绑定表中，且设备绑定目标存在 `MEASURE_POINT` 这类当前无地图业务 VO 的类型；地图场景需要的是可继续定位的统一摘要，不是各后台管理列表的完整分页响应。

**解决方案**：新增 `/gis/map/relations` 后端聚合接口，先复用 `queryFeatureDetail` 校验源要素和生成源摘要，再按 `GisMapBizTypeEnum` 分派直接关联查询；关联项统一转换为 `GisMapSearchItemVo`，缺坐标或缺线几何时保留对象并返回 `located=false`；设备绑定只查询启用绑定，监测设备反查目标时忽略 `MEASURE_POINT`。

**相关文件**：`GisMapController.java`、`IGisMapService.java`、`GisMapServiceImpl.java`、`GisMapRelationBo.java`、`GisMapRelationGroupVo.java`、`GisMapRelationResultVo.java`、`GisDeviceBindMapper.java`、`GisMapServiceImplTest.java`、`GisMapRelationPolicyTest.java`

## GIS 地图周边设施查询测试夹具坐标要真实匹配半径语义

**现象**：二期第 6 步周边查询服务测试第一次转绿时，策略测试通过，但服务测试出现两处断言失败：显式坐标排序用例实际返回设备在排口前面；`includeDisabled=true` 用例仍返回 0 条。

**根因**：失败不是服务实现没有排序或没有包含禁用数据，而是测试夹具复用了历史 helper 的默认坐标。默认排口坐标距中心点约数百米，默认设备坐标更近；禁用排口的默认坐标也超出默认 500 米半径，导致即使包含禁用数据也会被半径过滤掉。

**解决方案**：修正测试数据而不是放宽生产逻辑：需要表达“近排口”时显式设置排口经纬度接近中心点；需要表达“禁用但在半径内”时同样显式设置候选坐标。后续写半径、排序、范围过滤测试时，不能只看业务名称，要核算或显式控制经纬度距离。

**相关文件**：`GisMapServiceImplTest.java`、`GisMapServiceImpl.java`、`GisMapNearbyBo.java`、`GisMapNearbyItemVo.java`、`GisMapNearbyGroupVo.java`、`GisMapNearbyResultVo.java`

## GIS 标注状态联动处理记录避免递归和循环依赖

**现象**：二期第 8 步要求新增处理记录时同步更新标注状态，同时既有 `/gis/marker/status` 状态接口也要自动写处理记录。如果处理记录服务继续调用 `IGisMarkerService.updateStatus(...)`，会再次进入处理记录写入链路；如果标注服务直接注入处理记录服务、处理记录服务又注入标注服务，Spring 启动时还会形成服务循环依赖。

**根因**：`updateStatus` 从单纯更新字段变成了“写处理记录”的业务入口，而处理记录保存成功后仍需要一个不再写记录的底层状态更新动作。两个服务互相协作时，如果没有区分编排入口和直接更新入口，会同时产生运行时递归和容器构造期循环依赖。

**解决方案**：在 `IGisMarkerService` 增加 `updateStatusDirect(Long markerId, String processStatus)`，只校验并执行 `markerMapper.updateById(...)`；`GisMarkerProcessRecordServiceImpl.insertByBo(...)` 写记录成功后调用 direct 方法，`GisMarkerServiceImpl.updateStatus(...)` 则委托 `insertStatusChangeRecord(...)` 写默认记录。`GisMarkerServiceImpl` 改为显式构造器，并对 `IGisMarkerProcessRecordService` 构造参数使用 `@Lazy`，避免 Spring 在服务互相引用时提前解析完整依赖链。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerProcessRecordService.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`

## GIS 轻量服务测试的 MapStruct 转换器要注册实际转换方向

**现象**：二期第 9 步标注图片上传服务使用 `MapstructUtils.convert(add, GisMarkerAttachmentVo.class)` 将新写入的 Entity 转为 VO。轻量 Spring 单测只注册 BO 到 Entity 转换时，上传成功用例会在转换阶段找不到 Entity 到 VO 的 mapper，而不是失败在业务断言。

**根因**：GIS 轻量服务测试没有启动完整 Spring Boot 上下文和全部 MapStruct Plus 生成 mapper 扫描，只通过 `GisTestConverterFactory` 显式提供测试所需转换器。此前多数服务只在写入时执行 BO 到 Entity 转换，新增上传服务则需要 Entity 到 VO 的反向响应转换。

**解决方案**：在 `GisTestConverterFactory` 中同时注册 `GisMarkerAttachmentBo -> GisMarkerAttachment` 和 `GisMarkerAttachment -> GisMarkerAttachmentVo` 两个方向；后续服务测试若生产逻辑新增 `MapstructUtils.convert(X, Y.class)`，测试工厂也必须按真实 `X -> Y` 转换方向补齐生成 mapper。

**相关文件**：`GisMarkerAttachmentServiceImpl.java`、`GisMarkerAttachmentServiceImplTest.java`、`GisTestConverterFactory.java`

## GIS 标注可见范围要同时覆盖地图直读路径

**现象**：二期第 10 步给标注点服务增加 `queryById`、列表、修改、状态和删除的可见范围校验后，如果只改 `GisMarkerServiceImpl`，地图标注图层、全要素检索和 `MARKER` 要素详情仍会通过 `GisMapServiceImpl` 直接读取 `GisMarkerMapper`，绕过标注点服务的访问判断。

**根因**：地图服务为了统一聚合图层、检索、详情、收藏、关联和周边设施，历史上直接注入各业务 Mapper；标注点在第 7 步纳入地图接口时复用了这种聚合路径。可见范围属于标注点领域规则，但实际读取入口并不只有 `/gis/marker`。

**解决方案**：在 `GisMarkerServiceImpl` 内统一收口标注点 CRUD 和写入前校验；同时在 `GisMapServiceImpl` 的标注图层、标注检索和标注详情路径补充同口径 `canAccessMarker` 判断。当前 `ENTERPRISE` 只按当前部门对应企业匹配，`PARK` 仍沿用部门数据权限，不新增移动端角色或企业授权模型。

**相关文件**：`GisMarkerServiceImpl.java`、`GisMapServiceImpl.java`、`GisMarkerServiceImplTest.java`、`GisMapServiceImplTest.java`、`docs/superpowers/specs/2026-06-22-gis-phase2-marker-visibility-design.md`

## 2026-06-22 地图高级筛选接口复用

**现象**：二期需求列出 `GET /gis/map/search/advanced`，但现有后端已经有 `/gis/map/search` 和 `/gis/map/layer-data`，直接新增独立高级筛选路由会造成搜索和图层数据筛选口径重复。

**根因**：地图搜索结果列表和地图图层展示都依赖同一批业务对象筛选条件；如果拆成两个不同筛选实现，后续人工前端接入时容易出现列表命中但地图图层不显示，或地图图层显示但搜索列表缺失。

**解决方案**：第 11 步选择扩展现有 BO 参数，并在 `GisMapServiceImpl` 内使用统一筛选条件辅助方法，同时作用于搜索路径和图层数据路径；不新增 `/gis/map/search/advanced`。

**相关文件**：`GisMapSearchBo.java`、`GisMapLayerDataBo.java`、`GisMapServiceImpl.java`、`GisMapServiceImplTest.java`、`GisMapSearchPolicyTest.java`

## 2026-06-22 标注点后台 CRUD 不等同于地图接入

**现象**：二期标注点后端接口已经完成，菜单 SQL 也预置了 `gisControl/marker/index`，但前端只有地图相关能力被回退，后台菜单路径没有对应页面，导致用户无法通过非地图方式维护标注点。

**根因**：此前二期前端地图代码被明确转人工处理，AI 后续避免修改地图页；但标注点本身既是地图对象，也是后台可维护业务对象，后台 CRUD 页面和地图展示页属于两个不同接入面。

**解决方案**：将标注点后台 CRUD 作为独立小步接入，只新增 `api/gis/marker` 和 `views/gisControl/marker`，复用已有后端 `/gis/marker`、字典和权限码；继续禁止修改 `gisControl/home` 和 `api/gis/map`。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/index.vue`、`apps/web-antd/src/views/gisControl/marker/data.tsx`、`script/sql/gis.sql`

## 2026-06-22 标注子资源应内嵌详情页而非新增顶层菜单

**现象**：标注处理记录和图片附件后端接口已经完成，如果按每个接口新增后台顶层菜单，会让 GIS 菜单膨胀，也会让用户脱离标注点上下文后再维护子资源。

**根因**：处理记录和图片附件都依赖 `markerId`，生命周期跟随标注点；它们不是独立主数据，而是标注点详情的从属信息。

**解决方案**：第 13 步只扩展标注点详情弹窗，增加“处理记录”和“图片附件”页签。子资源 API 放在 `api/gis/marker` 下，组件放在 `views/gisControl/marker` 下，继续禁止修改地图页和地图 API 前端目录。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`、`apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue`

## 2026-06-22 标注详情地图辅助面板不要依赖地图前端目录

**现象**：标注详情需要展示关联设施和周边设施，但二期前端地图代码已转人工处理，如果直接复用 `api/gis/map` 或 `gisControl/home`，会重新触碰已冻结的地图前端范围。

**根因**：`/gis/map/relations` 和 `/gis/map/nearby` 是后端地图能力，但本步接入口是后台详情弹窗；后端接口归属和前端展示目录不能混为一谈。

**解决方案**：在 `api/gis/marker` 内封装标注详情专用的 `markerMapRelations` 和 `markerMapNearby`，面板放在 `views/gisControl/marker` 下，只做只读表格和重试，不引入地图页、图层、定位或高亮代码。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`。

## 2026-06-22 核心业务详情地图辅助面板要抽共享层

**现象**：第 15 步将第 14 步标注详情内的关联设施、周边设施能力扩展到企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情页，如果继续复制标注点私有 API、类型和面板，会在 8 个业务详情页产生重复实现。

**根因**：第 14 步的标注详情实现是面向首个验收点的局部接入；第 15 步的共同输入已经收敛为 `bizType + bizId + 可选坐标`，更适合抽成后台详情共享能力，而不是继续绑定标注点目录或地图前端目录。

**解决方案**：新增前端共享 `api/gis/map-helper` 和 `_shared/map-helper-*.vue`，只封装 `/gis/map/relations` 与 `/gis/map/nearby` 的后台详情只读展示；源码测试约束共享层和 8 个详情弹窗不得导入 `api/gis/map` 或 `gisControl/home`；业务详情弹窗只传业务类型、业务主键和点坐标，河道、管网等线要素不强行传点坐标。

**相关文件**：`apps/web-antd/src/api/gis/map-helper/index.ts`、`apps/web-antd/src/api/gis/map-helper/model.d.ts`、`apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`、`apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`、`apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts`、`apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue`、`apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue`、`apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue`、`apps/web-antd/src/views/gisControl/river/river-detail-modal.vue`、`apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue`、`apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`、`apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`、`apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`

## 轻量拓扑关系不要混入固定关联设施接口

**现象**：二期已有 `/gis/map/relations` 直接关联设施接口，新增轻量拓扑时容易复用该接口或把两类关系混在一个响应里。

**根因**：直接关联设施来自一期业务表天然外键关系，轻量拓扑来自 `gis_topology_edge` 人工维护有向边，二者来源、可维护性和用户语义不同。

**解决方案**：第 16 步单独提供 `/gis/topology/{bizType}/{bizId}`，只读取启用的拓扑边；后台维护页单独管理 `gis_topology_edge`，不修改 `api/gis/map` 或 `gisControl/home`。

**相关文件**：`GisTopologyController.java`、`GisTopologyServiceImpl.java`、`GisTopologyEdgeServiceImpl.java`、`apps/web-antd/src/views/gisControl/topology-edge/index.vue`。

## 2026-06-23 周边查询显式中心点要优先于源要素坐标

**现象**：查询周边设施时，如果请求同时传入 `bizType + bizId` 和显式 `longitude + latitude`，源要素是河道、管网等无点坐标对象时仍报 `周边查询中心点不能为空`。

**根因**：`GisMapServiceImpl.queryNearby` 只要解析到源要素详情，就固定使用源要素详情里的经纬度作为中心点，忽略请求中显式传入的中心点；这与周边查询设计中“河道、管网等线要素如显式传入中心点即可查询”的约定不一致。

**解决方案**：周边查询中心点解析改为请求带任一显式经纬度参数时优先使用请求参数，并继续复用原有空值和范围校验；只有未传显式中心点时才回退到源要素坐标。新增回归测试覆盖河道源要素显式中心点查询周边排口。

**相关文件**：`GisMapServiceImpl.java`、`GisMapServiceImplTest.java`、`docs/superpowers/specs/2026-06-21-gis-phase2-map-nearby-design.md`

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

## 2026-06-24 GIS 正式编码应由后端新增链路生成

**现象**：业务编码规则完成后，如果由前端在新增表单里正式取号，可能出现表单取消、校验失败、并发提交、导入数据绕过前端等场景导致跳号、重复或编码链路不一致。

**根因**：正式业务编码属于后端写入事务边界的一部分；前端只负责采集业务字段，不能作为所有新增入口的唯一来源。GIS 业务表此前还把编码字段设置为必填和数据库 `not null`，与“无配置编码规则则为空”的口径冲突。

**解决方案**：`BusinessCodeService.generateCode/previewCode` 在无规则时返回 `null`，规则禁用仍抛错；GIS 企业、排口、应急池、河道、水利设施、管网、节点、监测设备和标注点在新增时仅当编码为空才按 `GisMapBizTypeEnum.layerCode` 后端取号，手工编码继续保留并唯一校验；BO 编码字段不再必填，SQL 编码列改为可空并保留唯一索引。

**相关文件**：`SysBusinessCodeRuleServiceImpl.java`、`GisBusinessCodeSupport.java`、`GisEnterpriseServiceImpl.java`、`GisOutfallServiceImpl.java`、`GisEmergencyPoolServiceImpl.java`、`GisRiverServiceImpl.java`、`GisHydraulicFacilityServiceImpl.java`、`GisPipelineServiceImpl.java`、`GisPipelineNodeServiceImpl.java`、`GisMonitorDeviceServiceImpl.java`、`GisMarkerServiceImpl.java`、`script/sql/gis.sql`。

## 2026-06-24 前端编码预览不能替代后端正式取号

**现象**：新增表单需要提前看到编码，但如果前端调用正式取号接口或让用户修改规则编码，会造成预览和最终保存链路不一致；如果无规则时仍禁用编码字段，又无法满足“未配置编码规则则为空或手工录入”的口径。

**根因**：业务编码有两个不同语义：预览只用于表单展示，正式取号必须发生在后端新增写入链路。前端禁用策略也不能固定写死，必须以预览接口是否返回编码为准。

**解决方案**：`nanda-gis-web` 新增 GIS 共享 `business-code-preview.ts`，新增模式只调用 `/system/business-code-rule/preview`；返回非空编码时写入对应编码字段并禁用输入，返回空时恢复可编辑且不写入 `"null"`；编辑模式不重新预览，弹窗关闭时恢复字段可编辑。9 类 GIS 新增表单编码字段不再前端必填。

**相关文件**：`apps/web-antd/src/views/gisControl/_shared/business-code-preview.ts`、`apps/web-antd/src/views/gisControl/_shared/__tests__/business-code-preview.test.ts`、`apps/web-antd/src/api/system/business-code-rule/model.d.ts`、`apps/web-antd/src/views/gisControl/*/*-modal.vue`、`apps/web-antd/src/views/gisControl/*/data.tsx`。

## 2026-06-25 编码流水预览和断号补偿不能只靠正式取号

**现象**：业务编码预览一直显示流水起始值，正式取号虽然推进流水但没有断号补偿；业务数据删除后，空出的编号不能被后续新增复用。

**根因**：原 `resolveSequence` 只在正式取号时读取并推进 `sys_business_code_sequence`，预览没有读取当前流水状态；`gap_fill_enabled` 只有配置字段，没有断号池表、回收接口或 GIS 删除链路调用点。

**解决方案**：新增 `sys_business_code_sequence_gap` 断号池和 Mapper；预览读取当前流水状态计算下一号但不更新，正式取号启用断号补偿时优先锁定并消费最小断号；`BusinessCodeService` 增加 `recycleCode`，GIS 9 类带编码业务删除成功后读取已删除编码并回收，未启用断号补偿或编码不匹配规则时无副作用返回。

**相关文件**：`SysBusinessCodeRuleServiceImpl.java`、`BusinessCodeService.java`、`SysBusinessCodeSequenceGap.java`、`SysBusinessCodeSequenceGapMapper.java`、`SysBusinessCodeSequenceGapMapper.xml`、`GisBusinessCodeSupport.java`、`GisEnterpriseServiceImpl.java`、`GisOutfallServiceImpl.java`、`GisEmergencyPoolServiceImpl.java`、`GisRiverServiceImpl.java`、`GisHydraulicFacilityServiceImpl.java`、`GisPipelineServiceImpl.java`、`GisPipelineNodeServiceImpl.java`、`GisMonitorDeviceServiceImpl.java`、`GisMarkerServiceImpl.java`、`script/sql/system_ext.sql`。

## 2026-06-25 前端预览编码提交后也必须正式取号

**现象**：第一次新增企业时，前端预览显示 `NO-20260625-000001` 并随表单提交；保存成功后第二次新增企业仍预览 `NO-20260625-000001`，再次提交提示企业编号重复。

**根因**：GIS 新增链路原先只在编码为空时调用 `BusinessCodeService.generateCode`；前端有规则时会把 `/preview` 返回的编码写入禁用输入框并随表单提交，后端把该非空值当成手工编码保留，导致第一次保存没有推进正式流水，后续预览仍读取到起始号。

**解决方案**：`GisBusinessCodeSupport.generateWhenBlank` 在编码非空时先读取当前预览值；如果提交值等于当前预览值，视为前端预览提交，改走 `generateCode` 正式取号并推进流水；如果提交值不等于当前预览值，则继续保留手工编码并走唯一性校验。正式生成出的编码如果已被历史业务数据占用，会继续取下一号，避免旧逻辑已保存预览码但序列表未推进时再次撞号；最终保存前唯一校验仍保留作为并发兜底。新增企业服务回归测试覆盖“提交编码等于当前预览值时必须正式取号”和“序列表落后历史数据时跳过已占用生成码”。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisBusinessCodeSupport.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-25 GIS 批量逻辑删除不能覆写 MyBatis-Plus 默认 deleteByIds

**现象**：删除企业时报 `Error updating database. Cause: org.apache.ibatis.binding.BindingException: Parameter 'mpFillEt' not found. Available parameters are [coll, param1]`；同类 GIS 业务删除也存在相同风险。

**根因**：MyBatis-Plus 3.5.16 的 `BaseMapper.deleteByIds(Collection)` 是默认方法，内部会转调 `deleteByIds(Collection, boolean)` 并在逻辑删除自动填充场景传入 `mpFillEt`。GIS 基础 Mapper 此前覆写了 `deleteByIds(@Param(Constants.COLL) Collection<?> idList)`，实际入参只剩 `coll/param1`，但框架生成的逻辑删除 SQL 仍引用 `mpFillEt`，最终绑定失败。

**解决方案**：删除 `GisDeptDataPermissionMapper#deleteByIds(Collection)` 覆写，保留 MyBatis-Plus 默认方法传递 `mpFillEt`；删除权限不再放在 `deleteByIds` 注解上，而是在服务删除链路先调用已带数据权限的 `selectByIds(ids)` 筛出当前用户可见记录，再只对筛出的主键调用默认 `deleteByIds`。策略测试约束核心 Mapper 的两个 `deleteByIds` 方法声明来源必须是 `BaseMapper`，企业服务测试覆盖只删除权限可见 ID。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeptDataPermissionMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPermissionIsolationPolicyTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-25 前端并发新增页不能提交预览码

**现象**：同时打开两个 GIS 新增页面时，两个页面都会预览到相同编码；任意一个页面先提交后，另一个页面继续提交会把旧预览码作为编码提交，后端按重复编码拦截，提示编码不能重复。

**根因**：预览接口不推进流水，因此多个打开中的新增页看到相同预览码是合理现象；问题在于前端把预览展示值写入禁用输入框后仍随表单提交。第一个提交会由后端正式取号并占用该编码，第二个页面的旧预览码已经过期，不能再作为正式编码提交。

**解决方案**：前端共享 `business-code-preview` helper 记录当前表单由预览写入的编码；新增提交前如果字段值仍等于这个预览码，则清空该编码字段，让后端新增链路重新正式取号。编辑模式和无规则时的手工编码不清空，继续按原唯一校验处理。9 类 GIS 带编码新增弹窗统一接入该 helper。

**相关文件**：`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/business-code-preview.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/business-code-preview.test.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-modal.vue`、`nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-modal.vue`

## 2026-06-25 编码规则和业务选择器必须过滤启用状态

**现象**：用户确认“编码规则，业务数据选择器等都需要过滤状态为启用的”。此前 GIS 关联选择器为满足“可选择全部状态记录”的旧口径，已移除状态下拉且不再提交 `status` 参数；系统业务编码预览、正式取号和回收也只区分规则存在与否，禁用规则仍可能参与预览、正式取号或断号回收。

**根因**：旧需求把选择器状态过滤理解为不应限制可选范围，但新增关联关系时选择禁用业务数据会形成新的无效引用；业务编码规则禁用后也不应继续作为 GIS 自动取号依据。编码规则管理列表需要保留启用/禁用可见性，但自动取号链路应只读取启用规则。

**解决方案**：系统业务编码服务在 `loadRuleBoOrNull` 中将非启用规则视为未配置，使 `preview/generate/recycle` 在读取持久化规则时禁用即返回空或 `false`，不推进流水、不写断号池；GIS 关联选择器不恢复状态下拉，但公共资源查询构建器固定提交 `status: '0'`，只展示启用业务数据。新增后端和前端回归测试分别覆盖禁用规则不参与取号/回收，以及所有选择器资源查询默认带启用状态。

**相关文件**：`ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysBusinessCodeRuleServiceImpl.java`、`ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysBusinessCodeRuleServiceImplTest.java`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`、`nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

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

## 2026-06-25 GIS 旧后台页迁移到新前端需要保留旧 Vben 表单协议

**现象**：GIS 页面迁移到 `nand-gis-web-new` 后，过滤 typecheck 报 `fieldMappingTime` 不存在、VXE ajax 查询上下文 page 类型不完整、`dependencies.show` 参数签名不兼容等错误；日志页日期范围查询也会把 `operationTimeRange` 直接提交给后端。

**根因**：旧 GIS 页面依赖旧 Vben 的 `useVbenForm/useVbenVxeGrid` 行为，不只是组件渲染，还包括日期范围字段映射、表单 schema 动态隐藏、单字段无校验写入、VXE 代理查询 page 参数和 schema 更新等协议。新前端没有这些 adapter，直接替换导入只能通过运行时渲染，不能保证查询参数和类型协议正确。

**解决方案**：在新前端新增 GIS 专用 `src/adapter/form.ts` 和 `src/adapter/vxe-table.ts` 最小兼容层；`VbenFormProps` 补齐 `fieldMappingTime`，查询前把 `xxxTimeRange` 映射到 `params[beginTime]/params[endTime]`，VXE 手动查询补齐默认 `currentPage/pageSize/total`，`dependencies.show` 类型兼容旧三参调用，并用 Vitest 覆盖表单、表格和日期映射行为。

**相关文件**：`nand-gis-web-new/src/adapter/form.ts`、`nand-gis-web-new/src/adapter/vxe-table.ts`、`nand-gis-web-new/src/adapter/__tests__/gis-adapter.test.ts`、`nand-gis-web-new/src/views/gisControl/change-log/index.vue`、`nand-gis-web-new/src/views/gisControl/export-log/index.vue`、`nand-gis-web-new/src/views/gisControl/import-log/index.vue`

## 2026-06-25 新前端 GIS 静态测试不要加载真实 UI 和请求栈

**现象**：迁移后的 GIS Vitest 静态测试一开始失败，错误为 `Cannot find module dayjs/plugin/advancedFormat`；部分测试还写死旧路径 `apps/web-antd/src/views/gisControl`，导致文件不存在。

**根因**：旧测试多为源码读取和纯 helper 验证，但迁移后直接导入 `data.tsx`、`park-dept.ts`、`relation-resources.ts` 时，桶导入 `@/utils` 和真实 API 模块会间接加载 `antdv-next`、`@v-c/picker`、alova 请求配置和全局 UI 上下文；这些依赖不属于测试目标，也会触发 Node ESM 对 dayjs 插件无扩展名导入的解析问题。旧路径断言也未同步到新工程单应用结构。

**解决方案**：GIS 业务 helper 改为从 `@/utils/helpers` 窄导入 `getPopupContainer`；静态测试路径改为 `src/views/gisControl` 和 `src/adapter/form.ts`；纯 helper 测试 mock 系统用户 API、请求层和导出 helper，避免加载真实 UI/请求栈。Vitest 配置补充 `@` alias 和 dayjs 插件 alias，但核心仍是让测试只覆盖 GIS 逻辑本身。

**相关文件**：`nand-gis-web-new/src/views/gisControl/_shared/park-dept.ts`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/park-dept.test.ts`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/relation-display.test.ts`、`nand-gis-web-new/vitest.config.ts`

## 2026-06-25 新前端 GIS 迁移不能用旧 adapter 硬迁移

**现象**：GIS 页面首次迁移到 `nand-gis-web-new` 后虽然能用最小 `src/adapter/form.ts`、`src/adapter/vxe-table.ts` 兼容旧 schema 和旧 VXE 调用，但用户指出“迁移的内容转换不对”，要求先阅读新前端 `system` 页面并按新的编码方式转换。

**根因**：兼容 adapter 只是把旧 `nanda-gis-web` 的 `useVbenForm/useVbenVxeGrid` 协议搬到新工程，页面结构、查询表单和弹窗表单仍是旧框架思路；这会让后续 GIS 页面继续依赖不存在于新框架主线的抽象，和 `src/views/system` 已采用的 `VxeGrid + withDefaultVxeGridOptions + useTableQuery`、独立 `*-search.vue`、真实 `antdv-next Form/FormItem` 模式不一致。

**解决方案**：删除 `nand-gis-web-new/src/adapter` 兼容层；14 个 GIS 列表页全部改为 `Page + Spin + SearchForm + VxeGrid` 原生结构，查询表单拆为 `*-search.vue` 并 `defineExpose({ getValues, resetFields })`，弹窗表单改为真实 `antdv-next Form` 包装的 `GisNativeForm`，保留业务编码预览、关闭前差异检查、关联选择器和园区下拉等 GIS 业务能力。新增 `native-migration.test.ts` 约束列表页不得再导入 `@/adapter/form` 或 `@/adapter/vxe-table`。

**相关文件**：`nand-gis-web-new/src/views/gisControl/_shared/native-form.ts`、`nand-gis-web-new/src/views/gisControl/_shared/native-form.vue`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/native-migration.test.ts`、`nand-gis-web-new/src/views/gisControl/*/index.vue`、`nand-gis-web-new/src/views/gisControl/*/*-search.vue`、`nand-gis-web-new/src/views/gisControl/*/*-modal.vue`、`docs/superpowers/GIS-DESIGN-CHANGES.md`

## 2026-06-25 新前端搜索表单不能破坏 tableSeachClass 栅格层级

**现象**：GIS 新前端页面代码迁移后功能正确，但搜索区样式与 `src/views/system` 页面不一致，字段布局看起来被挤压或排列异常。

**根因**：`system` 搜索页 DOM 结构是 `Card > Form > div.table-search-grid > FormItem...`，`FormItem` 是 `tableSeachClass` 栅格的实际子项；GIS 搜索页复用 `GisNativeForm` 后变成 `Card > div.table-search-grid > GisNativeForm > Form > div > FormItem...`，外层栅格只看到一个 `GisNativeForm` 子项，字段不能按 1/2/3/4 列响应式布局。

**解决方案**：`GisNativeForm` 增加 `formClass` 属性；14 个 GIS `*-search.vue` 同时传 `form-class="contents"` 和 `wrapper-class="contents"`，让 `Form` 和内部 wrapper 不产生额外布局盒子，`FormItem` 重新参与外层 `tableSeachClass` 栅格。搜索区同时补齐 `@keydown.enter.prevent="handleSubmit"`，和 `system` 搜索表单行为保持一致。迁移静态测试增加搜索组件结构约束，防止回退。

**相关文件**：`nand-gis-web-new/src/views/gisControl/_shared/native-form.vue`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/native-migration.test.ts`、`nand-gis-web-new/src/views/gisControl/*/*-search.vue`

## 2026-06-25 新前端搜索表单不能依赖 display contents 抹平 Form 层级

**现象**：上一轮把 GIS 查询栏的 `Form` 和内部 wrapper 改成 `display: contents` 后，用户仍反馈样式不对；Playwright 在 1440px 视口复现到企业查询栏 5 个字段全部堆在第一列，按钮位于最后一列但高度被撑到 224px，搜索卡片高度达到 250px，而 `system/config` 同视口下字段按 4 列排布、搜索栅格高度为 88px。

**根因**：`display: contents` 没有让当前嵌套的 `Form > div > FormItem` 成为外层 `.table-search-grid` 的直接 grid 子项；浏览器实际布局中外层 grid 仍只识别到嵌套 `Form` 和按钮两个子项，内部 `FormItem` 在嵌套表单内按单列流式排列。这个结构仍不等价于 `system` 页面的 `Card > Form > div.table-search-grid > FormItem...`。

**解决方案**：`GisNativeForm` 新增 `itemsOnly` 模式，仅渲染 `FormItem` 片段供查询栏复用，弹窗表单继续默认渲染完整 `Form`；`GisNativeSearchForm` 改为直接按 `system` 结构渲染 `Card > Form > tableSeachClass > GisNativeForm items-only + SearchButtonGroup`；14 个 GIS `*-search.vue` 统一改成薄包装组件，只传 `querySchema`、label 宽度和日志时间范围映射。迁移测试改为禁止 `form-class="contents"` / `wrapper-class="contents"`，并约束共享搜索组件必须包含 `Form`、`tableSeachClass` 和 `items-only`。

**相关文件**：`nand-gis-web-new/src/views/gisControl/_shared/native-form.vue`、`nand-gis-web-new/src/views/gisControl/_shared/native-search-form.vue`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/native-migration.test.ts`、`nand-gis-web-new/src/views/gisControl/*/*-search.vue`

## 2026-06-25 新前端弹窗表单最终按用户确认使用横向 label-control 布局

**现象**：GIS 新前端查询栏样式收敛后，弹窗表单曾按 `system/role` 改为 `ant-form-vertical`，但用户明确确认“表单列的标签和输入框是左右排版而不是上下”。实际需要的是新前端原生 Form 实现，但每个表单项内部仍保持 label 在左、输入框在右。

**根因**：上一轮只参考了 `system/role/role-modal.vue` 的 vertical 表单，忽略了用户对 GIS 业务表单密度和左右排版的偏好。GIS 业务弹窗字段数量多，继续使用上下 label 会显著拉长弹窗；正确口径是保留 `GisNativeForm` 的新前端原生实现和响应式两列栅格，但表单项内部使用 `ant-form-horizontal` 与固定 label 宽度。

**解决方案**：`GisNativeForm` 保留 `layout?: 'horizontal' | 'vertical'` 能力；11 个 GIS 新增/编辑弹窗统一传 `layout="horizontal"`、`:label-width="110"` 和 `wrapper-class="grid-cols-1 gap-x-4 lg:grid-cols-2"`，不恢复旧 adapter，也不回退到单纯 `grid-cols-2`。迁移测试改为约束 GIS 弹窗必须 horizontal、保留 label 宽度和响应式两列栅格；Playwright 验证企业新增弹窗为 `ant-form-horizontal`，首项 label 宽 110，control 与 label 同一行。

**相关文件**：`nand-gis-web-new/src/views/gisControl/_shared/native-form.vue`、`nand-gis-web-new/src/views/gisControl/_shared/__tests__/native-migration.test.ts`、`nand-gis-web-new/src/views/gisControl/*/*-modal.vue`

## 2026-06-26 新前端 DatePicker 不能直接接收后端日期字符串

**现象**：GIS 企业管理点击编辑时前端报 `date.isValid is not a function`；点击“许可开始日期/许可结束日期”后又报 `date.locale is not a function`、`date.year is not a function`。

**根因**：企业详情接口返回 `drainagePermitStartDate`、`drainagePermitEndDate` 等日期字符串，`GisNativeForm.setValues` 原样写入模型；`antdv-next` 的 `DatePicker` 默认按 dayjs 对象处理 `value`，内部会调用 `isValid/locale/year`。同时用户选择日期后，`getValues` 原样返回 dayjs 对象，不符合后端日期字符串入参。

**解决方案**：在 GIS 共享 `GisNativeForm` 的模型边界统一处理日期字段：`setValues/setFieldValue` 对 `DatePicker/RangePicker` 字符串、数字和 `Date` 转 dayjs；`getValues` 对 dayjs 按字段格式转回字符串，普通日期使用 `YYYY-MM-DD`，`showTime` 日期使用 `YYYY-MM-DD HH:mm:ss`。新增回归测试约束后端字符串进入 DatePicker 前必须是 dayjs，提交时必须序列化回日期字符串。

**相关文件**：`nanda-gis-web/src/views/gisControl/_shared/native-form.vue`、`nanda-gis-web/src/views/gisControl/_shared/__tests__/native-form-date.test.ts`、`nanda-gis-web/src/views/gisControl/enterprise/data.tsx`、`nanda-gis-web/src/views/gisControl/enterprise/enterprise-modal.vue`

## 2026-07-03 管网节点删除保护必须按端点编码反查管网

**现象**：`gis_pipeline_node.pipeline_id` 移除后，节点删除链路只删除节点自身记录，未阻止删除仍被 `gis_pipeline.start_node_id/end_node_id` 引用的端点节点；同时管网列表只能按管网自身编号/名称筛选，不能直接按端点节点编码定位管网。

**根因**：管网与节点关系已收口为“管网端点字段指向节点 `node_code`”，引用关系不再存放在节点表。删除节点时如果仍沿用节点表字段判断，会漏掉从管网表反向引用的关系；查询管网时如果不把 `startNodeId/endNodeId` 作为节点编码过滤条件，也无法按端点定位。

**解决方案**：管网查询 wrapper 增加 `startNodeId/endNodeId` 精确过滤，前端管网查询栏新增“起点节点编码/终点节点编码”；节点删除前读取待删节点 `nodeCode`，通过 `GisPipelineMapper.existsByEndpointNodeCode` 反查是否存在起点或终点引用，存在时抛出业务异常并中止删除。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineMapper.java`、`GisPipelineNodeServiceImpl.java`、`GisPipelineServiceImplTest.java`、`GisPipelineNodeServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/pipeline/data.tsx`

## 2026-07-14 地图弹窗详情不能依赖数据库主键

**现象**：后台地图弹窗模拟页可以从检索结果或收藏记录拿到 `bizId` 并按主键查询详情，但真实地图图层稳定提供的是要素业务类型和业务编码。沿用 `bizType + bizId` 会导致真实地图点击要素后无法直接打开统一详情弹窗。

**根因**：原 `/gis/map/feature-detail` 契约建立在后台数据流上，只支持数据库主键，没有把业务编码作为跨图层、跨接口的稳定标识；前端模拟页也把摘要中的主键一路透传到首次详情请求，掩盖了真实图层没有主键的差异。

**解决方案**：详情请求增加 `bizCode`，编码非空时优先通过九类业务唯一编码字段解析对象，并继续使用带数据权限的 `selectVoList` 保持访问边界；`bizCode` 为空时保留 `bizId` 兼容既有内部调用。真实地图和模拟弹窗首次加载详情统一使用 `bizType + bizCode`，详情响应继续返回 `bizId`，收藏、关联、编辑、删除、导出等后续内部操作仍使用该主键。轻量服务测试构造 Lambda Wrapper 前需调用 `GisTestMyBatisPlusUtils.initTableInfo` 初始化表信息缓存，避免测试环境因 Lambda 列缓存缺失失败。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFeatureDetailBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/support/GisMapFeatureCodeResolver.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/support/GisMapFeatureCodeResolverTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`、`nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`

## 2026-07-16 先上传 OSS 再新增业务时不能要求前端传 refId

**现象**：管网运维记录新增弹窗可以先上传现场图片，但新增运维记录前还没有 `recordId`；如果上传 OSS 时强制要求 `ossExt.refId`，前端只能传空、猜测临时 ID 或放弃现场图片关联。同时管网运维记录前端已有删除入口，后端缺少对应删除接口。

**根因**：通用附件和 OSS ext 的边界没有覆盖“先上传文件、后创建业务数据”的流程。现场图片上传时只能确定 `bizType=OPERATION_RECORD` 和附件类型，无法确定最终记录主键；原有系统 OSS 服务只有上传和查询能力，没有按 OSS ID 合并更新 ext 的接口。运维记录 CRUD 也漏掉了删除入口和对应菜单权限 SQL。

**解决方案**：前端现场图片上传阶段移除 `ossExt.refId`，只上传可提前确定的扩展信息；后端新增运维记录保存成功拿到 `recordId` 后，调用系统 OSS ext 批量更新能力按非空字段合并写入 `refId=recordId`，再重新查询 OSS 并写入 `gis_attachment` 的 `OPERATION_RECORD + SITE_IMAGE` 关联。系统 OSS 控制器同步提供 `PUT /resource/oss/{ossIds}/ext` 供同类场景复用；运维记录补齐 `DELETE /gis/pipeline/operation-record/{recordIds}` 和 `gis:pipeline:operationRecord:remove` 菜单权限。

**相关文件**：`ruoyi-api/src/main/java/org/dromara/system/api/OssService.java`、`ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysOssController.java`、`ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineOperationRecordController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java`、`script/sql/gis.sql`、`script/sql/update/2026-07-14-gis-pipeline-operation-record.sql`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/pipeline-operation-record-modal.vue`

## 2026-07-16 OSS ext 固定字段不能散落字符串

**现象**：管网运维记录现场图片和通用附件上传都要写入 OSS ext，`bizType` 固定为 `gis_attachment`，`source` 固定为 `gis`；如果这些值直接散落在服务层和前端上传体，后续字段值调整或复用新来源时容易漏改。

**根因**：之前只把通用附件的业务对象类型和附件类型抽成了 `GisAttachmentBizTypeEnum/GisAttachmentTypeEnum`，但 OSS ext 自身的业务类型和来源没有独立公共枚举，导致 `GisAttachmentServiceImpl`、`GisPipelineOperationRecordServiceImpl` 和前端运维图片上传直接写字符串；后端首轮枚举放在 GIS 模块也不符合系统公共 OSS 服务的归属。

**解决方案**：后端新增 `common-core` 公共枚举 `OssExtBizTypeEnum` 和 `OssExtSourceEnum`，写入、反写和校验 OSS ext 时统一使用公共枚举；前端运维记录现场图片上传新增 TS enum，上传体使用 enum 成员。策略测试扫描关键服务源码，禁止重新出现 `setBizType("gis_attachment")`、`setSource("gis")` 或校验时裸写 `StringUtils.equals("gis...")`。

**相关文件**：`ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/enums/OssExtBizTypeEnum.java`、`ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/enums/OssExtSourceEnum.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineOperationRecordServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPipelineOperationRecordPolicyTest.java`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/pipeline-operation-record-modal.vue`

## 2026-07-17 地图检索下推 wrapper 后，mock mapper 不会自动模拟数据库过滤

**现象**：为 `/gis/map/search` 增加 wrapper 条件下推后，旧的服务单测仍让 mock mapper 返回未过滤集合，导致结果断言失败，看起来像业务筛选失效。

**根因**：优化后筛选职责从 Java Stream `filter` 前移到 MyBatis-Plus `LambdaQueryWrapper`，真实运行时由数据库执行条件；Mockito mock mapper 只返回预设列表，不会执行 wrapper SQL，因此不能继续用“返回未过滤集合”来验证最终结果。

**解决方案**：保留行为测试，但让 mock mapper 返回数据库过滤后的候选结果；新增 wrapper 捕获测试，通过 `ArgumentCaptor<LambdaQueryWrapper<...>>` 和 `getSqlSegment()` 明确断言关键词、状态、企业、河道、设备健康和标注处理状态进入 SQL 条件。轻量 wrapper 测试前需要初始化对应实体表信息缓存。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestMyBatisPlusUtils.java`

## 2026-07-17 标注地图弹窗关联设施实际是周边要素

**现象**：标注详情弹窗中“关联设施”容易按企业、排口、管网等业务详情的直接关联页签实现，继续读取 `/gis/map/relations` 并展示直接关系；但标注点本身是用户现场点位，产品期望展示标注周边的管网、排口、节点等设施。

**根因**：后台地图弹窗多个业务类型共用 `markerRelations/relations` 类似页签命名，容易把“关联设施”理解成统一直接关系模型。标注点没有稳定的业务直接关联字段，真实语义更接近“周边设施”，并且管网作为线要素不能简单使用中心点。

**解决方案**：标注弹窗 `markerRelations` 分支单独消费 `/gis/map/nearby`，前端以周边设施卡片展示类型、编号、状态、距离和坐标；后端 nearby 增加 `PIPELINE` 候选，管网距离按起点/终点节点到标注点的最近距离计算，不做线段投影。直接关系接口仍留给其他业务类型。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts`

## 2026-07-21 标注处理记录服务不要反向依赖标注服务

**现象**：`GisMarkerServiceImpl` 需要调用处理记录服务写状态变更记录，同时 `GisMarkerProcessRecordServiceImpl` 又注入 `IGisMarkerService` 查询标注并调用 `updateStatusDirect`，形成构造器循环依赖。

**根因**：标注处理记录服务承载了属于标注聚合根的业务编排，包括标注访问校验、读取处理前状态、保存记录后同步标注处理状态。即使在标注服务侧使用 `@Lazy`，依赖方向仍然是双向，后续新增构造器依赖或测试上下文时容易再次暴露循环。

**解决方案**：将处理记录聚合业务迁回 `GisMarkerServiceImpl`：外部新增处理记录和状态变更统一走 `IGisMarkerService.insertProcessRecord/updateStatus/queryProcessRecords`；标注服务负责权限校验、写入 `beforeStatus`、保存记录和更新标注状态；`GisMarkerProcessRecordServiceImpl` 只保留处理记录查询、基础校验、默认值和持久化，不再注入 `IGisMarkerService`。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerProcessRecordController.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImplTest.java`

## 2026-07-22 普通 Spring 定时任务不能依赖 SnailJob 条件配置

**现象**：GIS 设备在线/离线刷新如果只新增 `@Scheduled` 任务，而项目中唯一的 `@EnableScheduling` 位于 SnailJob 条件配置下，开发和生产环境 `snail-job.enabled=false` 时任务不会被 Spring 调度器执行。

**根因**：SnailJob 配置类的调度启用条件和普通 Spring 定时任务不是同一个业务开关。把普通 `@Scheduled` 任务隐式依赖在 SnailJob 自动配置上，会让任务是否运行受 SnailJob 开关影响。

**解决方案**：在 `ruoyi-gis` 模块新增独立 `GisSchedulingConfig` 并标注 `@EnableScheduling`；具体任务类单独使用 `gis.device-health-scheduler.enabled` 控制是否启用，默认开启，调度频率通过 `gis.device-health-scheduler.fixed-delay/initial-delay` 配置覆盖。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisSchedulingConfig.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/scheduler/GisDeviceHealthStatusScheduler.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDeviceHealthSchedulerPolicyTest.java`

## 2026-08-17 HJ212 TCP 半包拆帧与业务线程隔离

**现象**：TCP 半包/粘包和数据库写入若混在 EventLoop，会造成报文边界错误或拖慢其他连接。

**根因**：TCP 无消息边界，Netty IO 线程也不适合执行阻塞数据库操作。

**解决方案**：按 HJ212 长度字段拆帧，并通过 `DefaultEventExecutorGroup` 将业务 Handler 移出 IO EventLoop；一帧先落一条 raw，再逐指标统一写入。

**相关文件**：`GisHj212FrameDecoder.java`、`GisHj212ChannelInitializer.java`、`GisHj212ServerHandler.java`、`GisHj212TcpServer.java`、`GisHj212UploadServiceImpl.java`、`GisHj212FrameDecoderTest.java`、`GisHj212TcpLoopbackTest.java`。

## 2026-08-17 HJ212 平台未配置污染物不能判定设备上报失败

**现象**：合法 HJ212 报文包含平台尚未配置 `source_field` 的污染物编码时，服务端虽然返回 `QnRtn=1`，但 raw 会被标记为 `FAILED`；同帧存在其他已配置指标时则被标记为 `PARTIAL_SUCCESS`。

**根因**：指标写入逻辑把“平台未配置污染物编码”和“已配置指标写入服务异常”都加入同一个 `failures` 集合，最终 raw 状态无法区分设备上报质量与平台配置完整性。

**解决方案**：将未配置编码记录到独立提示集合，只跳过对应监测数据写入；raw 状态仅由真实写入失败和成功数量决定。只有配置提示时 raw 保持 `SUCCESS`，`error_message` 保留提示；真实写入异常继续按 `PARTIAL_SUCCESS/FAILED` 处理，未解析出 `Rtd/Avg` 仍为失败。

**相关文件**：`GisHj212UploadServiceImpl.java`、`GisHj212UploadServiceImplTest.java`、`2026-08-17-hj212-unconfigured-pollutant-success-design.md`、`2026-08-17-hj212-unconfigured-pollutant-success.md`

## 2026-08-18 HJ212 厂商 CRC16 字节注入方式不同于标准 Modbus 常见实现

**现象**：现场完整报文携带 CRC `8EC1`，服务端对同一 277 字节数据段计算得到 `C4E7`，因此报 CRC 校验错误；厂商文档示例要求得到 `3480`，旧实现则得到 `F17A`。

**根因**：旧实现使用标准 Modbus 常见写法 `crc ^= byte` 后执行 8 轮移位；当前厂商文档 C 示例实际先执行 `crc = (crc >> 8) ^ byte`，再执行 8 轮最低位检测、右移和 `0xA001` 异或。两者虽然初始值和多项式相同，但字节注入方式不同，结果不兼容。

**解决方案**：`GisHj212Crc` 严格采用厂商示例的 `(crc >>> 8) ^ (value & 0xFF)`；CRC 范围保持为从 `QN=` 到 CP 末尾 `&&` 的数据段，不包含帧头、长度、CRC 和 `\r\n`，最终继续按四位大写十六进制输出。使用厂商完整示例 `3480` 和现场完整数据段 `8EC1` 建立回归测试。

**相关文件**：`GisHj212Crc.java`、`GisHj212ProtocolCodecTest.java`、`2026-08-18-hj212-vendor-crc16-design.md`、`2026-08-18-hj212-vendor-crc16.md`

## 2026-08-18 不能以过期 gis.sql 推断线上 GIS 表结构

**现象**：提交 `2be84fe3` 删除了管线和排水节点实体中的 `regionName`，并将图层透明度从 `BigDecimal` 改成 `Double`；代码仍保留部分 `regionName` 接口参数，但真实写入逻辑被截断。

**根因**：仓库中的 `script/sql/gis.sql` 未同步线上数据库，缺少 `gis_pipeline.region_name`、`gis_pipeline_node.region_name`，且将 `gis_layer.opacity` 记录为 `double`。直接以该脚本作为唯一事实来源，导致模型和真实库结构不一致。

**解决方案**：通过 `192.168.1.171/nanda_gis` 的 `information_schema` 与 `SHOW CREATE TABLE` 核对真实结构；恢复两个 `regionName` 实体字段、管线导入和坐标解析写入，恢复 `gis_layer.opacity` 的 `BigDecimal/decimal(5,2)` 契约，并同步修正 `script/sql/gis.sql` 与回归测试。后续涉及 GIS 表字段删除或类型调整时，必须先核对目标环境真实表结构。

**相关文件**：`GisPipeline.java`、`GisPipelineNode.java`、`GisPipelineBo.java`、`GisLayer.java`、`GisLayerBo.java`、`GisLayerVo.java`、`GisLayerServiceImpl.java`、`GisPipelineServiceImpl.java`、`script/sql/gis.sql`、`GisDatabaseSchemaContractTest.java`

## 2026-08-20 通用运维记录重构时需区分业务对象标识和附件引用

**现象**：原运维记录只绑定管网主键，重构为九类 GIS 要素后，前端节点附件若继续固定为现场图片会丢失通用资料能力；同时旧表数据不能直接改表名，否则历史部署升级不可回滚。

**根因**：旧模型把 `pipeline_id`、管网专用命名和 `SITE_IMAGE` 附件策略写死在实体、接口和弹窗配置中，未抽象为 `biz_type + biz_id`；旧数据表又承担历史部署兼容责任。

**解决方案**：新表使用 `biz_type + biz_id`，服务通过地图要素详情统一校验九类对象和数据权限；升级 SQL 新建 `gis_operation_record`，以 `PIPELINE` 和旧 `pipeline_id` 幂等复制存量数据并保留旧表。节点弹窗附件复用管网通用资料类型，现场图片仅保留在运维记录内部上传预览。

**相关文件**：`GisOperationRecordServiceImpl.java`、`GisMapBizTypeEnum.java`、`script/sql/gis.sql`、`script/sql/update/2026-08-19-gis-generic-operation-record.sql`、`nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`、`map-popup-operation-records.vue`。

## 2026-08-20 检测记录查询接口的业务类型必须显式使用枚举

**现象**：检测记录按关联对象查询的 Controller 将 `bizType` 声明为 `String`，调用值虽经过 Service 校验，但接口签名和接口元数据无法明确允许的检测对象类型。

**根因**：已有 `GisInspectionBizTypeEnum` 只在 Service 内用于字符串编码校验，Controller 边界没有复用该枚举，导致查询接口契约比实际业务范围宽泛。

**解决方案**：将 `GisInspectionRecordController.queryByBiz` 的路径参数改为 `GisInspectionBizTypeEnum`，Controller 只负责取 `getCode()` 后调用既有 Service；保留 Service 的字符串签名以兼容内部删除、保存和已有调用链，并用 Controller 反射契约测试锁定枚举参数类型。

**相关文件**：`GisInspectionRecordController.java`、`GisInspectionBizTypeEnum.java`、`GisInspectionRecordPolicyTest.java`。
## 2026-08-20 检测记录 queryByBiz 查询参数契约

**现象**：`GisInspectionRecordController.queryByBiz` 使用 `/by-biz/{bizType}/{bizId}` 路径传参，不符合查询接口改用 param 传参的要求。

**根因**：接口初始设计将业务定位参数作为资源路径的一部分，后续只收紧了 `bizType` 的枚举类型，没有同步调整 HTTP 参数承载方式。

**解决方案**：将接口改为 `GET /gis/inspection-record/by-biz?bizType={bizType}&bizId={bizId}`，两个参数显式使用 `@RequestParam`；保留 `GisInspectionBizTypeEnum` 和既有 Service 字符串签名，并在策略测试中同时约束映射路径、参数注解和参数名。

**相关文件**：`GisInspectionRecordController.java`、`GisInspectionRecordPolicyTest.java`、`2026-08-20-gis-inspection-query-param-design.md`、`2026-08-20-gis-inspection-query-param.md`。

## 2026-08-21 TDengine 接入应复用统一动态数据源并批量写入

**现象**：GIS 首版 TDengine 适配器自行创建 Hikari 数据源和专用 `JdbcTemplate`，每条历史数据先创建子表再单行插入，与既有 `uav-cloud` 的 TDengine 配置和高频 OSD 批量写入方式不一致。

**根因**：首版实现只关注可切换的历史存储边界，没有先对齐集团项目已有的 dynamic-datasource、REST JDBC 驱动和 `INSERT ... USING ... TAGS ... VALUES` 批量写入约定，导致连接配置重复、单行写入往返次数偏高。

**解决方案**：连接配置统一放到 dynamic-datasource 的 `tdengine` 数据源，使用 `jdbc:TAOS-RS`、`RestfulDriver` 和 `lazy=true`；GIS 存储服务通过 `@DS("tdengine")` 切换数据源并以 `NOT_SUPPORTED` 挂起 MySQL 事务。业务历史对象先转换为携带 `tableName/deviceCode/metricCode` 的 Taos 实体，Store 的 `insertBatch(entityList)` 再按子表分组，每个子表每1000行生成一条原生批量 SQL；单条写入复用同一实体批量入口。原生值必须统一处理字符串转义、毫秒时间格式和 `NULL`，不能直接拼接未转义的业务字段。

**相关文件**：`application-dev.yml`、`application-prod.yml`、`GisTdengineProperties.java`、`GisMonitorDataHistoryTaos.java`、`GisTdengineMonitorDataHistoryStore.java`、`GisTdengineMonitorDataHistoryStoreTest.java`、`GisTdengineSqlPolicyTest.java`。

## 2026-08-21 历史数据切换TDengine后禁止回退MySQL写入

**现象**：TDengine历史存储切换后，旧的 `MYSQL/DUAL` 兼容分支仍可能调用 `gis_monitor_data_history` 的 MySQL Mapper，造成新历史数据同时存在两套存储。

**根因**：此前为了联调保留双写和空设备编码回退，未及时收紧生产写入口径；但当前要求是历史数据只进入TDengine，MySQL只保留存量查询和迁移校验用途。

**解决方案**：统一写入服务只允许可用的TDengine Store写入历史；TDengine连接不可用、设备编码为空或写入失败时直接抛出业务异常，不再调用MySQL history mapper。旧 `write-mode` 兼容字段和旧写入分支已删除，部署配置统一使用 dynamic-datasource 的 `tdengine` 数据源。

**相关文件**：`GisMonitorDataWriteServiceImpl.java`、`GisMonitorDataWriteServiceImplTest.java`、`GisTdengineProperties.java`、`application-dev.yml`、`application-prod.yml`、TDengine设计与迁移文档。

## 2026-08-21 TDengine新批量入口替代旧写入兼容层

**现象**：新 Taos 实体和 `insertBatch(entityList)` 已覆盖历史写入，但 Store 仍保留旧 `write/writeBatch`、写入状态方法和 `write-mode` 配置，写入服务也保留 MySQL history mapper 依赖，容易让后续维护误以为仍支持双写。

**根因**：首次切换阶段为了兼容旧配置和测试，暂时保留了旧写入 API；在明确“新实现完全替代旧实现”后，这些接口已没有实际业务语义。

**解决方案**：写入服务直接将业务历史对象转换为 `GisMonitorDataHistoryTaos` 并调用 `insertBatch`；删除旧写入 API、写入模式枚举、`write-mode` 配置及 MySQL history mapper 写入依赖。MySQL history mapper 只保留查询、聚合、存量回退和迁移校验用途。

**相关文件**：`GisMonitorDataHistoryStore.java`、`GisTdengineMonitorDataHistoryStore.java`、`GisMonitorDataWriteServiceImpl.java`、`GisMonitorDataHistoryTaos.java`、`GisTdengineSqlPolicyTest.java`、`GisMonitorDataWriteServiceImplTest.java`。

## 2026-08-21 TDengine通用基类默认时间列与GIS既有超级表不兼容

**现象**：`GisMonitorDataHistoryTaos` 接入 `BaseTaosModel` 后，实体初始化生成的超级表 DDL 以 `ts timestamp` 开头，但 GIS 已部署的 `gis_monitor_history` 使用 `collect_time timestamp`；若直接使用公共默认 SQL，会导致初始化结构与查询、迁移脚本不一致。

**根因**：公共模型面向通用 TDengine 场景，默认时间字段固定为 `ts`，并在 `init` 中调用实体的 SQL 钩子；GIS 历史表在接入通用模块前已经形成 `collect_time` 列契约，不能通过修改公共模块统一改名。公共批量服务的拆批判断又是严格大于传入数量，直接传 `1000` 可能生成超过预期的单批行数。

**解决方案**：GIS Taos 实体继续同步 `collectTime` 与基类 `ts`，但覆写 `getCreateSql/getValues/getTags`，显式生成 `collect_time` DDL、列和值；GIS Taos Service 调用 `super.insertBatch(rows, 999)`，把单批上限控制在 1000 行以内。相关契约测试直接调用实体 `init` 验证 DDL、毫秒时间、NULL 和单引号转义，且 `ruoyi-common-tdengine` 源码保持零改动。

**相关文件**：`GisMonitorDataHistoryTaos.java`、`GisMonitorDataHistoryTaosService.java`、`GisTdengineMonitorDataHistoryStoreTest.java`、`GisTdengineSqlPolicyTest.java`、`ruoyi-common-tdengine/BaseTaosModel.java`、`ruoyi-common-tdengine/BaseTaosServiceImpl.java`。

## 2026-08-21 历史监测查询统一使用 Mapper XML

**现象**：TDengine 历史分页、计数、设备趋势、时间聚合、看板统计和目标查询 SQL 全部集中在 `GisTdengineMonitorDataHistoryStore` Java 代码中，条件拼装、结果集映射和业务门面职责混杂。

**根因**：历史数据首次接入 TDengine 时优先完成数据源切换和读写闭环，读取实现继续沿用 `JdbcTemplate` 适配器，没有同步对齐项目 Mapper 加 XML 的查询维护方式。

**解决方案**：扩展现有 `GisMonitorDataHistoryTaosMapper` 并新增 Mapper XML，统一承载全部历史读取 SQL；固定使用 `gis.gis_monitor_history`，动态条件只使用 `#{}`，小时/日 interval 通过固定 `<choose>` 分支生成。Store 删除 `JdbcTemplate`、SQL 拼装和 `ResultSet` 映射，只保留空参数短路、当天统计范围、初始化和 Mapper 委托。策略测试使用 MyBatis `XMLMapperBuilder` 实际解析 XML 并生成 `BoundSql`，避免仅靠文本断言遗漏 OGNL 或 statement 装载问题。

**相关文件**：`GisMonitorDataHistoryTaosMapper.java`、`GisMonitorDataHistoryTaosMapper.xml`、`GisTdengineMonitorDataHistoryStore.java`、`GisTdengineMonitorDataHistoryStoreTest.java`、`GisTdengineSqlPolicyTest.java`。

## 2026-08-21 TDengine TIMESTAMP 结果不能使用默认 LocalDateTimeTypeHandler

**现象**：TDengine 历史 SQL 正常返回后，MyBatis 在读取 `collect_time` 时抛出 `SQLFeatureNotSupportedException: this operation is NOT supported currently!`。

**根因**：MyBatis 将 `TIMESTAMP` 自动映射到 `LocalDateTime` 时会调用 `ResultSet.getObject(column, LocalDateTime.class)`；项目当前 `taos-jdbcdriver 3.2.8` 的 REST 驱动不支持该带目标类型的 JDBC 方法，只保证 `getTimestamp` 等基础接口。

**解决方案**：GIS 历史查询使用局部 `GisTdengineLocalDateTimeTypeHandler`，统一通过 `getTimestamp` 读取后转换为 `LocalDateTime`，并在 `historyResultMap`、`averageResultMap` 显式绑定。不要为绕开驱动限制把 VO/API 时间字段改成 `Timestamp`，也不要未经兼容性验证直接扩大到公共 TDengine 模块或全局注册处理器。

**相关文件**：`GisTdengineLocalDateTimeTypeHandler.java`、`GisMonitorDataHistoryTaosMapper.xml`、`GisTdengineLocalDateTimeTypeHandlerTest.java`、`GisTdengineSqlPolicyTest.java`。

## 2026-08-23 菜单移动必须同时覆盖全量与存量环境

**现象**：只修改 `script/sql/gis.sql` 可以让新环境得到正确菜单树，但已经执行过历史初始化脚本的环境仍会把远程控制指令显示在监测预警目录。

**根因**：全量初始化 SQL 负责新建环境，存量数据库不会自动重新执行整份全量脚本；菜单父级又是数据库动态路由数据，不是前端静态路由配置。

**解决方案**：全量 SQL 直接写入新的父级和排序，同时新增按固定菜单 ID 更新的幂等日期增量脚本；保留菜单 ID、路由、权限码和按钮子节点，使既有 `sys_role_menu` 授权无需迁移。SQL 契约测试必须同时读取两份脚本。

**相关文件**：`script/sql/gis.sql`、`script/sql/update/2026-08-23-gis-control-command-menu.sql`、`GisPhase3SqlPolicyTest.java`。

## 2026-08-21 TDengine 日期查询参数必须使用字符串绑定

**现象**：TDengine 历史监测数据查询的日期条件未加单引号，REST 驱动执行 SQL 时将日期参数识别为未引用表达式并报错；只修复 ResultMap 的读取处理器不能解决查询入参问题。

**根因**：历史 Mapper XML 的全部 `collect_time` 条件仍使用默认 `LocalDateTime` 参数处理器，TDengine REST 驱动对 `setTimestamp` 的 SQL 参数展开与日期字面量兼容性不足。

**解决方案**：扩展 GIS 局部 `GisTdengineLocalDateTimeTypeHandler`，将 `LocalDateTime` 按 `yyyy-MM-dd HH:mm:ss[.SSS...]` 格式化后调用 `PreparedStatement.setString`，由驱动按字符串字面量生成带单引号的日期条件；历史 Mapper XML 的 14 个日期占位符全部显式绑定该处理器，并以契约测试锁定覆盖范围，同时保留纳秒精度和原有 `LocalDateTime` API。

**相关文件**：`GisTdengineLocalDateTimeTypeHandler.java`、`GisMonitorDataHistoryTaosMapper.xml`、`GisTdengineLocalDateTimeTypeHandlerTest.java`、`GisTdengineSqlPolicyTest.java`。

## 2026-08-23 控制指令主记录、认证状态与请求模板必须保持同一发送语义

**现象**：对后台已新增的远程控制记录点击发送时，服务再次插入相同指令编号并报“远程控制指令编号已存在”；发送后执行认证只更新主表，Outbox 仍为 `PENDING` 认证状态，调度器不会发布；动作配置中的动态 UUID 和毫秒时间戳也无法进入请求端点、元数据或载荷。

**根因**：发送服务没有区分“直接发送新请求”和“发送已有草稿记录”，认证状态在主表和 Outbox 之间缺少事务同步；MQTT 控制适配器只替换 `{deviceCode}`，FBOX 报文校验又把载荷限制为只有一个字段，阻断协议辅助参数。

**解决方案**：`send` 携带 `commandId` 时加载并更新原主记录，沿用原指令编号和认证状态，存在未终结 Outbox 时拒绝重复发送；不带 `commandId` 时生成“毫秒时间+随机后缀”的编号。`auth` 在事务内同步更新主表和待投递 Outbox。MQTT 模板统一支持 `{deviceCode}`、`{uuid}`、`{timestamp}`，单次请求在端点、元数据和载荷中复用同一组值；FBOX 继续要求恰好一个值为 `1` 的 `remote_*` 动作字段，但允许其他配置参数随报文发送。

**相关文件**：`GisControlCommandServiceImpl.java`、`GisControlCommandOutboxMapper.java`、`GisMqttDeviceControlAdapter.java`、`FboxJsonMqttProtocolAdapter.java`、`GisControlCommandServiceFboxTest.java`、`GisMqttDeviceControlAdapterTest.java`。

## 2026-08-23 控制载荷必须完全由动作配置决定且投递进度必须可观测

**现象**：动作配置没有声明 `flexem_message_id`、`flexem_timestamp`，但 FBOX 请求仍出现这些字段；前端控制列表只能看到主指令状态，无法查看 Outbox 的实际请求载荷、重试/超时和设备原始回执。

**根因**：FBOX 协议适配器曾在通用构建阶段补写协议辅助字段，造成配置模板与最终报文不一致；`gis_control_command_outbox`、`gis_control_command_reply` 只参与后台处理，没有统一的只读聚合接口和前端刷新入口。

**解决方案**：FBOX `buildCommand` 原样序列化动作模板字段，不再自动新增或覆盖任何 `flexem_*` 字段；如现场协议需要这些字段，由动作模板显式配置并使用 `{uuid}`、`{timestamp}` 变量。新增控制进度聚合接口，按主指令、最新 Outbox 和 `message_id` 对应 Reply 返回状态与载荷；列表页对当前页未终态指令每 2 秒刷新，进度弹窗对打开的未终态指令每 1 秒刷新，并通过请求代际、打开状态和同代请求互斥避免关闭泄漏、乱序覆盖和并发轮询。

**相关文件**：`FboxJsonMqttProtocolAdapter.java`、`GisMqttDeviceControlAdapter.java`、`GisControlCommandProgressVo.java`、`GisControlCommandServiceImpl.java`、`GisControlCommandController.java`、`GisMqttCommandPublisher.java`、`control-command-progress-modal.vue`、`phase3-crud-page.vue`、FBOX 模板初始化/升级 SQL。

## 2026-09-09 RedisUtils 单测静态初始化与 LambdaUpdateWrapper 懒参数

**现象**：对调用 `RedisUtils` 静态方法的服务做单测时，`mockStatic(RedisUtils.class)` 报 `Cannot instrument class ... because it or one of its supertypes could not be initialized`；用 `ArgumentCaptor` 捕获 `LambdaUpdateWrapper` 后直接读 `getParamNameValuePairs()`，断言 `eq()` 条件值（如状态编码）缺失，只有 `set()` 写入的值存在。

**根因**：`RedisUtils` 有静态字段 `CLIENT = SpringUtils.getBean(RedissonClient.class)`，Mockito mockStatic 无法绕过失败的类初始化——测试 Spring 上下文必须先提供 `RedissonClient` bean，否则类初始化失败且错误被 JVM 记忆、后续无法恢复；MyBatis-Plus `LambdaUpdateWrapper` 的 `eq()` 条件参数是懒构建，需先调用 `wrapper.getSqlSegment()` 触发参数填充，而 `set()` 的参数是立即构建的。

**解决方案**：测试 `TestConfig` 注册 `@Bean RedissonClient` 返回 mock（配合既有 `SpringUtils`、`JsonMapper` bean），使 `RedisUtils`/`JsonUtils` 静态初始化可成功，再用 `mockStatic` 拦截具体静态方法断言锁行为；对捕获的 wrapper 先 `.peek(w -> w.getSqlSegment())` 再断言 `getParamNameValuePairs().values()` 包含期望值。

**相关文件**：`GisOutfallTopologyAnalysisService.java`、`GisOutfallTopologyAnalysisServiceTest.java`、`ruoyi-common-redis/RedisUtils.java`。

## 2026-09-09 后台异步线程执行带数据权限的 Mapper 必须用 DataPermissionHelper.ignore

**现象**：后台单线程 executor 执行全量/单排口拓扑重算时，BFS 链路调用的 `selectEnabledByEndNodeCodes`、`selectEnterpriseVoByIds`、`selectVoMapByNodeCodes` 等方法走 `GisDeptDataPermissionMapper.selectVoList`（带 `@DataPermission`），异步线程无 Sa-Token 登录上下文，`PlusDataPermissionHandler` 抛 `数据权限上下文缺失，请检查 @DataPermission 注解处理生命周期`。

**根因**：数据权限拦截器依赖当前请求线程的登录用户解析过滤条件；自建线程池任务脱离 Web 请求线程，`LoginHelper.getLoginUser()` 与 SaHolder 上下文均不可用。

**解决方案**：后台重算口径本就是"全量分析所有排口"，不依赖触发人的部门范围，任务体包一层 `DataPermissionHelper.ignore(() -> recompute...)` 跳过数据权限拦截（与 `SysUserController.profile` 同用法）。注意：不能简单换成"无数据权限的专用 Mapper 方法"来绕过——BFS 的管网/排水户/节点方法被页面查询共用；若后续异步任务需要按数据权限过滤，应改为在提交任务前于请求线程内解析好 ID 集合再传参。

**相关文件**：`GisOutfallTopologyAnalysisService.java`（triggerRecomputeAll/triggerRecomputeOne）、`PlusDataPermissionHandler.java`、`DataPermissionHelper.java`。

## 2026-09-09 管线起终点占位符"＜空＞"污染拓扑追溯

**现象**：排口"足堂"（NO-20260826-000091）的拓扑分析结果出现大量不连贯、毫无关联的管网编号。

**根因**：2026-08-31/09-01 批量导入的源数据把空节点字段写成字面量 `'<空>'`，587 条启用管网 end_node_id、166 条 start_node_id 指向节点表中不存在的"幽灵节点"；BFS 只对起点做了 isNotBlank 判断，未校验节点真实存在，追到 `<空>` 后下一层 `end_node_id in ('<空>')` 一次性拉进全库 587 条无关管网并继续扩散。

**解决方案**：双层修复——1）算法防御：`GisPipelineNodeMapper.selectExistingNodeCodes`（不带数据权限，避免跨园区节点被误判不存在截断追溯），BFS 每层候选起点经节点表存在性过滤后才进入下一层（`expandExistingNodes`），幽灵编号就地拦截；2）数据治理：增量脚本 `2026-09-09-gis-pipeline-empty-node-cleanup.sql` 把占位符节点字段置 NULL（管线编号不动），开发库已执行（753 行备份于本地 /tmp）。**注意**：导入链路未做占位符过滤，后续批量导入同样源数据会再次写入 `<空>`，需在源头修数据或导入时清洗；固化结果是旧算法产物，部署新代码后必须勾选"同时重算已分析成功的排口"做一次全量重算。

**相关文件**：`GisOutfallTopologyAnalysisService.java`、`GisPipelineNodeMapper.java`、`2026-09-09-gis-pipeline-empty-node-cleanup.sql`、`GisOutfallTopologyAnalysisServiceTest.java`。

## 2026-09-22 预警记录 deviceName 回填只有静态契约测试、没有行为测试，坏了不会红

**现象**：需求「预警记录列表显示设备名称而不是设备ID + 增加设备查询」的代码早已落地（后端 `enrichDeviceNames` 批量回填、前端 `deviceName` 列与 `deviceId` 选择器），契约测试 3/3、前端 schema 测试 7/7 全绿。但没有任何测试真正执行过「给一条 `deviceId=101` 的预警记录 + 一台 `deviceId=101` 名称叫 X 的设备 → 列表 `deviceName` 等于 X」这条链路：既有 `GisWarningServiceImplTest` 注入的是 `mock(GisMonitorDeviceMapper.class)`，mock 默认返回空列表，回填分支从未被走到。

**根因**：既有守卫生效在**文本层**——`GisWarningRecordQueryContractPolicyTest` 扫源码正则（前端 `FormItem name` ↔ 后端 `query.getXxx()`）、前端 schema 测试断言 `readFileSync` 出的字符串包含 `deviceName`。它们防的是「条件没写/没消费」，防不住「写了但没调用、调用了但映射错、取数被短路」——这些只在运行期暴露，浏览器表现仅仅是「设备名称整列空白」，不报错、不告警。二次回填类逻辑（VO 里非表字段，查询后再补）天生落在这类测试的盲区里。

**解决方案**：新增 `GisWarningRecordDeviceNameEnrichTest`（8 项）做行为断言，覆盖列表/不分页列表/详情三条出口、同设备只查一次并按 ID 去重、deviceId 为空不查设备表、设备不存在留空、设备名为空回落空串、deviceId 以等值条件真正传到 Mapper。**必须做红检查验证测试有效**：① 去掉 `queryPageList` 里的 `enrichDeviceNames` 调用 → 3 项失败；② 去掉 `buildQueryWrapper` 里的 deviceId 等值条件 → 1 项失败。两次变异后均从备份 `/tmp` 恢复源码，生产代码零改动。

**相关文件**：`GisWarningRecordServiceImpl.java`、`GisWarningRecordDeviceNameEnrichTest.java`、`GisWarningRecordQueryContractPolicyTest.java`、`GisWarningServiceImplTest.java`。

**可复用教训**：VO 里「非表字段、由 Service 二次回填」的展示字段（设备名、企业名、园区名等），契约测试与 schema 测试都不算守住——必须有一条假的 mapper 返回真实桩数据、断言回填结果的行为测试，并用变异（删掉回填调用 / 删掉查询条件）验证它真的会红。看到测试注入 `mock(...)` 却从不 stub 其返回值时，要警惕那条分支根本没被执行。

## 2026-09-22 「动作参数能配」不等于「参数能下发」：配置驱动链路上的三处代码缺口

**现象**：水泵新增可写属性「延迟关闭时间」（`delayed_pump_stop_time`，分钟），在指标配置页已经能创建指标、字段、单位都齐全，但没有任何入口把设定值下发给设备。按「设备控制已是配置驱动、动作编码全部存表」的理解，直觉上只要在动作配置页加一条动作、把 `request_template` 写成带该字段的报文即可——实际配置完照样发不出去。

**根因**：设备控制链路是配置驱动的，但**参数通道只有半截**，存在三处代码级硬缺口，且都不在任何配置项的可表达范围内：

1. **`actionParams` 全链路只被校验、从不参与报文渲染**。`GisDeviceControlActionParameterValidator` 读它做必填/多余字段校验，`GisMqttDeviceControlAdapter#replaceVariables` 只替换 `{deviceCode}`/`{uuid}`/`{timestamp}` 三个占位符，随后按 JSON 反序列化成 `Map`。模板里**没有任何语法**能把用户填的分钟数写进 payload——配置表里写什么都无法表达「插一个变量」。
2. **FBOX 适配器无条件拒绝写值报文**。`FboxJsonMqttProtocolAdapter#buildCommand` 强制 `actionCount == 1 && !invalidRemoteField`，即「有且仅有一个 `remote_*` 且值为 1」。这是开关类动作（`PUMP_START`/`PUMP_STOP`/闸门三动作）的契约，写一个数值参数的报文必被拒。
3. **`parameter_schema` 只校验 `required` 与 `additionalProperties`**。类型（`type`）与数值范围（`minimum`/`maximum`）虽然能写进 Schema，但校验器根本不读，写了等于没写——「0–120 分钟」这类约束形同虚设。

另有一处**数据前置**容易被漏掉：`POST /gis/control-command/execute` 在解析动作配置**之前**，就先按 `(device_id, action_code)` 查 `gis_control_command`，要求存在唯一一条且 `auth_status = 'PASSED'`。所以新增一个动作必须同时补动作配置**和执行指令**，否则接口连适配器都到不了，报「未配置设备SN与动作编码对应的执行指令」。

**解决方案**：

1. `GisMqttDeviceControlAdapter` 新增 `{param.<参数名>}` 占位符，**按 JSON 字面量语义**渲染：字符串经 `jsonMapper.writeValueAsString` 输出（自带引号与转义）、数值/布尔原样、对象/数组序列化、缺失输出 `null`。模板中占位符因此**不加引号**（`"field":{param.x}`），这样用户输入无法通过引号或反斜杠逃逸出 JSON 结构。既有三个占位符先替换、`{param.*}` 后替换，存量模板零回归。
2. `FboxJsonMqttProtocolAdapter#buildCommand` 改为**条件校验**：报文完全不含 `remote_*` 时跳过开关类校验（写值动作）；一旦出现 `remote_*` 仍保持原严格规则。**不能直接删除**该校验——它是「一份报文同时触发多个远程动作」的安全底线。
3. 校验器补 `type`（含 `integer` 拒绝小数）与 `minimum`/`maximum`；仍是轻量手写实现，未声明关键字（`pattern`/`enum` 等）一律忽略，不引第三方 schema 库。
4. SQL 增量脚本同时写入动作配置、两台水泵的执行指令（`auth_status='PASSED'`）与延迟关闭时间指标。

**可复用教训**：

- 判断一个能力「能不能靠配置实现」时，**不能只看配置表有没有对应字段**，要顺着运行时链路读一遍该字段**有没有被消费**。`parameter_schema`/`actionParams` 这类「表里有列、代码里也有引用」却只做半件事的字段最容易骗过判断——引用了不等于用上了。
- 配置驱动链路的**旁路校验**（FBOX 的 `remote_*`、schema 的类型范围）是隐藏的范围收口点。放开它们要**条件化**而非删除，并且必须为「放宽路径」和「原严格路径」各写一条测试，否则会静默丢掉安全底线。
- 本次三处缺口都属于**只靠配置数据无法绕过**的类型，所以正确做法是先补代码能力、再落数据；反过来（先堆 SQL 配置）会得到一份看起来完整但发不出去的配置。
- 用户输入进报文的地方，**一律按序列化器输出而非字符串拼接**，并为「注入引号/反斜杠能否改变报文结构」写一条专门的测试。

**相关文件**：`GisMqttDeviceControlAdapter.java`、`FboxJsonMqttProtocolAdapter.java`、`GisDeviceControlActionParameterValidator.java`、`control-command-execute-modal.vue`、`execute-param-schema.ts`、`script/sql/update/2026-09-22-gis-pump-delayed-stop-control.sql`、`GisPumpDelayedStopControlSqlPolicyTest.java`、`GisMqttDeviceControlAdapterTest.java`、`FboxJsonMqttProtocolAdapterTest.java`、`GisDeviceControlActionParameterValidatorTest.java`、`execute-param-schema.test.ts`。

## 2026-10-22 指标“参与预警”开关不生效：精简设备投影漏了品牌型号

**现象**：设备指标配置里把 COD/电导率等指标设为“不参与预警”，企业监测设备抓取的数据仍持续产出水质预警并打开提示窗；配置值在 MySQL 中确实是 `warning_enabled='1'`。

**根因**：水质定时评估先从 `gis_monitor_data_latest` 找到候选设备，再调用 `GisMonitorDeviceMapper#selectMonitorDevicesByIds` 加载设备。该查询为定时任务做了精简投影，只选 `device_id/device_code/device_name/dept_id`，没有 `device_brand/device_model`。随后 `GisWaterQualityWarningServiceImpl#isWarningEnabled` 用品牌、型号、指标编码查指标配置；前两个参数为空时查询直接返回 `null`，而 `GisWarningParticipationSupport` 为兼容未配置指标，把 `null` 解释为“参与预警”。于是开关判断没有报错，但永远走启用分支。

**解决方案**：在精简投影中补 `device_brand` 与 `device_model`，保持其余字段不变；新增 `GisMonitorDeviceMapperTest`，捕获 `selectMonitorDevicesByIds` 的 Lambda 查询并断言 SQL 投影同时包含品牌与型号，先确认旧代码失败，再改到通过。定向回归覆盖 Mapper、水质参与判定与参与支持共 7 个测试。

**相关文件**：`GisMonitorDeviceMapper.java`、`GisWaterQualityWarningServiceImpl.java`、`GisDeviceMetricConfigCacheService.java`、`GisWarningParticipationSupport.java`、`GisMonitorDeviceMapperTest.java`。


## 2026-12-01 SL651-2014 TCP 图片报分片与 CRC 实现

**现象**：SL651 样本定时报按常见 Modbus 写法计算 CRC 得到 `0x0280`，与报文末两字节 `294D` 不一致；图片报首包长度 557B、中间包 532B、末包 360B，容易把 42 字节扩展头和 17 字节公共头混为一谈。

**根因**：SL651 的 CRC-16/MODBUS 计算不能先做 `crc >>> 8` 再异或字节，而是先 `crc ^= byte`，再按 8 次 LSB 移位与 `0xA001` 计算；基础头固定 13B（`7E7E` + 中心地址1B + 测站5B + 密码2B + 功能码1B + 数据长度2B），长度字段只算起始符与结束符之间的数据段，不含起始/结束/CRC。图片报首包数据段 = 3B 总包/分包号 + 25B 扩展头 + 512B JPEG，中间包 = 3B 号 + 512B 数据，末包 = 3B 号 + 340B 数据；ACK 0x8008=25B、0x800B=28B，测站地址在前、中心地址在后。

**解决方案**：新增独立 `org.dromara.gis.sl651` 协议栈，`GisSl651FrameDecoder` 按 13B 基础头 + 长度拆包并在网络层校验 CRC；`GisSl651ProtocolCodec` 解析定时报 0x32 与图片报 0x36；`GisSl651ImageSessionManager` 按测站地址维护分片会话、校验包号连续与总字节上限，末包合并；`GisSl651UploadServiceImpl` 仅对末包保存一条图片 raw 摘要并通过 `IGisAttachmentService.uploadBytes` 写 `gis_attachment`。测试需覆盖样本 70B 定时报、86 包图片报、CRC 错误、半包/粘包/噪声和真实 TCP 回环。图片附件使用 `bizType=MONITOR_DEVICE`、`bizId=deviceId`、`attachmentType=SITE_IMAGE`，通过 `IGisAttachmentService.uploadBytes` 绕过后台线程的数据权限上下文。

**相关文件**：`GisSl651ProtocolCodec.java`、`GisSl651FrameDecoder.java`、`GisSl651ImageSessionManager.java`、`GisSl651UploadServiceImpl.java`、`GisSl651ProtocolCodecTest.java`、`GisSl651FrameDecoderTest.java`、`GisSl651TcpLoopbackTest.java`。

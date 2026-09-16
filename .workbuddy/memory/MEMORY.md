# nanda-gis 项目长期记忆

> 细则已拆分到 `reference/`，需要时再读：
> - `reference/gis-monitor-chain.md` — 监测数据链路 / 采集 / TDengine
> - `reference/warning-engine.md` — 预警规则现状 / 水质报警引擎 / 阈值算法口径
>   （旧引擎是单点写时触发 + 常量阈值 + 无状态 + 无自动恢复；新引擎并排新建，非改造）
> - `reference/web-and-build.md` — 前端规范 / 构建测试 / 既有失败基线（含量基线的方法）
> - `reference/encrypt.md` — ruoyi-common-encrypt 落库与传输层加密细则
> - `reference/dev-env.md` — dev 环境直连方式（含无 redis-cli 时查 Redis 的 RESP 片段）

## 铁律（优先看）

1. **切库**：`@DS("tdengine")` 必须配 `@Transactional(propagation = NOT_SUPPORTED)`；TDengine Mapper 只允许 `GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService` 引用。
2. **TDengine 排序**：`order by <ts> desc` 不要追加次级键（6.1s → 0.12s）。
3. **TDengine 无关联**：`gis_monitor_history` tags 只有 `device_code`/`metric_code`，按其他维度筛历史须先在 MySQL 解析 `device_code` 集合。
4. **反向语义列**：`report_log_enabled` / `history_enabled` / `gis_warning_rule.enabled`，`0`=是，`1`=否。⚠️ 预警规则的生效判据是 **`enabled='0'` 且 `status='0'` 两个条件同时成立**（`GisWarningRuleMapper#enabledMetricRulesWrapper`）；只看其中一个会把「没启用」误判成「判定互斥/引擎没跑」。当前 `gis_warning_rule` 13 条里只有 9 条生效。
5. **采集间隔**：只有 `gis_device_collect_task.collect_interval`（秒）生效；改后**不要动 `next_collect_time`**，不用重启。
6. **字典缓存**：Redis `sys_dict` 是 hash 且永不过期（`TTL=-1`），按 dict_type 为字段、**按需加载**；改字典 SQL 后必须使缓存失效 + 前端整页刷新（pinia `useDictStore` 另有一层），否则界面仍是旧下拉。**dev 无 `redis-cli`** → 用 Python 直连 RESP 查/清字段，片段见 `reference/dev-env.md`。`sys_dict_data` **无 `del_flag`、也无 `status` 列**。
7. **协议字典两套**：`gis_device_protocol_type`（监测设备页/地图弹窗）与 `gis_device_access_protocol`（接入配置/原始数据页），新增协议两处都要加。新品牌/型号补 `gis_device_brand`/`gis_device_model`。
8. **OSS 引用**：新增保存 ossId 的列必须同步 `OssReferenceContributor`，否则文件被误判无引用而误删。
9. **⛔ 禁改区**：`largeScreen/content/main/tables/index.tsx` 的 `flyToPoint`，改前先问。⚠️ 该文件里每个面板都是 `monitorDeviceList({ deviceType: '<类型码>' })` + `flyToPoint(rows, '<图层键>', 'deviceId')`（水质监测=`WATER_QUALITY` + `SZJC`、微水质仪=`MICRO_WATER_QUALITY` + `SZWZ`、流量=`FLOW`、液位=`LEVEL`），因此**改了设备的 `device_type` 就会让该设备从大屏对应面板和地图定位里消失**——改类型前必须问用户是否要把新类型纳入该面板。
10. **测试**：必须 `-Dmaven.test.skip=false`；单模块跑 `-Dtest=` 还要加 `-Dsurefire.failIfNoSpecifiedTests=false`（否则 `ruoyi-common-core` 先因无匹配测试中断）；新测试打 `@Tag("local")` + `@Tag("dev")`；单模块带 `-am`。
11. **前缀注入风险已核**：改 `GisMonitorDataHistoryTaosMapper.xml` 的 where/order 要同步看 `GisTdengineSqlPolicyTest`。
12. **展示名补全**：VO 里的 `deviceName` 等展示名不是表字段，由 Service 用 `selectVoByIds` 批量回填（**别用 `selectVoList`**，它带部门数据权限，会把非本园区设备名补空）；列表一律不展示 `deviceId`。
13. **实体字段名避开 MySQL 保留字**：`last_value` 是 MySQL 8 保留字 → 建表语法错误，且 **MyBatis-Plus 生成的 SQL 不给列名加反引号**，运行期也会挂（实测踩过，改用 `last_point_value`）。「编译期无感、运行期爆炸」，建表脚本要配「以实体字段反射反查建表列」的契约测试。
14. **⚠️ BSD grep 不支持 `\|` 交替且会静默返回空结果**（macOS 默认 grep）。用 `grep -E "a|b"` 或 Grep 工具；写成 `grep "a\|b"` 会得到「无匹配」，极易误判成「代码没写进去」。zsh 下 `--include=*.java` 也须加引号。
15. **只在运行期暴露的契约，一律做成静态交叉校验**（都属「编译期无感、运行期 4xx/白页」）：
    ① 菜单 `perms` ↔ 控制器 `@SaCheckPermission`；
    ② 菜单 `component` ↔ `src/views/<component>.vue` 真实存在；
    ③ **前端请求的「HTTP 方法 + 路径」↔ 后端 `@XxxMapping`**——⚠️ 只校验路径不够：路径存在但方法不匹配会回 405（实测踩过：前端参数列表打成控制器根路径，根路径只映射了 PUT → 「不支持 GET 请求」）。
    ④ **列表端点的「分页返回形态」↔ 前端表格绑定方式**——后端一律 `R<PageResult<Vo>> list(Bo bo, PageQuery pageQuery)`，前端一律 `pagerConfig: {}` + `proxyConfig.ajax.query` + `useTableQuery`。⚠️ 返回裸 `List` 而前端写 `:data="rows"` 时，**分页器照样渲染**（全局 vxe 配置默认注入）却只对本地数组切分，翻页无效且页面看不出异常（实测踩过：算法参数页）。判据只有一条：**列表端点返回 `PageResult` 才叫分页**。另：分页查询**排序必须显式写死且唯一定序**，否则翻页会重复/漏读。
    ⑤ **同一份配置的多个载体之间 ↔ 彼此一致**——典型是「规则种子脚本 ↔ 增量改名脚本」：前者面向**新装环境**、后者面向**已落库环境**，任一侧漏改就会出现「新环境名字对、老环境还是旧名」，且只在运行期看报警列表时才暴露（2026-09-16 实测）。做法是以增量脚本的映射表为源，逐条比对种子脚本里的名称（`GisWaterQualityWarningNamePolicyTest#renameScriptAgreesWithSeedScript`，红检查已验证有效；解析映射表用 `select\\s+'<code>'\\s*(?:as rule_code)?\\s*,\\s*'<name>'`，**必须要求 `select` 前缀**，否则会误吃脚本末尾 `in (...)` 的编码列表）。
    五条都有策略测试守住（`GisWaterQualityApiContractPolicyTest` / `GisWaterQualityWarningSeedSqlPolicyTest` / 前端 `water-quality-pages-contract.test.ts`）。菜单 `menu_id` 先查占用再定（实测 `…530/…540` 段已被视频通道/远程控制指令占用）。
16. **数据权限只在 4 个方法上**：`GisDeptDataPermissionMapper` 只给 `selectVoPage` / `selectVoList` / `selectById` / `selectByIds` 加 `@DataPermission`。**面向用户的查询页 Mapper 要继承它**（继承 `BaseMapperPlus` 会跨园区可见）；**定时任务/判定链**走 `selectOne` / `selectList`（不带权限，任务里没有登录上下文，带权限会静默漏设备）。`selectVoById` 内部调 `selectById`，因此**带**权限。
17. **缓存（`@Cacheable`）的根值不能是 `final` 类或 `record`**（实测踩过，2026-09-15）：缓存走 Redisson `TypedJsonJackson3Codec`，见 `RedisConfig`——`activateDefaultTyping(ptv, NON_FINAL)` + `new TypedJsonJackson3Codec(Object.class, mapper)`。**写入**按运行时类序列化，`NON_FINAL` 下 final 类**不写类型信息**；**读取**固定按 `Object` 反序列化、**强制要求**类型信息。两端不对称 → final 类的对象一旦落库就再也读不出来，报 `need Array value to contain As.WRAPPER_ARRAY type information for class java.lang.Object`。⚠️ 指纹极隐蔽：日志只报业务侧「xx 重算失败」，看不到「缓存」二字；且**首次读（未命中）正常、第二次读必炸**，表现为「刚启动好好的，几分钟后全错」。标量（`String` 等）不受影响（Jackson 对 JSON 标量不写也不要求类型信息）；集合返回一律用 `GisCacheListValue` 包装。**改缓存值类型必须同时升缓存名版本号**（`_v1`→`_v2`），否则 Redis 里的旧格式值仍会被读到。由 `GisCachePolicyTest` 守住（扫 `@Cacheable` 返回类型 + 真实 mapper 往返用例）。**再补一条（2026-09-16 实测）：凡「新增或重命名算法参数键」也必须升版本号**——`GisWaterQualityAlgorithmParams` 是被整体缓存的对象，旧对象里没有新键，新代码读出来会走 `value()` 的兜底分支返回 `0`（如 `device_abnormal_silence_minutes` 读成 0 = 静默窗口被当成「关闭」），同样不报任何错。清缓存是一次依赖人工时序的运维动作、漏做即复现，升版本号才是一劳永逸。

18. **别在业务代码里用 `BigDecimal`**：`GisDecimalTypePolicyTest` 会扫 `src/main/java/org/dromara/gis/**` 的源码文本，**出现 `BigDecimal` 即失败**，只放行一个例外清单（`GisLayer*` / `GisMetricValueConvertService` / `GisMonitorDataTimeAggregationSupport` / `GisWaterQualityThresholdCalculator`）。因此「按十进制四舍五入」这类需求要么用 `Math.round(v * 100D) / 100D`，要么**必须把该文件加进例外清单并写明理由**（后者用于阈值派生：`BigDecimal.valueOf(v).setScale(2, HALF_UP)` 按十进制呈现值取整，而整数法在 `.xx5` 平局点上实测约 5% 会差 0.01，两个方向都有）。⚠️ 该测试同时禁止 `script/sql/gis.sql` 出现 `decimal` 列（除 `opacity decimal(5,2)`）；**小数一律用 `double`**。
19. **物理删除的既定写法**（`gis_river` / `gis_enterprise` / `gis_layer` / `gis_warning_rule`）：**注释掉**实体上的 `@TableLogic`（保留注释便于回退，`del_flag` 列保留、默认 `'0'`、不再参与语义），`deleteByIds` 自然退化为 DELETE，并用 `*PhysicalDeletePolicyTest` 钉住（源码 + 反射 + `TableInfoHelper.initTableInfo(...).isWithLogicDelete()` 三层一起断言，`TableInfo` 那层才是行为层判定）。⚠️ **改物理删除必须补一份增量脚本清掉历史 `del_flag = '1'` 行**：不清就会在列表与判定链里「复活」，且只在运行期暴露。触发场景：**唯一键不含 `del_flag`**（如 `uk_gis_warning_rule_code(rule_code)`）时逻辑删除会把编号永久占住、同编号再也建不出来。

20. **列表页查询条件：前端表单每个 `FormItem name` 都必须被后端 `buildQueryWrapper` 消费**（`GisWarningRecordQueryContractPolicyTest` 守住，同属铁律 15 那类「运行期才暴露」）。前端有输入框、后端不消费 = **填了值点查询既不报错也不过滤**，浏览器里表现为「没有符合条件的数据」，最容易被误读成数据缺失/权限问题（实测踩过：预警记录的预警编号/预警标题/指标编码三个条件从未被消费）。⚠️ **静态扫描源码前必须先剥掉注释**——否则把 `query.getXxx()` 注释掉（正是要拦的场景）反而不会变红，测试形同虚设（红检查时踩到）。**⚠️ 该陷阱对 SQL 脚本扫描同样成立**（2026-09-16 再次踩到）：把 `gis.sql` 里某行字典整行 `--` 注释掉，「枚举反查字典行」的 `contains` 断言**照样命中注释文本而全绿**。凡按文本扫源码/SQL，断言前统一过一道「按行砍掉 `--` 之后内容」的剥注释 helper。行为层断言用反射调私有 `buildQueryWrapper` 再取 `getSqlSegment()`，需先 `TableInfoHelper.initTableInfo(...)` 才有列缓存。编码/标题类条件一律 `like`（前端是普通输入框，要求输入完整编号不合理）；`deviceId` 等值。**雪花 ID 返回的是字符串**（`BigNumberSerializer` 超 JS 安全整数转字符串，与 `Long` 反序列化无碍），前端选择器原样回传即可，别自己转 Number。

21. **设备类型 / 字典项的既定加法（照着做，别自创）**——「后端枚举 + 数据库字典」双份定义，缺一份就是运行期才炸：只有枚举没字典 → 保存报「设备类型不合法」；只有字典没枚举 → 下拉能选但保存被拒。四步：
    ① 加 `GisDeviceTypeEnum` 常量（`GisDeviceTypeEnum#isValid` 是 `GisMonitorDeviceServiceImpl#validDeviceTypes` 的校验依据，按逗号拆分逐项校验）；
    ② 同步 `GisMonitorDeviceBo#deviceType` 的枚举值 JavaDoc；
    ③ 加 `script/sql/gis.sql` 的字典行；
    ④ 加 `script/sql/update/YYYY-MM-DD-*.sql` 幂等增量脚本（`insert ... select ... where not exists`），存量数据迁移用**业务判据**（如 `protocol_type='PMC'`）、条件带 `<> 目标值` 以保证重复执行命中 0 行、**不要用编号清单**。
    守卫：`GisPhase3SqlPolicyTest#everyDeviceTypeEnumHasMatchingDictionaryEntry` **用枚举反查 `gis.sql` 的 `'标签', '编码', '字典类型'` 三元组**（标签必须与枚举 `getInfo()` 逐字一致），新增枚举项自动纳入；`#enterpriseMonitorDeviceTypeIsDefinedInAllSqlScripts` 是逐变更的脚本+迁移断言。
    ⚠️ **字典 ID 编号规则 `1762520000000000<分组><组内序号>`**：`gis_device_type` 占 `…091`-`…100`（sort 1-10，**下一个空位 `…109`**）；`…101`-`…108` = `gis_device_protocol_type`；`…111`-`…114` = `gis_device_health_status`。**定 ID 前查三处**：`sys_dict_data.dict_code`、`sys_dict_type.dict_id`、`script/sql/` 全文（`…251`-`…261` 已被 `gis_pipeline_node_type` 占用）。
    ⚠️ 协议在项目里是**两套字典**（铁律 7），设备品牌/型号也要同步（`gis_device_brand` / `gis_device_model`）。
    ⚠️ **改完必须清 Redis `sys_dict` 对应字段**（该 hash 不过期、按需加载），且**枚举是编译期常量、要重启后端**；字典项本身不需重启。前端零改动（`_shared/options.ts` 的 `*Options` 由字典懒加载）。
    ⚠️ **别按 `device_type` 猜业务语义**：水质预警引擎候选设备是按「存在水质指标最新数据」取的（`GisWaterQualityWarningServiceImpl#loadCandidateDevices`），**不按 `device_type` 过滤**；`GisWaterQualityPointKindEnum` 是「值有效性」分类，也与设备类型无关。

22. **「写死的条数断言」会在你加内容时打红回归**（2026-09-16 实测）：`GisWaterQualityWarningSqlPolicyTest` 把初始化脚本的 `insert into` 总数写死为 28（7 字典 + 21 参数）、`GisWaterQualityWarningParamPolicyTest` 两处写死 `21`，加一条参数行就全部变红。**加字典行/参数行/菜单行/枚举项之前，先 grep 一遍写死的数字**（`grep -E "isEqualTo\([0-9]+\)|hasSize\([0-9]+\)"`）。这类断言本身是好东西（防漏写），但**每次加内容都要同步**，且它是「新改动打红既有测试」最常见的来源——回归里看到非基线的新失败，先怀疑这一条。

23. **给「判定链」加时间维度时必须一次性推导，别在评估循环里维护可变窗口**（2026-09-16 实测）：水质报警评估是**增量**的（每轮只评估游标之后的点，游标存在状态表的 `last_eval_time`），窗口可能是在**上一轮**就开启、尚未结束的。若从评估起点才开始累积窗口状态，那个触发点就被漏掉 → 游标附近的点错误地不被静默，且不报任何错。既定做法：写成纯函数、**一次性扫过全部已加载点**算出结果集合（如 `GisWaterQualityDeviceSilenceSupport#silencedTimes`），逐点时只做集合查询；这样从任意起点都得到正确状态，且天然幂等可重跑。前提是**加载范围（`EVALUATION_CONTEXT_MINUTES = 240`）大于窗口长度**——因此写入校验 + 参数策略测试都要拦这个越界。配套：**编排层「有没有把结果用上」要用源码契约测试钉住**（`GisWaterQualityDeviceSilenceWiringPolicyTest`），删掉调用时全部行为单测照样全绿。

## 架构

- `ruoyi-gis` / `ruoyi-system` 互不依赖，都只依赖 `ruoyi-api`。**跨模块 SPI / 共享契约放 `ruoyi-api`**，通用枚举与工具放 `ruoyi-common-core`。
- 栈：JDK 21 · MyBatis 3.5.19（mapper 可用 `#{point.field}`）· MyBatis-Plus 3.5.17 · MySQL 8 + TDengine + Redis。
- `./mvnw` 无执行权限 → 用系统 `mvn`（3.9.16）或 `sh mvnw`。

## 环境与 SQL

- dev：MySQL `192.168.1.171:3306/nanda_gis`、Redis `:6379` db0、TDengine `:6041`（均 root / `muniu@2022`）。
- TDengine 直连：`curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql` —— ⚠️ 必须用 `-d`，`--data-urlencode` 会编码坏 SQL。
- 基础脚本 `script/sql/`；增量 `script/sql/update/YYYY-MM-DD-描述.sql` **必须幂等**（`information_schema` + prepare/execute）。
- 逻辑删除列统一 `del_flag char(1) default '0'`。

## 提交与 openspec

- 两个仓库两个分支：主 `gis-v1.0.0`（nanda-gis）、前端 `gis-v2.0.0`（nanda-gis-web，独立 git 仓库）。
- 提交信息中文 + Conventional Commits（`feat(gis): …`），主变更与工具脚本分两个 commit。
- `openspec/changes/<change-id>/`：`proposal.md` / `design.md` / `tasks.md` / `specs/<capability>/spec.md`；收尾跑 `openspec validate <change-id> --strict` + `git diff --check`，实现后回填 `tasks.md` 勾选并如实记录偏差。

## 加密（ruoyi-common-encrypt）

细则见 `reference/encrypt.md`。要点：开关 `mybatis-encryptor.enable` **当前 false**；`algorithm` 默认 `BASE64` 只是编码，启用必须显式改 AES/SM4 并配密钥；`selectVo*` 场景注解加在 **VO** 上。

## 既有失败基线（2026-09-15 实测，非新改动引入）

- 后端 `ruoyi-gis` **1112** 项 → **7 失败 + 1 错误**；前端 `vue-tsc` **209** 项报错、`vitest run --dom` **463 项 / 460 通过 / 3 失败**。
- ⚠️ **总数会随仓库演进而漂移，只有「失败清单」才是基线**。清单与量基线的方法（`git stash` 前后各跑一次）见 `reference/web-and-build.md`。

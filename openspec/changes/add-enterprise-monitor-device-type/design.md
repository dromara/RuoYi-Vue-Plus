## Context

**已有资产：设备类型是「后端枚举 + 数据库字典」双份定义**

| 面 | 载体 | 作用 |
|---|---|---|
| 后端校验 | `GisDeviceTypeEnum#isValid` | `GisMonitorDeviceServiceImpl#validDeviceTypes` 按英文逗号拆分逐项校验，非法即抛「设备类型不合法」 |
| 运行时选项 | 字典 `gis_device_type`（`sys_dict_data`） | 前端下拉、列表与详情的中文标签 |
| 设备列 | `gis_monitor_device.device_type varchar(128)` | **逗号分隔多值列**，查询侧统一 `find_in_set`（如 `GisMonitorDeviceMapper#selectDeviceCodesByDeviceType`） |

两处缺任意一处都是「编译期无感、运行期才炸」：只有枚举没字典 → 保存报「设备类型不合法」；只有字典没枚举 → 下拉能选但保存被拒。

**已实测事实（dev 库 `192.168.1.171:3306/nanda_gis`）**

- 平台接入设备由 `2026-09-15-gis-water-quality-pull-acquisition.sql` 播种：`protocol_type='PMC'`、`access_config_id=1762530000000000605`，共 **49 行**，全部有经纬度、全部 `status='0'`（启用）。
- `WATER_QUALITY` 共 61 台 = 49 台 PMC 企业设备 + 12 台 `protocol_type='HTTP'` 自建河道点位。`MICRO_WATER_QUALITY` 1 台（`EGI14004`，HJ212）。
- `GisDeviceTypeEnum` 现有 10 个取值，与 `gis_device_type` 字典 10 行逐一对齐（标签与 `getInfo()` 逐字一致）。
- 字典 ID 编号规则为 `1762520000000000<分组><组内序号>`；`gis_device_type` 组占 `…091`-`…100`（`dict_sort` 1-10），`…101`-`…108` 已被 `gis_device_protocol_type` 占用，`…111`-`…114` 是 `gis_device_health_status`，`…251`-`…261` 是 `gis_pipeline_node_type`。
- 预警引擎取设备方式：`GisWaterQualityWarningServiceImpl#loadCandidateDevices` → `latestMapper.selectMetricPairs(全部水质指标)` → `deviceMapper.selectMonitorDevicesByIds(...)`，**不涉及 `device_type`**。
- 水质 `GisWaterQualityPointKindEnum`（INVALID / OVER_RANGE / BOTTOM / VALID）是「采样值有效性」分类，与设备类型无关。

## Goals / Non-Goals

**Goals:**

- 注册 `ENTERPRISE_MONITOR` 并展示为「企业监测设备」。
- 把平台接入的 49 台设备从 `WATER_QUALITY` 迁到新类型，迁移脚本可重复执行。
- 用静态契约测试守住「枚举 ↔ 全量脚本字典行」「全量脚本 ↔ 增量脚本」「迁移语句判据与幂等」。

**Non-Goals:**

- 不改 `WATER_QUALITY` 的编码、标签与历史语义；不改设备类型字段结构、查询逻辑与 API 形态。
- 不改前端代码（下拉由字典驱动，自动生效）；不改大屏「水质监测」面板的取数条件。
- 不做「按协议自动归类设备类型」的运行时逻辑（见 D5）。

## Decisions

### D1 独立编码 `ENTERPRISE_MONITOR`，而非复用 `WATER_QUALITY`

设备类型是下游所有筛选维度的唯一依据，复用会让「平台接入」这一来源口径永久丢失。

**备选 A：把企业设备留在 `WATER_QUALITY`，只靠 `protocol_type` 筛。** 否决原因：`protocol_type` 是接入技术维度（HTTP/MQTT/PMC/HJ212…），语义上不是设备分类；且按设备类型筛选的入口（设备列表类型列、原始数据、历史数据、统计分析、大屏面板）都要逐个改造成按协议筛，改动面比加一个类型大得多。

**备选 B：双挂 `WATER_QUALITY,ENTERPRISE_MONITOR`（类型列是多值列，两边 `find_in_set` 都命中）。** 否决原因：设备列表「类型」列会同时显示两个值，视觉上自相矛盾；且掩盖了「这批设备不是自建水质仪」这一核心事实——本次变更的目的正是让二者可区分。好处（大屏等既有按 `WATER_QUALITY` 过滤的地方不用改）不值得这个代价。

### D2 迁移判据用 `protocol_type = 'PMC'`，而非设备编号清单

`PMC` 即「污染源在线监测平台」协议（`GisDeviceProtocolTypeEnum#PMC`），该协议下的设备按来源定义就是企业接入设备。

**备选 A：显式列出 49 个 `device_id` / `device_code`。** 否决原因：平台后续新增企业时脚本会漏迁移（每次都要改脚本）；脚本体积与维护成本都更高，且一长串雪花 ID 无法人工核对。

**备选 B：按 `access_config_id = 1762530000000000605` 判。** 否决原因：语义上等价（该接入配置就是 PMC 平台的），但把「设备归属某个接入配置」当判据更间接；若将来平台接入拆成多个接入配置（如分类型拉取），这条判据会漏掉新配置下的设备。

### D3 幂等由 `device_type <> 'ENTERPRISE_MONITOR'` 保证，而非 `= 'WATER_QUALITY'`

**备选：`where device_type = 'WATER_QUALITY'`。** 否决原因：与本类型迁移的意图（「这批企业设备都改成新类型」）不完全一致——若某台设备被人工改过类型就会被静默漏掉；且用不等条件可以断言「第二次执行命中 0 行」这一**可验证的幂等性质**，`=` 版本只能断言「第二次也是 0 行」，两者虽同结果但前者语义是「达成目标态」而非「只处理旧值」。

### D4 字典主键取 `1762520000000000109`

**备选 A：`…110` / `…115` / 启用新段 `…270+`。** 否决原因：`…109` 是设备类型组内的下一个空位（`…101`-`…108` 被协议字典占用），同组连续编号便于人工核对；`…110` 与 `…109` 等价但没有「紧接着上一个」的直观性；新段会让同组编号跳段。

**备选 B：不指定 ID，用 `max(dict_code)+1`。** 否决原因：字典 ID 是雪花风格定值，脚本要可重放且与全量脚本一致，必须写死固定值（已查 `sys_dict_data.dict_code`、`sys_dict_type.dict_id`、`script/sql/` 全文三处均未占用）。

### D5 不做运行时按协议自动归类

新增 PMC 类型设备时，由录入侧决定类型；本次不在采集/落库链路上改写 `device_type`。

**备选：在 pull executor 落库时把新遇到的 PMC 设备自动置为 `ENTERPRISE_MONITOR`。** 否决原因：隐式改写用户输入的类型字段，运维无从预期；且当前 49 台已一次性迁完，后续新增设备本就应该按业务要求选类型，自动归类属于额外语义。

### D6 契约测试先剥行注释再断言

**备选：直接对原文 `contains`。** 否决原因：**红检查实测踩到**——把 `gis.sql` 里该字典行整行 `--` 注释掉后，「枚举反查字典行」的断言**仍然全绿**，因为注释文本同样被 `contains` 命中，测试形同虚设（该陷阱此前在 Java 源码扫描上已踩过一次）。修法：断言前统一过 `stripLineComments()`（按行砍掉 `--` 之后内容）。修完红检查 2 项均失败并逐字报出缺失值。

## Risks / Trade-offs

- [Risk] 只发代码不执行增量脚本 → 新类型下拉选不到、存量设备类型未迁移。→ 缓解：`gis.sql` 同步修改，且契约测试同时断言全量脚本与增量脚本都含该字典行。
- [Risk] 后端重启前，用新类型保存设备会被 `GisDeviceTypeEnum#isValid` 拒绝（枚举是编译期常量）。→ 缓解：迁移步骤显式写明「字典项清 Redis 缓存即生效、枚举需重启后端」，属已知且短暂的窗口期；期间界面不展示该下拉项（缓存已清则展示但保存会被拒），运维按步骤先重启再验。
- [Risk] 大屏「水质监测」面板与地图定位丢掉 49 个点位。→ 已与用户确认本次不改该面板；如需恢复，改动点是 `monitorDeviceList({ deviceType })` 的参数（同文件含禁改区 `flyToPoint`，需另行确认）。
- [Risk] 后续新增 PMC 设备被默认挂成 `WATER_QUALITY`，类型数据再次混杂。→ 已在 D5 明确不做自动归类，改为在录入侧要求选类型；本次不引入运行时隐式改写。
- [Risk] 预警判定链依赖设备类型。→ 已核实**不依赖**（`loadCandidateDevices` 按水质指标最新数据取设备），风险不成立，故不设缓解措施。
- [Risk] 字典 ID 与既有/后续脚本撞号。→ 已查 `sys_dict_data`、`sys_dict_type`、`script/sql/` 三处；且插入语句用 `where not exists` 判重，撞号时不会产生第二行。

## Migration Plan

按「先后端、再脚本、后清缓存」上线（三步之间无需停机，第 2 步与第 3 步之间是已知窗口期）：

1. **发布后端**：`GisDeviceTypeEnum` + JavaDoc + 契约测试，重启 `ruoyi-admin`（端口 8081）。
2. **执行增量 SQL**：`script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`（先建表兜底不适用——`gis_monitor_device` 与 `sys_dict_data` 均由基础脚本建立，无需兜底）。
3. **清字典缓存**：删除 Redis `sys_dict` 的 `gis_device_type` 字段（该 hash 不过期、按需加载）；前端整页刷新。
4. **校验**（本变更已在 dev 执行）：
   - `select count(*) from sys_dict_data where dict_type='gis_device_type' and dict_value='ENTERPRISE_MONITOR'` = **1**
   - `select count(*) from gis_monitor_device where protocol_type='PMC' and device_type='ENTERPRISE_MONITOR'` = **49**
   - `select count(*) from gis_monitor_device where protocol_type='HTTP' and device_type='WATER_QUALITY'` = **12**（自建点位未被误迁）
   - **重复执行脚本，`update` 影响 0 行**（幂等）
5. **回滚**：`update gis_monitor_device set device_type = 'WATER_QUALITY' where protocol_type = 'PMC';` 删除仅由本脚本新增且未被引用的字典行；回滚前端无动作；代码回滚前先确认没有设备使用新类型。

## Open Questions

无。编码、展示名称、迁移范围、影响面与上线顺序已逐项确认（见下）。

## 已确认事项

- 类型编码 `ENTERPRISE_MONITOR`、展示名称「企业监测设备」（用户确认）。
- **完全替换**而非双挂 `WATER_QUALITY`（用户确认）。
- 大屏「水质监测」面板与地图定位**不纳入**新类型，本次只改后端（用户明确「不用管面板，只管后端」）。
- 前端零代码改动（设备类型下拉由字典懒加载驱动，已核实 `_shared/options.ts#gisDeviceTypeOptions`）。

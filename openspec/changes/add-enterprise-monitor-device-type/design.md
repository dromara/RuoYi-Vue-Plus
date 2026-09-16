## Context

GIS 设备类型是「后端枚举 + 数据库字典」双份定义：

- `GisDeviceTypeEnum#isValid` 决定设备新增/编辑时后端是否接受该值（`GisMonitorDeviceServiceImpl#validDeviceTypes` 按逗号拆分逐项校验）。
- `gis_device_type` 字典决定前端下拉能否选到、列表与详情能否渲染出中文标签。

两处缺任意一处都是「编译期无感、运行期才炸」。设备类型列 `gis_monitor_device.device_type` 是逗号分隔多值列，查询侧统一用 `find_in_set`（如 `GisMonitorDeviceMapper#selectDeviceCodesByDeviceType`）。

平台接入设备由 `2026-09-15-gis-water-quality-pull-acquisition.sql` 播种，`protocol_type = 'PMC'`、`access_config_id = 1762530000000000605`，共 49 行。

## Goals / Non-Goals

**Goals:**

- 注册 `ENTERPRISE_MONITOR` 并展示为「企业监测设备」。
- 把平台接入的 49 台设备从 `WATER_QUALITY` 迁到新类型，且迁移脚本可重复执行。
- 用静态契约测试同时守住「枚举 ↔ 全量脚本字典」「全量脚本 ↔ 增量脚本」「迁移语句判据与幂等」。

**Non-Goals:**

- 不改 `WATER_QUALITY` 的编码、标签与历史语义；不改设备类型字段结构、查询逻辑与 API 形态。
- 不改前端代码（下拉由字典驱动，自动生效）。
- 不改大屏「水质监测」面板的取数条件（用户明确本次只管后端）。

## Decisions

### 独立编码 `ENTERPRISE_MONITOR`，而非复用 `WATER_QUALITY`

复用会让「平台接入」这一来源口径永久丢失：设备列表、原始数据、统计分析都无法单独筛出企业设备。设备类型列本身支持逗号分隔多值，理论上可双挂 `WATER_QUALITY,ENTERPRISE_MONITOR`；但双挂会让列表「类型」列同时显示两个值，且掩盖了「这批设备不是自建水质仪」的事实，故选择完全替换。

### 迁移判据用 `protocol_type = 'PMC'` 而非设备编号清单

`PMC` 即「污染源在线监测平台」协议，该协议下的设备按来源定义就是企业接入设备。用编号清单（49 个 `device_id`）会在平台新增企业后漏迁移，且脚本体积与维护成本都更高。

### 幂等由 `device_type <> 'ENTERPRISE_MONITOR'` 保证

不用 `where device_type = 'WATER_QUALITY'`：语义上等价但更脆——一旦有人手工改过某台设备的类型，迁移就会静默漏掉它。用不等条件可以断言「第二次执行命中 0 行」这一可验证的幂等性质。

### 字典主键取 `1762520000000000109`

`1762520000000000<分组><序号>` 编号规则下，`09x-10x` 段是本字典 `gis_device_type` 的占用段（`091`-`100`，`dict_sort` 1-10），`101`-`108` 已被 `gis_device_protocol_type` 占用，`111`-`114` 是 `gis_device_health_status`。`109` 是设备类型组内下一个空位，脚本与库中均未被占用（已查 `sys_dict_data` / `sys_dict_type` / `script/sql/`）。

### 契约测试先剥行注释再断言

静态扫描必须先剥掉 `--` 行注释，否则注释里出现的字面量会让 `contains` / `doesNotContain` 假绿——此前实测踩过「注释掉的 `query.getXxx()` 仍算已消费，契约测试形同虚设」。

## Risks / Trade-offs

- [Risk] 只发代码不执行增量脚本 → 新类型下拉选不到、存量设备类型未迁移。缓解：全量脚本同步修改，且契约测试断言两个脚本都包含该字典行。
- [Risk] 大屏「水质监测」面板只剩 12 个自建河道点位，企业设备不再展示 → 已与用户确认本次不改该面板；如需恢复，改动点是 `monitorDeviceList({ deviceType: 'WATER_QUALITY' })` 的参数（该文件含禁改区 `flyToPoint`，需另行确认）。
- [Risk] 后续新增 PMC 类型设备时被默认挂成 `WATER_QUALITY` → 迁移脚本已执行完，新增设备由录入侧决定类型；本次不做运行时自动归类，避免隐式改写用户输入。
- [Risk] 预警判定链依赖设备类型 → 已核实不依赖（`loadCandidateDevices` 按水质指标最新数据取设备），风险不成立。

## Migration Plan

1. 发布后端枚举与测试变更。
2. 对存量数据库执行 `script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`。
3. 校验：字典行 `gis_device_type` / `ENTERPRISE_MONITOR` 唯一；`select count(*) from gis_monitor_device where protocol_type='PMC' and device_type='ENTERPRISE_MONITOR'` = 49；重复执行影响行数为 0。
4. 使字典缓存失效（Redis `sys_dict` 为 `hash` 且不过期），前端整页刷新后才能看到新下拉项。
5. 回滚：`update gis_monitor_device set device_type = 'WATER_QUALITY' where protocol_type = 'PMC'`；删除仅由该脚本新增且未被引用的字典行。

## Open Questions

无。编码、展示名称、迁移范围与影响面已逐项确认。

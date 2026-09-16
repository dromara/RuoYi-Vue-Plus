## Why

污染源在线监测平台（协议 `PMC`）批量接入的企业排口/排放口设备，此前统一挂 `WATER_QUALITY`（水质仪），与自建的全椒河道点位水质仪混在同一个设备类型里，无法按「来源口径」筛选与统计。

dev 库 `gis_monitor_device` 实测（`del_flag='0'`，共 68 台）：

| `device_type` | 台数 | 构成 |
|---|---|---|
| `WATER_QUALITY` | 61 | `protocol_type='PMC'`（平台拉取接入，`access_config_id=1762530000000000605`）**49 台** + `protocol_type='HTTP'` 自建河道点位 **12 台** |
| `GATE` / `PUMP_STATION` | 2 / 2 | — |
| `ELECTRIC_CABINET` / `MICRO_WATER_QUALITY` / `VIDEO` | 1 / 1 / 1 | — |

即：**同一个类型里混了两种完全不同的数据来源**（外部平台拉取 vs 自建站点上报）。平台接入是一条独立来源线——拉取采集、企业口径、外部编码体系（`341124…` / 统一社会信用代码），设备列表、原始数据、历史数据、统计分析等所有按设备类型筛选的入口都无法把这批设备单独拎出来。本次为该来源建立独立的类型边界。

## What Changes

**一、新增设备类型编码**

- `GisDeviceTypeEnum` 新增 `ENTERPRISE_MONITOR`（企业监测设备），与 `WATER_QUALITY` 保持独立。
- 同步 `GisMonitorDeviceBo#deviceType` 的枚举值 JavaDoc（并补齐此前遗漏的 `ELECTRIC_CABINET`）。
- `script/sql/gis.sql` 新增该字典行（`dict_code = 1762520000000000109`，`dict_sort = 11`）。

**二、存量设备类型迁移**

- 新增 `script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`：幂等写入字典行，并把 `gis_monitor_device` 中 `protocol_type = 'PMC'` 的设备从 `WATER_QUALITY` 改挂 `ENTERPRISE_MONITOR`。
- 迁移判据用协议而非设备编号清单；条件带 `device_type <> 'ENTERPRISE_MONITOR'`，重复执行命中 0 行。

**三、契约测试**

- 新增「`GisDeviceTypeEnum` 取值 → 全量脚本字典行」的反查校验，覆盖全部枚举取值（断言前剥行注释）。
- 新增企业监测设备类型的全量/增量脚本断言，以及迁移语句的判据与幂等断言。

## Capabilities

### New Capabilities

- `gis-device-type-catalog`: GIS 监测设备类型目录支持独立的企业监测设备类型，并支持按协议把存量平台接入设备迁移到该类型。

### Modified Capabilities

无。本仓库 `openspec/specs/` 基线目录不存在（只有 `changes/`），且本次仅新增一个枚举取值与字典行：既有类型（含 `WATER_QUALITY`）的编码、标签、校验与查询语义都不变。碰到的共享面（`GisDeviceTypeEnum`、`gis_device_type` 字典、`gis_monitor_device.device_type` 列）逐条写在下方 Impact。

## Impact

- 后端（`ruoyi-modules/ruoyi-gis`，包 `org.dromara.gis`）：
  - `enums/GisDeviceTypeEnum` 新增常量——`isValid` 是 `GisMonitorDeviceServiceImpl#validDeviceTypes` 的校验依据（逗号拆分逐项校验），故属于**编译期常量，改动需重启后端**。
  - `domain/bo/GisMonitorDeviceBo` 同步枚举值 JavaDoc。
  - `test/.../GisPhase3SqlPolicyTest` 新增 2 项契约测试。
- 数据库：
  - `sys_dict_data` 新增 1 行（`gis_device_type` / `ENTERPRISE_MONITOR`）。
  - `gis_monitor_device` 迁移 49 行（`device_type`：`WATER_QUALITY` → `ENTERPRISE_MONITOR`）。
  - 无表结构变更、无索引变更。
- 字典：新增 `gis_device_type` 取值。⚠️ Redis `sys_dict` 是 hash 且**永不过期**、按 dict_type 为字段按需加载，改完必须删该字段使缓存失效 + 前端整页刷新（pinia `useDictStore` 另有一层缓存）。
- 配置：无。
- 定时任务：无新增/修改。已核实水质预警引擎候选设备按「存在水质指标最新数据」选取（`GisWaterQualityWarningServiceImpl#loadCandidateDevices`），**不按 `device_type` 过滤**，故迁移不影响预警判定链。
- 前端（`nanda-gis-web`）：**无代码改动**。设备类型下拉统一由字典懒加载驱动（`_shared/options.ts#gisDeviceTypeOptions` ← `DictEnum.GIS_DEVICE_TYPE`），新增字典行即生效。
- 数据量：49 台设备、1 条字典行；迁移语句单次执行，无长事务（无关联大表）。

## 已知行为变化（有意为之）

`nanda-gis-web/src/views/gisControl/largeScreen/content/main/tables/index.tsx:412` 的大屏「水质监测」面板按 `deviceType: 'WATER_QUALITY'` 取数并调 `flyToPoint(rows, 'SZJC', 'deviceId')`。迁移后该面板与对应地图定位只剩 12 个自建河道点位，49 台企业设备不再出现。**已与用户确认本次不改该面板**（该文件含禁改区 `flyToPoint`，如需纳入须另行确认）。

## Why

污染源在线监测平台（协议 `PMC`）批量接入的 49 台企业排口/排放口设备，此前统一挂 `WATER_QUALITY`（水质仪），与自建的全椒河道点位水质仪混在同一个设备类型里。实测（dev 库 `gis_monitor_device`）该类型共 61 台，其中 49 台来自平台接入、12 台为自建河道点位，二者在设备列表、原始数据、统计分析等按设备类型筛选的入口上无法区分。平台接入是一条独立的数据来源（拉取采集、企业口径、外部编码体系），需要一个独立的类型边界承载后续的筛选与统计。

## What Changes

**一、新增设备类型编码**

- 新增 `ENTERPRISE_MONITOR`（企业监测设备），加入 `GisDeviceTypeEnum` 与 `gis_device_type` 字典，与 `WATER_QUALITY` 保持独立。
- 同步全量脚本 `script/sql/gis.sql` 与增量脚本 `script/sql/update/2026-09-16-gis-enterprise-monitor-device-type.sql`。

**二、存量设备类型迁移**

- 把 `gis_monitor_device` 中 `protocol_type = 'PMC'` 的设备从 `WATER_QUALITY` 改挂 `ENTERPRISE_MONITOR`。
- 迁移判据用协议而非设备编号清单；条件带 `device_type <> 'ENTERPRISE_MONITOR'`，重复执行命中 0 行。

**三、契约测试**

- 新增「设备类型枚举 → 全量脚本字典行」的反查校验，覆盖全部枚举取值。
- 新增企业监测设备类型的全量/增量脚本断言，以及迁移语句的判据与幂等断言（断言前剥行注释）。

## Capabilities

### New Capabilities

- `gis-device-type-catalog`: GIS 监测设备类型目录支持独立的企业监测设备类型，并支持按协议把存量平台接入设备迁移到该类型。

### Modified Capabilities

无。新增一个枚举取值与字典行，既有类型（含 `WATER_QUALITY`）的编码、标签、校验与查询语义都不变。

## Impact

- 后端（`ruoyi-modules/ruoyi-gis`，包 `org.dromara.gis`）：`GisDeviceTypeEnum` 新增常量；`GisMonitorDeviceBo#deviceType` 的枚举值 JavaDoc 同步（并补齐此前遗漏的 `ELECTRIC_CABINET`）。
- 数据库：`sys_dict_data` 新增一行（`dict_code = 1762520000000000109`，`dict_sort = 11`）；`gis_monitor_device` 迁移 49 行。
- 运行期影响面（已核实，不改代码）：
  - 水质预警引擎候选设备按「存在水质指标最新数据」选取（`GisWaterQualityWarningServiceImpl#loadCandidateDevices`），不按 `device_type` 过滤，预警判定链不受影响。
  - 设备列表、原始数据、历史数据的设备类型筛选是用户传入条件，选项来自字典，新增值自动可用。
  - 大屏「水质监测」面板按 `deviceType='WATER_QUALITY'` 取数（`largeScreen/content/main/tables/index.tsx`），本次**有意不改**：迁移后该面板只保留 12 个自建河道点位，企业设备不再出现在该面板与对应地图定位。该文件含禁改区 `flyToPoint`，如需纳入需另行确认。
- 前端（`nanda-gis-web`）：无代码改动。设备类型下拉统一由字典 `gis_device_type` 懒加载驱动（`_shared/options.ts` 的 `gisDeviceTypeOptions`），新增字典行即生效。

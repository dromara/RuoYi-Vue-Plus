## ADDED Requirements

### Requirement: 企业监测设备作为独立 GIS 设备类型

系统 SHALL 在 GIS 设备类型目录中提供编码 `ENTERPRISE_MONITOR`，展示名称为「企业监测设备」，并与 `WATER_QUALITY` 保持独立。

#### Scenario: 字典加载企业监测设备

- **WHEN** 客户端请求 `gis_device_type` 字典
- **THEN** 返回一条值为 `ENTERPRISE_MONITOR`、标签为「企业监测设备」的选项

#### Scenario: 设备校验接受企业监测设备

- **WHEN** 新增或编辑设备时 `deviceType` 为 `ENTERPRISE_MONITOR`（或逗号分隔集合包含该值）
- **THEN** 后端设备类型校验通过

#### Scenario: 枚举取值都在字典中有对应项

- **WHEN** 遍历 `GisDeviceTypeEnum` 的全部取值
- **THEN** 每个取值都在全量脚本 `script/sql/gis.sql` 的 `gis_device_type` 字典中有「标签 + 编码 + 字典类型」三元组完全对应的行

### Requirement: 平台接入设备迁移到企业监测设备类型

系统 SHALL 把 `gis_monitor_device` 中 `protocol_type = 'PMC'`（污染源在线监测平台接入）的设备设备类型迁移为 `ENTERPRISE_MONITOR`。

#### Scenario: 存量平台设备完成迁移

- **WHEN** 对包含平台接入设备的数据库执行增量脚本 `2026-09-16-gis-enterprise-monitor-device-type.sql`
- **THEN** 全部 `protocol_type = 'PMC'` 的设备的 `device_type` 为 `ENTERPRISE_MONITOR`

#### Scenario: 升级脚本幂等

- **WHEN** 对同一数据库重复执行该增量脚本
- **THEN** 字典中 `ENTERPRISE_MONITOR` 仍只有一条记录，且设备迁移语句命中 0 行

#### Scenario: 迁移按协议判定而非设备清单

- **WHEN** 平台后续新增企业设备（新的 `device_code`，仍为 `protocol_type = 'PMC'`）
- **THEN** 该增量脚本对其同样生效，无需维护设备编号清单

#### Scenario: 自建河道点位设备类型不受影响

- **WHEN** 设备类型为 `WATER_QUALITY` 且 `protocol_type = 'HTTP'` 的自建河道点位设备存在
- **THEN** 该设备的 `device_type` 保持 `WATER_QUALITY` 不变

#### Scenario: 水质预警判定链不受类型变更影响

- **WHEN** 企业监测设备迁移后，其水质指标存在最新数据
- **THEN** 该设备仍作为候选设备参与水质预警判定（候选设备按指标最新数据选取，不按设备类型过滤）

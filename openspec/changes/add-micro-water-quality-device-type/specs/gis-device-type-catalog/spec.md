## ADDED Requirements

### Requirement: 微水质仪作为独立 GIS 设备类型
系统 SHALL 在 GIS 设备类型目录中提供编码 `MICRO_WATER_QUALITY`，展示名称为“微水质仪”，并与 `WATER_QUALITY` 保持独立。

#### Scenario: 字典加载微水质仪
- **WHEN** 客户端请求 `gis_device_type` 字典
- **THEN** 返回一条值为 `MICRO_WATER_QUALITY`、标签为“微水质仪”的启用选项

#### Scenario: 设备校验接受微水质仪
- **WHEN** 新增或编辑设备时 `deviceType` 为 `MICRO_WATER_QUALITY`（或逗号分隔集合包含该值）
- **THEN** 后端设备类型校验通过

#### Scenario: 普通水质仪保持兼容
- **WHEN** 设备类型为 `WATER_QUALITY`
- **THEN** 后端仍按现有规则接受该值，且其字典标签仍为“水质仪”

#### Scenario: 升级脚本幂等
- **WHEN** 对同一数据库重复执行微水质仪设备类型升级 SQL
- **THEN** `gis_device_type` 字典中仅保留一条 `MICRO_WATER_QUALITY` 记录

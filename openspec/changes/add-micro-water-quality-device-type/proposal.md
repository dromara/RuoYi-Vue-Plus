## Why

系统目前支持普通水质仪，但无法在设备档案和筛选中准确区分微水质仪。新增独立类型可为后续微水质仪的指标映射、协议接入和运维统计保留清晰的数据边界，同时不影响已有水质仪数据。

## What Changes

- 新增设备类型编码 `MICRO_WATER_QUALITY`，展示名称为“微水质仪”。
- 将该编码加入 GIS 设备类型枚举，使设备新增、编辑和导入校验可接受该类型。
- 将该类型加入全量 GIS 初始化字典和已有环境升级 SQL，升级脚本保持幂等。
- 补充枚举契约、设备服务校验和 SQL 字典断言测试。
- 不改变现有 `WATER_QUALITY` 的编码、名称、历史数据或既有指标/协议行为。

## Capabilities

### New Capabilities

- `gis-device-type-catalog`: GIS 监测设备类型目录支持独立的微水质仪类型。

### Modified Capabilities

无。现有设备类型校验行为仅扩展合法值，不改变已有类型要求。

## Impact

- 后端：`GisDeviceTypeEnum`、设备类型相关 JavaDoc 和测试。
- 数据库脚本：`script/sql/gis.sql` 及 `script/sql/update/` 下新增升级脚本。
- 运行时：设备类型字典下拉、设备新增/编辑/导入校验可使用“微水质仪”。

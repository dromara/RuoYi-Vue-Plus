## Context

GIS 设备类型由后端 `GisDeviceTypeEnum` 校验，并由 `script/sql/gis.sql` 中的 `gis_device_type` 字典提供运行时选项。现有 `WATER_QUALITY` 表示普通水质仪；设备类型字段支持逗号分隔的多个枚举值，因此新增值会自然复用现有查询和校验链路。

## Goals / Non-Goals

**Goals:**

- 注册 `MICRO_WATER_QUALITY` 并展示为“微水质仪”。
- 同步全量字典和增量升级脚本，确保新部署与存量环境一致。
- 用现有枚举契约和设备服务测试验证合法性及历史类型兼容性。

**Non-Goals:**

- 不修改 `WATER_QUALITY` 的语义或历史数据。
- 不新增微水质仪专属指标、协议适配、控制指令或前端页面。
- 不调整设备类型字段结构、查询逻辑或 API 形态。

## Decisions

### 独立编码

采用 `MICRO_WATER_QUALITY`，与 `WATER_QUALITY` 并存。复用 `WATER_QUALITY` 会丢失设备分类边界，新增展示别名也无法支持后续指标和协议差异化。

### 双路径字典同步

在全量 `script/sql/gis.sql` 增加初始化行，并新增日期命名的升级 SQL。升级 SQL 使用 `INSERT ... SELECT ... WHERE NOT EXISTS`，按字典类型和字典值判重，保证重复执行不会产生重复选项。

### 保持现有运行链路

仅扩展枚举合法值；设备服务的逗号分隔校验、列表筛选和字典加载继续使用现有实现，避免引入分支复制。

## Risks / Trade-offs

- [Risk] 不同环境只执行了代码发布而未执行升级 SQL，导致下拉项缺失 → 在发布说明和升级测试中明确脚本依赖，并保留全量 SQL 变更。
- [Risk] 新编码被误用于需要普通水质仪指标的配置 → 保持两种类型显式分离，由后续指标配置按实际设备类型建立映射。
- [Risk] 字典主键与现有数据冲突 → 使用当前 GIS 字典主键号段中未占用的 ID，并在升级 SQL 中做存在性判断。

## Migration Plan

1. 发布后端枚举与测试变更。
2. 对存量数据库执行 `script/sql/update/2026-08-19-gis-micro-water-quality-device-type.sql`。
3. 校验 `sys_dict_data(dict_type='gis_device_type', dict_value='MICRO_WATER_QUALITY')` 存在且状态正常。
4. 回滚时删除仅由该升级脚本新增且未被业务引用的字典行；代码回滚前先停止创建该类型的新设备。

## Open Questions

无。编码、展示名称、兼容范围和迁移方式已确认。

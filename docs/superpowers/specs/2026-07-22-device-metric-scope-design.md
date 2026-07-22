# Device Metric Scope Design

## Goal

设备指标配置只按设备品牌和设备型号定义指标；监测设备支持多设备类型，并可选择一个默认接入配置自动带出协议类型。

## Confirmed Decisions

- 物理删除 `gis_device_metric_config.device_type`、`device_id`、`access_config_id`。
- 指标配置新增和编辑时，`deviceBrand`、`deviceModel`、`metricCode`、`metricName` 必填。
- 指标匹配只根据监测设备的 `deviceBrand` 和 `deviceModel` 匹配，再按 `metricCode` 或 `sourceField` 写入数据。
- 指标配置唯一性按 `device_brand + device_model + metric_code` 控制。
- 接入配置继续用于采集入口、协议、采集任务和原始数据归因，不再用于指标配置作用域。
- 监测设备增加单个默认 `accessConfigId`，选择接入配置后自动带出 `protocolType`。
- 监测设备 `deviceType` 以逗号分隔字符串保存多个字典值，前端用多选下拉编辑和展示。
- 监测设备 `deviceBrand`、`deviceModel` 必填。

## Architecture

后端保持现有 RuoYi Plus CRUD 分层。指标配置实体、BO、VO、Mapper、Service 删除设备类型、设备和接入配置字段，所有查询、唯一性校验和运行时匹配收敛到品牌型号。监测设备实体、BO、VO 增加 `accessConfigId` 和接入配置对象展示字段，服务层补齐接入配置关系，并校验品牌型号必填。

前端保持 `nanda-gis-web` 的 GIS native form 和 VXE Grid 结构。指标配置页面删除监测设备、设备类型和接入配置字段；监测设备页面把设备类型改成多选下拉，品牌型号设为必填，并增加接入配置选择及协议自动带出。

## Data Flow

HTTP 通用 JSON 上传仍解析接入配置 ID 并写入原始数据。上传写指标时，先根据设备编号找到监测设备，再通过设备品牌和型号取启用指标配置，最后按来源字段写入最新值和历史值。

手工写入监测数据时，如果未传 `metricConfigId`，按当前设备的品牌、型号和指标编码查启用指标配置。

设备编辑时选择默认接入配置，前端从选中的接入配置记录读取协议类型写入 `protocolType`。后端保存 `accessConfigId` 与 `protocolType`，列表和详情补齐接入配置名称。

## Error Handling

指标配置保存时缺少品牌、型号、指标编码或指标名称，抛出业务异常。品牌型号下同一指标编码重复，抛出业务异常。

监测设备保存时缺少品牌或型号，抛出业务异常。设备类型可多选，但所有非空类型值必须是合法设备类型字典枚举。

## Testing

前端更新现有 schema 测试，覆盖指标配置删除作用域字段、品牌型号必填、监测设备类型多选、品牌型号必填、接入配置选择和协议自动带出。

后端新增或更新聚焦测试，覆盖指标配置 Mapper/Service 的品牌型号匹配契约；最小验证运行 `ruoyi-gis` 模块测试或可编译构建。

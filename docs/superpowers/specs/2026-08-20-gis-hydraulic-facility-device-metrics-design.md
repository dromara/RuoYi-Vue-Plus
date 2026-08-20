# 水利设施关联设备与批量最新指标接口设计

## 背景与目标

水利设施详情当前只返回设施基础信息和河道对象，业务端还需要一次取得关联的泵站设备、电柜设备和视频设备。监控页面也需要在一次请求中按多个设备 ID 或设备编号取得最新指标，并继续支持分钟值、小时值和日均值。

本次只增加查询能力，不改变设备绑定写入、监测数据写入、latest 快照维护和历史数据聚合规则。

## 接口契约

### 水利设施聚合详情

路径：`GET /gis/hydraulicFacility/{facilityId}/detail`

权限：`gis:hydraulicFacility:query`

返回对象 `GisHydraulicFacilityDetailVo`：

- `facility`：`GisHydraulicFacilityVo`，设施基础信息及既有河道对象；
- `pumps`：`List<GisHydraulicFacilityDeviceVo>`，设备类型包含 `PUMP_STATION` 的启用设备及其当前指标；
- `electricCabinets`：`List<GisHydraulicFacilityDeviceVo>`，设备类型包含 `ELECTRIC_CABINET` 的启用设备及其当前指标；
- `videos`：`List<GisHydraulicFacilityDeviceVo>`，设备类型包含 `VIDEO` 的启用设备及其当前指标。

关联设备来源为 `gis_device_bind`：`target_type=HYDRAULIC_FACILITY`、`target_id=facilityId`、`bind_status=0`。同一设备只保留一次，按设备 ID 升序返回。设备类型字段支持逗号分隔，分类判断按单个类型值匹配。每个包装对象包含 `device` 和 `metrics`，指标固定复用设备 latest 的 `MINUTE` 口径；没有指标数据时 `metrics` 为空列表。视频通道不在本聚合接口中展开，继续使用现有视频通道接口。

设施不存在时返回既有业务异常；设施存在但没有关联设备时返回空数组。

### 多设备最新指标

路径：`GET /gis/monitor-data/devices/latest`

权限：`gis:monitorData:latest`

请求参数：

- `deviceIds`：可选的设备 ID 集合，支持重复 query 参数或逗号分隔值；
- `deviceCodes`：可选的设备编号集合，支持重复 query 参数或逗号分隔值；
- `metricCode`：可选指标编码，沿用单设备 latest 的过滤语义；
- `type`：可选时间粒度，支持 `MINUTE`、`HOUR`、`DAY`，为空或未知值按 `MINUTE` 处理。

`deviceIds` 和 `deviceCodes` 至少提供一个。ID 与编号解析后取并集并按设备 ID 去重；不存在的编号或 ID 忽略。所有输入均无法匹配设备时返回明确业务异常。

返回 `List<GisMonitorDeviceLatestGroupVo>`，每项包含：

- `deviceId`；
- `deviceCode`；
- `device`：完整 `GisMonitorDeviceVo`；
- `metrics`：该设备的 `List<GisMonitorDataLatestVo>`。

结果按请求中首次出现的设备顺序返回；只通过编号命中的设备按设备表主键升序补充到结果尾部。`metrics` 完全复用 `queryDeviceLatest(deviceId, metricCode, type)` 的口径，包括启用指标空值占位、分钟原始值、最近小时平均值和最近日期平均值。

## 架构与数据流

水利设施详情新增轻量查询组装服务，职责仅为：查询设施、查询启用设备绑定、批量补全设备对象、按设备类型分组。现有水利设施 CRUD Service、设备绑定写入 Service 不改变职责。

批量最新指标在现有 latest 查询服务上增加批量入口：先批量解析设备 ID/编号并加载设备对象，再逐设备调用既有单设备查询逻辑，组装分组返回。这样继续复用现有指标配置匹配、latest 快照读取和 Java 聚合实现，避免复制时间粒度逻辑或新增手写聚合 SQL。

所有设备查询继续通过现有 GIS 数据权限 Mapper；被权限过滤的设备视为未匹配设备，不泄露其存在性。响应中的设备和指标对象保持现有字段定义。

## 错误与边界

- `facilityId`、设备 ID 参数中的非法空值由参数校验或统一异常处理返回；
- 批量指标未提供 ID 和编号时返回“设备查询条件不能为空”；
- 设备 ID/编号部分匹配时返回已匹配设备，其余忽略；全部不匹配时返回“设备不存在”；
- 单个设备没有监测数据时仍返回设备分组，指标列表按既有启用指标配置返回空值占位；
- 设施详情的三个设备数组始终非空，未关联时返回空数组而不是 `null`。

## 测试策略

新增或更新以下聚焦测试：

1. 水利设施详情 Controller 路由、权限和参数契约；
2. 设施详情只读取启用绑定，并正确将逗号分隔设备类型分到泵站、电柜、视频数组；
3. 批量指标 Controller 路由、权限和参数契约；
4. 设备 ID/编号合并去重、请求顺序、未知设备忽略和全空匹配异常；
5. `MINUTE/HOUR/DAY` 与 `metricCode` 透传到单设备查询，单设备无数据仍保留分组；
6. `git diff --check` 和 ruoyi-gis 模块目标测试、编译验证。

## 非目标

- 不修改 `gis_device_bind` 的表结构和维护语义；
- 不恢复或新增监测设备安装位置字段；
- 不新增视频通道聚合字段、视频播放逻辑或权限码；
- 不改变既有 `/gis/monitor-data/device/{deviceId}/latest` 和 `/history` 的响应契约。

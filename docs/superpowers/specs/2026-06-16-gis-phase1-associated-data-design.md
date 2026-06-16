# GIS 一期第 2 步关联数据设计

## 背景

GIS 一期第 1 步已完成企业、河道、管网三类基础主数据后端闭环。第 2 步在此基础上补齐与主数据直接关联的排口、应急池、河道水利设施、排水节点四类数据，继续采用后台数据管理优先的方案，不引入地图交互、设备绑定、导入导出和变更日志闭环。

## 范围

本步新增四个 `gis_` 业务表和对应后端 CRUD：

- `gis_outfall`：统一排口，支持企业和河道关联。
- `gis_emergency_pool`：应急池，支持企业池和公共池。
- `gis_hydraulic_facility`：河道水利设施，支持河道关联。
- `gis_pipeline_node`：排水节点/检查井，支持管网关联。

所有资源提供分页查询、列表查询、详情、新增、修改、状态修改、逻辑删除。字段口径沿用第 1 步现有实现：使用 `dept_id`、`region_name`、`contact_person`、`*_json` 等项目内已落地命名，不再混用需求草案里的 `region_id`、`contact_name`、`*_geojson`。

## 数据与枚举

四类表均继承项目基础审计字段：`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`。所有非金额小数字段使用 SQL `double` 和 Java `Double`，日期时间遵循 `LocalDate` / `LocalDateTime` 规则。

新增枚举：

- `GisOutfallTypeEnum`：雨水、污水、合流、应急。
- `GisOutfallDischargeTypeEnum`：连续、间歇、应急。
- `GisEmergencyPoolOwnerTypeEnum`：企业、公共。
- `GisEmergencyPoolAvailableStatusEnum`：可用、已满、维修中、禁用。
- `GisHydraulicFacilityTypeEnum`：闸门、泵站、其他。
- `GisPipelineNodeTypeEnum`：检查井、雨水井、污水井、其他。

## 校验规则

新增和修改时执行以下校验：

- 编号、名称不能为空，编号在本表唯一。
- `status` 统一使用 `GisCommonStatusEnum`。
- 经度和纬度必须同时填写。
- 类型字段必须匹配对应枚举。
- 容量、液位、管径、高程、数量等数值字段不得为负。
- 企业应急池必须填写 `enterprise_id`，公共应急池允许为空。

## 删除保护

第 2 步同步强化第 1 步主数据删除保护：

- 企业存在排口、应急池或归档资料时禁止删除。
- 河道存在排口或水利设施时禁止删除。
- 管网存在排水节点时禁止删除。

第 1 步的预留 `GisEnterpriseOutfallMapper` 收敛为真实 `GisOutfallMapper`，避免后续同时维护“企业排口 Mapper”和“统一排口 Mapper”两套概念。

## 验证

本步至少验证：

- 目标服务测试覆盖唯一性、枚举、坐标、非负数、企业应急池归属、主数据删除保护。
- `script/sql/gis.sql` 不出现 `decimal`。
- GIS 模块主代码 `clean compile` 通过。

若 Maven 指定测试受已有后续阶段测试源码影响，应记录具体失败原因，不用把后续阶段模块纳入本步范围。

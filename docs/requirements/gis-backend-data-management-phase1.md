# 排水管网智慧 GIS 管理系统一期需求拆解

## 一期定位

一期采用“后台数据管理优先”方案，目标是先建设 GIS 业务数据底座，让排水管网相关核心要素能够被规范录入、维护、查询、导入导出、权限隔离和审计追踪。

一期不追求完整地图交互、大屏监管、物联直连和远程控制闭环，但需要为后续 GIS 展示、实时监测、预警分析、拓扑关系和看板建设预留清晰的数据结构与接口边界。

## 一期目标

1. 建立企业、排口、应急池、河道、河道水利设施、管网、排水节点、监测设备、设备绑定等核心业务数据模型。
2. 提供统一后台管理能力，支持核心要素的新增、编辑、详情、查询、启用、禁用、逻辑删除。
3. 提供标准化 Excel 导入导出能力，支持模板下载、数据校验、错误反馈、导入日志和导出日志。
4. 建立基础权限隔离规则，保证企业用户、园区管理员、超级管理员看到的数据范围不同。
5. 建立变更日志和操作审计基础，保证关键业务数据变更可追溯。
6. 为后续 GIS 地图展示预留坐标、图层分类、状态、关联关系等字段。

## 一期范围

### 包含范围

- 企业基础信息管理
- 企业排口信息管理
- 企业应急池信息管理
- 河道基础信息管理
- 河道水利设施管理，例如闸门、泵站
- 管网信息管理
- 排水节点/检查井管理
- 监测设备管理
- 设备与业务点位绑定管理
- 全要素基础查询与高级筛选
- Excel 模板下载、导入校验、导入、导出
- 业务状态管理：启用、禁用、已删除
- 业务变更日志
- 导入导出日志
- 基础数据权限控制

### 暂缓范围

- 完整 GIS 地图交互
- 图层样式后台配置
- 用户移动端标注
- 实时监测看板
- 多协议硬件直连
- 视频监控 GB/T28181 接入
- 远程闸门、泵站、应急池闸口控制
- 自动联动控制规则
- 企业专属文件夹归档
- 高级拓扑图展示
- 数据质量巡检报告
- 多渠道告警推送

## 角色与数据权限

### 超级管理员

- 可访问所有 GIS 后台数据。
- 可新增、编辑、禁用、删除、导入、导出所有业务要素。
- 可查看所有操作日志、导入日志、变更日志。

### 园区管理员

- 仅可访问所属园区范围内的数据。
- 可维护所属园区内企业、排口、应急池、河道、管网、节点、设备等数据。
- 不可访问其他园区数据。

### 企业用户

- 仅可访问本企业相关数据。
- 一期建议默认只允许查看本企业企业信息、排口、应急池、设备绑定和相关导出。
- 是否允许企业用户编辑本企业资料，需要单独配置权限，不作为默认行为。

### 普通巡查用户

- 一期不开放后台数据管理能力。
- 后续移动标注模块再定义巡查用户的数据权限。

## 核心数据模型

所有 GIS 业务表使用 `gis_` 前缀。所有表和字段需要添加中文注释。具有枚举性质的字段需要配套枚举类，枚举类命名以 `Enum` 结尾。

### `gis_enterprise` 企业/排水户

用于维护企业基础信息，是排口、应急池、设备、监测数据权限隔离的核心归属对象。

关键字段：

- `id`：主键
- `enterprise_code`：企业编号
- `enterprise_name`：企业名称
- `credit_code`：统一社会信用代码
- `industry_type`：所属行业
- `region_id`：所属区域/园区 ID
- `address`：企业地址
- `legal_person`：法定代表人
- `contact_name`：联系人
- `contact_phone`：联系电话
- `email`：邮箱
- `drainage_permit_no`：排水许可编号
- `drainage_permit_start_date`：排水许可开始日期
- `drainage_permit_end_date`：排水许可结束日期
- `boundary_geojson`：企业边界 GeoJSON
- `longitude`：中心点经度
- `latitude`：中心点纬度
- `business_scope`：经营范围
- `operation_unit`：运维单位
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 企业 1:N 排口
- 企业 1:N 应急池
- 企业 1:N 监测设备或设备绑定点位

### `gis_outfall` 排口

用于统一管理企业排口、河道排口、雨水排口、污水排口、合流排口、应急排口等排放口数据。一期不单独拆 `gis_river_outfall`，通过字段区分排口类型和归属关系，降低早期模型复杂度。

关键字段：

- `id`：主键
- `outfall_code`：排口编号
- `outfall_name`：排口名称
- `enterprise_id`：所属企业 ID，可为空
- `river_id`：接入河道 ID，可为空
- `region_id`：所属区域/园区 ID
- `outfall_type`：排口类型，雨水、污水、合流、应急
- `discharge_type`：排放类型
- `discharge_destination`：排放去向
- `stake_no`：河道桩号
- `pipe_diameter`：管径
- `pipe_bottom_elevation`：管底高程
- `design_discharge`：设计排放量
- `permitted_discharge`：许可排放量
- `longitude`：经度
- `latitude`：纬度
- `operation_unit`：运维单位
- `contact_name`：联系人
- `contact_phone`：联系电话
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 排口 N:1 企业
- 排口 N:1 河道
- 排口可绑定多个监测设备
- 排口后续可参与拓扑上下游关系

### `gis_emergency_pool` 应急池

用于维护企业应急池和公共应急池。一期通过 `pool_owner_type` 区分企业应急池、公共应急池。

关键字段：

- `id`：主键
- `pool_code`：应急池编号
- `pool_name`：应急池名称
- `pool_owner_type`：应急池归属类型，企业、公共
- `enterprise_id`：所属企业 ID，公共应急池可为空
- `region_id`：所属区域/园区 ID
- `address`：位置描述
- `longitude`：经度
- `latitude`：纬度
- `total_capacity`：总容量
- `available_capacity`：可用容量
- `current_level`：当前液位
- `available_status`：可用状态，可用、已满、维修中、禁用
- `operation_unit`：运维单位
- `contact_name`：联系人
- `contact_phone`：联系电话
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 企业 1:N 企业应急池
- 园区/区域 1:N 公共应急池
- 应急池可绑定液位计等监测设备

### `gis_river` 河道

用于维护河道基础信息。河道是排口排放去向、拓扑下游关系、看板区域筛选和河道水利设施归属的关键对象，一期必须纳入核心数据模型。

关键字段：

- `id`：主键
- `river_code`：河道编号
- `river_name`：河道名称
- `region_id`：所属区域/园区 ID
- `river_level`：河道等级
- `start_location`：起点描述
- `end_location`：终点描述
- `length`：河道长度
- `centerline_geojson`：河道中心线 GeoJSON
- `basin_area`：流域面积
- `management_unit`：管理单位
- `contact_name`：联系人
- `contact_phone`：联系电话
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 河道 1:N 排口
- 河道 1:N 河道水利设施
- 河道后续参与拓扑下游关系、看板区域筛选和热力分析

### `gis_hydraulic_facility` 河道水利设施

用于维护闸门、泵站等河道相关水利设施。一期只做基础数据管理和设备绑定，远程控制放到二期。

关键字段：

- `id`：主键
- `facility_code`：设施编号
- `facility_name`：设施名称
- `facility_type`：设施类型，闸门、泵站、其他
- `river_id`：所属河道 ID
- `region_id`：所属区域/园区 ID
- `stake_no`：河道桩号
- `address`：位置描述
- `longitude`：经度
- `latitude`：纬度
- `operation_unit`：运维单位
- `contact_name`：联系人
- `contact_phone`：联系电话
- `control_supported`：是否支持远程控制
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 水利设施 N:1 河道
- 水利设施可绑定监测设备或控制设备

### `gis_pipeline` 管网

用于维护雨水、污水、合流、小区等管网主数据。

关键字段：

- `id`：主键
- `pipeline_code`：管网编号
- `pipeline_name`：管网名称
- `pipeline_type`：管网类型，雨水、污水、合流、小区
- `region_id`：所属区域/园区 ID
- `start_node_id`：起点节点 ID
- `end_node_id`：终点节点 ID
- `total_length`：总长度
- `pipe_diameter`：管径
- `pipe_material`：管材
- `buried_depth`：埋设深度
- `flow_direction`：流向描述
- `line_geojson`：管线 GeoJSON
- `construction_date`：建设时间
- `acceptance_date`：竣工验收时间
- `operation_unit`：运维单位
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 管网 1:N 排水节点
- 管网后续参与拓扑关系

### `gis_pipeline_node` 排水节点/检查井

用于维护检查井、节点等管网节点数据。

关键字段：

- `id`：主键
- `node_code`：节点编号
- `node_name`：节点名称
- `node_type`：节点类型，检查井、雨水井、污水井、其他
- `pipeline_id`：所属管网 ID
- `region_id`：所属区域/园区 ID
- `longitude`：经度
- `latitude`：纬度
- `well_depth`：井深
- `pipe_diameter`：管径
- `chamber_size`：井室尺寸
- `bottom_elevation`：井底高程
- `ground_elevation`：地面高程
- `inlet_count`：接入管数量
- `outlet_count`：接出管数量
- `operation_unit`：运维单位
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 节点 N:1 管网
- 节点可绑定液位、流量、水质等监测设备
- 节点后续参与上下游拓扑关系

### `gis_monitor_device` 监测设备

用于维护各类监测设备主数据。一期先做设备档案、状态和绑定，设备协议对接放到后续阶段。

关键字段：

- `id`：主键
- `device_code`：设备编号
- `device_name`：设备名称
- `device_type`：设备类型，流量仪、水质仪、液位计、雨量计、视频、泵站设备、闸门设备、其他
- `device_brand`：设备品牌
- `device_model`：设备型号
- `protocol_type`：协议类型，HTTP、MQTT、Modbus、WebSocket、GB28181、其他
- `region_id`：所属区域/园区 ID
- `install_location`：安装位置
- `longitude`：经度
- `latitude`：纬度
- `install_date`：安装时间
- `operation_unit`：运维单位
- `health_status`：健康状态，在线、离线、异常、故障
- `last_collect_time`：最新采集时间
- `status`：状态，启用、禁用、已删除
- `remark`：备注

核心关系：

- 设备通过 `gis_device_bind` 绑定业务点位
- 设备后续产生最新数据和历史数据

### `gis_device_bind` 设备点位绑定关系

用于维护设备与业务点位之间的绑定关系。业务点位类型通过 `target_type` 区分。

关键字段：

- `id`：主键
- `device_id`：设备 ID
- `target_type`：绑定对象类型，企业、排口、应急池、河道、水利设施、管网、排水节点、实测点
- `target_id`：绑定对象 ID
- `bind_status`：绑定状态，启用、解除
- `bind_time`：绑定时间
- `unbind_time`：解绑时间
- `remark`：备注

绑定规则：

- 一个设备可以按业务需要绑定一个或多个点位，但同一设备和同一目标对象不可重复绑定。
- 同一业务点位可绑定多个不同类型设备。
- 同一业务点位绑定多个同类型设备时，需要通过业务规则确认是否允许。一期默认允许，但列表中必须清晰展示。

### `gis_attachment` 通用附件

用于保存企业、排口、应急池、河道、管网、节点、设备等对象的附件引用。

关键字段：

- `id`：主键
- `biz_type`：业务对象类型
- `biz_id`：业务对象 ID
- `file_name`：文件名称
- `file_url`：文件地址
- `file_size`：文件大小
- `file_type`：文件类型
- `upload_user_id`：上传人 ID
- `upload_time`：上传时间
- `status`：状态
- `remark`：备注

一期只做通用附件引用，不做企业专属文件夹归档。

### `gis_import_log` 导入日志

用于记录 Excel 导入过程和结果。

关键字段：

- `id`：主键
- `import_type`：导入类型
- `file_name`：文件名称
- `total_count`：总条数
- `success_count`：成功条数
- `fail_count`：失败条数
- `error_file_url`：错误清单文件地址
- `import_user_id`：导入人 ID
- `import_time`：导入时间
- `result_status`：导入结果状态
- `remark`：备注

### `gis_export_log` 导出日志

用于记录导出操作。

关键字段：

- `id`：主键
- `export_type`：导出类型
- `export_condition`：导出条件
- `export_count`：导出条数
- `file_url`：导出文件地址
- `export_user_id`：导出人 ID
- `export_time`：导出时间
- `result_status`：导出结果状态
- `remark`：备注

### `gis_change_log` 业务变更日志

用于记录核心业务数据变更。

关键字段：

- `id`：主键
- `biz_type`：业务对象类型
- `biz_id`：业务对象 ID
- `operation_type`：操作类型，新增、编辑、删除、禁用、启用、导入、导出
- `before_content`：变更前内容
- `after_content`：变更后内容
- `operation_user_id`：操作人 ID
- `operation_time`：操作时间
- `operation_ip`：操作 IP
- `remark`：备注

## 后续预留模型

以下模型不作为一期核心开发范围，但一期表设计和接口设计需要避免阻碍后续扩展。

- `gis_monitor_data_latest`：最新监测数据
- `gis_monitor_data_history`：历史监测数据
- `gis_warning_record`：预警记录
- `gis_warning_rule`：预警规则
- `gis_topology_edge`：拓扑边关系
- `gis_map_layer_config`：地图图层配置
- `gis_marker`：用户标注点
- `gis_disposal_record`：处置记录

## 后台页面清单

### 企业管理

功能：

- 企业分页查询
- 企业详情
- 新增企业
- 编辑企业
- 启用/禁用企业
- 逻辑删除企业
- Excel 导入
- Excel 导出
- 查看企业关联排口
- 查看企业关联应急池
- 查看变更日志

### 排口管理

功能：

- 排口分页查询
- 按企业、河道、区域、排口类型、状态筛选
- 排口详情
- 新增排口
- 编辑排口
- 启用/禁用排口
- 逻辑删除排口
- Excel 导入
- Excel 导出
- 查看绑定设备
- 查看变更日志

### 应急池管理

功能：

- 应急池分页查询
- 按企业、区域、归属类型、可用状态、状态筛选
- 应急池详情
- 新增应急池
- 编辑应急池
- 启用/禁用应急池
- 逻辑删除应急池
- Excel 导入
- Excel 导出
- 查看绑定设备
- 查看变更日志

### 河道管理

功能：

- 河道分页查询
- 按区域、河道等级、状态筛选
- 河道详情
- 新增河道
- 编辑河道
- 启用/禁用河道
- 逻辑删除河道
- Excel 导入
- Excel 导出
- 查看关联排口
- 查看关联水利设施
- 查看变更日志

### 河道水利设施管理

功能：

- 水利设施分页查询
- 按河道、区域、设施类型、状态筛选
- 水利设施详情
- 新增水利设施
- 编辑水利设施
- 启用/禁用水利设施
- 逻辑删除水利设施
- Excel 导入
- Excel 导出
- 查看绑定设备
- 查看变更日志

### 管网管理

功能：

- 管网分页查询
- 按区域、管网类型、状态筛选
- 管网详情
- 新增管网
- 编辑管网
- 启用/禁用管网
- 逻辑删除管网
- Excel 导入
- Excel 导出
- 查看管网节点
- 查看变更日志

### 排水节点管理

功能：

- 节点分页查询
- 按管网、区域、节点类型、状态筛选
- 节点详情
- 新增节点
- 编辑节点
- 启用/禁用节点
- 逻辑删除节点
- Excel 导入
- Excel 导出
- 查看绑定设备
- 查看变更日志

### 监测设备管理

功能：

- 设备分页查询
- 按设备类型、协议类型、区域、健康状态、状态筛选
- 设备详情
- 新增设备
- 编辑设备
- 启用/禁用设备
- 逻辑删除设备
- Excel 导入
- Excel 导出
- 查看绑定点位
- 查看变更日志

### 设备绑定管理

功能：

- 绑定关系列表
- 按设备、绑定对象类型、绑定对象、区域、绑定状态筛选
- 新增绑定
- 解除绑定
- 批量解除绑定
- 查看设备绑定点位
- 查看点位绑定设备
- 导入绑定关系
- 导出绑定关系

### 导入导出日志

功能：

- 查看导入日志
- 下载导入错误清单
- 查看导出日志
- 下载导出文件
- 按操作人、时间、业务类型、结果状态筛选

### 业务变更日志

功能：

- 查看核心业务变更日志
- 按业务类型、业务对象、操作类型、操作人、操作时间筛选
- 查看变更前后内容
- 导出日志

## 接口清单

接口路径保持 REST 风格，具体前缀可按现有 RuoYi-Plus 后端约定实现。

### 通用资源接口

以下资源均提供统一接口：

- `enterprise`
- `outfall`
- `emergency-pool`
- `river`
- `hydraulic-facility`
- `pipeline`
- `pipeline-node`
- `monitor-device`

接口：

- `GET /gis/{resource}/list`：分页查询
- `GET /gis/{resource}/{id}`：详情
- `POST /gis/{resource}`：新增
- `PUT /gis/{resource}`：编辑
- `DELETE /gis/{resource}/{ids}`：逻辑删除
- `PUT /gis/{resource}/status`：状态变更
- `GET /gis/{resource}/template`：下载导入模板
- `POST /gis/{resource}/import`：导入
- `POST /gis/{resource}/export`：导出
- `GET /gis/{resource}/{id}/change-log`：查看变更日志

### 关联查询接口

- `GET /gis/enterprise/{id}/outfalls`：查询企业排口
- `GET /gis/enterprise/{id}/emergency-pools`：查询企业应急池
- `GET /gis/river/{id}/outfalls`：查询河道排口
- `GET /gis/river/{id}/hydraulic-facilities`：查询河道水利设施
- `GET /gis/pipeline/{id}/nodes`：查询管网节点
- `GET /gis/target/{targetType}/{targetId}/devices`：查询业务点位绑定设备

### 设备绑定接口

- `GET /gis/device-bind/list`：绑定关系列表
- `GET /gis/device-bind/{id}`：绑定详情
- `POST /gis/device-bind`：新增绑定
- `DELETE /gis/device-bind/{ids}`：解除绑定
- `GET /gis/device-bind/by-device/{deviceId}`：按设备查询绑定点位
- `GET /gis/device-bind/by-target`：按业务点位查询绑定设备
- `GET /gis/device-bind/template`：下载绑定关系导入模板
- `POST /gis/device-bind/import`：导入绑定关系
- `POST /gis/device-bind/export`：导出绑定关系

### 日志接口

- `GET /gis/import-log/list`：导入日志列表
- `GET /gis/export-log/list`：导出日志列表
- `GET /gis/change-log/list`：业务变更日志列表
- `GET /gis/change-log/{id}`：业务变更日志详情

## 导入导出规则

### 模板要求

每类核心要素提供独立 Excel 模板。模板中需要包含：

- 字段中文名
- 字段编码
- 数据类型
- 是否必填
- 枚举值说明
- 示例值
- 填写说明

### 导入流程

1. 下载模板。
2. 填写数据。
3. 上传 Excel。
4. 系统校验全部数据。
5. 返回校验结果。
6. 用户确认导入。
7. 系统写入数据库。
8. 记录导入日志。

### 导入校验

必须校验：

- 必填字段不可为空。
- 编号类字段不可重复。
- 枚举字段必须属于系统枚举值。
- 日期字段必须合法。
- 数值字段必须在合法范围内。
- 经纬度必须符合坐标格式。
- 企业、河道、管网等关联对象必须存在。
- 无权限的数据不允许导入。

### 错误反馈

导入失败时需要返回：

- 错误行号
- 错误字段
- 错误原因
- 修正建议

支持下载错误数据清单。

### 导出规则

- 支持按查询条件导出。
- 支持选中数据导出。
- 支持全量导出，但需要遵守用户权限范围。
- 导出文件格式为 `.xlsx`。
- 文件命名格式为 `{业务类型}_导出时间.xlsx`。
- 所有导出操作记录导出日志。

## 数据校验规则

### 通用校验

- 编号唯一。
- 名称不能为空。
- 状态值必须合法。
- 经纬度字段成对出现。
- 手机号、邮箱、统一社会信用代码按格式校验。
- 关联 ID 必须存在有效数据。
- 禁用或删除前检查关联数据。

### 删除规则

一期统一采用逻辑删除。

删除前必须校验：

- 企业有关联排口、应急池、设备绑定时，不允许直接删除。
- 河道有关联排口、水利设施时，不允许直接删除。
- 管网有关联节点时，不允许直接删除。
- 设备存在有效绑定时，不允许直接删除。

删除成功后：

- 状态改为已删除。
- 默认查询不展示已删除数据。
- 记录业务变更日志。

### 禁用规则

禁用不删除历史数据。

禁用后：

- 默认有效数据列表不展示。
- GIS 地图后续默认不展示。
- 不允许新增下级关联数据，除非管理员重新启用。
- 记录业务变更日志。

## 枚举清单

一期至少需要定义以下枚举：

- 企业状态枚举
- 排口类型枚举
- 应急池归属类型枚举
- 应急池可用状态枚举
- 河道等级枚举
- 水利设施类型枚举
- 管网类型枚举
- 排水节点类型枚举
- 设备类型枚举
- 设备协议类型枚举
- 设备健康状态枚举
- 设备绑定对象类型枚举
- 通用业务状态枚举
- 导入结果状态枚举
- 导出结果状态枚举
- 业务操作类型枚举

## 与后续模块的边界

### 与 GIS 地图展示模块

一期需要为地图展示准备：

- 经纬度字段
- GeoJSON 字段
- 业务状态字段
- 图层分类字段
- 点位类型字段
- 业务详情接口

地图上的图标、样式、聚合、图例、底图切换等不在一期完整实现。

### 与实时监测模块

一期只维护设备档案和设备绑定关系。

设备实时采集、协议适配、最新数据、历史数据、采集任务、异常告警放到后续阶段。

### 与预警模块

一期不实现完整预警规则。

但排口、应急池、设备、节点等对象需要保留状态字段，后续预警可关联这些业务对象。

### 与拓扑模块

一期不实现拓扑图。

但管网、节点、排口、河道之间的主数据关系需要准确维护，后续可基于 `gis_topology_edge` 扩展上下游关系。

### 与移动标注模块

一期不实现巡查标注。

但通用附件、区域、用户权限、坐标字段的设计需要兼容后续标注点。

## 验收标准

### 数据管理验收

- 企业、排口、应急池、河道、河道水利设施、管网、排水节点、监测设备均可完成新增、编辑、详情、查询、启用、禁用、逻辑删除。
- 每类要素支持分页查询和常用条件筛选。
- 删除全部为逻辑删除。
- 禁用数据不作为默认有效数据展示。
- 核心关联关系正确维护，包括企业与排口、企业与应急池、河道与排口、河道与水利设施、管网与节点、设备与点位。

### 导入导出验收

- 每类核心要素均可下载 Excel 模板。
- 导入时能校验必填、格式、枚举、唯一性、关联数据和权限。
- 导入失败能返回行号、字段、错误原因和修正建议。
- 支持下载错误数据清单。
- 导出文件可直接用 Excel 打开，无格式错乱。
- 导入导出均记录日志。

### 权限验收

- 超级管理员可访问全部数据。
- 园区管理员仅可访问所属园区数据。
- 企业用户仅可访问本企业相关数据。
- 普通巡查用户不可访问后台数据管理页面。
- 无权限数据不可查询、不可导出、不可导入写入。

### 日志验收

- 新增、编辑、删除、启用、禁用、导入、导出均记录日志。
- 编辑操作能查看变更前后内容。
- 日志可按业务类型、操作人、操作时间、操作类型筛选。

### 数据库规范验收

- GIS 业务表统一使用 `gis_` 前缀。
- 所有表有中文注释。
- 所有字段有中文注释。
- 枚举字段有对应枚举类。
- 除金额或高精度计算字段外，小数字段优先使用 `float` 或 `double`。

## 一期交付建议

建议按以下顺序交付：

1. 企业、河道、管网等基础主数据。
2. 排口、应急池、河道水利设施、排水节点等关联数据。
3. 监测设备与设备绑定。
4. Excel 导入导出。
5. 变更日志、导入导出日志。
6. 权限隔离与验收修正。

该顺序可以先建立稳定的数据骨架，再逐步补充批量能力和审计能力，降低后续 GIS 展示、实时监测和看板建设的返工风险。

# GIS 弹窗详情业务数据维护设计

## 背景

现有 GIS 弹窗详情由 `GisMapDisplayServiceImpl` 根据要素类型硬编码聚合，已支持企业、排口、应急池三类要素。排口弹窗中已经预留“上下游拓扑”标签页，但没有真实拓扑表、维护接口或懒加载数据接口。

本次目标是补齐两类能力：

- 弹窗详情业务数据可维护，并支持上下级关系。
- 排口等 GIS 业务对象可维护真实上下游拓扑关系。

## 推荐方案

采用两张业务表拆分职责：

- `gis_popup_config`：维护弹窗详情配置树。
- `gis_topology_edge`：维护 GIS 业务对象之间的上下游拓扑边。

不使用一张通用关系表混合承载配置层级和拓扑关系，避免查询语义、校验规则和后续扩展互相污染。

## 数据模型

### gis_popup_config

弹窗详情配置表用于维护弹窗内 tab、分组、字段、懒加载接口等展示节点，支持父子树。

建议字段：

- `config_id`：配置 ID。
- `parent_id`：父配置 ID，根节点为 0。
- `tree_path`：树路径，用于快速排序和前端回显。
- `config_code`：配置编码，同一父级下唯一。
- `config_name`：配置名称。
- `feature_type`：适用要素类型，允许为空表示通用配置。
- `display_type`：展示类型，例如 tab、group、field、lazy_table、topology。
- `data_source`：数据来源类型，例如 static、basic_info、lazy_url。
- `data_key`：字段键或业务键。
- `lazy_url`：懒加载接口地址。
- `default_visible`：是否默认显示。
- `sort_order`：排序。
- `status`、`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`、`remark`：沿用 GIS 表通用字段。

约束：

- 同一 `feature_type + parent_id + config_code` 唯一。
- 禁止把节点父级设置为自身。
- 更新父级时刷新当前节点及子孙节点 `tree_path`。
- 删除前校验是否存在子节点；默认不允许删除有子节点的配置。

### gis_topology_edge

拓扑边表用于维护两个业务对象之间的上下游关系，一条记录表示“上游对象 -> 下游对象”。

建议字段：

- `edge_id`：拓扑边 ID。
- `upstream_feature_type`：上游要素类型。
- `upstream_business_id`：上游业务 ID。
- `downstream_feature_type`：下游要素类型。
- `downstream_business_id`：下游业务 ID。
- `relation_type`：关系类型，例如 drainage、overflow、emergency_link。
- `sort_order`：排序。
- `status`、`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`、`remark`：沿用 GIS 表通用字段。

约束：

- 同一上游、下游、关系类型唯一。
- 禁止上游和下游完全相同。
- 写入时校验上下游要素类型在 `GisFeatureTypeEnum` 内。
- 删除企业、排口、应急池等业务对象时，后续应纳入拓扑边关联校验。

## 后端接口

标准维护接口按 RuoYi Plus CRUD 风格分别提供：

- `/gis/popup-config/list`
- `/gis/popup-config/{configId}`
- `/gis/popup-config`
- `/gis/popup-config/export`
- `/gis/popup-config/{configIds}`
- `/gis/topology-edge/list`
- `/gis/topology-edge/{edgeId}`
- `/gis/topology-edge`
- `/gis/topology-edge/export`
- `/gis/topology-edge/{edgeIds}`

弹窗懒加载接口扩展在现有 `GisPopupController` 下：

- `GET /gis/popup/config-tree?featureType={featureType}`：返回指定要素类型的弹窗配置树，包含通用配置和要素专属配置。
- `GET /gis/popup/{featureType}/{businessId}/topology`：返回指定业务对象的上下游拓扑数据。

现有 `GET /gis/popup/{featureType}/{businessId}` 保持兼容，但弹窗 tab 需要调整：

- 企业弹窗新增可维护业务数据 tab，lazyUrl 指向配置树或业务数据接口。
- 排口弹窗的 `topology` tab 从空 lazyUrl 改为 `/gis/popup/outfall/{outfallId}/topology`。
- 后续应急池如需要展示关联上下游，也复用同一拓扑接口。

## VO 设计

新增弹窗配置树 VO：

- `configId`
- `parentId`
- `configCode`
- `configName`
- `featureType`
- `displayType`
- `dataSource`
- `dataKey`
- `lazyUrl`
- `defaultVisible`
- `sortOrder`
- `children`

新增拓扑关系 VO：

- `current`：当前节点。
- `upstreams`：上游节点列表。
- `downstreams`：下游节点列表。

拓扑节点包含：

- `featureType`
- `businessId`
- `featureCode`
- `featureName`
- `longitude`
- `latitude`
- `relationType`
- `direction`
- `sortOrder`

拓扑节点展示信息优先从 `gis_spatial_feature` 查询，避免每种业务表重复拼装名称、编码和坐标。

## Service 分层

新增服务：

- `IGisPopupConfigService` / `GisPopupConfigServiceImpl`
- `IGisTopologyEdgeService` / `GisTopologyEdgeServiceImpl`

`GisPopupConfigServiceImpl` 负责：

- 标准列表、详情、新增、修改、删除、导出。
- 树构建和排序。
- 父子关系校验和 `tree_path` 维护。

`GisTopologyEdgeServiceImpl` 负责：

- 标准列表、详情、新增、修改、删除、导出。
- 上下游关系唯一性和自环校验。
- 按当前要素查询上游、下游拓扑节点。

`GisMapDisplayServiceImpl` 继续负责主弹窗聚合，但应注入拓扑服务或仅拼装 lazyUrl，不直接承担拓扑边维护逻辑。

## 枚举

新增或扩展 GIS 枚举：

- `GisPopupDisplayTypeEnum`：弹窗展示类型。
- `GisPopupDataSourceEnum`：弹窗数据来源类型。
- `GisTopologyRelationTypeEnum`：拓扑关系类型。

枚举类位于 `org.dromara.gis.enums`，字段注释使用中文，并通过 `getCode()` 在业务代码中使用，避免新增硬编码。

## SQL 初始化

`script/sql/gis.sql` 需要新增两张表，所有表和字段都带中文注释。

初始化数据建议：

- 为 `enterprise` 初始化基础信息、排口信息、关联设施、附件资料等弹窗配置节点。
- 为 `outfall` 初始化基础信息、关联设施、上下游拓扑、附件资料等弹窗配置节点。
- 为 `emergency_pool` 初始化基础信息、附件资料等弹窗配置节点。
- 不初始化真实拓扑边数据，拓扑边由后台业务维护。

## 测试策略

新增或扩展单元测试：

- `GisPopupConfigServiceImplTest`
  - 查询配置树时根节点和子节点排序稳定。
  - 修改父级时拒绝自引用。
  - 删除有子节点的配置时报业务异常。
- `GisTopologyEdgeServiceImplTest`
  - 查询当前对象时同时返回上游和下游。
  - 新增拓扑边时拒绝自环。
  - 重复上游、下游、关系类型时报业务异常。
- `GisMapDisplayServiceImplTest`
  - 排口弹窗 `topology` tab 返回有效 lazyUrl。
  - 企业弹窗包含业务数据维护相关 tab 或配置入口。

验证命令沿用 GIS 模块目标测试和编译；如遇 Mockito inline 或 Mapstruct Plus 用户目录写入问题，按仓库已知问题在沙箱外运行目标 Maven 命令。

## 非目标

本次不实现自动拓扑推导、管网最短路径、拓扑闭环检测、前端地图连线渲染和完整管网节点/管线业务表。拓扑一期基于显式维护的上下游边返回数据。

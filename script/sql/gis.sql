-- ----------------------------
-- 管网 GIS 平台一期基础表
-- ----------------------------

create table gis_enterprise (
    enterprise_id       bigint(20)      not null                   comment '企业ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_code     varchar(64)     not null                   comment '企业编号',
    enterprise_name     varchar(100)    not null                   comment '企业名称',
    credit_code         varchar(64)     default null               comment '统一社会信用代码',
    industry            varchar(100)    default null               comment '所属行业',
    region_name         varchar(100)    default null               comment '所属区域',
    address             varchar(255)    default null               comment '企业地址',
    legal_person        varchar(50)     default null               comment '法定代表人',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    email               varchar(100)    default null               comment '邮箱',
    drainage_license_no varchar(100)    default null               comment '排水许可编号',
    license_valid_from  date            default null               comment '排水许可有效期开始',
    license_valid_to    date            default null               comment '排水许可有效期结束',
    longitude           double          default null               comment '中心点经度',
    latitude            double          default null               comment '中心点纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    boundary_json       longtext                                    comment '企业边界GeoJSON',
    business_scope      varchar(1000)   default null               comment '经营范围',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (enterprise_id),
    unique key uk_gis_enterprise_code (enterprise_code),
    unique key uk_gis_enterprise_credit_code (credit_code),
    key idx_gis_enterprise_dept_id (dept_id),
    key idx_gis_enterprise_name (enterprise_name)
) engine=innodb comment = 'GIS企业信息表';

create table gis_enterprise_outfall (
    outfall_id          bigint(20)      not null                   comment '排口ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      not null                   comment '所属企业ID',
    outfall_code        varchar(64)     not null                   comment '排口编号',
    outfall_name        varchar(100)    not null                   comment '排口名称',
    outfall_type        varchar(30)     not null                   comment '排口类型',
    discharge_type      varchar(50)     default null               comment '排放类型',
    discharge_direction varchar(100)    default null               comment '排放去向',
    river_id            bigint(20)      default null               comment '接入河道ID',
    longitude           double          default null               comment '经度',
    latitude            double          default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    pipe_diameter       double          default null               comment '管径',
    pipe_bottom_elevation double        default null               comment '管底高程',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    status              char(1)         default '0'                comment '状态（0正常 1停用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (outfall_id),
    unique key uk_gis_outfall_code (outfall_code),
    key idx_gis_outfall_dept_id (dept_id),
    key idx_gis_outfall_enterprise_id (enterprise_id),
    key idx_gis_outfall_type_status (outfall_type, status)
) engine=innodb comment = 'GIS企业排口表';

create table gis_emergency_pool (
    pool_id             bigint(20)      not null                   comment '应急池ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      default null               comment '所属企业ID',
    pool_code           varchar(64)     not null                   comment '应急池编号',
    pool_name           varchar(100)    not null                   comment '应急池名称',
    pool_type           varchar(30)     default 'enterprise'       comment '应急池类型',
    location_desc       varchar(255)    default null               comment '位置描述',
    longitude           double          default null               comment '经度',
    latitude            double          default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    total_capacity      double          default null               comment '总容量',
    available_capacity  double          default null               comment '可用容量',
    current_level       double          default null               comment '当前液位',
    available_status    varchar(30)     default 'available'        comment '可用状态',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (pool_id),
    unique key uk_gis_pool_code (pool_code),
    key idx_gis_pool_dept_id (dept_id),
    key idx_gis_pool_enterprise_id (enterprise_id),
    key idx_gis_pool_available_status (available_status)
) engine=innodb comment = 'GIS应急池表';

create table gis_enterprise_archive (
    archive_id          bigint(20)      not null                   comment '归档ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      not null                   comment '所属企业ID',
    target_type         varchar(40)     not null                   comment '关联对象类型',
    target_id           bigint(20)      default null               comment '关联对象ID',
    archive_category    varchar(60)     not null                   comment '归档目录类型',
    archive_name        varchar(200)    not null                   comment '资料名称',
    oss_id              bigint(20)      not null                   comment 'OSS文件ID',
    version_no          int             default 1                  comment '版本号',
    visible_scope       varchar(30)     default 'enterprise'       comment '可见范围',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (archive_id),
    key idx_gis_archive_enterprise_id (enterprise_id),
    key idx_gis_archive_target (target_type, target_id),
    key idx_gis_archive_oss_id (oss_id)
) engine=innodb comment = 'GIS企业资料归档表';

create table gis_user_marker (
    marker_id         bigint(20)    not null                   comment '标注ID',
    dept_id           bigint(20)    not null                   comment '所属组织/园区ID',
    enterprise_id     bigint(20)    default null               comment '所属企业ID',
    marker_code       varchar(64)   not null                   comment '标注编号',
    marker_name       varchar(100)  not null                   comment '标注名称',
    marker_type       varchar(30)   not null                   comment '标注类型',
    description       varchar(1000) default null               comment '详细描述',
    location_desc     varchar(255)  default null               comment '位置描述',
    longitude         double        not null                   comment '经度',
    latitude          double        not null                   comment '纬度',
    coordinate_system varchar(20)   default 'WGS84'            comment '坐标系',
    visible_scope     varchar(30)   default 'self'             comment '可见范围',
    marker_time       datetime      default null               comment '标注时间',
    status            varchar(30)   default 'pending'          comment '处理状态',
    create_dept       bigint(20)    default null               comment '创建部门',
    create_by         bigint(20)    default null               comment '创建者',
    create_time       datetime                                 comment '创建时间',
    update_by         bigint(20)    default null               comment '更新者',
    update_time       datetime                                 comment '更新时间',
    del_flag          char(1)       default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark            varchar(500)  default null               comment '备注',
    primary key (marker_id),
    unique key uk_gis_marker_code (marker_code),
    key idx_gis_marker_dept_id (dept_id),
    key idx_gis_marker_enterprise_id (enterprise_id),
    key idx_gis_marker_type_status (marker_type, status)
) engine=innodb comment = 'GIS用户标注表';

create table gis_marker_attachment (
    attachment_id   bigint(20)   not null                   comment '附件ID',
    marker_id       bigint(20)   not null                   comment '标注ID',
    oss_id          bigint(20)   not null                   comment 'OSS文件ID',
    attachment_type varchar(30)  not null                   comment '附件类型',
    file_name       varchar(200) default null               comment '文件名称',
    sort_order      int          default 0                  comment '排序',
    status          char(1)      default '0'                comment '状态（0启用 1禁用）',
    create_dept     bigint(20)   default null               comment '创建部门',
    create_by       bigint(20)   default null               comment '创建者',
    create_time     datetime                                comment '创建时间',
    update_by       bigint(20)   default null               comment '更新者',
    update_time     datetime                                comment '更新时间',
    del_flag        char(1)      default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark          varchar(500) default null               comment '备注',
    primary key (attachment_id),
    key idx_gis_marker_attachment_marker_id (marker_id),
    key idx_gis_marker_attachment_oss_id (oss_id)
) engine=innodb comment = 'GIS标注附件表';

create table gis_marker_handle (
    handle_id      bigint(20)    not null                   comment '处理记录ID',
    marker_id      bigint(20)    not null                   comment '标注ID',
    handle_status  varchar(30)   not null                   comment '处理后状态',
    handle_content varchar(1000) not null                   comment '处理内容',
    handle_result  varchar(1000) default null               comment '处理结果',
    handle_time    datetime      default null               comment '处理时间',
    handler_id     bigint(20)    default null               comment '处理人ID',
    handler_name   varchar(100)  default null               comment '处理人名称',
    status         char(1)       default '0'                comment '状态（0启用 1禁用）',
    create_dept    bigint(20)    default null               comment '创建部门',
    create_by      bigint(20)    default null               comment '创建者',
    create_time    datetime                                 comment '创建时间',
    update_by      bigint(20)    default null               comment '更新者',
    update_time    datetime                                 comment '更新时间',
    del_flag       char(1)       default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark         varchar(500)  default null               comment '备注',
    primary key (handle_id),
    key idx_gis_marker_handle_marker_id (marker_id),
    key idx_gis_marker_handle_status (handle_status)
) engine=innodb comment = 'GIS标注处理记录表';

create table gis_spatial_feature (
    feature_id          bigint(20)      not null                   comment '空间要素ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      default null               comment '所属企业ID',
    feature_type        varchar(40)     not null                   comment '要素类型',
    business_id         bigint(20)      not null                   comment '业务ID',
    feature_code        varchar(64)     default null               comment '要素编号',
    feature_name        varchar(100)    not null                   comment '要素名称',
    address             varchar(255)    default null               comment '地址',
    longitude           double          default null               comment '经度',
    latitude            double          default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    geometry_json       longtext                                    comment '空间几何GeoJSON',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (feature_id),
    unique key uk_gis_feature_business (feature_type, business_id),
    key idx_gis_feature_dept_id (dept_id),
    key idx_gis_feature_enterprise_id (enterprise_id),
    key idx_gis_feature_search (feature_type, feature_name),
    key idx_gis_feature_code (feature_code)
) engine=innodb comment = 'GIS统一空间要素表';

create table gis_map_layer (
    layer_id           bigint(20)      not null                   comment '图层ID',
    parent_id          bigint(20)      default 0                  comment '父图层ID',
    layer_code         varchar(64)     not null                   comment '图层编码',
    layer_name         varchar(100)    not null                   comment '图层名称',
    layer_category     varchar(40)     not null                   comment '图层分类',
    feature_type       varchar(40)     default null               comment '关联要素类型',
    business_table     varchar(100)    default null               comment '业务表名',
    icon               varchar(100)    default null               comment '图层图标',
    default_visible    char(1)         default '1'                comment '是否默认显示（0否 1是）',
    visible_flag       char(1)         default '1'                comment '是否在图层面板显示（0否 1是）',
    min_zoom           int             default 3                  comment '最小缩放级别',
    max_zoom           int             default 20                 comment '最大缩放级别',
    tree_path          varchar(500)    default null               comment '树路径',
    layer_level        int             default 1                  comment '图层层级',
    sort_order         int             default 0                  comment '排序',
    implemented_flag   char(1)         default '0'                comment '是否已接入业务数据（0否 1是）',
    status             char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept        bigint(20)      default null               comment '创建部门',
    create_by          bigint(20)      default null               comment '创建者',
    create_time        datetime                                   comment '创建时间',
    update_by          bigint(20)      default null               comment '更新者',
    update_time        datetime                                   comment '更新时间',
    del_flag           char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark             varchar(500)    default null               comment '备注',
    primary key (layer_id),
    unique key uk_gis_layer_code (layer_code),
    key idx_gis_layer_parent_id (parent_id),
    key idx_gis_layer_category (layer_category),
    key idx_gis_layer_status (status, visible_flag)
) engine=innodb comment = 'GIS地图图层配置表';

create table gis_map_legend (
    legend_id          bigint(20)      not null                   comment '图例ID',
    layer_code         varchar(64)     not null                   comment '图层编码',
    legend_name        varchar(100)    not null                   comment '图例名称',
    legend_type        varchar(40)     default 'icon'             comment '图例类型',
    icon               varchar(100)    default null               comment '图例图标',
    color              varchar(30)     default null               comment '图例颜色',
    visible_flag       char(1)         default '1'                comment '是否显示（0否 1是）',
    sort_order         int             default 0                  comment '排序',
    status             char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept        bigint(20)      default null               comment '创建部门',
    create_by          bigint(20)      default null               comment '创建者',
    create_time        datetime                                   comment '创建时间',
    update_by          bigint(20)      default null               comment '更新者',
    update_time        datetime                                   comment '更新时间',
    del_flag           char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark             varchar(500)    default null               comment '备注',
    primary key (legend_id),
    key idx_gis_legend_layer_code (layer_code),
    key idx_gis_legend_status (status, visible_flag)
) engine=innodb comment = 'GIS地图图例配置表';

create table gis_popup_config (
    config_id          bigint(20)      not null                   comment '配置ID',
    parent_id          bigint(20)      default 0                  comment '父配置ID',
    tree_path          varchar(500)    default null               comment '树路径',
    config_code        varchar(64)     not null                   comment '配置编码',
    config_name        varchar(100)    not null                   comment '配置名称',
    feature_type       varchar(40)     default null               comment '适用要素类型',
    display_type       varchar(40)     not null                   comment '展示类型',
    data_source        varchar(40)     default 'static'           comment '数据来源类型',
    data_key           varchar(100)    default null               comment '数据键',
    lazy_url           varchar(255)    default null               comment '懒加载接口',
    default_visible    char(1)         default '1'                comment '是否默认显示（0否 1是）',
    sort_order         int             default 0                  comment '排序',
    status             char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept        bigint(20)      default null               comment '创建部门',
    create_by          bigint(20)      default null               comment '创建者',
    create_time        datetime                                   comment '创建时间',
    update_by          bigint(20)      default null               comment '更新者',
    update_time        datetime                                   comment '更新时间',
    del_flag           char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark             varchar(500)    default null               comment '备注',
    primary key (config_id),
    unique key uk_gis_popup_config_code (feature_type, parent_id, config_code),
    key idx_gis_popup_config_parent_id (parent_id),
    key idx_gis_popup_config_feature_type (feature_type, status)
) engine=innodb comment = 'GIS弹窗配置表';

create table gis_topology_edge (
    edge_id                 bigint(20)      not null               comment '拓扑边ID',
    upstream_feature_type   varchar(40)     not null               comment '上游要素类型',
    upstream_business_id    bigint(20)      not null               comment '上游业务ID',
    downstream_feature_type varchar(40)     not null               comment '下游要素类型',
    downstream_business_id  bigint(20)      not null               comment '下游业务ID',
    relation_type           varchar(40)     not null               comment '关系类型',
    sort_order              int             default 0              comment '排序',
    status                  char(1)         default '0'            comment '状态（0启用 1禁用）',
    create_dept             bigint(20)      default null           comment '创建部门',
    create_by               bigint(20)      default null           comment '创建者',
    create_time             datetime                               comment '创建时间',
    update_by               bigint(20)      default null           comment '更新者',
    update_time             datetime                               comment '更新时间',
    del_flag                char(1)         default '0'            comment '删除标志（0代表存在 1代表删除）',
    remark                  varchar(500)    default null           comment '备注',
    primary key (edge_id),
    unique key uk_gis_topology_edge_relation (upstream_feature_type, upstream_business_id, downstream_feature_type, downstream_business_id, relation_type),
    key idx_gis_topology_edge_upstream (upstream_feature_type, upstream_business_id),
    key idx_gis_topology_edge_downstream (downstream_feature_type, downstream_business_id),
    key idx_gis_topology_edge_status (status)
) engine=innodb comment = 'GIS上下游拓扑边表';

-- ----------------------------
-- GIS地图展示基础数据
-- ----------------------------
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001001, 0, 'rainwater_network', '雨水管网专题', 'network', 'rainwater_network', null, 'branches', '0', '1', 5, 20, '0', 1, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '雨水管网专题图层，待客户管网字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001002, 0, 'sewage_network', '污水管网专题', 'network', 'sewage_network', null, 'branches', '0', '1', 5, 20, '0', 1, 2, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '污水管网专题图层，待客户管网字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001003, 0, 'community_network', '小区管网专题', 'network', 'community_network', null, 'cluster', '0', '1', 5, 20, '0', 1, 3, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '小区管网专题图层，待客户小区管网字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001004, 0, 'drainage_user', '排水户专题', 'business', null, null, 'building', '1', '1', 3, 20, '0', 1, 4, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排水户专题父图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001005, 1862400000000001004, 'drainage_institution', '事业单位', 'business', 'drainage_user', null, 'building-2', '0', '1', 3, 20, '0,1862400000000001004', 2, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '事业单位排水户专题图层，待客户字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001006, 1862400000000001004, 'drainage_school', '学校', 'business', 'drainage_user', null, 'school', '0', '1', 3, 20, '0,1862400000000001004', 2, 2, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '学校排水户专题图层，待客户字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001007, 1862400000000001004, 'drainage_community', '小区', 'business', 'drainage_user', null, 'home', '0', '1', 3, 20, '0,1862400000000001004', 2, 3, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '小区排水户专题图层，待客户字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001008, 1862400000000001004, 'enterprise', '企业', 'business', 'enterprise', 'gis_enterprise', 'building', '1', '1', 3, 20, '0,1862400000000001004', 2, 4, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业排水户专题图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001009, 0, 'outfall', '排口专题', 'facility', 'outfall', 'gis_enterprise_outfall', 'location', '1', '1', 5, 20, '0', 1, 5, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口专题图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001010, 0, 'river', '河道专题', 'water', 'river', null, 'waves', '0', '1', 5, 20, '0', 1, 6, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '河道专题图层，待客户河道字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001011, 0, 'hydraulic_facility', '河道水利设施专题', 'water', null, null, 'component', '0', '1', 5, 20, '0', 1, 7, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '河道水利设施专题父图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001012, 1862400000000001011, 'sluice_gate', '闸门', 'water', 'sluice_gate', null, 'door-open', '0', '1', 5, 20, '0,1862400000000001011', 2, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '闸门专题图层，待客户水利设施字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001013, 0, 'pump_station', '泵站专题', 'facility', 'pump_station', null, 'factory', '0', '1', 5, 20, '0', 1, 8, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '泵站专题图层，待客户泵站字段确认后接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001014, 0, 'emergency_pool', '应急池专题', 'emergency', null, null, 'component', '1', '1', 5, 20, '0', 1, 9, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '应急池专题父图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001015, 1862400000000001014, 'enterprise_emergency_pool', '企业应急池专题', 'emergency', 'emergency_pool', 'gis_emergency_pool', 'component', '1', '1', 5, 20, '0,1862400000000001014', 2, 1, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业应急池专题图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001016, 1862400000000001014, 'public_emergency_pool', '公共应急池专题', 'emergency', 'emergency_pool', 'gis_emergency_pool', 'component', '1', '1', 5, 20, '0,1862400000000001014', 2, 2, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '公共应急池专题图层');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001017, 0, 'monitoring_device', '监测设备专题', 'monitor', 'monitoring_device', null, 'activity', '0', '1', 5, 20, '0', 1, 10, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '监测设备专题图层，待设备模型接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001018, 0, 'video_point', '视频点位专题', 'monitor', 'video_point', null, 'video', '0', '1', 5, 20, '0', 1, 11, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '视频点位专题图层，待视频点位模型接入');
insert into gis_map_layer(layer_id, parent_id, layer_code, layer_name, layer_category, feature_type, business_table, icon, default_visible, visible_flag, min_zoom, max_zoom, tree_path, layer_level, sort_order, implemented_flag, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000001019, 0, 'user_annotation', '用户标注专题', 'annotation', 'user_annotation', 'gis_user_marker', 'map-pin', '0', '1', 3, 20, '0', 1, 12, '1', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注专题图层');

insert into gis_map_legend values(1862400000000000601, 'enterprise', '排水户', 'icon', 'building', '#1677ff', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排水户图例');
insert into gis_map_legend values(1862400000000000602, 'outfall', '雨水排口', 'icon', 'location', '#36cfc9', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '雨水排口图例');
insert into gis_map_legend values(1862400000000000603, 'outfall', '污水排口', 'icon', 'location', '#faad14', '1', 2, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '污水排口图例');
insert into gis_map_legend values(1862400000000000604, 'emergency_pool', '可用应急池', 'icon', 'component', '#52c41a', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '可用应急池图例');
insert into gis_map_legend values(1862400000000000605, 'emergency_pool', '不可用应急池', 'icon', 'component', '#ff4d4f', '1', 2, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '不可用应急池图例');
insert into gis_map_legend values(1862400000000000610, 'rainwater_network', '雨水管网', 'line', 'branches', '#1677ff', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '雨水管网专题图例');
insert into gis_map_legend values(1862400000000000611, 'sewage_network', '污水管网', 'line', 'branches', '#722ed1', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '污水管网专题图例');
insert into gis_map_legend values(1862400000000000612, 'community_network', '小区管网', 'line', 'cluster', '#13c2c2', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '小区管网专题图例');
insert into gis_map_legend values(1862400000000000613, 'drainage_user', '排水户', 'icon', 'building', '#1677ff', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排水户专题图例');
insert into gis_map_legend values(1862400000000000614, 'drainage_institution', '事业单位', 'icon', 'building-2', '#2f54eb', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '事业单位排水户图例');
insert into gis_map_legend values(1862400000000000615, 'drainage_school', '学校', 'icon', 'school', '#08979c', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '学校排水户图例');
insert into gis_map_legend values(1862400000000000616, 'drainage_community', '小区', 'icon', 'home', '#52c41a', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '小区排水户图例');
insert into gis_map_legend values(1862400000000000617, 'river', '河道', 'line', 'waves', '#1890ff', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '河道专题图例');
insert into gis_map_legend values(1862400000000000618, 'hydraulic_facility', '河道水利设施', 'icon', 'component', '#0958d9', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '河道水利设施专题图例');
insert into gis_map_legend values(1862400000000000619, 'sluice_gate', '闸门', 'icon', 'door-open', '#1d39c4', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '闸门专题图例');
insert into gis_map_legend values(1862400000000000620, 'pump_station', '泵站', 'icon', 'factory', '#fa8c16', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '泵站专题图例');
insert into gis_map_legend values(1862400000000000621, 'enterprise_emergency_pool', '企业应急池', 'icon', 'component', '#52c41a', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业应急池专题图例');
insert into gis_map_legend values(1862400000000000622, 'public_emergency_pool', '公共应急池', 'icon', 'component', '#389e0d', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '公共应急池专题图例');
insert into gis_map_legend values(1862400000000000623, 'monitoring_device', '监测设备', 'icon', 'activity', '#faad14', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '监测设备专题图例');
insert into gis_map_legend values(1862400000000000624, 'video_point', '视频点位', 'icon', 'video', '#eb2f96', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '视频点位专题图例');
insert into gis_map_legend values(1862400000000000625, 'user_annotation', '用户标注', 'icon', 'map-pin', '#8c8c8c', '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注专题图例');

insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003001, 0, '0', 'enterprise_popup', '企业弹窗', 'enterprise', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003002, 1862400000000003001, '0,1862400000000003001', 'basic', '基础信息', 'enterprise', 'group', 'basic_info', 'basic', null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业基础信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003003, 1862400000000003001, '0,1862400000000003001', 'outfalls', '排口信息', 'enterprise', 'lazy_table', 'lazy_url', 'outfalls', '/gis/enterprise/outfalls?enterpriseId={businessId}', '1', 10, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业排口信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003004, 1862400000000003001, '0,1862400000000003001', 'emergency_facilities', '关联设施', 'enterprise', 'lazy_table', 'lazy_url', 'emergencyFacilities', '/gis/popup/enterprise/{businessId}/emergency-facilities', '1', 20, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业关联应急设施');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003005, 1862400000000003001, '0,1862400000000003001', 'archives', '附件资料', 'enterprise', 'lazy_table', 'lazy_url', 'archives', '/gis/archive/list?enterpriseId={businessId}', '1', 30, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业附件资料');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003010, 0, '0', 'outfall_popup', '排口弹窗', 'outfall', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003011, 1862400000000003010, '0,1862400000000003010', 'basic', '基础信息', 'outfall', 'group', 'basic_info', 'basic', null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口基础信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003012, 1862400000000003010, '0,1862400000000003010', 'emergency_facilities', '关联设施', 'outfall', 'lazy_table', 'lazy_url', 'emergencyFacilities', '/gis/popup/outfall/{businessId}/emergency-facilities', '1', 20, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口关联应急设施');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003013, 1862400000000003010, '0,1862400000000003010', 'topology', '上下游拓扑', 'outfall', 'topology', 'lazy_url', 'topology', '/gis/popup/outfall/{businessId}/topology', '1', 30, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口上下游拓扑');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003014, 1862400000000003010, '0,1862400000000003010', 'archives', '附件资料', 'outfall', 'lazy_table', 'lazy_url', 'archives', '/gis/archive/list?targetType=outfall&targetId={businessId}', '1', 40, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口附件资料');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003020, 0, '0', 'emergency_pool_popup', '应急池弹窗', 'emergency_pool', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '应急池弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003021, 1862400000000003020, '0,1862400000000003020', 'basic', '基础信息', 'emergency_pool', 'group', 'basic_info', 'basic', null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '应急池基础信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003022, 1862400000000003020, '0,1862400000000003020', 'archives', '附件资料', 'emergency_pool', 'lazy_table', 'lazy_url', 'archives', '/gis/archive/list?targetType=emergency_pool&targetId={businessId}', '1', 10, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '应急池附件资料');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003030, 0, '0', 'user_annotation_popup', '用户标注弹窗', 'user_annotation', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003031, 1862400000000003030, '0,1862400000000003030', 'basic', '基础信息', 'user_annotation', 'group', 'basic_info', 'basic', null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注基础信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003032, 1862400000000003030, '0,1862400000000003030', 'attachments', '现场图片', 'user_annotation', 'lazy_table', 'lazy_url', 'attachments', '/gis/marker-attachment/list?markerId={businessId}', '1', 10, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注现场附件');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003033, 1862400000000003030, '0,1862400000000003030', 'handles', '处理记录', 'user_annotation', 'lazy_table', 'lazy_url', 'handles', '/gis/marker-handle/list?markerId={businessId}', '1', 20, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注处理记录');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003034, 1862400000000003030, '0,1862400000000003030', 'related', '关联信息', 'user_annotation', 'group', 'static', 'related', null, '1', 30, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '用户标注关联信息');

-- ----------------------------
-- GIS菜单权限
-- ----------------------------
INSERT INTO sys_menu VALUES (2065264435655626754, 'gis平台', 0, 0, 'gisControl', '', null, '1', '0', 'M', '0', '0', null, 'lsicon:picking-guidance-filled', '', '', 1761000000000000103, 1761100000000000001, '2026-06-12 10:46:27', 1761100000000000001, '2026-06-12 10:46:27', '');
insert into sys_menu values(1862400000000000100, '企业管理', 2065264435655626754, 1, 'enterprise', 'gisControl/enterprise/index', '', 'N', 'Y', 'C', '0', '0', 'gis:enterprise:list', 'building', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业管理菜单');
insert into sys_menu values(1862400000000000200, '排口管理', 2065264435655626754, 2, 'outfall', 'gisControl/outfall/index', '', 'N', 'Y', 'C', '0', '0', 'gis:outfall:list', 'location', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口管理菜单');
insert into sys_menu values(1862400000000000300, '应急池管理', 2065264435655626754, 3, 'emergencyPool', 'gisControl/emergencyPool/index', '', 'N', 'Y', 'C', '0', '0', 'gis:emergencyPool:list', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急池管理菜单');
insert into sys_menu values(1862400000000000400, '资料归档', 2065264435655626754, 4, 'archive', 'gisControl/archive/index', '', 'N', 'Y', 'C', '0', '0', 'gis:archive:list', 'documentation', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '资料归档菜单');
insert into sys_menu values(1862400000000000600, '用户标注', 2065264435655626754, 5, 'marker', 'gisControl/marker/index', '', 'N', 'Y', 'C', '0', '0', 'gis:marker:list', 'map-pin', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用户标注菜单');
insert into sys_menu values(1862400000000000700, '标注附件', 1862400000000000600, 1, 'markerAttachment', '', '', 'N', 'Y', 'C', '0', '0', 'gis:markerAttachment:list', 'attachment', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标注附件菜单');
insert into sys_menu values(1862400000000000800, '处理记录', 1862400000000000600, 2, 'markerHandle', '', '', 'N', 'Y', 'C', '0', '0', 'gis:markerHandle:list', 'list', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标注处理记录菜单');

insert into sys_menu values(1862400000000000101, '企业查询', 1862400000000000100, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000102, '企业新增', 1862400000000000100, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000103, '企业修改', 1862400000000000100, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000104, '企业删除', 1862400000000000100, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000105, '企业导出', 1862400000000000100, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000201, '排口查询', 1862400000000000200, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000202, '排口新增', 1862400000000000200, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000203, '排口修改', 1862400000000000200, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000204, '排口删除', 1862400000000000200, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000205, '排口导出', 1862400000000000200, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000301, '应急池查询', 1862400000000000300, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000302, '应急池新增', 1862400000000000300, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000303, '应急池修改', 1862400000000000300, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000304, '应急池删除', 1862400000000000300, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000305, '应急池导出', 1862400000000000300, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000401, '归档查询', 1862400000000000400, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:archive:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000402, '归档新增', 1862400000000000400, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:archive:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000403, '归档修改', 1862400000000000400, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:archive:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000404, '归档删除', 1862400000000000400, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:archive:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000405, '归档导出', 1862400000000000400, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:archive:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000601, '标注查询', 1862400000000000600, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000602, '标注新增', 1862400000000000600, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000603, '标注修改', 1862400000000000600, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000604, '标注删除', 1862400000000000600, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000605, '标注导出', 1862400000000000600, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000701, '附件查询', 1862400000000000700, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerAttachment:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000702, '附件新增', 1862400000000000700, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerAttachment:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000703, '附件修改', 1862400000000000700, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerAttachment:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000704, '附件删除', 1862400000000000700, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerAttachment:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000801, '处理查询', 1862400000000000800, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerHandle:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000802, '处理新增', 1862400000000000800, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerHandle:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000803, '处理删除', 1862400000000000800, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:markerHandle:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000501, '地图展示查询', 2065264435655626754, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:spatial:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

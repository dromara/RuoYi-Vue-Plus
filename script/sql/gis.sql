-- ----------------------------
-- GIS 企业基础信息表
-- ----------------------------
drop table if exists gis_enterprise;
create table gis_enterprise
(
    enterprise_id                 bigint       not null comment '企业ID',
    dept_id                       bigint       null comment '部门ID',
    enterprise_code               varchar(64)  not null comment '企业编号',
    enterprise_name               varchar(128) not null comment '企业名称',
    credit_code                   varchar(64)  null comment '统一社会信用代码',
    industry                      varchar(64)  null comment '所属行业',
    region_name                   varchar(128) null comment '所属区域名称',
    address                       varchar(255) null comment '企业地址',
    legal_person                  varchar(64)  null comment '法定代表人',
    contact_person                varchar(64)  null comment '联系人',
    contact_phone                 varchar(32)  null comment '联系电话',
    email                         varchar(128) null comment '邮箱',
    drainage_permit_no            varchar(64)  null comment '排水许可编号',
    drainage_permit_start_date    date         null comment '排水许可开始日期',
    drainage_permit_end_date      date         null comment '排水许可结束日期',
    boundary_json                 text         null comment '企业边界JSON',
    longitude                     double       null comment '中心点经度',
    latitude                      double       null comment '中心点纬度',
    coordinate_system             varchar(32)  null comment '坐标系',
    business_scope                varchar(500) null comment '经营范围',
    operation_unit                varchar(128) null comment '运维单位',
    status                        char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark                        varchar(500) null comment '备注',
    create_dept                   bigint       null comment '创建部门',
    create_by                     bigint       null comment '创建者',
    create_time                   datetime     null comment '创建时间',
    update_by                     bigint       null comment '更新者',
    update_time                   datetime     null comment '更新时间',
    del_flag                      char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (enterprise_id),
    unique key uk_gis_enterprise_code (enterprise_code)
) comment = 'GIS企业基础信息表';

-- ----------------------------
-- GIS 河道基础信息表
-- ----------------------------
drop table if exists gis_river;
create table gis_river
(
    river_id        bigint       not null comment '河道ID',
    dept_id         bigint       null comment '部门ID',
    river_code      varchar(64)  not null comment '河道编号',
    river_name      varchar(128) not null comment '河道名称',
    region_name     varchar(128) null comment '所属区域名称',
    river_level     varchar(32)  null comment '河道等级',
    start_location  varchar(255) null comment '起点描述',
    end_location    varchar(255) null comment '终点描述',
    length          double       null comment '河道长度',
    centerline_json text         null comment '河道中心线JSON',
    basin_area      double       null comment '流域面积',
    management_unit varchar(128) null comment '管理单位',
    contact_person  varchar(64)  null comment '联系人',
    contact_phone   varchar(32)  null comment '联系电话',
    status          char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark          varchar(500) null comment '备注',
    create_dept     bigint       null comment '创建部门',
    create_by       bigint       null comment '创建者',
    create_time     datetime     null comment '创建时间',
    update_by       bigint       null comment '更新者',
    update_time     datetime     null comment '更新时间',
    del_flag        char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (river_id),
    unique key uk_gis_river_code (river_code)
) comment = 'GIS河道基础信息表';

-- ----------------------------
-- GIS 管网基础信息表
-- ----------------------------
drop table if exists gis_pipeline;
create table gis_pipeline
(
    pipeline_id       bigint       not null comment '管网ID',
    dept_id           bigint       null comment '部门ID',
    pipeline_code     varchar(64)  not null comment '管网编号',
    pipeline_name     varchar(128) not null comment '管网名称',
    pipeline_type     varchar(32)  null comment '管网类型',
    region_name       varchar(128) null comment '所属区域名称',
    start_node_id     bigint       null comment '起点节点ID',
    end_node_id       bigint       null comment '终点节点ID',
    total_length      double       null comment '总长度',
    pipe_diameter     double       null comment '管径',
    pipe_material     varchar(64)  null comment '管材',
    buried_depth      double       null comment '埋设深度',
    flow_direction    varchar(255) null comment '流向描述',
    line_json         text         null comment '管线JSON',
    construction_date date         null comment '建设时间',
    acceptance_date   date         null comment '竣工验收时间',
    operation_unit    varchar(128) null comment '运维单位',
    status            char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500) null comment '备注',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    del_flag          char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (pipeline_id),
    unique key uk_gis_pipeline_code (pipeline_code)
) comment = 'GIS管网基础信息表';

-- ----------------------------
-- GIS 排口信息表
-- ----------------------------
drop table if exists gis_outfall;
create table gis_outfall
(
    outfall_id              bigint       not null comment '排口ID',
    dept_id                 bigint       null comment '部门ID',
    outfall_code            varchar(64)  not null comment '排口编号',
    outfall_name            varchar(128) not null comment '排口名称',
    enterprise_id           bigint       null comment '所属企业ID',
    river_id                bigint       null comment '接入河道ID',
    region_name             varchar(128) null comment '所属区域名称',
    outfall_type            varchar(32)  null comment '排口类型',
    discharge_type          varchar(32)  null comment '排放类型',
    discharge_destination   varchar(255) null comment '排放去向',
    stake_no                varchar(64)  null comment '河道桩号',
    pipe_diameter           double       null comment '管径',
    pipe_bottom_elevation   double       null comment '管底高程',
    design_discharge        double       null comment '设计排放量',
    permitted_discharge     double       null comment '许可排放量',
    longitude               double       null comment '经度',
    latitude                double       null comment '纬度',
    operation_unit          varchar(128) null comment '运维单位',
    contact_person          varchar(64)  null comment '联系人',
    contact_phone           varchar(32)  null comment '联系电话',
    status                  char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark                  varchar(500) null comment '备注',
    create_dept             bigint       null comment '创建部门',
    create_by               bigint       null comment '创建者',
    create_time             datetime     null comment '创建时间',
    update_by               bigint       null comment '更新者',
    update_time             datetime     null comment '更新时间',
    del_flag                char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (outfall_id),
    unique key uk_gis_outfall_code (outfall_code),
    key idx_gis_outfall_enterprise_id (enterprise_id),
    key idx_gis_outfall_river_id (river_id)
) comment = 'GIS排口信息表';

-- ----------------------------
-- GIS 应急池信息表
-- ----------------------------
drop table if exists gis_emergency_pool;
create table gis_emergency_pool
(
    pool_id             bigint       not null comment '应急池ID',
    dept_id             bigint       null comment '部门ID',
    pool_code           varchar(64)  not null comment '应急池编号',
    pool_name           varchar(128) not null comment '应急池名称',
    pool_owner_type     varchar(32)  null comment '应急池归属类型',
    enterprise_id       bigint       null comment '所属企业ID',
    region_name         varchar(128) null comment '所属区域名称',
    address             varchar(255) null comment '位置描述',
    longitude           double       null comment '经度',
    latitude            double       null comment '纬度',
    total_capacity      double       null comment '总容量',
    available_capacity  double       null comment '可用容量',
    current_level       double       null comment '当前液位',
    available_status    varchar(32)  null comment '可用状态',
    operation_unit      varchar(128) null comment '运维单位',
    contact_person      varchar(64)  null comment '联系人',
    contact_phone       varchar(32)  null comment '联系电话',
    status              char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark              varchar(500) null comment '备注',
    create_dept         bigint       null comment '创建部门',
    create_by           bigint       null comment '创建者',
    create_time         datetime     null comment '创建时间',
    update_by           bigint       null comment '更新者',
    update_time         datetime     null comment '更新时间',
    del_flag            char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (pool_id),
    unique key uk_gis_emergency_pool_code (pool_code),
    key idx_gis_emergency_pool_enterprise_id (enterprise_id)
) comment = 'GIS应急池信息表';

-- ----------------------------
-- GIS 河道水利设施表
-- ----------------------------
drop table if exists gis_hydraulic_facility;
create table gis_hydraulic_facility
(
    facility_id       bigint       not null comment '水利设施ID',
    dept_id           bigint       null comment '部门ID',
    facility_code     varchar(64)  not null comment '设施编号',
    facility_name     varchar(128) not null comment '设施名称',
    facility_type     varchar(32)  null comment '设施类型',
    river_id          bigint       null comment '所属河道ID',
    region_name       varchar(128) null comment '所属区域名称',
    stake_no          varchar(64)  null comment '河道桩号',
    address           varchar(255) null comment '位置描述',
    longitude         double       null comment '经度',
    latitude          double       null comment '纬度',
    operation_unit    varchar(128) null comment '运维单位',
    contact_person    varchar(64)  null comment '联系人',
    contact_phone     varchar(32)  null comment '联系电话',
    control_supported char(1)      null comment '是否支持远程控制，0否，1是',
    status            char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500) null comment '备注',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    del_flag          char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (facility_id),
    unique key uk_gis_hydraulic_facility_code (facility_code),
    key idx_gis_hydraulic_facility_river_id (river_id)
) comment = 'GIS河道水利设施表';

-- ----------------------------
-- GIS 排水节点表
-- ----------------------------
drop table if exists gis_pipeline_node;
create table gis_pipeline_node
(
    node_id          bigint       not null comment '排水节点ID',
    dept_id          bigint       null comment '部门ID',
    node_code        varchar(64)  not null comment '节点编号',
    node_name        varchar(128) not null comment '节点名称',
    node_type        varchar(32)  null comment '节点类型',
    pipeline_id      bigint       null comment '所属管网ID',
    region_name      varchar(128) null comment '所属区域名称',
    longitude        double       null comment '经度',
    latitude         double       null comment '纬度',
    well_depth       double       null comment '井深',
    pipe_diameter    double       null comment '管径',
    chamber_size     varchar(64)  null comment '井室尺寸',
    bottom_elevation double       null comment '井底高程',
    ground_elevation double       null comment '地面高程',
    inlet_count      int          null comment '接入管数量',
    outlet_count     int          null comment '接出管数量',
    operation_unit   varchar(128) null comment '运维单位',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (node_id),
    unique key uk_gis_pipeline_node_code (node_code),
    key idx_gis_pipeline_node_pipeline_id (pipeline_id)
) comment = 'GIS排水节点表';

-- ----------------------------
-- GIS 监测设备表
-- ----------------------------
drop table if exists gis_monitor_device;
create table gis_monitor_device
(
    device_id         bigint       not null comment '设备ID',
    dept_id           bigint       null comment '部门ID',
    device_code       varchar(64)  not null comment '设备编号',
    device_name       varchar(128) not null comment '设备名称',
    device_type       varchar(32)  null comment '设备类型',
    device_brand      varchar(64)  null comment '设备品牌',
    device_model      varchar(64)  null comment '设备型号',
    protocol_type     varchar(32)  null comment '协议类型',
    region_id         bigint       null comment '所属区域或园区ID',
    install_location  varchar(255) null comment '安装位置',
    longitude         double       null comment '经度',
    latitude          double       null comment '纬度',
    install_date      date         null comment '安装日期',
    operation_unit    varchar(128) null comment '运维单位',
    health_status     varchar(32)  null comment '健康状态',
    last_collect_time datetime     null comment '最新采集时间',
    status            char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500) null comment '备注',
    create_dept       bigint       null comment '创建部门',
    create_by         bigint       null comment '创建者',
    create_time       datetime     null comment '创建时间',
    update_by         bigint       null comment '更新者',
    update_time       datetime     null comment '更新时间',
    del_flag          char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (device_id),
    unique key uk_gis_monitor_device_code (device_code),
    key idx_gis_monitor_device_type (device_type),
    key idx_gis_monitor_device_region_id (region_id),
    key idx_gis_monitor_device_health_status (health_status)
) comment = 'GIS监测设备表';

-- ----------------------------
-- GIS 设备点位绑定关系表
-- ----------------------------
drop table if exists gis_device_bind;
create table gis_device_bind
(
    bind_id       bigint       not null comment '绑定ID',
    device_id     bigint       not null comment '设备ID',
    target_type   varchar(32)  not null comment '绑定对象类型',
    target_id     bigint       not null comment '绑定对象ID',
    bind_status   char(1)      not null default '0' comment '绑定状态，0启用，1解除',
    bind_time     datetime     null comment '绑定时间',
    unbind_time   datetime     null comment '解绑时间',
    remark        varchar(500) null comment '备注',
    create_dept   bigint       null comment '创建部门',
    create_by     bigint       null comment '创建者',
    create_time   datetime     null comment '创建时间',
    update_by     bigint       null comment '更新者',
    update_time   datetime     null comment '更新时间',
    del_flag      char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (bind_id),
    key idx_gis_device_bind_device_id (device_id),
    key idx_gis_device_bind_target (target_type, target_id),
    key idx_gis_device_bind_status (bind_status)
) comment = 'GIS设备点位绑定关系表';

-- ----------------------------
-- GIS 导入日志表
-- ----------------------------
drop table if exists gis_import_log;
create table gis_import_log
(
    import_log_id  bigint        not null comment '导入日志ID',
    import_type    varchar(64)   not null comment '导入类型',
    file_name      varchar(255)  null comment '文件名称',
    total_count    int           not null default 0 comment '总条数',
    success_count  int           not null default 0 comment '成功条数',
    fail_count     int           not null default 0 comment '失败条数',
    error_file_url varchar(500)  null comment '错误清单文件地址',
    import_user_id bigint        null comment '导入人ID',
    import_time    datetime      null comment '导入时间',
    result_status  varchar(32)   not null comment '导入结果状态',
    remark         varchar(2000) null comment '备注',
    create_dept    bigint        null comment '创建部门',
    create_by      bigint        null comment '创建者',
    create_time    datetime      null comment '创建时间',
    update_by      bigint        null comment '更新者',
    update_time    datetime      null comment '更新时间',
    primary key (import_log_id),
    key idx_gis_import_log_type (import_type),
    key idx_gis_import_log_user_time (import_user_id, import_time),
    key idx_gis_import_log_status (result_status)
) comment = 'GIS导入日志表';

-- ----------------------------
-- GIS 导出日志表
-- ----------------------------
drop table if exists gis_export_log;
create table gis_export_log
(
    export_log_id   bigint        not null comment '导出日志ID',
    export_type     varchar(64)   not null comment '导出类型',
    export_condition text         null comment '导出条件',
    export_count    int           not null default 0 comment '导出条数',
    file_url        varchar(500)  null comment '文件地址',
    export_user_id  bigint        null comment '导出人ID',
    export_time     datetime      null comment '导出时间',
    result_status   varchar(32)   not null comment '导出结果状态',
    remark          varchar(2000) null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    primary key (export_log_id),
    key idx_gis_export_log_type (export_type),
    key idx_gis_export_log_user_time (export_user_id, export_time),
    key idx_gis_export_log_status (result_status)
) comment = 'GIS导出日志表';

-- ----------------------------
-- GIS 业务变更日志表
-- ----------------------------
drop table if exists gis_change_log;
create table gis_change_log
(
    change_log_id    bigint        not null comment '变更日志ID',
    biz_type         varchar(64)   not null comment '业务对象类型',
    biz_id           bigint        null comment '业务对象ID',
    operation_type   varchar(32)   not null comment '操作类型',
    before_content   longtext      null comment '变更前内容',
    after_content    longtext      null comment '变更后内容',
    operation_user_id bigint       null comment '操作人ID',
    operation_time   datetime      null comment '操作时间',
    operation_ip     varchar(128)  null comment '操作IP',
    remark           varchar(500)  null comment '备注',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建者',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新者',
    update_time      datetime      null comment '更新时间',
    primary key (change_log_id),
    key idx_gis_change_log_biz (biz_type, biz_id),
    key idx_gis_change_log_operation (operation_type),
    key idx_gis_change_log_user_time (operation_user_id, operation_time)
) comment = 'GIS业务变更日志表';

-- ----------------------------
-- GIS 企业基础信息表
-- ----------------------------
drop table if exists gis_enterprise;
create table gis_enterprise
(
    enterprise_id                 bigint       not null comment '企业ID',
    dept_id                       bigint       null comment '所属园区ID（部门ID）',
    enterprise_code               varchar(64)  null comment '企业编号',
    enterprise_name               varchar(128) not null comment '企业名称',
    credit_code                   varchar(64)  null comment '统一社会信用代码',
    industry                      varchar(64)  null comment '所属行业',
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
    coordinate_system             varchar(32)  null default 'WGS84' comment '坐标系',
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
    unique key uk_gis_enterprise_code (enterprise_code),
    key idx_gis_enterprise_dept_id (dept_id)
) comment = 'GIS企业基础信息表';

-- ----------------------------
-- GIS 河道基础信息表
-- ----------------------------
drop table if exists gis_river;
create table gis_river
(
    river_id        bigint       not null comment '河道ID',
    dept_id         bigint       null comment '所属园区ID（部门ID）',
    river_code      varchar(64)  null comment '河道编号',
    river_name      varchar(128) not null comment '河道名称',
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
    unique key uk_gis_river_code (river_code),
    key idx_gis_river_dept_id (dept_id)
) comment = 'GIS河道基础信息表';

-- ----------------------------
-- GIS 管网基础信息表
-- ----------------------------
drop table if exists gis_pipeline;
create table gis_pipeline
(
    pipeline_id       bigint       not null comment '管网ID',
    dept_id           bigint       null comment '所属园区ID（部门ID）',
    pipeline_code     varchar(64)  null comment '管网编号',
    pipeline_name     varchar(128) not null comment '管网名称',
    pipeline_type     varchar(32)  null comment '管网类型',
    start_node_id     varchar(64)  null comment '起点节点编号',
    end_node_id       varchar(64)  null comment '终点节点编号',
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
    unique key uk_gis_pipeline_code (pipeline_code),
    key idx_gis_pipeline_dept_id (dept_id)
) comment = 'GIS管网基础信息表';

-- ----------------------------
-- GIS 管网运维记录表
-- ----------------------------
drop table if exists gis_pipeline_operation_record;
create table gis_pipeline_operation_record
(
    record_id          bigint        not null comment '运维记录ID',
    pipeline_id        bigint        not null comment '管网ID',
    operation_time     datetime      not null comment '运维时间',
    operation_content  varchar(1000) not null comment '运维内容',
    operation_unit     varchar(128)  null comment '运维单位',
    principal          varchar(64)   null comment '负责人',
    site_image_oss_ids varchar(500)  null comment '现场图片OSS ID列表',
    remark             varchar(500)  null comment '备注',
    create_dept        bigint        null comment '创建部门',
    create_by          bigint        null comment '创建者',
    create_time        datetime      null comment '创建时间',
    update_by          bigint        null comment '更新者',
    update_time        datetime      null comment '更新时间',
    del_flag           char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (record_id),
    key idx_gis_pipeline_operation_record_pipeline_id (pipeline_id),
    key idx_gis_pipeline_operation_record_time (operation_time)
) comment = 'GIS管网运维记录表';

-- ----------------------------
-- GIS 排口信息表
-- ----------------------------
drop table if exists gis_outfall;
create table gis_outfall
(
    outfall_id              bigint       not null comment '排口ID',
    dept_id                 bigint       null comment '所属园区ID（部门ID）',
    outfall_code            varchar(64)  null comment '排口编号',
    outfall_name            varchar(128) not null comment '排口名称',
    enterprise_id           bigint       null comment '所属企业ID',
    river_id                bigint       null comment '接入河道ID',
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
    key idx_gis_outfall_dept_id (dept_id),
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
    dept_id             bigint       null comment '所属园区ID（部门ID）',
    pool_code           varchar(64)  null comment '应急池编号',
    pool_name           varchar(128) not null comment '应急池名称',
    pool_owner_type     varchar(32)  null comment '应急池归属类型',
    enterprise_id       bigint       null comment '所属企业ID',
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
    key idx_gis_emergency_pool_dept_id (dept_id),
    key idx_gis_emergency_pool_enterprise_id (enterprise_id)
) comment = 'GIS应急池信息表';

-- ----------------------------
-- GIS 河道水利设施表
-- ----------------------------
drop table if exists gis_hydraulic_facility;
create table gis_hydraulic_facility
(
    facility_id       bigint       not null comment '水利设施ID',
    dept_id           bigint       null comment '所属园区ID（部门ID）',
    facility_code     varchar(64)  null comment '设施编号',
    facility_name     varchar(128) not null comment '设施名称',
    facility_type     varchar(32)  null comment '设施类型',
    river_id          bigint       null comment '所属河道ID',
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
    key idx_gis_hydraulic_facility_dept_id (dept_id),
    key idx_gis_hydraulic_facility_river_id (river_id)
) comment = 'GIS河道水利设施表';

-- ----------------------------
-- GIS 排水节点表
-- ----------------------------
drop table if exists gis_pipeline_node;
create table gis_pipeline_node
(
    node_id          bigint       not null comment '节点ID',
    dept_id          bigint       null comment '所属园区ID（部门ID）',
    node_code        varchar(64)  null comment '节点编号',
    pipeline_node_name varchar(128) not null comment '节点名称',
    node_type        varchar(32)  null comment '节点类型',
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
    key idx_gis_pipeline_node_dept_id (dept_id)
) comment = 'GIS管网节点表';

-- ----------------------------
-- GIS 监测设备表
-- ----------------------------
drop table if exists gis_monitor_device;
create table gis_monitor_device
(
    device_id         bigint       not null comment '设备ID',
    dept_id           bigint       null comment '所属园区ID（部门ID）',
    device_code       varchar(64)  null comment '设备编号',
    device_name       varchar(128) not null comment '设备名称',
    device_type       varchar(32)  null comment '设备类型',
    device_brand      varchar(64)  null comment '设备品牌',
    device_model      varchar(64)  null comment '设备型号',
    protocol_type     varchar(32)  null comment '协议类型',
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
    key idx_gis_monitor_device_dept_id (dept_id),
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

-- ----------------------------
-- GIS 用户标注点表
-- ----------------------------
drop table if exists gis_marker;
create table gis_marker
(
    marker_id         bigint        not null comment '标注点ID',
    dept_id           bigint        null comment '所属园区ID（部门ID）',
    marker_code       varchar(64)   null comment '标注编号',
    marker_name       varchar(128)  not null comment '标注名称',
    marker_type       varchar(32)   not null comment '标注类型',
    description       varchar(1000) null comment '详细描述',
    enterprise_id     bigint        null comment '所属企业ID',
    longitude         double        null comment '经度',
    latitude          double        null comment '纬度',
    coordinate_system varchar(32)   null comment '坐标系',
    visibility_scope  varchar(32)   not null comment '可见范围',
    process_status    varchar(32)   not null comment '处理状态',
    create_user_id    bigint        null comment '创建人ID',
    marker_time       datetime      null comment '标注时间',
    status            char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500)  null comment '备注',
    create_dept       bigint        null comment '创建部门',
    create_by         bigint        null comment '创建者',
    create_time       datetime      null comment '创建时间',
    update_by         bigint        null comment '更新者',
    update_time       datetime      null comment '更新时间',
    del_flag          char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (marker_id),
    unique key uk_gis_marker_code (marker_code),
    key idx_gis_marker_dept_id (dept_id),
    key idx_gis_marker_enterprise_id (enterprise_id),
    key idx_gis_marker_create_user (create_user_id),
    key idx_gis_marker_type_status (marker_type, process_status),
    key idx_gis_marker_location (longitude, latitude)
) comment = 'GIS用户标注点表';

-- ----------------------------
-- GIS 标注处理记录表
-- ----------------------------
drop table if exists gis_marker_process_record;
create table gis_marker_process_record
(
    record_id       bigint        not null comment '处理记录ID',
    marker_id       bigint        not null comment '标注点ID',
    process_user_id bigint        null comment '处理人ID',
    process_time    datetime      null comment '处理时间',
    process_content varchar(1000) not null comment '处理内容',
    process_result  varchar(500)  null comment '处理结果',
    before_status   varchar(32)   null comment '处理前状态',
    after_status    varchar(32)   not null comment '处理后状态',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (record_id),
    key idx_gis_marker_process_record_marker_id (marker_id),
    key idx_gis_marker_process_record_user_id (process_user_id),
    key idx_gis_marker_process_record_time (process_time)
) comment = 'GIS标注处理记录表';

-- ----------------------------
-- GIS 通用附件表
-- ----------------------------
drop table if exists gis_attachment;
create table gis_attachment
(
    attachment_id   bigint        not null comment '附件ID',
    biz_type        varchar(32)   not null comment '关联业务类型',
    biz_id          varchar(128)  not null comment '关联业务标识，优先使用业务编码',
    attachment_type varchar(64)   not null comment '附件业务类型',
    oss_id          bigint        not null comment 'OSS对象ID',
    thumbnail_oss_id bigint       null comment '缩略图OSS对象ID',
    file_name       varchar(255)  null comment '文件名称',
    file_extension  varchar(32)   null comment '文件扩展名',
    file_size       bigint        null comment '文件大小，单位字节',
    content_type    varchar(128)  null comment '文件MIME类型',
    watermark_text  varchar(1000) null comment '水印文本',
    sort_order      int           not null default 0 comment '排序号',
    status          char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (attachment_id),
    key idx_gis_attachment_biz (biz_type, biz_id, attachment_type),
    key idx_gis_attachment_oss_id (oss_id),
    key idx_gis_attachment_thumbnail_oss_id (thumbnail_oss_id)
) comment = 'GIS通用附件表';

-- ----------------------------
-- GIS 轻量拓扑边关系表
-- ----------------------------
drop table if exists gis_topology_edge;
create table gis_topology_edge
(
    edge_id        bigint       not null comment '拓扑边ID',
    dept_id        bigint       null comment '部门ID',
    source_type    varchar(32)  not null comment '起点对象类型',
    source_id      bigint       not null comment '起点对象ID',
    target_type    varchar(32)  not null comment '终点对象类型',
    target_id      bigint       not null comment '终点对象ID',
    edge_type      varchar(32)  not null comment '关系类型',
    flow_direction varchar(100) null comment '流向描述',
    status         char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark         varchar(500) null comment '备注',
    create_dept    bigint       null comment '创建部门',
    create_by      bigint       null comment '创建者',
    create_time    datetime     null comment '创建时间',
    update_by      bigint       null comment '更新者',
    update_time    datetime     null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (edge_id),
    unique key uk_gis_topology_edge_unique (source_type, source_id, target_type, target_id, edge_type, del_flag),
    key idx_gis_topology_edge_dept_id (dept_id),
    key idx_gis_topology_edge_source (source_type, source_id, status, del_flag),
    key idx_gis_topology_edge_target (target_type, target_id, status, del_flag),
    key idx_gis_topology_edge_type (edge_type, status, del_flag)
) comment = 'GIS轻量拓扑边关系表';

-- ----------------------------
-- GIS 地图图层配置表
-- ----------------------------
drop table if exists gis_map_layer_config;
create table gis_map_layer_config
(
    layer_id        bigint       not null comment '图层ID',
    layer_code      varchar(64)  not null comment '图层编码',
    layer_name      varchar(128) not null comment '图层名称',
    layer_type      varchar(32)  not null comment '图层类型，POINT点，LINE线，POLYGON面',
    biz_type        varchar(64)  not null comment '业务对象类型',
    default_visible char(1)      not null default '1' comment '默认是否显示，0隐藏，1显示',
    icon_url        varchar(255) null comment '图标地址',
    color           varchar(32)  null comment '图层颜色',
    sort_order      int          not null default 0 comment '排序',
    status          char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark          varchar(500) null comment '备注',
    create_dept     bigint       null comment '创建部门',
    create_by       bigint       null comment '创建者',
    create_time     datetime     null comment '创建时间',
    update_by       bigint       null comment '更新者',
    update_time     datetime     null comment '更新时间',
    del_flag        char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (layer_id),
    unique key uk_gis_map_layer_code (layer_code),
    key idx_gis_map_layer_biz_type (biz_type),
    key idx_gis_map_layer_status_sort (status, sort_order)
) comment = 'GIS地图图层配置表';

-- ----------------------------
-- GIS 用户图层偏好表
-- ----------------------------
drop table if exists gis_user_layer_preference;
create table gis_user_layer_preference
(
    preference_id bigint      not null comment '偏好ID',
    user_id       bigint      not null comment '用户ID',
    layer_code    varchar(64) not null comment '图层编码',
    visible       char(1)     not null default '1' comment '是否显示，0隐藏，1显示',
    update_time   datetime    null comment '更新时间',
    primary key (preference_id),
    unique key uk_gis_user_layer_preference (user_id, layer_code),
    key idx_gis_user_layer_preference_user (user_id)
) comment = 'GIS用户图层偏好表';

-- ----------------------------
-- GIS 地图收藏表
-- ----------------------------
drop table if exists gis_map_favorite;
create table gis_map_favorite
(
    favorite_id   bigint       not null comment '收藏ID',
    user_id       bigint       not null comment '用户ID',
    biz_type      varchar(64)  not null comment '业务对象类型',
    biz_id        bigint       not null comment '业务对象ID',
    favorite_name varchar(128) not null comment '收藏名称',
    remark        varchar(500) null comment '备注',
    create_time   datetime     null comment '创建时间',
    update_time   datetime     null comment '更新时间',
    primary key (favorite_id),
    unique key uk_gis_map_favorite_user_biz (user_id, biz_type, biz_id),
    key idx_gis_map_favorite_user (user_id),
    key idx_gis_map_favorite_biz (biz_type, biz_id)
) comment = 'GIS地图收藏表';

insert into gis_map_layer_config values(1762600000000000001, 'enterprise', '企业/排水户', 'POINT', 'ENTERPRISE', '1', '', '#2f80ed', 1, '0', '企业中心点图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000002, 'outfall', '排口', 'POINT', 'OUTFALL', '1', '', '#eb5757', 2, '0', '排口图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000003, 'emergency_pool', '应急池', 'POINT', 'EMERGENCY_POOL', '1', '', '#f2994a', 3, '0', '应急池图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000004, 'river', '河道', 'LINE', 'RIVER', '1', '', '#2d9cdb', 4, '0', '河道图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000005, 'hydraulic_facility', '河道水利设施', 'POINT', 'HYDRAULIC_FACILITY', '1', '', '#27ae60', 5, '0', '河道水利设施图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000006, 'pipeline', '管网', 'LINE', 'PIPELINE', '0', '', '#9b51e0', 6, '0', '管网图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000007, 'pipeline_node', '管网节点', 'POINT', 'PIPELINE_NODE', '0', '', '#56ccf2', 7, '0', '管网节点图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000008, 'monitor_device', '监测设备', 'POINT', 'MONITOR_DEVICE', '1', '', '#6fcf97', 8, '0', '监测设备图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000009, 'marker', '用户标注点', 'POINT', 'MARKER', '1', '', '#f2c94c', 9, '0', '用户标注点图层', null, 1761100000000000001, sysdate(), null, null, '0');

-- ----------------------------
-- GIS 前端菜单初始化数据
-- 依赖 sys_menu 表已由基础脚本创建。
-- ----------------------------
delete from sys_role_menu where menu_id between 1762500000000000000 and 1762500000000000999;
delete from sys_menu where menu_id between 1762500000000000000 and 1762500000000000999;

insert into sys_menu values(1762500000000000010, '首页', 2065264435655626754, 1, 'map-home', 'gisControl/home/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'streamline-ultimate:house-4-bold', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS首页');
insert into sys_menu values(1762500000000010060, '地图弹窗模拟', 2065264435655626754, 6, 'map-popup-simulator', 'gisControl/map-popup-simulator/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'map', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS地图弹窗模拟页面');
insert into sys_menu values(1762500000000000011, '地图查询', 1762500000000000010, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000012, '图层偏好保存', 1762500000000000010, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:preference', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000013, '地图收藏', 1762500000000000010, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:favorite', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000100, '基础数据', 2065264435655626754, 2, 'master-data', null, '', 'N', 'Y', 'M', '0', '0', '', 'database', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS基础数据目录');
insert into sys_menu values(1762500000000000200, '关联数据', 2065264435655626754, 3, 'associated-data', null, '', 'N', 'Y', 'M', '0', '0', '', 'tree', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS关联数据目录');
insert into sys_menu values(1762500000000000300, '设备管理', 2065264435655626754, 4, 'device', null, '', 'N', 'Y', 'M', '0', '0', '', 'monitor', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备管理目录');
insert into sys_menu values(1762500000000000400, '日志审计', 2065264435655626754, 5, 'audit-log', null, '', 'N', 'Y', 'M', '0', '0', '', 'log', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS日志审计目录');

insert into sys_menu values(1762500000000000110, '企业管理', 1762500000000000100, 1, 'enterprise', 'gisControl/enterprise/index', '', 'N', 'Y', 'C', '0', '0', 'gis:enterprise:list', 'build', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS企业管理菜单');
insert into sys_menu values(1762500000000000120, '河道管理', 1762500000000000100, 2, 'river', 'gisControl/river/index', '', 'N', 'Y', 'C', '0', '0', 'gis:river:list', 'guide', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道管理菜单');
insert into sys_menu values(1762500000000000130, '管网管理', 1762500000000000100, 3, 'pipeline', 'gisControl/pipeline/index', '', 'N', 'Y', 'C', '0', '0', 'gis:pipeline:list', 'tree-table', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网管理菜单');
insert into sys_menu values(1762500000000000140, '标注点管理', 1762500000000000100, 4, 'marker', 'gisControl/marker/index', '', 'N', 'Y', 'C', '0', '0', 'gis:marker:list', 'map-pin', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS标注点管理菜单');
insert into sys_menu values(1762500000000000150, '拓扑关系维护', 1762500000000000100, 5, 'topology-edge', 'gisControl/topology-edge/index', '', 'N', 'Y', 'C', '0', '0', 'gis:topology-edge:list', 'share-2', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS拓扑关系维护菜单');

insert into sys_menu values(1762500000000000210, '排口管理', 1762500000000000200, 1, 'outfall', 'gisControl/outfall/index', '', 'N', 'Y', 'C', '0', '0', 'gis:outfall:list', 'form', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口管理菜单');
insert into sys_menu values(1762500000000000220, '应急池管理', 1762500000000000200, 2, 'emergency-pool', 'gisControl/emergency-pool/index', '', 'N', 'Y', 'C', '0', '0', 'gis:emergencyPool:list', 'dict', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池管理菜单');
insert into sys_menu values(1762500000000000230, '水利设施管理', 1762500000000000200, 3, 'hydraulic-facility', 'gisControl/hydraulic-facility/index', '', 'N', 'Y', 'C', '0', '0', 'gis:hydraulicFacility:list', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS水利设施管理菜单');
insert into sys_menu values(1762500000000000240, '节点管理', 1762500000000000200, 4, 'pipeline-node', 'gisControl/pipeline-node/index', '', 'N', 'Y', 'C', '0', '0', 'gis:pipelineNode:list', 'tree', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点管理菜单');

insert into sys_menu values(1762500000000000310, '监测设备管理', 1762500000000000300, 1, 'monitor-device', 'gisControl/monitor-device/index', '', 'N', 'Y', 'C', '0', '0', 'gis:monitor-device:list', 'online', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测设备管理菜单');
insert into sys_menu values(1762500000000000320, '设备绑定管理', 1762500000000000300, 2, 'device-bind', 'gisControl/device-bind/index', '', 'N', 'Y', 'C', '0', '0', 'gis:device-bind:list', 'peoples', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备绑定管理菜单');

insert into sys_menu values(1762500000000000410, '导入日志', 1762500000000000400, 1, 'import-log', 'gisControl/import-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:import-log:list', 'upload', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导入日志菜单');
insert into sys_menu values(1762500000000000420, '导出日志', 1762500000000000400, 2, 'export-log', 'gisControl/export-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:export-log:list', 'download', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导出日志菜单');
insert into sys_menu values(1762500000000000430, '变更日志', 1762500000000000400, 3, 'change-log', 'gisControl/change-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:change-log:list', 'form', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS变更日志菜单');

insert into sys_menu values(1762500000000000111, '企业查询', 1762500000000000110, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000112, '企业新增', 1762500000000000110, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000113, '企业修改', 1762500000000000110, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000114, '企业状态', 1762500000000000110, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000115, '企业删除', 1762500000000000110, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000116, '企业导入', 1762500000000000110, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000117, '企业导出', 1762500000000000110, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000121, '河道查询', 1762500000000000120, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000122, '河道新增', 1762500000000000120, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000123, '河道修改', 1762500000000000120, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000124, '河道状态', 1762500000000000120, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000125, '河道删除', 1762500000000000120, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000126, '河道导入', 1762500000000000120, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000127, '河道导出', 1762500000000000120, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000151, '拓扑关系查询', 1762500000000000150, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000152, '拓扑关系新增', 1762500000000000150, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000153, '拓扑关系修改', 1762500000000000150, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000154, '拓扑关系删除', 1762500000000000150, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000155, '拓扑关系导出', 1762500000000000150, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000156, '拓扑关系状态', 1762500000000000150, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000157, '拓扑查询接口', 1762500000000000150, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000131, '管网查询', 1762500000000000130, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000132, '管网新增', 1762500000000000130, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000133, '管网修改', 1762500000000000130, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000134, '管网状态', 1762500000000000130, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000135, '管网删除', 1762500000000000130, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000136, '管网导入', 1762500000000000130, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000137, '管网导出', 1762500000000000130, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000138, '管网运维记录查询', 1762500000000000130, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:operationRecord:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000139, '管网运维记录新增', 1762500000000000130, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:operationRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000141, '标注点查询', 1762500000000000140, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000142, '标注点新增', 1762500000000000140, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000143, '标注点修改', 1762500000000000140, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000144, '标注点状态', 1762500000000000140, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000145, '标注点删除', 1762500000000000140, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000146, '标注处理记录查询', 1762500000000000140, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:processRecord:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000147, '标注处理记录新增', 1762500000000000140, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:marker:processRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000501, '通用附件查询', 2065264435655626754, 91, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000502, '通用附件上传', 2065264435655626754, 92, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:upload', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000503, '通用附件下载', 2065264435655626754, 93, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:download', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000504, '通用附件删除', 2065264435655626754, 94, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000211, '排口查询', 1762500000000000210, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000212, '排口新增', 1762500000000000210, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000213, '排口修改', 1762500000000000210, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000214, '排口状态', 1762500000000000210, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000215, '排口删除', 1762500000000000210, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000216, '排口导入', 1762500000000000210, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000217, '排口导出', 1762500000000000210, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000221, '应急池查询', 1762500000000000220, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000222, '应急池新增', 1762500000000000220, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000223, '应急池修改', 1762500000000000220, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000224, '应急池状态', 1762500000000000220, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000225, '应急池删除', 1762500000000000220, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000226, '应急池导入', 1762500000000000220, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000227, '应急池导出', 1762500000000000220, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:emergencyPool:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000231, '水利设施查询', 1762500000000000230, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000232, '水利设施新增', 1762500000000000230, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000233, '水利设施修改', 1762500000000000230, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000234, '水利设施状态', 1762500000000000230, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000235, '水利设施删除', 1762500000000000230, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000236, '水利设施导入', 1762500000000000230, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000237, '水利设施导出', 1762500000000000230, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:hydraulicFacility:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000241, '节点查询', 1762500000000000240, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000242, '节点新增', 1762500000000000240, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000243, '节点修改', 1762500000000000240, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000244, '节点状态', 1762500000000000240, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000245, '节点删除', 1762500000000000240, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000246, '节点导入', 1762500000000000240, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000247, '节点导出', 1762500000000000240, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipelineNode:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000311, '监测设备查询', 1762500000000000310, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000312, '监测设备新增', 1762500000000000310, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000313, '监测设备修改', 1762500000000000310, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000314, '监测设备状态', 1762500000000000310, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000315, '监测设备删除', 1762500000000000310, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000316, '监测设备导入', 1762500000000000310, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000317, '监测设备导出', 1762500000000000310, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitor-device:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000321, '设备绑定查询', 1762500000000000320, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000322, '设备绑定新增', 1762500000000000320, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000323, '设备绑定状态', 1762500000000000320, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000324, '设备绑定删除', 1762500000000000320, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000325, '设备绑定导入', 1762500000000000320, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000326, '设备绑定导出', 1762500000000000320, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000431, '变更日志查询', 1762500000000000430, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:change-log:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- GIS 一期前端字典初始化数据
-- 依赖 sys_dict_type、sys_dict_data 表已由基础脚本创建。
-- ----------------------------
delete from sys_dict_data where dict_type in (
    'gis_common_status',
    'gis_river_level',
    'gis_pipeline_type',
    'gis_pipeline_material',
    'gis_outfall_type',
    'gis_outfall_discharge_type',
    'gis_emergency_pool_owner_type',
    'gis_emergency_pool_available_status',
    'gis_hydraulic_facility_type',
    'gis_pipeline_node_type',
    'gis_device_type',
    'gis_device_protocol_type',
    'gis_device_health_status',
    'gis_device_bind_target_type',
    'gis_device_bind_status',
    'gis_import_result_status',
    'gis_export_result_status',
    'gis_change_operation_type',
    'gis_marker_type',
    'gis_marker_process_status',
    'gis_marker_visibility_scope',
    'gis_topology_object_type',
    'gis_topology_edge_type',
    'gis_attachment_type'
);
delete from sys_dict_type where dict_type in (
    'gis_common_status',
    'gis_river_level',
    'gis_pipeline_type',
    'gis_pipeline_material',
    'gis_outfall_type',
    'gis_outfall_discharge_type',
    'gis_emergency_pool_owner_type',
    'gis_emergency_pool_available_status',
    'gis_hydraulic_facility_type',
    'gis_pipeline_node_type',
    'gis_device_type',
    'gis_device_protocol_type',
    'gis_device_health_status',
    'gis_device_bind_target_type',
    'gis_device_bind_status',
    'gis_import_result_status',
    'gis_export_result_status',
    'gis_change_operation_type',
    'gis_marker_type',
    'gis_marker_process_status',
    'gis_marker_visibility_scope',
    'gis_topology_object_type',
    'gis_topology_edge_type',
    'gis_attachment_type'
);

insert into sys_dict_type values(1762510000000000001, 'GIS通用状态', 'gis_common_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用业务状态');
insert into sys_dict_type values(1762510000000000002, 'GIS河道等级', 'gis_river_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道等级');
insert into sys_dict_type values(1762510000000000003, 'GIS管网类型', 'gis_pipeline_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网类型');
insert into sys_dict_type values(1762510000000000023, 'GIS管材', 'gis_pipeline_material', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网管材');
insert into sys_dict_type values(1762510000000000004, 'GIS排口类型', 'gis_outfall_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口类型');
insert into sys_dict_type values(1762510000000000005, 'GIS排放类型', 'gis_outfall_discharge_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口排放类型');
insert into sys_dict_type values(1762510000000000006, 'GIS应急池归属类型', 'gis_emergency_pool_owner_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池归属类型');
insert into sys_dict_type values(1762510000000000007, 'GIS应急池可用状态', 'gis_emergency_pool_available_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池可用状态');
insert into sys_dict_type values(1762510000000000008, 'GIS水利设施类型', 'gis_hydraulic_facility_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道水利设施类型');
insert into sys_dict_type values(1762510000000000009, 'GIS节点类型', 'gis_pipeline_node_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点类型');
insert into sys_dict_type values(1762510000000000010, 'GIS监测设备类型', 'gis_device_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测设备类型');
insert into sys_dict_type values(1762510000000000011, 'GIS设备协议类型', 'gis_device_protocol_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备协议类型');
insert into sys_dict_type values(1762510000000000012, 'GIS设备健康状态', 'gis_device_health_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备健康状态');
insert into sys_dict_type values(1762510000000000013, 'GIS设备绑定对象类型', 'gis_device_bind_target_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备绑定对象类型');
insert into sys_dict_type values(1762510000000000014, 'GIS设备绑定状态', 'gis_device_bind_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备绑定状态');
insert into sys_dict_type values(1762510000000000015, 'GIS导入结果状态', 'gis_import_result_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导入结果状态');
insert into sys_dict_type values(1762510000000000016, 'GIS导出结果状态', 'gis_export_result_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导出结果状态');
insert into sys_dict_type values(1762510000000000017, 'GIS变更操作类型', 'gis_change_operation_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS业务变更操作类型');
insert into sys_dict_type values(1762510000000000018, 'GIS标注点类型', 'gis_marker_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS用户标注点类型');
insert into sys_dict_type values(1762510000000000019, 'GIS标注点处理状态', 'gis_marker_process_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS用户标注点处理状态');
insert into sys_dict_type values(1762510000000000020, 'GIS标注点可见范围', 'gis_marker_visibility_scope', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS用户标注点可见范围');
insert into sys_dict_type values(1762510000000000021, 'GIS拓扑对象类型', 'gis_topology_object_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS轻量拓扑对象类型');
insert into sys_dict_type values(1762510000000000022, 'GIS拓扑关系类型', 'gis_topology_edge_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS轻量拓扑关系类型');
insert into sys_dict_type values(1762510000000000024, 'GIS附件业务类型', 'gis_attachment_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件业务用途类型');

insert into sys_dict_data values(1762520000000000001, 1, '启用', '0', 'gis_common_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '启用');
insert into sys_dict_data values(1762520000000000002, 2, '禁用', '1', 'gis_common_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '禁用');
insert into sys_dict_data values(1762520000000000011, 1, '主干河道', 'MAIN', 'gis_river_level', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '主干河道');
insert into sys_dict_data values(1762520000000000012, 2, '支流河道', 'BRANCH', 'gis_river_level', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '支流河道');
insert into sys_dict_data values(1762520000000000013, 3, '内河', 'INTERNAL', 'gis_river_level', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '内河');
insert into sys_dict_data values(1762520000000000014, 4, '其他', 'OTHER', 'gis_river_level', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他');
insert into sys_dict_data values(1762520000000000021, 1, '雨水', 'RAIN', 'gis_pipeline_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨水管网');
insert into sys_dict_data values(1762520000000000022, 2, '污水', 'SEWAGE', 'gis_pipeline_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污水管网');
insert into sys_dict_data values(1762520000000000023, 3, '合流', 'COMBINED', 'gis_pipeline_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合流管网');
insert into sys_dict_data values(1762520000000000024, 4, '小区', 'COMMUNITY', 'gis_pipeline_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小区管网');
insert into sys_dict_data values(1762520000000000221, 1, 'PVC', 'PVC', 'gis_pipeline_material', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'PVC');
insert into sys_dict_data values(1762520000000000222, 2, 'HDPE', 'HDPE', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HDPE');
insert into sys_dict_data values(1762520000000000223, 3, '砼', '砼', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '砼');
insert into sys_dict_data values(1762520000000000224, 4, '波纹管', '波纹管', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '波纹管');
insert into sys_dict_data values(1762520000000000225, 5, '钢', '钢', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '钢');
insert into sys_dict_data values(1762520000000000226, 6, 'PE', 'PE', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'PE');
insert into sys_dict_data values(1762520000000000227, 7, '砖石', '砖石', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '砖石');
insert into sys_dict_data values(1762520000000000228, 8, '玻璃钢', '玻璃钢', 'gis_pipeline_material', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '玻璃钢');
insert into sys_dict_data values(1762520000000000031, 1, '雨水', 'RAIN', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨水排口');
insert into sys_dict_data values(1762520000000000032, 2, '污水', 'SEWAGE', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污水排口');
insert into sys_dict_data values(1762520000000000033, 3, '合流', 'COMBINED', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合流排口');
insert into sys_dict_data values(1762520000000000034, 4, '应急', 'EMERGENCY', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急排口');
insert into sys_dict_data values(1762520000000000041, 1, '连续', 'CONTINUOUS', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续排放');
insert into sys_dict_data values(1762520000000000042, 2, '间歇', 'INTERMITTENT', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '间歇排放');
insert into sys_dict_data values(1762520000000000043, 3, '应急', 'EMERGENCY', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急排放');
insert into sys_dict_data values(1762520000000000051, 1, '企业', 'ENTERPRISE', 'gis_emergency_pool_owner_type', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业应急池');
insert into sys_dict_data values(1762520000000000052, 2, '公共', 'PUBLIC', 'gis_emergency_pool_owner_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '公共应急池');
insert into sys_dict_data values(1762520000000000061, 1, '可用', 'AVAILABLE', 'gis_emergency_pool_available_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '可用');
insert into sys_dict_data values(1762520000000000062, 2, '已满', 'FULL', 'gis_emergency_pool_available_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已满');
insert into sys_dict_data values(1762520000000000063, 3, '维修中', 'MAINTENANCE', 'gis_emergency_pool_available_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '维修中');
insert into sys_dict_data values(1762520000000000064, 4, '禁用', 'DISABLED', 'gis_emergency_pool_available_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '禁用');
insert into sys_dict_data values(1762520000000000071, 1, '闸门', 'GATE', 'gis_hydraulic_facility_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '闸门');
insert into sys_dict_data values(1762520000000000072, 2, '泵站', 'PUMP_STATION', 'gis_hydraulic_facility_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '泵站');
insert into sys_dict_data values(1762520000000000073, 3, '其他', 'OTHER', 'gis_hydraulic_facility_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他设施');
insert into sys_dict_data values(1762520000000000081, 1, '检查井', 'INSPECTION_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检查井');
insert into sys_dict_data values(1762520000000000082, 2, '雨水井', 'RAIN_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨水井');
insert into sys_dict_data values(1762520000000000083, 3, '污水井', 'SEWAGE_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污水井');
insert into sys_dict_data values(1762520000000000084, 4, '其他', 'OTHER', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他节点');
insert into sys_dict_data values(1762520000000000085, 5, '管网端点', 'PIPELINE_ENDPOINT', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网端点');
insert into sys_dict_data values(1762520000000000091, 1, '流量仪', 'FLOW', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '流量仪');
insert into sys_dict_data values(1762520000000000092, 2, '水质仪', 'WATER_QUALITY', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水质仪');
insert into sys_dict_data values(1762520000000000093, 3, '液位计', 'LEVEL', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '液位计');
insert into sys_dict_data values(1762520000000000094, 4, '雨量计', 'RAINFALL', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨量计');
insert into sys_dict_data values(1762520000000000095, 5, '视频', 'VIDEO', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '视频设备');
insert into sys_dict_data values(1762520000000000096, 6, '泵站设备', 'PUMP_STATION', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '泵站设备');
insert into sys_dict_data values(1762520000000000097, 7, '闸门设备', 'GATE', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '闸门设备');
insert into sys_dict_data values(1762520000000000098, 8, '其他', 'OTHER', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他设备');
insert into sys_dict_data values(1762520000000000101, 1, 'HTTP', 'HTTP', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTP协议');
insert into sys_dict_data values(1762520000000000102, 2, 'MQTT', 'MQTT', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT协议');
insert into sys_dict_data values(1762520000000000103, 3, 'Modbus', 'MODBUS', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus协议');
insert into sys_dict_data values(1762520000000000104, 4, 'WebSocket', 'WEBSOCKET', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket协议');
insert into sys_dict_data values(1762520000000000105, 5, 'GB28181', 'GB28181', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181协议');
insert into sys_dict_data values(1762520000000000106, 6, '其他', 'OTHER', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他协议');
insert into sys_dict_data values(1762520000000000111, 1, '在线', 'ONLINE', 'gis_device_health_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '在线');
insert into sys_dict_data values(1762520000000000112, 2, '离线', 'OFFLINE', 'gis_device_health_status', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '离线');
insert into sys_dict_data values(1762520000000000113, 3, '异常', 'ABNORMAL', 'gis_device_health_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '异常');
insert into sys_dict_data values(1762520000000000114, 4, '故障', 'FAULT', 'gis_device_health_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '故障');
insert into sys_dict_data values(1762520000000000121, 1, '企业', 'ENTERPRISE', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业');
insert into sys_dict_data values(1762520000000000122, 2, '排口', 'OUTFALL', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000123, 3, '应急池', 'EMERGENCY_POOL', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急池');
insert into sys_dict_data values(1762520000000000124, 4, '河道', 'RIVER', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000125, 5, '水利设施', 'HYDRAULIC_FACILITY', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水利设施');
insert into sys_dict_data values(1762520000000000126, 6, '管网', 'PIPELINE', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000127, 7, '管网节点', 'PIPELINE_NODE', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点');
insert into sys_dict_data values(1762520000000000128, 8, '实测点', 'MEASURE_POINT', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '实测点');
insert into sys_dict_data values(1762520000000000131, 1, '启用', '0', 'gis_device_bind_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '启用');
insert into sys_dict_data values(1762520000000000132, 2, '解除', '1', 'gis_device_bind_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '解除');
insert into sys_dict_data values(1762520000000000141, 1, '成功', 'SUCCESS', 'gis_import_result_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导入成功');
insert into sys_dict_data values(1762520000000000142, 2, '失败', 'FAIL', 'gis_import_result_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导入失败');
insert into sys_dict_data values(1762520000000000151, 1, '成功', 'SUCCESS', 'gis_export_result_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导出成功');
insert into sys_dict_data values(1762520000000000152, 2, '失败', 'FAIL', 'gis_export_result_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导出失败');
insert into sys_dict_data values(1762520000000000161, 1, '新增', 'INSERT', 'gis_change_operation_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '新增');
insert into sys_dict_data values(1762520000000000162, 2, '修改', 'UPDATE', 'gis_change_operation_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '修改');
insert into sys_dict_data values(1762520000000000163, 3, '删除', 'DELETE', 'gis_change_operation_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '删除');
insert into sys_dict_data values(1762520000000000164, 4, '启用', 'ENABLE', 'gis_change_operation_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '启用');
insert into sys_dict_data values(1762520000000000165, 5, '禁用', 'DISABLE', 'gis_change_operation_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '禁用');
insert into sys_dict_data values(1762520000000000166, 6, '导入', 'IMPORT', 'gis_change_operation_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导入');
insert into sys_dict_data values(1762520000000000167, 7, '导出', 'EXPORT', 'gis_change_operation_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导出');
insert into sys_dict_data values(1762520000000000171, 1, '问题点', 'PROBLEM', 'gis_marker_type', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '问题点');
insert into sys_dict_data values(1762520000000000172, 2, '巡查点', 'INSPECTION', 'gis_marker_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '巡查点');
insert into sys_dict_data values(1762520000000000173, 3, '隐患点', 'RISK', 'gis_marker_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '隐患点');
insert into sys_dict_data values(1762520000000000174, 4, '应急处置点', 'EMERGENCY', 'gis_marker_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急处置点');
insert into sys_dict_data values(1762520000000000175, 5, '其他', 'OTHER', 'gis_marker_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他');
insert into sys_dict_data values(1762520000000000181, 1, '待处理', 'PENDING', 'gis_marker_process_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待处理');
insert into sys_dict_data values(1762520000000000182, 2, '处理中', 'PROCESSING', 'gis_marker_process_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '处理中');
insert into sys_dict_data values(1762520000000000183, 3, '已处理', 'PROCESSED', 'gis_marker_process_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已处理');
insert into sys_dict_data values(1762520000000000184, 4, '已关闭', 'CLOSED', 'gis_marker_process_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已关闭');
insert into sys_dict_data values(1762520000000000191, 1, '仅自己可见', 'PRIVATE', 'gis_marker_visibility_scope', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '仅自己可见');
insert into sys_dict_data values(1762520000000000192, 2, '同企业用户可见', 'ENTERPRISE', 'gis_marker_visibility_scope', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '同企业用户可见');
insert into sys_dict_data values(1762520000000000193, 3, '园区内可见', 'PARK', 'gis_marker_visibility_scope', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '园区内可见');
insert into sys_dict_data values(1762520000000000194, 4, '全平台可见', 'PUBLIC', 'gis_marker_visibility_scope', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '全平台可见');
insert into sys_dict_data values(1762520000000000201, 1, '排口', 'OUTFALL', 'gis_topology_object_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000202, 2, '管网节点', 'PIPELINE_NODE', 'gis_topology_object_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点');
insert into sys_dict_data values(1762520000000000203, 3, '管网', 'PIPELINE', 'gis_topology_object_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000211, 1, '上游', 'UPSTREAM', 'gis_topology_edge_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '上游');
insert into sys_dict_data values(1762520000000000212, 2, '下游', 'DOWNSTREAM', 'gis_topology_edge_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '下游');
insert into sys_dict_data values(1762520000000000213, 3, '接入', 'CONNECT_TO', 'gis_topology_edge_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接入');
insert into sys_dict_data values(1762520000000000214, 4, '排向', 'DRAIN_TO', 'gis_topology_edge_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排向');
insert into sys_dict_data values(1762520000000000215, 5, '关联', 'RELATED', 'gis_topology_edge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关联');
insert into sys_dict_data values(1762520000000000231, 1, '标注图片', 'MARKER_IMAGE', 'gis_attachment_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标注现场图片');
insert into sys_dict_data values(1762520000000000232, 2, '企业附件', 'ENTERPRISE_ATTACHMENT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业业务附件');
insert into sys_dict_data values(1762520000000000233, 3, '设计图纸', 'DESIGN_DRAWING', 'gis_attachment_type', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网或设施设计图纸');
insert into sys_dict_data values(1762520000000000234, 4, '验收报告', 'ACCEPTANCE_REPORT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '工程验收报告');
insert into sys_dict_data values(1762520000000000235, 5, '运维记录', 'OPERATION_RECORD', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设施运维记录');
insert into sys_dict_data values(1762520000000000236, 6, '内部资料', 'INTERNAL_MATERIAL', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '内部使用资料');
insert into sys_dict_data values(1762520000000000237, 7, '对外文件', 'EXTERNAL_FILE', 'gis_attachment_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '对外提供文件');
insert into sys_dict_data values(1762520000000000238, 8, '其他附件', 'OTHER', 'gis_attachment_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他附件');


-- ----------------------------
-- GIS 图层发布表
-- ----------------------------
DROP TABLE IF EXISTS `gis_layer`;
CREATE TABLE `gis_layer`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '000000' COMMENT '租户编号',
  `layer_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '图层编码',
  `layer_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '图层名称',
  `workspace` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'GeoServer 工作区',
  `publish_shp_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '发布用 shp 文件路径',
  `geometry_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'POINT/LINESTRING/POLYGON',
  `srs` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'EPSG:4326' COMMENT '坐标系',
  `style_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'GeoServer 样式名称',
  `visible` tinyint(1) NULL DEFAULT 1 COMMENT '是否可见',
  `opacity` decimal(5, 2) NULL DEFAULT 1.00 COMMENT '透明度',
  `published` tinyint(1) NULL DEFAULT 0 COMMENT '是否已发布',
  `version` bigint NULL DEFAULT 1 COMMENT '版本号，用于前端刷新缓存',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
  `create_dept` bigint NULL DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint NULL DEFAULT NULL COMMENT '创建者',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` bigint NULL DEFAULT NULL COMMENT '更新者',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '0' COMMENT '删除标志',
  `oss_id` bigint NULL DEFAULT NULL COMMENT 'geoJson文件',
  `preview_url` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'GeoServer WMS 预览地址',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_gis_layer_visible`(`visible` ASC) USING BTREE,
  INDEX `idx_gis_layer_published`(`published` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2070061488038490114 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'GIS 图层发布配置表' ROW_FORMAT = Dynamic;

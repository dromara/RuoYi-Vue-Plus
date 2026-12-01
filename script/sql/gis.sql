-- ----------------------------
-- GIS 排水户基础信息表
-- ----------------------------
drop table if exists gis_enterprise;
create table gis_enterprise
(
    enterprise_id                 bigint       not null comment '排水户ID',
    dept_id                       bigint       null comment '所属园区ID（部门ID）',
    enterprise_code               varchar(64)  null comment '排水户编号',
    enterprise_name               varchar(128) not null comment '排水户名称',
    enterprise_type               varchar(32)  not null default 'COMPANY' comment '排水户类型，COMPANY公司，RESIDENTIAL小区，PUBLIC公建',
    drainage_user_level           varchar(32)  not null default 'NORMAL' comment '排水户等级，NORMAL一般，KEY重点',
    credit_code                   varchar(64)  null comment '统一社会信用代码',
    industry                      varchar(64)  null comment '所属行业',
    address                       varchar(255) null comment '排水户地址',
    legal_person                  varchar(64)  null comment '法定代表人',
    contact_person                varchar(64)  null comment '联系人',
    contact_phone                 varchar(32)  null comment '联系电话',
    email                         varchar(128) null comment '邮箱',
    drainage_permit_no            varchar(64)  null comment '排水许可编号',
    drainage_permit_start_date    date         null comment '排水许可开始日期',
    drainage_permit_end_date      date         null comment '排水许可结束日期',
    boundary_json                 text         null comment '排水户边界JSON',
    longitude                     double(10, 6) null comment '中心点经度',
    latitude                      double(10, 6) null comment '中心点纬度',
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
) comment = 'GIS排水户基础信息表';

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
    boundary_json   text         null comment '河道边界JSON',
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
    owner_type        varchar(32)  null comment '归属信息',
    region_name       varchar(128) null comment '所属区域名称',
    start_node_id     varchar(64)  null comment '起点节点编号',
    end_node_id       varchar(64)  null comment '终点节点编号',
    total_length      double       null comment '总长度',
    pipe_diameter     double       null comment '管径',
    pipe_material     varchar(64)  null comment '管材',
    start_burial_depth double      null comment '起点埋深',
    end_burial_depth   double      null comment '终点埋深',
    flow_direction    varchar(255) null comment '流向描述',
    line_json         text         null comment '管线JSON',
    construction_date date         null comment '建设时间',
    acceptance_date   date         null comment '竣工验收时间',
    construction_method varchar(32) null comment '施工方式',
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
-- GIS 要素运维记录表
-- ----------------------------
drop table if exists gis_operation_record;
create table gis_operation_record
(
    record_id          bigint        not null comment '运维记录ID',
    biz_type           varchar(32)   not null comment 'GIS要素类型',
    biz_id             bigint        not null comment 'GIS要素ID',
    operation_time     datetime      not null comment '运维时间',
    operation_content  varchar(1000) not null comment '运维内容',
    operation_unit     varchar(128)  null comment '运维单位',
    principal          varchar(64)   null comment '负责人',
    remark             varchar(500)  null comment '备注',
    create_dept        bigint        null comment '创建部门',
    create_by          bigint        null comment '创建者',
    create_time        datetime      null comment '创建时间',
    update_by          bigint        null comment '更新者',
    update_time        datetime      null comment '更新时间',
    del_flag           char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (record_id),
    key idx_gis_operation_record_biz (biz_type, biz_id),
    key idx_gis_operation_record_time (operation_time)
) comment = 'GIS要素运维记录表';

-- ----------------------------
-- GIS 检测记录表
-- ----------------------------
drop table if exists gis_inspection_record;
create table gis_inspection_record
(
    inspection_id             bigint        not null comment '检测记录ID',
    biz_type                  varchar(32)   not null comment '关联对象类型，PIPELINE管网、PIPELINE_NODE管网节点',
    biz_id                    bigint        not null comment '关联对象ID',
    node_defect_types         varchar(500)  null comment '节点缺陷类型编码集合',
    structural_defect_names   varchar(1000) null comment '结构性缺陷名称编码集合',
    structural_defect_count   int           null comment '结构性缺陷数量',
    structural_defect_level   varchar(32)   null comment '结构性缺陷级别',
    functional_defect_names   varchar(1000) null comment '功能性缺陷名称编码集合',
    functional_defect_count   int           null comment '功能性缺陷数量',
    functional_defect_level   varchar(32)   null comment '功能性缺陷级别',
    inspection_unit           varchar(200)  null comment '检测单位',
    inspection_time           datetime      null comment '检测时间',
    remark                    varchar(500)  null comment '备注',
    create_dept               bigint        null comment '创建部门',
    create_by                 bigint        null comment '创建者',
    create_time               datetime      null comment '创建时间',
    update_by                 bigint        null comment '更新者',
    update_time               datetime      null comment '更新时间',
    del_flag                  char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (inspection_id),
    unique key uk_gis_inspection_record_biz (biz_type, biz_id),
    key idx_gis_inspection_record_time (inspection_time)
) comment = 'GIS检测记录表';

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
    outfall_node_code       varchar(64)  not null comment '节点编号',
    target_type             varchar(32)  null comment '所属对象类型，参考GIS排口所属对象类型字典：RIVER河道，PUBLIC公建，RESIDENTIAL小区，COMPANY企业',
    target_id               bigint       null comment '所属对象ID',
    outfall_type            varchar(32)  null comment '排口类型',
    discharge_type          varchar(32)  null comment '排放类型',
    discharge_destination   varchar(255) null comment '排放去向',
    stake_no                varchar(64)  null comment '河道桩号',
    pipe_diameter           double       null comment '管径',
    pipe_bottom_elevation   double       null comment '管底高程',
    design_discharge        double       null comment '设计排放量',
    permitted_discharge     double       null comment '许可排放量',
    longitude               double(10, 6) null comment '经度',
    latitude                double(10, 6) null comment '纬度',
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
    unique key uk_gis_outfall_node_code (outfall_node_code),
    key idx_gis_outfall_dept_id (dept_id),
    key idx_gis_outfall_target (target_type, target_id)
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
    longitude           double(10, 6) null comment '经度',
    latitude            double(10, 6) null comment '纬度',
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
    longitude         double(10, 6) null comment '经度',
    latitude          double(10, 6) null comment '纬度',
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
    owner_type       varchar(32)  null comment '归属信息',
    region_name      varchar(128) null comment '所属区域名称',
    longitude        double(10, 6) null comment '经度',
    latitude         double(10, 6) null comment '纬度',
    well_depth       double       null comment '井深',
    pipe_diameter    double       null comment '管径',
    material         varchar(64)  null comment '材质',
    chamber_size     varchar(64)  null comment '井室尺寸',
    chamber_type     varchar(32)  null comment '井室类型',
    bottom_elevation double       null comment '井底高程',
    ground_elevation double       null comment '地面高程',
    construction_date date         null comment '建设时间',
    full_water       varchar(32)  null comment '是否满水',
    survey_unit      varchar(128) null comment '探测单位',
    survey_date      date         null comment '探测日期',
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
    device_type       varchar(128) null comment '设备类型，多个用英文逗号分隔',
    device_brand      varchar(64)  not null comment '设备品牌',
    device_model      varchar(64)  not null comment '设备型号',
    protocol_type     varchar(32)  null comment '协议类型',
    access_config_id  bigint       null comment '默认接入配置ID',
    report_log_enabled char(1)     not null default '0' comment '是否记录上报记录，0是，1否',
    longitude         double(10, 6) null comment '经度',
    latitude          double(10, 6) null comment '纬度',
    install_date      date         null comment '安装日期',
    address           varchar(255) null comment '位置描述',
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
    key idx_gis_monitor_device_access_config (access_config_id),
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
-- GIS 设备接入配置表
-- ----------------------------
drop table if exists gis_device_access_config;
create table gis_device_access_config
(
    config_id         bigint        not null comment '配置ID',
    config_code       varchar(64)   not null comment '配置编号',
    config_name       varchar(128)  not null comment '配置名称',
    access_mode       varchar(32)   not null comment '接入模式',
    protocol_type     varchar(32)   not null comment '协议类型',
    endpoint_url      varchar(500)  null comment '接口地址或连接地址',
    auth_type         varchar(32)   not null comment '认证方式',
    auth_config       varchar(2000) null comment '认证配置',
    collect_interval  int           null comment '采集间隔，单位秒',
    timeout_seconds   int           null comment '超时时间，单位秒',
    retry_count       int           null comment '重试次数',
    report_log_enabled char(1)      not null default '0' comment '是否记录上报记录，0是，1否',
    last_test_time    datetime      null comment '最近测试时间',
    last_test_result  varchar(32)   null comment '最近测试结果',
    enabled           char(1)       not null default '0' comment '是否启用，0启用，1停用',
    status            char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500)  null comment '备注',
    create_dept       bigint        null comment '创建部门',
    create_by         bigint        null comment '创建者',
    create_time       datetime      null comment '创建时间',
    update_by         bigint        null comment '更新者',
    update_time       datetime      null comment '更新时间',
    del_flag          char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (config_id),
    unique key uk_gis_device_access_config_code (config_code),
    key idx_gis_device_access_config_protocol (protocol_type),
    key idx_gis_device_access_config_enabled (enabled)
) comment = 'GIS设备接入配置表';

insert into gis_device_access_config values(1762530000000000602, 'HTTP_GENERIC_JSON', '通用HTTP JSON主动上报', 'DIRECT', 'HTTP', '/data/upload', 'NONE', null, null, 10, 0, '0', null, null, '0', '0', '字段扁平的HTTP JSON设备可通过通用适配器写入监测数据。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_device_access_config values(1762530000000000603, 'HJ212_2017_TCP', 'HJ 212-2017 TCP主动上报', 'DIRECT', 'HJ212', 'tcp://0.0.0.0:9021', 'NONE', null, null, 30, 0, '0', null, null, '0', '0', 'HJ 212-2017标准TCP长连接设备主动上报。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_device_access_config values(1762530000000000606, 'SL651_2014_TCP', 'SL 651-2014 TCP主动上报', 'DIRECT', 'SL651', 'tcp://0.0.0.0:9022', 'NONE', null, null, 30, 0, '0', null, null, '0', '0', 'SL 651-2014水文监测数据通信规约TCP长连接设备主动上报。', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0');

-- ----------------------------
-- GIS 设备控制动作配置表
-- ----------------------------
drop table if exists gis_device_control_action;
create table gis_device_control_action
(
    action_config_id             bigint        not null comment '控制动作配置ID',
    device_type                 varchar(32)   null comment '设备类型作用域',
    device_id                   bigint        null comment '设备ID作用域',
    access_config_id            bigint        null comment '接入配置ID作用域',
    device_brand                varchar(64)   null comment '设备品牌作用域',
    device_model                varchar(64)   null comment '设备型号作用域',
    action_code                 varchar(128)  not null comment '设备动作编码',
    action_name                 varchar(128)  not null comment '设备动作名称',
    adapter_code                varchar(64)   not null comment '协议适配器编码',
    priority                    int           not null default 0 comment '动作匹配优先级',
    parameter_schema            text          null comment '请求参数JSON Schema',
    endpoint_template           varchar(500)  null comment '请求端点模板',
    request_meta                text          null comment '请求元数据模板',
    request_template            text          not null comment '请求载荷模板',
    reply_rule                  text          null comment '回执规则配置',
    timeout_seconds             int           null comment '超时时间，单位秒',
    retry_count                 int           null comment '最大重试次数',
    state_confirmation_required char(1)       not null default '1' comment '是否需要设备状态确认，0是，1否',
    state_confirmation_adapter_code varchar(64) null comment '状态确认规则适配器编码',
    state_confirmation_rule text null comment '状态确认规则表达式JSON',
    status                      char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark                      varchar(500)  null comment '备注',
    create_dept                 bigint        null comment '创建部门',
    create_by                   bigint        null comment '创建者',
    create_time                 datetime      null comment '创建时间',
    update_by                   bigint        null comment '更新者',
    update_time                 datetime      null comment '更新时间',
    del_flag                    char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (action_config_id),
    key idx_gis_device_control_action_scope (device_type, device_id, access_config_id, device_brand, device_model),
    unique key uk_gis_device_control_action_code (action_code)
) comment = 'GIS设备控制动作配置表';

-- ----------------------------
-- GIS MQTT Topic规则表
-- ----------------------------
drop table if exists gis_mqtt_topic_rule;
create table gis_mqtt_topic_rule
(
    rule_id        bigint       not null comment '规则ID',
    rule_name      varchar(100) not null comment '规则名称',
    topic_template varchar(255) not null comment 'Topic模板',
    message_type   varchar(32)  not null comment '消息类型',
    adapter_code   varchar(64)  not null comment '适配器编码',
    priority       int          not null default 100 comment '优先级，数值越小越优先',
    status         char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark         varchar(500) null comment '备注',
    create_dept    bigint       null comment '创建部门',
    create_by      bigint       null comment '创建者',
    create_time    datetime     null comment '创建时间',
    update_by      bigint       null comment '更新者',
    update_time    datetime     null comment '更新时间',
    del_flag       char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (rule_id),
    key idx_gis_mqtt_topic_rule_topic (topic_template),
    key idx_gis_mqtt_topic_rule_status_priority (status, priority)
) comment = 'GIS MQTT Topic规则表';

-- ----------------------------
-- GIS 设备指标配置表
-- ----------------------------
drop table if exists gis_device_metric_config;
create table gis_device_metric_config
(
    metric_config_id bigint       not null comment '指标配置ID',
    device_brand     varchar(64)  not null comment '设备品牌',
    device_model     varchar(64)  not null comment '设备型号',
    metric_code      varchar(64)  not null comment '指标编码',
    metric_name      varchar(128) not null comment '指标名称',
    source_field     varchar(128) null comment '来源字段',
    unit             varchar(32)  null comment '指标单位',
    data_type        varchar(32)  not null comment '数据类型',
    convert_expr     varchar(255)  null comment '指标值换算表达式(SpEL)，变量value为原始值',
    min_value        double       null comment '最小合法值',
    max_value        double       null comment '最大合法值',
    display_order    int          null comment '展示顺序',
    warning_enabled  char(1)      not null default '1' comment '是否参与预警，0是，1否',
    popup_visible    char(1)      not null default '1' comment '是否在弹窗展示，0是，1否',
    dashboard_visible char(1)     not null default '1' comment '是否在看板展示，0是，1否',
    history_enabled  char(1)      not null default '0' comment '是否记录历史数据，0是，1否',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (metric_config_id),
    unique key uk_gis_device_metric_config_brand_model_metric (device_brand, device_model, metric_code),
    key idx_gis_device_metric_config_scope (device_brand, device_model),
    key idx_gis_device_metric_config_status (status)
) comment = 'GIS设备指标配置表';

-- ----------------------------
-- GIS 设备采集任务表
-- ----------------------------
drop table if exists gis_device_collect_task;
create table gis_device_collect_task
(
    task_id            bigint       not null comment '任务ID',
    task_code          varchar(64)  not null comment '任务编号',
    task_name          varchar(128) not null comment '任务名称',
    device_id          bigint       not null comment '设备ID',
    access_config_id   bigint       null comment '接入配置ID',
    collect_mode       varchar(32)  not null comment '采集模式',
    collect_interval   int          null comment '采集间隔，单位秒',
    last_collect_time  datetime     null comment '最近采集时间',
    next_collect_time  datetime     null comment '下次采集时间',
    last_result_status varchar(32)  null comment '最近采集结果',
    enabled            char(1)      not null default '0' comment '是否启用，0启用，1停用',
    status             char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark             varchar(500) null comment '备注',
    create_dept        bigint       null comment '创建部门',
    create_by          bigint       null comment '创建者',
    create_time        datetime     null comment '创建时间',
    update_by          bigint       null comment '更新者',
    update_time        datetime     null comment '更新时间',
    del_flag           char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (task_id),
    unique key uk_gis_device_collect_task_code (task_code),
    key idx_gis_device_collect_task_device (device_id),
    key idx_gis_device_collect_task_enabled (enabled)
) comment = 'GIS设备采集任务表';

-- ----------------------------
-- GIS 设备原始数据表
-- ----------------------------
drop table if exists gis_device_raw_data;
create table gis_device_raw_data
(
    raw_data_id      bigint        not null comment '原始数据ID',
    device_id        bigint        null comment '设备ID',
    access_config_id bigint        null comment '接入配置ID',
    protocol_type    varchar(32)   null comment '协议类型',
    raw_content      longtext      null comment '原始内容',
    receive_time     datetime      not null comment '接收时间',
    parse_status     varchar(32)   not null comment '解析状态',
    error_message    varchar(2000) null comment '错误信息',
    remark           varchar(500)  null comment '备注',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建者',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新者',
    update_time      datetime      null comment '更新时间',
    del_flag         char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (raw_data_id),
    key idx_gis_device_raw_data_device_time (device_id, receive_time),
    key idx_gis_device_raw_data_parse_status (parse_status)
) comment = 'GIS设备原始数据表';

-- ----------------------------
-- GIS 历史监测数据表
-- ----------------------------
drop table if exists gis_monitor_history_migration;
create table if not exists gis_monitor_history_migration
(
    migration_id          bigint        not null comment '迁移记录ID',
    migration_key         varchar(64)   not null comment '迁移任务唯一键',
    status                varchar(16)   not null comment '迁移状态',
    source_total          bigint        not null default 0 comment 'MySQL源数据总量',
    source_max_history_id bigint        not null default 0 comment 'MySQL源数据最大历史ID',
    migrated_count        bigint        not null default 0 comment '已迁移数量',
    last_history_id       bigint        not null default 0 comment '最后成功迁移历史ID',
    target_before_count   bigint        null comment '迁移前目标数据总量',
    target_after_count    bigint        null comment '迁移后目标数据总量',
    error_message         varchar(2000) null comment '迁移失败原因',
    started_at            datetime      null comment '迁移开始时间',
    finished_at           datetime      null comment '迁移完成时间',
    primary key (migration_id),
    unique key uk_gis_monitor_history_migration_key (migration_key)
) comment = 'GIS历史迁移状态表';

drop table if exists gis_monitor_data_history;
create table gis_monitor_data_history
(
    history_id   bigint       not null comment '历史数据ID',
    device_id    bigint       not null comment '设备ID',
    dept_id      bigint       null comment '所属园区ID（部门ID）',
    enterprise_id bigint      null comment '所属企业ID',
    target_type  varchar(32)  null comment '绑定对象类型',
    target_id    bigint       null comment '绑定对象ID',
    metric_code  varchar(64)  not null comment '指标编码',
    metric_name  varchar(128) null comment '指标名称',
    metric_value varchar(128) not null comment '指标值',
    metric_unit  varchar(32)  null comment '指标单位',
    collect_time datetime     not null comment '采集时间',
    data_status  varchar(32)  not null comment '数据状态',
    source_type  varchar(32)  not null comment '数据来源',
    raw_data_id  bigint       null comment '原始数据ID',
    remark       varchar(500) null comment '备注',
    create_dept  bigint       null comment '创建部门',
    create_by    bigint       null comment '创建者',
    create_time  datetime     null comment '创建时间',
    update_by    bigint       null comment '更新者',
    update_time  datetime     null comment '更新时间',
    del_flag     char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (history_id),
    key idx_gis_monitor_data_history_device_metric_time (device_id, metric_code, collect_time),
    key idx_gis_monitor_data_history_target (target_type, target_id)
) comment = 'GIS历史监测数据表';

-- ----------------------------
-- GIS 最新监测数据表
-- ----------------------------
drop table if exists gis_monitor_data_latest;
create table gis_monitor_data_latest
(
    latest_id    bigint       not null comment '最新数据ID',
    device_id    bigint       not null comment '设备ID',
    dept_id      bigint       null comment '所属园区ID（部门ID）',
    enterprise_id bigint      null comment '所属企业ID',
    target_type  varchar(32)  null comment '绑定对象类型',
    target_id    bigint       null comment '绑定对象ID',
    metric_code  varchar(64)  not null comment '指标编码',
    metric_name  varchar(128) null comment '指标名称',
    metric_value varchar(128) not null comment '指标值',
    metric_unit  varchar(32)  null comment '指标单位',
    collect_time datetime     not null comment '采集时间',
    data_status  varchar(32)  not null comment '数据状态',
    source_type  varchar(32)  not null comment '数据来源',
    raw_data_id  bigint       null comment '原始数据ID',
    remark       varchar(500) null comment '备注',
    create_dept  bigint       null comment '创建部门',
    create_by    bigint       null comment '创建者',
    create_time  datetime     null comment '创建时间',
    update_by    bigint       null comment '更新者',
    update_time  datetime     null comment '更新时间',
    del_flag     char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (latest_id),
    unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code),
    key idx_gis_monitor_data_latest_target (target_type, target_id),
    key idx_gis_monitor_data_latest_status (data_status)
) comment = 'GIS最新监测数据表';

-- ----------------------------
-- GIS 设备状态日志表
-- ----------------------------
drop table if exists gis_device_status_log;
create table gis_device_status_log
(
    status_log_id bigint        not null comment '状态日志ID',
    device_id     bigint        not null comment '设备ID',
    before_status varchar(32)   null comment '变化前状态',
    after_status  varchar(32)   not null comment '变化后状态',
    change_reason varchar(500)  null comment '变化原因',
    change_time   datetime      not null comment '变化时间',
    remark        varchar(500)  null comment '备注',
    create_dept   bigint        null comment '创建部门',
    create_by     bigint        null comment '创建者',
    create_time   datetime      null comment '创建时间',
    update_by     bigint        null comment '更新者',
    update_time   datetime      null comment '更新时间',
    del_flag      char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (status_log_id),
    key idx_gis_device_status_log_device_time (device_id, change_time),
    key idx_gis_device_status_log_after_status (after_status)
) comment = 'GIS设备状态日志表';

-- ----------------------------
-- GIS 预警规则表
-- ----------------------------
drop table if exists gis_warning_rule;
create table gis_warning_rule
(
    rule_id          bigint       not null comment '规则ID',
    rule_code        varchar(64)  not null comment '规则编号',
    rule_name        varchar(128) not null comment '规则名称',
    rule_scope       varchar(32)  not null default 'METRIC_DATA' comment '规则范围',
    metric_code      varchar(64)  null comment '指标编码',
    condition_type   varchar(32)  not null comment '条件类型',
    threshold_value  double       null comment '阈值',
    threshold_min    double       null comment '最小阈值',
    threshold_max    double       null comment '最大阈值',
    duration_minutes int          null comment '持续时间，单位分钟',
    rise_value       double       null comment '最小总升幅，连续上升窗口末值减首值需达到该值',
    warning_level    varchar(32)  not null comment '预警等级',
    warning_type     varchar(32)  not null comment '预警类型',
    enabled          char(1)      not null default '0' comment '是否启用，0启用，1停用',
    content_template varchar(1000) null comment '预警内容模板',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (rule_id),
    unique key uk_gis_warning_rule_code (rule_code),
    key idx_gis_warning_rule_metric (rule_scope, metric_code),
    key idx_gis_warning_rule_scope_condition (rule_scope, condition_type),
    key idx_gis_warning_rule_enabled (enabled)
) comment = 'GIS预警规则表';

-- ----------------------------
-- GIS 预警记录表
-- ----------------------------
drop table if exists gis_warning_record;
create table gis_warning_record
(
    warning_id       bigint        not null comment '预警ID',
    warning_code     varchar(64)   not null comment '预警编号',
    warning_title    varchar(255)  not null comment '预警标题',
    warning_content  varchar(1000) null comment '预警内容',
    warning_level    varchar(32)   not null comment '预警等级',
    warning_type     varchar(32)   not null comment '预警类型',
    rule_id          bigint        null comment '预警规则ID',
    device_id        bigint        null comment '设备ID',
    target_type      varchar(32)   null comment '业务对象类型',
    target_id        bigint        null comment '业务对象ID',
    dept_id          bigint        null comment '所属园区ID（部门ID）',
    enterprise_id    bigint        null comment '所属企业ID',
    metric_code      varchar(64)   null comment '指标编码',
    metric_value     varchar(128)  null comment '触发值（首次触发时的读数，报警期间不再改写）',
    latest_metric_value varchar(128) null comment '最新值（报警期间最近一次的读数）',
    threshold_desc   varchar(255)  null comment '阈值描述',
    trigger_time     datetime      not null comment '触发时间',
    latest_trigger_time datetime   null comment '最近触发时间',
    trigger_count    int           not null default 1 comment '触发次数',
    warning_status   varchar(32)   not null comment '处置状态',
    close_time       datetime      null comment '关闭时间',
    remark           varchar(500)  null comment '备注',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建者',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新者',
    update_time      datetime      null comment '更新时间',
    del_flag         char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (warning_id),
    unique key uk_gis_warning_record_code (warning_code),
    key idx_gis_warning_record_status (warning_status),
    key idx_gis_warning_record_device_metric (rule_id, device_id, metric_code),
    key idx_gis_warning_record_target (target_type, target_id)
) comment = 'GIS预警记录表';

-- ----------------------------
-- GIS 报警提示窗表
-- ----------------------------
drop table if exists gis_warning_popup;
create table gis_warning_popup
(
    popup_id           bigint       not null comment '提示窗ID',
    popup_code         varchar(64)  not null comment '提示窗编号',
    device_id          bigint       not null comment '设备ID（点位）',
    device_code        varchar(64)           default null comment '设备编号',
    device_name        varchar(255)          default null comment '设备名称',
    dept_id            bigint                default null comment '所属园区ID（部门ID）',
    enterprise_id      bigint                default null comment '所属企业ID',
    round_no           int          not null comment '轮次，同点位自增，从1开始',
    trigger_warning_id bigint                default null comment '触发预警记录ID（本轮开窗的那条预警记录）',
    latest_warning_id  bigint                default null comment '最近关联预警记录ID（本轮最近一次触发或升级的来源）',
    popup_status       varchar(32)  not null comment '提示窗状态，ACTIVE/CONFIRMED/EXPIRED',
    warning_level      varchar(32)           default null comment '当前报警级别',
    max_level          varchar(32)           default null comment '本轮最高级别，只升不降',
    warning_name       varchar(255)          default null comment '当前报警名称',
    metric_codes       varchar(128)          default null comment '本轮涉及指标编码，逗号分隔',
    metric_details     varchar(2000)         default null comment '各指标明细JSON',
    first_trigger_time datetime              default null comment '本轮首次触发时间',
    latest_update_time datetime              default null comment '最后更新时间',
    push_count         int                   default 0 comment '推送次数',
    last_push_time     datetime              default null comment '最后推送时间',
    confirmed          char(1)      not null default '0' comment '是否已确认，0否，1是',
    confirm_user_id    bigint                default null comment '确认人ID',
    confirm_time       datetime              default null comment '确认时间',
    point_status       varchar(32)           default null comment '点位状态，形如 LEVEL_2_UNCONFIRMED',
    remark             varchar(500)          default null comment '备注',
    create_dept        bigint                default null comment '创建部门',
    create_by          bigint                default null comment '创建者',
    create_time        datetime              default null comment '创建时间',
    update_by          bigint                default null comment '更新者',
    update_time        datetime              default null comment '更新时间',
    primary key (popup_id),
    unique key uk_gis_warning_popup_code (popup_code),
    key idx_gis_warning_popup_device_status (device_id, popup_status),
    key idx_gis_warning_popup_trigger_warning (trigger_warning_id),
    key idx_gis_warning_popup_status_update (popup_status, latest_update_time)
) comment = 'GIS报警提示窗表';


-- ----------------------------
-- GIS 报警提示窗-预警记录关联表
-- ----------------------------
drop table if exists gis_warning_popup_record;
create table if not exists gis_warning_popup_record (
    link_id      bigint      not null comment '关联ID',
    popup_id     bigint      not null comment '提示窗ID',
    warning_id   bigint      not null comment '预警记录ID',
    link_type    varchar(16) not null comment '关联类型：TRIGGER触发开窗/ESCALATE升级/REFRESH刷新',
    trigger_time datetime             default null comment '预警触发时刻，用于按触发顺序展示',
    create_dept  bigint               default null comment '创建部门',
    create_by    bigint               default null comment '创建者',
    create_time  datetime             default null comment '创建时间',
    update_by    bigint               default null comment '更新者',
    update_time  datetime             default null comment '更新时间',
    primary key (link_id),
    unique key uk_gis_warning_popup_record (popup_id, warning_id),
    key idx_gis_warning_popup_record_popup (popup_id, trigger_time),
    key idx_gis_warning_popup_record_warning (warning_id)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='报警提示窗-预警记录关联表';

-- ----------------------------
-- GIS 预警处置记录表
-- ----------------------------
drop table if exists gis_warning_process_record;
create table gis_warning_process_record
(
    process_id      bigint        not null comment '处置记录ID',
    warning_id      bigint        not null comment '预警ID',
    process_user_id bigint        null comment '处置人ID',
    process_time    datetime      not null comment '处置时间',
    process_action  varchar(32)   not null comment '处置动作',
    process_content varchar(1000) null comment '处置内容',
    before_status   varchar(32)   null comment '处置前状态',
    after_status    varchar(32)   not null comment '处置后状态',
    attachment_ids  varchar(1000) null comment '附件ID集合',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (process_id),
    key idx_gis_warning_process_record_warning (warning_id, process_time)
) comment = 'GIS预警处置记录表';

-- ----------------------------
-- GIS 通知日志表
-- ----------------------------
drop table if exists gis_notification_log;
create table gis_notification_log
(
    notification_id bigint        not null comment '通知日志ID',
    biz_type        varchar(64)   not null comment '业务类型',
    biz_id          bigint        null comment '业务ID',
    notify_channel  varchar(32)   not null comment '通知渠道',
    receiver        varchar(255)  null comment '接收人',
    content         varchar(2000) null comment '通知内容',
    send_status     varchar(32)   not null comment '发送状态',
    send_time       datetime      null comment '发送时间',
    error_message   varchar(2000) null comment '错误信息',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (notification_id),
    key idx_gis_notification_log_biz (biz_type, biz_id),
    key idx_gis_notification_log_status (send_status)
) comment = 'GIS通知日志表';

-- ----------------------------
-- GIS 视频通道表
-- ----------------------------
drop table if exists gis_video_channel;
create table gis_video_channel
(
    channel_id       bigint       not null comment '通道ID',
    device_id        bigint       not null comment '设备ID',
    channel_code     varchar(64)  not null comment '通道编码',
    channel_name     varchar(128) not null comment '通道名称',
    platform_type    varchar(32)  not null comment '平台类型',
    stream_url       varchar(500) null comment '播放流地址',
    record_supported char(1)      not null default '1' comment '是否支持录像回放，0是，1否',
    ptz_supported    char(1)      not null default '1' comment '是否支持云台控制，0是，1否',
    status           char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark           varchar(500) null comment '备注',
    create_dept      bigint       null comment '创建部门',
    create_by        bigint       null comment '创建者',
    create_time      datetime     null comment '创建时间',
    update_by        bigint       null comment '更新者',
    update_time      datetime     null comment '更新时间',
    del_flag         char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (channel_id),
    unique key uk_gis_video_channel_code (channel_code),
    key idx_gis_video_channel_device (device_id),
    key idx_gis_video_channel_status (status)
) comment = 'GIS视频通道表';

-- ----------------------------
-- GIS 远程控制指令表
-- ----------------------------
drop table if exists gis_control_command;
create table gis_control_command
(
    command_id      bigint        not null comment '指令ID',
    command_code    varchar(64)   not null comment '指令编号',
    device_id       bigint        not null comment '设备ID',
    target_type     varchar(32)   null comment '控制对象类型',
    target_id       bigint        null comment '控制对象ID',
    command_type    varchar(128)  not null comment '兼容旧接口的动作编码',
    action_code     varchar(128)  null comment '设备动作编码',
    action_params   text          null comment '设备动作参数JSON',
    command_payload varchar(2000) null comment '指令参数',
    request_user_id bigint        null comment '发起人ID',
    request_time    datetime      not null comment '发起时间',
    auth_status     varchar(32)   not null comment '二次认证状态',
    execute_status  varchar(32)   not null comment '执行状态',
    execute_result  varchar(2000) null comment '执行结果',
    feedback_time   datetime      null comment '反馈时间',
    remark          varchar(500)  null comment '备注',
    create_dept     bigint        null comment '创建部门',
    create_by       bigint        null comment '创建者',
    create_time     datetime      null comment '创建时间',
    update_by       bigint        null comment '更新者',
    update_time     datetime      null comment '更新时间',
    del_flag        char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (command_id),
    unique key uk_gis_control_command_code (command_code),
    unique key uk_gis_control_command_device_action (device_id, action_code),
    key idx_gis_control_command_device (device_id),
    key idx_gis_control_command_status (execute_status)
) comment = 'GIS远程控制指令表';

-- ----------------------------
-- GIS 设备控制协议无关Outbox表
-- ----------------------------
drop table if exists gis_control_command_outbox;
create table gis_control_command_outbox
(
    outbox_id        bigint        not null comment 'Outbox记录ID',
    command_id       bigint        not null comment '控制指令ID',
    device_id        bigint        not null comment '监测设备ID',
    protocol_type    varchar(32)   null comment '协议类型',
    adapter_code     varchar(64)   null comment '控制协议适配器编码',
    action_config_id bigint        null comment '动作配置ID快照',
    action_code      varchar(128)  null comment '动作编码快照',
    reply_rule       text          null comment '回执规则快照',
    state_confirmation_required char(1) null comment '是否需要状态确认快照，0是，1否',
    state_confirmation_adapter_code varchar(64) null comment '状态确认适配器编码快照',
    state_confirmation_rule text null comment '状态确认规则表达式快照',
    state_confirmation_started_time datetime null comment '状态确认开始时间',
    state_confirmation_time    datetime      null comment '状态确认完成时间',
    state_confirmation_result  varchar(500)  null comment '状态确认结果说明',
    access_config_id bigint        null comment '接入配置ID',
    auth_status      varchar(32)   not null default 'PENDING' comment '控制指令认证状态',
    message_id       varchar(128)  not null comment '消息ID',
    correlation_id   varchar(128)  null comment '请求关联ID',
    endpoint         varchar(500)  null comment '协议请求端点',
    request_meta     text          null comment '协议请求元数据',
    request_payload  mediumtext    null comment '协议请求载荷',
    topic            varchar(255)  null comment '兼容旧MQTT发布Topic',
    payload          mediumtext    null comment '兼容旧MQTT控制载荷',
    qos              tinyint       null comment '兼容旧MQTT服务质量等级',
    execute_status   varchar(32)   not null default 'PENDING' comment '执行状态',
    retry_count      int           not null default 0 comment '重试次数',
    next_retry_time  datetime      null comment '下次重试时间',
    published_time   datetime      null comment '发布时间',
    timeout_time     datetime      not null comment '超时时间',
    last_error       varchar(500)  null comment '最近一次错误信息',
    create_dept      bigint        null comment '创建部门',
    create_by        bigint        null comment '创建人',
    create_time      datetime      null comment '创建时间',
    update_by        bigint        null comment '更新人',
    update_time      datetime      null comment '更新时间',
    del_flag         char(1)       not null default '0' comment '删除标志',
    primary key (outbox_id),
    unique key uk_gis_control_outbox_message (message_id),
    key idx_gis_control_outbox_execute (execute_status, next_retry_time),
    key idx_gis_control_outbox_device (device_id),
    key idx_gis_control_outbox_protocol (protocol_type, adapter_code, execute_status)
) comment = 'GIS控制指令协议无关Outbox表';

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
    longitude         double(10, 6)  null comment '经度',
    latitude          double(10, 6)  null comment '纬度',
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
                              `data_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '数据类型：point=管点，pipeline=管网，river=河道',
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

insert into gis_layer (id, layer_code, layer_name, geometry_type, style_name, workspace, publish_shp_path,
                       srs, visible, opacity, published, version, sort_order, remark, del_flag)
values (1762500000000001000, 'marker', '用户标注点', 'POINT', 'MARKER', 'gis', '',
        'EPSG:4326', 1, 1, 0, 1, 4, '用户标注点图层', '0');


-- ----------------------------
-- GIS 排口拓扑分析结果固化表
-- ----------------------------
drop table if exists gis_outfall_topology_result;
create table gis_outfall_topology_result
(
    topology_id    bigint        not null comment '主键ID',
    outfall_id     bigint        not null comment '排口ID',
    outfall_code   varchar(64)   null comment '排口编号（冗余，便于排查）',
    analyze_status varchar(32)   not null comment '分析状态：ANALYZING分析中、COMPLETED已完成、FAILED失败',
    result_json    mediumtext    null comment '分析结果JSON（GisOutfallDrainageUserAnalysisVo序列化）',
    error_msg      varchar(1000) null comment '失败原因',
    analyze_time   datetime      null comment '分析完成时间',
    create_dept    bigint        null comment '创建部门',
    create_by      bigint        null comment '创建者',
    create_time    datetime      null comment '创建时间',
    update_by      bigint        null comment '更新者',
    update_time    datetime      null comment '更新时间',
    primary key (topology_id),
    unique key uk_gis_outfall_topology_result_outfall (outfall_id)
) comment = 'GIS排口拓扑分析结果固化表';


-- ----------------------------
-- GIS 前端菜单初始化数据
-- 依赖 sys_menu 表已由基础脚本创建。
-- ----------------------------
delete from sys_role_menu where menu_id between 1762500000000000000 and 1762500000000000999;
delete from sys_menu where menu_id between 1762500000000000000 and 1762500000000000999;

insert into sys_menu values(1762500000000000100, '基础数据', 2065264435655626754, 2, 'master-data', null, '', 'N', 'Y', 'M', '0', '0', '', 'majesticons:data-line', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS基础数据目录');
insert into sys_menu values(1762500000000000300, '设备管理', 2065264435655626754, 3, 'device', null, '', 'N', 'Y', 'M', '0', '0', '', 'material-symbols:monitor-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备管理目录');
insert into sys_menu values(1762500000000000400, '日志审计', 2065264435655626754, 4, 'audit-log', null, '', 'N', 'Y', 'M', '0', '0', '', 'icon-park-outline:log', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS日志审计目录');

insert into sys_menu values(1762500000000000010, '首页', 2065264435655626754, 1, 'map-home', 'gisControl/home/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'streamline-ultimate:house-4-bold', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS首页');
insert into sys_menu values(1762500000000000011, '地图查询', 1762500000000000010, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000010060, '地图弹窗模拟', 2065264435655626754, 6, 'map-popup-simulator', 'gisControl/map-popup-simulator/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'mdi:map-marker-radius', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS地图弹窗模拟页面');
insert into sys_menu values(1762500000000000110, '排水户管理', 1762500000000000100, 1, 'enterprise', 'gisControl/enterprise/index', '', 'N', 'Y', 'C', '0', '0', 'gis:enterprise:list', 'mdi:company', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排水户管理菜单');
insert into sys_menu values(1762500000000000120, '河道管理', 1762500000000000100, 2, 'river', 'gisControl/river/index', '', 'N', 'Y', 'C', '0', '0', 'gis:river:list', 'game-icons:river', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道管理菜单');
insert into sys_menu values(1762500000000000130, '管网管理', 1762500000000000100, 3, 'pipeline', 'gisControl/pipeline/index', '', 'N', 'Y', 'C', '0', '0', 'gis:pipeline:list', 'mdi:pipe', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网管理菜单');
insert into sys_menu values(1762500000000000140, '标注点管理', 1762500000000000100, 4, 'marker', 'gisControl/marker/index', '', 'N', 'Y', 'C', '0', '0', 'gis:marker:list', 'mynaui:rhombus', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS标注点管理菜单');
insert into sys_menu values(1762500000000000150, '拓扑关系维护', 1762500000000000100, 5, 'topology-edge', 'gisControl/topology-edge/index', '', 'N', 'Y', 'C', '0', '0', 'gis:topologyEdge:list', 'fluent-mdl2:relationship', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS拓扑关系维护菜单');
insert into sys_menu values(1762500000000000160, '图层管理', 1762500000000000100, 6, 'layer', 'gisControl/layer/index', '', 'N', 'Y', 'C', '0', '0', 'gis:layer:list', 'bi:stack', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS图层管理菜单');
insert into sys_menu values(1762500000000000161, '图层查询', 1762500000000000160, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000162, '图层偏好保存', 1762500000000000160, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:preference', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000163, '图层新增', 1762500000000000160, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000164, '图层发布', 1762500000000000160, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:publish', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000165, '图层修改', 1762500000000000160, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000166, '图层删除', 1762500000000000160, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:layer:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000210, '排口管理', 1762500000000000100, 7, 'outfall', 'gisControl/outfall/index', '', 'N', 'Y', 'C', '0', '0', 'gis:outfall:list', 'material-symbols-light:all-out-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口管理菜单');
insert into sys_menu values(1762500000000000220, '应急池管理', 1762500000000000100, 8, 'emergency-pool', 'gisControl/emergency-pool/index', '', 'N', 'Y', 'C', '0', '0', 'gis:emergencyPool:list', 'hugeicons:pool-table', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池管理菜单');
insert into sys_menu values(1762500000000000230, '水利设施管理', 1762500000000000100, 9, 'hydraulic-facility', 'gisControl/hydraulic-facility/index', '', 'N', 'Y', 'C', '0', '0', 'gis:hydraulicFacility:list', 'icon-park-twotone:figma-component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS水利设施管理菜单');
insert into sys_menu values(1762500000000000240, '节点管理', 1762500000000000100, 10, 'pipeline-node', 'gisControl/pipeline-node/index', '', 'N', 'Y', 'C', '0', '0', 'gis:pipelineNode:list', 'bitcoin-icons:node-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点管理菜单');

insert into sys_menu values(1762500000000000310, '监测设备管理', 1762500000000000300, 1, 'monitor-device', 'gisControl/monitor-device/index', '', 'N', 'Y', 'C', '0', '0', 'gis:monitorDevice:list', 'mdi:devices', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测设备管理菜单');
insert into sys_menu values(1762500000000000320, '设备绑定管理', 1762500000000000300, 2, 'device-bind', 'gisControl/device-bind/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceBind:list', 'mdi:link-variant', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备绑定管理菜单');
insert into sys_menu values(1762500000000000330, '设备接入配置', 1762500000000000300, 3, 'device-access-config', 'gisControl/device-access-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceAccessConfig:list', 'mdi:access-point-network', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入配置菜单');
insert into sys_menu values(1762500000000000340, '设备指标配置', 1762500000000000300, 4, 'device-metric-config', 'gisControl/device-metric-config/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceMetricConfig:list', 'mdi:chart-areaspline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备指标配置菜单');
insert into sys_menu values(1762500000000000350, '设备采集任务', 1762500000000000300, 5, 'device-collect-task', 'gisControl/device-collect-task/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceCollectTask:list', 'mdi:clock-start', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集任务菜单');
insert into sys_menu values(1762500000000000360, '监测数据', 1762500000000000300, 6, 'monitor-data', 'gisControl/monitor-data/index', '', 'N', 'Y', 'C', '0', '0', 'gis:monitorData:latest', 'mdi:chart-line', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据菜单');
insert into sys_menu values(1762500000000000380, '设备上报记录', 1762500000000000300, 7, 'device-raw-data', 'gisControl/device-raw-data/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceRawData:list', 'mdi:file-document-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备上报原始数据菜单');
insert into sys_menu values(1762500000000000600, '设备控制动作配置', 1762500000000000300, 8, 'device-control-action', 'gisControl/device-control-action/index', '', 'N', 'Y', 'C', '0', '0', 'gis:deviceControlAction:list', 'mdi:tune-variant', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备控制动作配置菜单');
insert into sys_menu values(1762500000000000540, '远程控制指令', 1762500000000000300, 9, 'control-command', 'gisControl/control-command/index', '', 'N', 'Y', 'C', '0', '0', 'gis:controlCommand:list', 'mdi:remote', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制指令菜单');
insert into sys_menu values(1762500000000000610, 'MQTT Topic路由', 1762500000000000300, 10, 'mqtt-topic-rule', 'gisControl/mqtt-topic-rule/index', '', 'N', 'Y', 'C', '0', '0', 'gis:mqttTopicRule:list', 'mdi:routes', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS MQTT Topic路由规则菜单');

insert into sys_menu values(1762500000000000500, '监测预警', 2065264435655626754, 6, 'monitor-warning', null, '', 'N', 'Y', 'M', '0', '0', '', 'eos-icons:monitoring', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测预警目录');
insert into sys_menu values(1762500000000000510, '预警规则', 1762500000000000500, 1, 'warning-rule', 'gisControl/warning-rule/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warningRule:list', 'mdi:shield-alert-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则菜单');
insert into sys_menu values(1762500000000000520, '预警记录', 1762500000000000500, 2, 'warning-record', 'gisControl/warning-record/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warningRecord:list', 'mdi:bell-ring', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警记录菜单');
insert into sys_menu values(1762500000000000530, '视频通道', 1762500000000000500, 4, 'video-channel', 'gisControl/video-channel/index', '', 'N', 'Y', 'C', '0', '0', 'gis:videoChannel:list', 'mdi:cctv', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS视频通道菜单');
insert into sys_menu values(1762500000000000550, '监测看板', 1762500000000000500, 7, 'dashboard', 'gisControl/dashboard/index', '', 'N', 'Y', 'C', '0', '0', 'gis:dashboard:query', 'mdi:view-dashboard-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测看板菜单');

insert into sys_menu values(1762500000000000410, '导入日志', 1762500000000000400, 1, 'import-log', 'gisControl/import-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:importLog:list', 'mdi:tray-arrow-up', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导入日志菜单');
insert into sys_menu values(1762500000000000420, '导出日志', 1762500000000000400, 2, 'export-log', 'gisControl/export-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:exportLog:list', 'mdi:tray-arrow-down', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS导出日志菜单');
insert into sys_menu values(1762500000000000430, '变更日志', 1762500000000000400, 3, 'change-log', 'gisControl/change-log/index', '', 'N', 'Y', 'C', '0', '0', 'gis:changeLog:list', 'mdi:file-document-edit-outline', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS变更日志菜单');

insert into sys_menu values(1762500000000000111, '排水户查询', 1762500000000000110, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000112, '排水户新增', 1762500000000000110, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000113, '排水户修改', 1762500000000000110, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000114, '排水户状态', 1762500000000000110, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000115, '排水户删除', 1762500000000000110, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000116, '排水户导入', 1762500000000000110, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000117, '排水户导出', 1762500000000000110, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000121, '河道查询', 1762500000000000120, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000122, '河道新增', 1762500000000000120, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000123, '河道修改', 1762500000000000120, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000124, '河道状态', 1762500000000000120, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000125, '河道删除', 1762500000000000120, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000126, '河道导入', 1762500000000000120, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000127, '河道导出', 1762500000000000120, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:river:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000151, '拓扑关系查询', 1762500000000000150, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000152, '拓扑关系新增', 1762500000000000150, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000153, '拓扑关系修改', 1762500000000000150, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000154, '拓扑关系删除', 1762500000000000150, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000155, '拓扑关系导出', 1762500000000000150, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000156, '拓扑关系状态', 1762500000000000150, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topologyEdge:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000157, '拓扑查询接口', 1762500000000000150, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000131, '管网查询', 1762500000000000130, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000132, '管网新增', 1762500000000000130, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000133, '管网修改', 1762500000000000130, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000134, '管网状态', 1762500000000000130, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000135, '管网删除', 1762500000000000130, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000136, '管网导入', 1762500000000000130, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000137, '管网导出', 1762500000000000130, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:pipeline:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000138, '运维记录查询', 1762500000000000130, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:operationRecord:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000139, '运维记录新增', 1762500000000000130, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:operationRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000571, '检测记录查询', 1762500000000000130, 10, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:inspectionRecord:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000572, '检测记录新增', 1762500000000000130, 11, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:inspectionRecord:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000573, '检测记录修改', 1762500000000000130, 12, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:inspectionRecord:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000574, '检测记录删除', 1762500000000000130, 13, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:inspectionRecord:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000001409, '运维记录删除', 1762500000000000130, 10, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:operationRecord:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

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
insert into sys_menu values(1762500000000000505, 'GIS园区树查询', 2065264435655626754, 95, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:dept:tree', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000506, 'GIS数据统计查询', 2065264435655626754, 96, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:statistics:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000211, '排口查询', 1762500000000000210, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000212, '排口新增', 1762500000000000210, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000213, '排口修改', 1762500000000000210, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000214, '排口状态', 1762500000000000210, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000215, '排口删除', 1762500000000000210, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000216, '排口导入', 1762500000000000210, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000217, '排口导出', 1762500000000000210, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:outfall:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000218, '排口拓扑重算', 1762500000000000210, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology:recompute', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口拓扑分析结果重算按钮权限');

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

insert into sys_menu values(1762500000000000311, '监测设备查询', 1762500000000000310, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000312, '监测设备新增', 1762500000000000310, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000313, '监测设备修改', 1762500000000000310, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000314, '监测设备状态', 1762500000000000310, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000315, '监测设备删除', 1762500000000000310, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000316, '监测设备导入', 1762500000000000310, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000317, '监测设备导出', 1762500000000000310, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorDevice:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000321, '设备绑定查询', 1762500000000000320, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000322, '设备绑定新增', 1762500000000000320, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000323, '设备绑定状态', 1762500000000000320, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000324, '设备绑定删除', 1762500000000000320, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000325, '设备绑定导入', 1762500000000000320, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000326, '设备绑定导出', 1762500000000000320, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000327, '设备绑定修改', 1762500000000000320, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceBind:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000331, '设备接入配置查询', 1762500000000000330, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000332, '设备接入配置新增', 1762500000000000330, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000333, '设备接入配置修改', 1762500000000000330, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000334, '设备接入配置删除', 1762500000000000330, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000335, '设备接入配置测试', 1762500000000000330, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceAccessConfig:test', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000381, '设备上报记录查询', 1762500000000000380, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceRawData:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000382, '设备上报记录删除', 1762500000000000380, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceRawData:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000601, '设备控制动作查询', 1762500000000000600, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000602, '设备控制动作新增', 1762500000000000600, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000603, '设备控制动作修改', 1762500000000000600, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000604, '设备控制动作删除', 1762500000000000600, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceControlAction:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000611, 'MQTT Topic规则查询', 1762500000000000610, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000612, 'MQTT Topic规则新增', 1762500000000000610, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000613, 'MQTT Topic规则修改', 1762500000000000610, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000614, 'MQTT Topic规则删除', 1762500000000000610, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:mqttTopicRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000341, '设备指标配置查询', 1762500000000000340, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000342, '设备指标配置新增', 1762500000000000340, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000343, '设备指标配置修改', 1762500000000000340, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000344, '设备指标配置删除', 1762500000000000340, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceMetricConfig:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000351, '设备采集任务查询', 1762500000000000350, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000352, '设备采集任务新增', 1762500000000000350, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000353, '设备采集任务修改', 1762500000000000350, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000354, '设备采集任务删除', 1762500000000000350, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000355, '设备采集任务执行', 1762500000000000350, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceCollectTask:run', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000361, '最新监测数据', 1762500000000000360, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:latest', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000362, '历史监测数据', 1762500000000000360, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:history', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000363, '写入监测数据', 1762500000000000360, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:write', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000364, '模拟监测数据', 1762500000000000360, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:simulate', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000365, '导出历史监测数据', 1762500000000000360, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:monitorData:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000371, '设备状态日志查询', 1762500000000000310, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000372, '设备状态刷新', 1762500000000000310, 9, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:refresh', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000373, '设备状态人工标记', 1762500000000000310, 10, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:deviceStatus:manual', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000511, '预警规则查询', 1762500000000000510, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000512, '预警规则新增', 1762500000000000510, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000513, '预警规则修改', 1762500000000000510, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000514, '预警规则状态', 1762500000000000510, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000515, '预警规则删除', 1762500000000000510, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRule:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000521, '预警记录查询', 1762500000000000520, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRecord:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000522, '预警记录处置', 1762500000000000520, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningRecord:process', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000560, '提示窗列表', 1762500000000000500, 3, 'warning-popup', 'gisControl/warning-popup/index', '', 'N', 'Y', 'C', '0', '0', 'gis:warningPopup:list', 'mdi:bell-alert', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '报警提示窗列表');
insert into sys_menu values(1762500000000000561, '提示窗详情', 1762500000000000560, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningPopup:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '报警提示窗详情');
insert into sys_menu values(1762500000000000562, '提示窗确认', 1762500000000000560, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:warningPopup:confirm', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '报警提示窗业务确认');
insert into sys_menu values(1762500000000000531, '视频通道查询', 1762500000000000530, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000532, '视频通道新增', 1762500000000000530, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000533, '视频通道修改', 1762500000000000530, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000534, '视频通道删除', 1762500000000000530, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000536, '视频云台控制', 1762500000000000530, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:videoChannel:ptz', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000541, '远程控制指令查询', 1762500000000000540, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000542, '远程控制指令新增', 1762500000000000540, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000543, '远程控制指令修改', 1762500000000000540, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000544, '远程控制指令删除', 1762500000000000540, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000546, '远程控制指令发送', 1762500000000000540, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:send', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000547, '远程控制指令认证', 1762500000000000540, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:auth', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000548, '远程控制指令撤销', 1762500000000000540, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:controlCommand:cancel', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000551, '监测看板查询', 1762500000000000550, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:dashboard:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

insert into sys_menu values(1762500000000000431, '变更日志查询', 1762500000000000430, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:changeLog:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- GIS 一期前端字典初始化数据
-- 依赖 sys_dict_type、sys_dict_data 表已由基础脚本创建。
-- ----------------------------
delete from sys_dict_data where dict_type in (
    'gis_common_status',
    'gis_layer_data_type',
    'gis_layer_geometry_type',
    'gis_enterprise_type',
    'gis_drainage_user_level',
    'gis_river_level',
    'gis_pipeline_type',
    'gis_pipeline_material',
    'gis_pipeline_flow_direction',
    'gis_pipeline_owner_type',
    'gis_pipeline_chamber_type',
    'gis_pipeline_full_water',
    'gis_pipeline_construction_method',
    'gis_outfall_type',
    'gis_outfall_target_type',
    'gis_outfall_discharge_type',
    'gis_emergency_pool_owner_type',
    'gis_emergency_pool_available_status',
    'gis_hydraulic_facility_type',
    'gis_inspection_node_defect_type',
    'gis_pipeline_node_type',
    'gis_device_type',
    'gis_device_brand',
    'gis_device_model',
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
    'gis_attachment_type',
    'gis_device_access_mode',
    'gis_device_access_protocol',
    'gis_device_auth_type',
    'gis_device_collect_mode',
    'gis_device_collect_result_status',
    'gis_metric_data_type',
    'gis_monitor_data_status',
    'gis_monitor_data_source_type',
    'gis_raw_data_parse_status',
    'gis_warning_condition_type',
    'gis_warning_level',
    'gis_warning_type',
    'gis_warning_status',
    'gis_warning_process_action',
    'gis_notification_channel',
    'gis_notification_send_status',
    'gis_video_platform_type',
    'gis_control_auth_status',
    'gis_control_execute_status'
);
delete from sys_dict_type where dict_type in (
    'gis_common_status',
    'gis_layer_data_type',
    'gis_layer_geometry_type',
    'gis_enterprise_type',
    'gis_drainage_user_level',
    'gis_river_level',
    'gis_pipeline_type',
    'gis_pipeline_material',
    'gis_pipeline_flow_direction',
    'gis_pipeline_owner_type',
    'gis_pipeline_chamber_type',
    'gis_pipeline_full_water',
    'gis_pipeline_construction_method',
    'gis_outfall_type',
    'gis_outfall_target_type',
    'gis_outfall_discharge_type',
    'gis_emergency_pool_owner_type',
    'gis_emergency_pool_available_status',
    'gis_hydraulic_facility_type',
    'gis_inspection_node_defect_type',
    'gis_pipeline_node_type',
    'gis_device_type',
    'gis_device_brand',
    'gis_device_model',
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
    'gis_attachment_type',
    'gis_device_access_mode',
    'gis_device_access_protocol',
    'gis_device_auth_type',
    'gis_device_collect_mode',
    'gis_device_collect_result_status',
    'gis_metric_data_type',
    'gis_monitor_data_status',
    'gis_monitor_data_source_type',
    'gis_raw_data_parse_status',
    'gis_warning_condition_type',
    'gis_warning_level',
    'gis_warning_type',
    'gis_warning_status',
    'gis_warning_process_action',
    'gis_notification_channel',
    'gis_notification_send_status',
    'gis_video_platform_type',
    'gis_control_auth_status',
    'gis_control_execute_status'
);

insert into sys_dict_type values(1762510000000000001, 'GIS通用状态', 'gis_common_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用业务状态');
insert into sys_dict_type values(1762510000000000301, 'GIS图层数据类型', 'gis_layer_data_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS图层导入数据类型');
insert into sys_dict_type values(1762510000000000302, 'GIS图层几何类型', 'gis_layer_geometry_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS图层几何类型');
insert into sys_dict_type values(1762510000000000053, 'GIS排水户类型', 'gis_enterprise_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排水户类型');
insert into sys_dict_type values(1762510000000000300, 'GIS排水户等级', 'gis_drainage_user_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排水户等级');
insert into sys_dict_type values(1762510000000000002, 'GIS河道等级', 'gis_river_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道等级');
insert into sys_dict_type values(1762510000000000003, 'GIS管网类型', 'gis_pipeline_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网类型');
insert into sys_dict_type values(1762510000000000023, 'GIS管材', 'gis_pipeline_material', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网管材');
insert into sys_dict_type values(1762510000000000055, 'GIS管网流向描述', 'gis_pipeline_flow_direction', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网流向描述：1=顺，0=逆');
insert into sys_dict_type values(1762510000000000056, 'GIS归属信息', 'gis_pipeline_owner_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网与节点归属信息');
insert into sys_dict_type values(1762510000000000057, 'GIS井室类型', 'gis_pipeline_chamber_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管线节点井室类型');
insert into sys_dict_type values(1762510000000000058, 'GIS是否满水', 'gis_pipeline_full_water', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管线节点是否满水');
insert into sys_dict_type values(1762510000000000059, 'GIS施工方式', 'gis_pipeline_construction_method', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS管网施工方式');
insert into sys_dict_type values(1762510000000000004, 'GIS排口类型', 'gis_outfall_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口类型');
insert into sys_dict_type values(1762510000000000054, 'GIS排口所属对象类型', 'gis_outfall_target_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口所属对象类型');
insert into sys_dict_type values(1762510000000000005, 'GIS排放类型', 'gis_outfall_discharge_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口排放类型');
insert into sys_dict_type values(1762510000000000006, 'GIS应急池归属类型', 'gis_emergency_pool_owner_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池归属类型');
insert into sys_dict_type values(1762510000000000007, 'GIS应急池可用状态', 'gis_emergency_pool_available_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS应急池可用状态');
insert into sys_dict_type values(1762510000000000008, 'GIS水利设施类型', 'gis_hydraulic_facility_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS河道水利设施类型');
insert into sys_dict_type values(1762510000000000009, 'GIS节点类型', 'gis_pipeline_node_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点类型');
insert into sys_dict_type values(1762510000000000010, 'GIS监测设备类型', 'gis_device_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测设备类型');
insert into sys_dict_type values(1762510000000000051, 'GIS设备品牌', 'gis_device_brand', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备品牌');
insert into sys_dict_type values(1762510000000000052, 'GIS设备型号', 'gis_device_model', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备型号');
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
insert into sys_dict_type values(1762510000000000024, 'GIS附件类型', 'gis_attachment_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件类型');
insert into sys_dict_type values(1762510000000000025, 'GIS附件业务类型', 'gis_attachment_biz_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通用附件关联业务类型');
insert into sys_dict_type values(1762510000000000026, 'GIS节点检测缺陷类型', 'gis_inspection_node_defect_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点检测缺陷类型');
insert into sys_dict_type values(1762510000000000031, 'GIS设备接入模式', 'gis_device_access_mode', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入模式');
insert into sys_dict_type values(1762510000000000032, 'GIS设备接入协议', 'gis_device_access_protocol', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS三期设备接入协议');
insert into sys_dict_type values(1762510000000000033, 'GIS设备认证方式', 'gis_device_auth_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备接入认证方式');
insert into sys_dict_type values(1762510000000000034, 'GIS设备采集模式', 'gis_device_collect_mode', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集模式');
insert into sys_dict_type values(1762510000000000035, 'GIS设备采集结果状态', 'gis_device_collect_result_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS设备采集结果状态');
insert into sys_dict_type values(1762510000000000036, 'GIS指标数据类型', 'gis_metric_data_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS指标数据类型');
insert into sys_dict_type values(1762510000000000037, 'GIS监测数据状态', 'gis_monitor_data_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据状态');
insert into sys_dict_type values(1762510000000000038, 'GIS监测数据来源', 'gis_monitor_data_source_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS监测数据来源');
insert into sys_dict_type values(1762510000000000039, 'GIS原始数据解析状态', 'gis_raw_data_parse_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS原始数据解析状态');
insert into sys_dict_type values(1762510000000000040, 'GIS预警条件类型', 'gis_warning_condition_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警条件类型');
insert into sys_dict_type values(1762510000000000041, 'GIS预警等级', 'gis_warning_level', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警等级');
insert into sys_dict_type values(1762510000000000042, 'GIS预警类型', 'gis_warning_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警类型');
insert into sys_dict_type values(1762510000000000043, 'GIS预警状态', 'gis_warning_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警处置状态');
insert into sys_dict_type values(1762510000000000044, 'GIS预警处置动作', 'gis_warning_process_action', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警处置动作');
insert into sys_dict_type values(1762510000000000051, 'GIS预警规则范围', 'gis_warning_rule_scope', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则范围');
insert into sys_dict_type values(1762510000000000045, 'GIS通知渠道', 'gis_notification_channel', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通知渠道');
insert into sys_dict_type values(1762510000000000046, 'GIS通知发送状态', 'gis_notification_send_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS通知发送状态');
insert into sys_dict_type values(1762510000000000047, 'GIS视频平台类型', 'gis_video_platform_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS视频平台类型');
insert into sys_dict_type values(1762510000000000049, 'GIS远程控制认证状态', 'gis_control_auth_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制认证状态');
insert into sys_dict_type values(176251000000000050, 'GIS远程控制执行状态', 'gis_control_execute_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS远程控制执行状态');
insert into sys_dict_type values(1762510000000000303, 'GIS排口拓扑分析状态', 'gis_topology_analyze_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口拓扑分析结果固化状态');

insert into sys_dict_data values(1762520000000000268, 1, '管点', 'point', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管点数据');
insert into sys_dict_data values(1762520000000000269, 2, '管网', 'pipeline', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网数据');
insert into sys_dict_data values(1762520000000000270, 3, '河道', 'river', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道数据');
insert into sys_dict_data values(1762520000000000274, 4, '排水户', 'enterprise', 'gis_layer_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户数据');
insert into sys_dict_data values(1762520000000000271, 1, '点', 'POINT', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '点要素');
insert into sys_dict_data values(1762520000000000272, 2, '线', 'LINESTRING', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '线要素');
insert into sys_dict_data values(1762520000000000273, 3, '面', 'POLYGON', 'gis_layer_geometry_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '面要素');
insert into sys_dict_data values(1762520000000000001, 1, '启用', '0', 'gis_common_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '启用');
insert into sys_dict_data values(1762520000000000053, 1, '公司', 'COMPANY', 'gis_enterprise_type', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '公司排水户');
insert into sys_dict_data values(1762520000000000054, 2, '小区', 'RESIDENTIAL', 'gis_enterprise_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小区排水户');
insert into sys_dict_data values(1762520000000000055, 3, '公建', 'PUBLIC', 'gis_enterprise_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '公建排水户');
insert into sys_dict_data values(1762520000000000300, 1, '一般', 'NORMAL', 'gis_drainage_user_level', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一般排水户');
insert into sys_dict_data values(1762520000000000301, 2, '重点', 'KEY', 'gis_drainage_user_level', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '重点排水户');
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
insert into sys_dict_data values(1762520000000000701, 1, '市政', 'MUNICIPAL', 'gis_pipeline_owner_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '市政归属');
insert into sys_dict_data values(1762520000000000601, 1, '顺', '1', 'gis_pipeline_flow_direction', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '顺流向');
insert into sys_dict_data values(1762520000000000602, 2, '逆', '0', 'gis_pipeline_flow_direction', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '逆流向');
insert into sys_dict_data values(1762520000000000731, 1, '明挖', 'OPEN_CUT', 'gis_pipeline_construction_method', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '明挖施工');
insert into sys_dict_data values(1762520000000000732, 2, '顶管', 'PIPE_JACKING', 'gis_pipeline_construction_method', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '顶管施工');
insert into sys_dict_data values(1762520000000000733, 3, '拖拉管', 'DIRECTIONAL_DRILLING', 'gis_pipeline_construction_method', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '拖拉管施工');
insert into sys_dict_data values(1762520000000000031, 1, '雨水', 'RAIN', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨水排口');
insert into sys_dict_data values(1762520000000000032, 2, '污水', 'SEWAGE', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '污水排口');
insert into sys_dict_data values(1762520000000000033, 3, '合流', 'COMBINED', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '合流排口');
insert into sys_dict_data values(1762520000000000034, 4, '应急', 'EMERGENCY', 'gis_outfall_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急排口');
insert into sys_dict_data values(1762520000000000056, 1, '河道', 'RIVER', 'gis_outfall_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000057, 2, '公建', 'PUBLIC', 'gis_outfall_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '公建');
insert into sys_dict_data values(1762520000000000058, 3, '小区', 'RESIDENTIAL', 'gis_outfall_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小区');
insert into sys_dict_data values(1762520000000000059, 4, '企业', 'COMPANY', 'gis_outfall_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业');
insert into sys_dict_data values(1762520000000000041, 1, '连续', 'CONTINUOUS', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续排放');
insert into sys_dict_data values(1762520000000000042, 2, '间歇', 'INTERMITTENT', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '间歇排放');
insert into sys_dict_data values(1762520000000000043, 3, '应急', 'EMERGENCY', 'gis_outfall_discharge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急排放');
insert into sys_dict_data values(1762520000000000051, 1, '排水户', 'ENTERPRISE', 'gis_emergency_pool_owner_type', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户应急池');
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
insert into sys_dict_data values(1762520000000000086, 4, '三通井', 'THREE_WAY_WELL', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三通井');
insert into sys_dict_data values(1762520000000000084, 5, '其他', 'OTHER', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他节点');
insert into sys_dict_data values(1762520000000000085, 6, '管网端点', 'PIPELINE_ENDPOINT', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网端点');
insert into sys_dict_data values(1762520000000000087, 7, '雨水篦', 'RAIN_GRATE', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨水篦');
insert into sys_dict_data values(1762520000000000711, 1, '三通井', 'THREE_WAY_WELL', 'gis_pipeline_chamber_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三通井');
insert into sys_dict_data values(1762520000000000721, 1, '满水', 'FULL', 'gis_pipeline_full_water', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '满水');
insert into sys_dict_data values(1762520000000000722, 2, '不满水', 'NOT_FULL', 'gis_pipeline_full_water', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '不满水');
insert into sys_dict_data values(1762520000000000091, 1, '流量仪', 'FLOW', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '流量仪');
insert into sys_dict_data values(1762520000000000092, 2, '水质仪', 'WATER_QUALITY', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水质仪');
insert into sys_dict_data values(1762520000000000100, 10, '微水质仪', 'MICRO_WATER_QUALITY', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '微水质仪');
insert into sys_dict_data values(1762520000000000109, 11, '企业监测设备', 'ENTERPRISE_MONITOR', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业监测设备');
insert into sys_dict_data values(1762520000000000093, 3, '液位计', 'LEVEL', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '液位计');
insert into sys_dict_data values(1762520000000000094, 4, '雨量计', 'RAINFALL', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨量计');
insert into sys_dict_data values(1762520000000000095, 5, '视频', 'VIDEO', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '视频设备');
insert into sys_dict_data values(1762520000000000096, 6, '泵站设备', 'PUMP_STATION', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '泵站设备');
insert into sys_dict_data values(1762520000000000097, 7, '闸门设备', 'GATE', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '闸门设备');
insert into sys_dict_data values(1762520000000000098, 8, '其他', 'OTHER', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他设备');
insert into sys_dict_data values(1762520000000000099, 9, '电柜设备', 'ELECTRIC_CABINET', 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '电柜设备');
insert into sys_dict_data values(1762520000000000511, 1, 'SCJ', 'SCJ', 'gis_device_brand', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SCJ');
insert into sys_dict_data values(1762520000000000561, 2, 'FLEXEM', 'FLEXEM', 'gis_device_brand', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FLEXEM设备品牌');
insert into sys_dict_data values(1762580000000000111, 3, 'RM-LS', 'RM-LS', 'gis_device_brand', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RM-LS设备品牌');
insert into sys_dict_data values(1762520000000000521, 1, 'RTU01', 'RTU01', 'gis_device_model', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RTU01');
insert into sys_dict_data values(1762520000000000562, 2, 'FBOX_GATE', 'FBOX_GATE', 'gis_device_model', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX闸门型号');
insert into sys_dict_data values(1762520000000000563, 3, 'FBOX_PUMP', 'FBOX_PUMP', 'gis_device_model', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX水泵型号');
insert into sys_dict_data values(1762520000000000564, 4, 'FBOX_CABINET', 'FBOX_CABINET', 'gis_device_model', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'FBOX电柜型号');
insert into sys_dict_data values(1762580000000000112, 5, 'RM-LS-400XC', 'RM-LS-400XC', 'gis_device_model', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RM-LS-400XC管网图像液位一体机');
insert into sys_dict_data values(1762520000000000101, 1, 'HTTP', 'HTTP', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTP协议');
insert into sys_dict_data values(1762520000000000102, 2, 'MQTT', 'MQTT', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT协议');
insert into sys_dict_data values(1762520000000000103, 3, 'Modbus', 'MODBUS', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus协议');
insert into sys_dict_data values(1762520000000000104, 4, 'WebSocket', 'WEBSOCKET', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket协议');
insert into sys_dict_data values(1762520000000000105, 5, 'GB28181', 'GB28181', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181协议');
insert into sys_dict_data values(1762520000000000106, 6, '其他', 'OTHER', 'gis_device_protocol_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他协议');
insert into sys_dict_data values(1762520000000000107, 7, 'HJ 212-2017', 'HJ212', 'gis_device_protocol_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017协议');
insert into sys_dict_data values(1762580000000000101, 8, 'SL 651-2014', 'SL651', 'gis_device_protocol_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014水文监测数据通信规约');
insert into sys_dict_data values(1762520000000000111, 1, '在线', 'ONLINE', 'gis_device_health_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '在线');
insert into sys_dict_data values(1762520000000000112, 2, '离线', 'OFFLINE', 'gis_device_health_status', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '离线');
insert into sys_dict_data values(1762520000000000113, 3, '异常', 'ABNORMAL', 'gis_device_health_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '异常');
insert into sys_dict_data values(1762520000000000114, 4, '故障', 'FAULT', 'gis_device_health_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '故障');
insert into sys_dict_data values(1762520000000000121, 1, '排水户', 'ENTERPRISE', 'gis_device_bind_target_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户');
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
insert into sys_dict_data values(1762520000000000192, 2, '同排水户用户可见', 'ENTERPRISE', 'gis_marker_visibility_scope', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '同排水户用户可见');
insert into sys_dict_data values(1762520000000000193, 3, '园区内可见', 'PARK', 'gis_marker_visibility_scope', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '园区内可见');
insert into sys_dict_data values(1762520000000000194, 4, '全平台可见', 'PUBLIC', 'gis_marker_visibility_scope', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '全平台可见');
insert into sys_dict_data values(1762520000000000201, 1, '排口', 'OUTFALL', 'gis_topology_object_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000202, 2, '管网节点', 'PIPELINE_NODE', 'gis_topology_object_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点');
insert into sys_dict_data values(1762520000000000203, 3, '管网', 'PIPELINE', 'gis_topology_object_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000204, 4, '排水户', 'ENTERPRISE', 'gis_topology_object_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户');
insert into sys_dict_data values(1762520000000000205, 5, '河道', 'RIVER', 'gis_topology_object_type', '', 'error', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000206, 6, '监测设备', 'MONITOR_DEVICE', 'gis_topology_object_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '监测设备');
insert into sys_dict_data values(1762520000000000211, 1, '上游', 'UPSTREAM', 'gis_topology_edge_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '上游');
insert into sys_dict_data values(1762520000000000212, 2, '下游', 'DOWNSTREAM', 'gis_topology_edge_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '下游');
insert into sys_dict_data values(1762520000000000213, 3, '接入', 'CONNECT_TO', 'gis_topology_edge_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接入');
insert into sys_dict_data values(1762520000000000214, 4, '排向', 'DRAIN_TO', 'gis_topology_edge_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排向');
insert into sys_dict_data values(1762520000000000215, 5, '关联', 'RELATED', 'gis_topology_edge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关联');
insert into sys_dict_data values(1762520000000000231, 1, '标注图片', 'MARKER_IMAGE', 'gis_attachment_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标注现场图片');
insert into sys_dict_data values(1762520000000000232, 2, '排水户附件', 'ENTERPRISE_ATTACHMENT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户业务附件');
insert into sys_dict_data values(1762520000000000233, 3, '设计图纸', 'DESIGN_DRAWING', 'gis_attachment_type', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网或设施设计图纸');
insert into sys_dict_data values(1762520000000000234, 4, '验收报告', 'ACCEPTANCE_REPORT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '工程验收报告');
insert into sys_dict_data values(1762520000000000235, 5, '现场图片', 'SITE_IMAGE', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '现场图片');
insert into sys_dict_data values(1762520000000000522, 6, '检测视频', 'DETECTION_VIDEO', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测视频');
insert into sys_dict_data values(1762520000000000523, 7, '检测图片', 'DETECTION_IMAGE', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测图片');
insert into sys_dict_data values(1762520000000000524, 8, '检测报告', 'DETECTION_REPORT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测报告');
insert into sys_dict_data values(1762520000000000239, 9, '对外文件', 'EXTERNAL_FILE', 'gis_attachment_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '对外提供文件');
insert into sys_dict_data values(1762520000000000240, 10, '其他附件', 'OTHER', 'gis_attachment_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他附件');
insert into sys_dict_data values(1762520000000000241, 1, '排水户', 'ENTERPRISE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水户');
insert into sys_dict_data values(1762520000000000242, 2, '排口', 'OUTFALL', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000243, 3, '应急池', 'EMERGENCY_POOL', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急池');
insert into sys_dict_data values(1762520000000000244, 4, '河道', 'RIVER', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '河道');
insert into sys_dict_data values(1762520000000000245, 5, '水利设施', 'HYDRAULIC_FACILITY', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水利设施');
insert into sys_dict_data values(1762520000000000246, 6, '管网', 'PIPELINE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000247, 7, '管网节点', 'PIPELINE_NODE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网节点');
insert into sys_dict_data values(1762520000000000248, 8, '监测设备', 'MONITOR_DEVICE', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '监测设备');
insert into sys_dict_data values(1762520000000000249, 9, '用户标注点', 'MARKER', 'gis_attachment_biz_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用户标注点');
insert into sys_dict_data values(1762520000000000250, 10, '运维', 'OPERATION_RECORD', 'gis_attachment_biz_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '运维');
insert into sys_dict_data values(1762520000000000531, 11, '检测记录', 'INSPECTION_RECORD', 'gis_attachment_biz_type', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测记录');
insert into sys_dict_data values(1762520000000000541, 1, '漏水', 'LEAK', 'gis_inspection_node_defect_type', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '节点检测缺陷：漏水');
insert into sys_dict_data values(1762520000000000542, 2, '脱落', 'DETACH', 'gis_inspection_node_defect_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '节点检测缺陷：脱落');
insert into sys_dict_data values(1762520000000000311, 1, '平台对接', 'PLATFORM', 'gis_device_access_mode', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '平台对接');
insert into sys_dict_data values(1762520000000000312, 2, '设备直连', 'DIRECT', 'gis_device_access_mode', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备直连');
insert into sys_dict_data values(1762520000000000321, 1, 'HTTP', 'HTTP', 'gis_device_access_protocol', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTP协议');
insert into sys_dict_data values(1762520000000000322, 2, 'HTTPS', 'HTTPS', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HTTPS协议');
insert into sys_dict_data values(1762520000000000323, 3, 'MQTT', 'MQTT', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT协议');
insert into sys_dict_data values(1762520000000000324, 4, 'WebSocket', 'WebSocket', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket协议');
insert into sys_dict_data values(1762520000000000325, 5, 'Modbus TCP', 'ModbusTCP', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus TCP协议');
insert into sys_dict_data values(1762520000000000326, 6, 'Modbus RTU', 'ModbusRTU', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus RTU协议');
insert into sys_dict_data values(1762520000000000327, 7, 'GB28181', 'GB28181', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181协议');
insert into sys_dict_data values(1762520000000000328, 8, '其他', 'OTHER', 'gis_device_access_protocol', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他协议');
insert into sys_dict_data values(1762520000000000329, 9, 'HJ 212-2017', 'HJ212', 'gis_device_access_protocol', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017协议');
insert into sys_dict_data values(1762580000000000102, 10, 'SL 651-2014', 'SL651', 'gis_device_access_protocol', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014水文监测数据通信规约');
insert into sys_dict_data values(1762520000000000331, 1, '无认证', 'NONE', 'gis_device_auth_type', '', 'default', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无认证');
insert into sys_dict_data values(1762520000000000332, 2, 'Token', 'TOKEN', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Token认证');
insert into sys_dict_data values(1762520000000000333, 3, 'Basic', 'BASIC', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Basic认证');
insert into sys_dict_data values(1762520000000000334, 4, '签名', 'SIGN', 'gis_device_auth_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '签名认证');
insert into sys_dict_data values(1762520000000000335, 5, '证书', 'CERT', 'gis_device_auth_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '证书认证');
insert into sys_dict_data values(1762520000000000336, 6, '密码', 'PASSWORD', 'gis_device_auth_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '密码认证');
insert into sys_dict_data values(1762520000000000341, 1, '主动拉取', 'PULL', 'gis_device_collect_mode', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '主动拉取');
insert into sys_dict_data values(1762520000000000342, 2, '被动订阅', 'SUBSCRIBE', 'gis_device_collect_mode', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '被动订阅');
insert into sys_dict_data values(1762520000000000343, 3, '手工录入', 'MANUAL', 'gis_device_collect_mode', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '手工录入');
insert into sys_dict_data values(1762520000000000344, 4, 'Excel导入', 'IMPORT', 'gis_device_collect_mode', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Excel导入');
insert into sys_dict_data values(1762520000000000345, 5, '模拟数据', 'SIMULATE', 'gis_device_collect_mode', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模拟数据');
insert into sys_dict_data values(1762520000000000351, 1, '成功', 'SUCCESS', 'gis_device_collect_result_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '采集成功');
insert into sys_dict_data values(1762520000000000352, 2, '失败', 'FAILED', 'gis_device_collect_result_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '采集失败');
insert into sys_dict_data values(1762520000000000353, 3, '部分成功', 'PARTIAL_SUCCESS', 'gis_device_collect_result_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '部分成功');
insert into sys_dict_data values(1762520000000000354, 4, '未执行', 'NOT_EXECUTED', 'gis_device_collect_result_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '未执行');
insert into sys_dict_data values(1762520000000000361, 1, '数值', 'NUMBER', 'gis_metric_data_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数值');
insert into sys_dict_data values(1762520000000000362, 2, '文本', 'TEXT', 'gis_metric_data_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '文本');
insert into sys_dict_data values(1762520000000000363, 3, '布尔', 'BOOLEAN', 'gis_metric_data_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '布尔');
insert into sys_dict_data values(1762520000000000364, 4, 'JSON', 'JSON', 'gis_metric_data_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'JSON');
insert into sys_dict_data values(1762520000000000371, 1, '正常', 'NORMAL', 'gis_monitor_data_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常');
insert into sys_dict_data values(1762520000000000372, 2, '超标', 'EXCEEDED', 'gis_monitor_data_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超标');
insert into sys_dict_data values(1762520000000000373, 3, '异常', 'ABNORMAL', 'gis_monitor_data_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '异常');
insert into sys_dict_data values(1762520000000000374, 4, '无效', 'INVALID', 'gis_monitor_data_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无效');
insert into sys_dict_data values(1762520000000000381, 1, '接口采集', 'HTTP', 'gis_monitor_data_source_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接口采集');
insert into sys_dict_data values(1762520000000000382, 2, 'MQTT', 'MQTT', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'MQTT采集');
insert into sys_dict_data values(1762520000000000383, 3, 'WebSocket', 'WEBSOCKET', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'WebSocket采集');
insert into sys_dict_data values(1762520000000000384, 4, 'Modbus', 'MODBUS', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Modbus采集');
insert into sys_dict_data values(1762520000000000385, 5, '手工录入', 'MANUAL', 'gis_monitor_data_source_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '手工录入');
insert into sys_dict_data values(1762520000000000386, 6, 'Excel导入', 'IMPORT', 'gis_monitor_data_source_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Excel导入');
insert into sys_dict_data values(1762520000000000387, 7, '模拟数据', 'SIMULATE', 'gis_monitor_data_source_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '模拟数据');
insert into sys_dict_data values(1762520000000000388, 8, 'HJ 212-2017', 'HJ212', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'HJ 212-2017采集');
insert into sys_dict_data values(1762580000000000103, 9, 'SL 651-2014', 'SL651', 'gis_monitor_data_source_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SL 651-2014采集');
insert into sys_dict_data values(1762520000000000391, 1, '成功', 'SUCCESS', 'gis_raw_data_parse_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '解析成功');
insert into sys_dict_data values(1762520000000000392, 2, '失败', 'FAILED', 'gis_raw_data_parse_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '解析失败');
insert into sys_dict_data values(1762520000000000393, 3, '部分成功', 'PARTIAL_SUCCESS', 'gis_raw_data_parse_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '部分成功');
insert into sys_dict_data values(1762520000000000401, 1, '大于', 'GT', 'gis_warning_condition_type', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '大于');
insert into sys_dict_data values(1762520000000000402, 2, '小于', 'LT', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小于');
insert into sys_dict_data values(1762520000000000403, 3, '区间外', 'OUT_OF_RANGE', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '区间外');
insert into sys_dict_data values(1762520000000000404, 4, '连续超标', 'CONTINUOUS_EXCEEDED', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续超标');
insert into sys_dict_data values(1762520000000000405, 5, '持续超标', 'DURATION_EXCEEDED', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '持续超标');
insert into sys_dict_data values(1762520000000000406, 6, '离线', 'OFFLINE', 'gis_warning_condition_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '离线');
insert into sys_dict_data values(1762520000000000407, 7, '故障', 'FAULT', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '故障');
insert into sys_dict_data values(1762520000000000408, 8, '数据异常', 'DATA_ABNORMAL', 'gis_warning_condition_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数据异常');
insert into sys_dict_data values(1762520000000000430, 9, '连续上升', 'CONTINUOUS_RISING', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续上升');
insert into sys_dict_data values(1762520000000000409, 1, '指标数据', 'METRIC_DATA', 'gis_warning_rule_scope', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '指标数据');
insert into sys_dict_data values(1762520000000000410, 2, '设备状态', 'DEVICE_STATUS', 'gis_warning_rule_scope', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备状态');
insert into sys_dict_data values(1762520000000000411, 1, '一级预警', 'LEVEL_1', 'gis_warning_level', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一级预警');
insert into sys_dict_data values(1762520000000000412, 2, '二级预警', 'LEVEL_2', 'gis_warning_level', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '二级预警');
insert into sys_dict_data values(1762520000000000413, 3, '三级预警', 'LEVEL_3', 'gis_warning_level', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三级预警');
insert into sys_dict_data values(1762520000000000421, 1, '水质超标', 'WATER_QUALITY', 'gis_warning_type', '', 'danger', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '水质超标');
insert into sys_dict_data values(1762520000000000422, 2, '液位超限', 'WATER_LEVEL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '液位超限');
insert into sys_dict_data values(1762520000000000423, 3, '流量异常', 'FLOW', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '流量异常');
insert into sys_dict_data values(1762520000000000424, 4, '雨量异常', 'RAINFALL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '雨量异常');
insert into sys_dict_data values(1762520000000000425, 5, '设备离线', 'DEVICE_OFFLINE', 'gis_warning_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备离线');
insert into sys_dict_data values(1762520000000000426, 6, '设备故障', 'DEVICE_FAULT', 'gis_warning_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备故障');
insert into sys_dict_data values(1762520000000000427, 7, '数据异常', 'DATA_ABNORMAL', 'gis_warning_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '数据异常');
insert into sys_dict_data values(1762520000000000431, 1, '待处置', 'PENDING', 'gis_warning_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待处置');
insert into sys_dict_data values(1762520000000000432, 2, '处理中', 'PROCESSING', 'gis_warning_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '处理中');
insert into sys_dict_data values(1762520000000000433, 3, '已处置', 'PROCESSED', 'gis_warning_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已处置');
insert into sys_dict_data values(1762520000000000434, 4, '已关闭', 'CLOSED', 'gis_warning_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已关闭');
insert into sys_dict_data values(1762520000000000435, 5, '误报', 'FALSE_POSITIVE', 'gis_warning_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '误报');
insert into sys_dict_data values(1762520000000000441, 1, '接收', 'ACCEPT', 'gis_warning_process_action', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接收');
insert into sys_dict_data values(1762520000000000442, 2, '派发', 'DISPATCH', 'gis_warning_process_action', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '派发');
insert into sys_dict_data values(1762520000000000443, 3, '处置', 'PROCESS', 'gis_warning_process_action', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '处置');
insert into sys_dict_data values(1762520000000000444, 4, '关闭', 'CLOSE', 'gis_warning_process_action', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关闭');
insert into sys_dict_data values(1762520000000000445, 5, '标记误报', 'FALSE_POSITIVE', 'gis_warning_process_action', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '标记误报');
insert into sys_dict_data values(1762520000000000451, 1, '系统消息', 'SYSTEM', 'gis_notification_channel', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统消息');
insert into sys_dict_data values(1762520000000000452, 2, '短信', 'SMS', 'gis_notification_channel', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '短信');
insert into sys_dict_data values(1762520000000000453, 3, '邮件', 'EMAIL', 'gis_notification_channel', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '邮件');
insert into sys_dict_data values(1762520000000000454, 4, '企业微信', 'WECHAT_WORK', 'gis_notification_channel', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业微信');
insert into sys_dict_data values(1762520000000000455, 5, '钉钉', 'DINGTALK', 'gis_notification_channel', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '钉钉');
insert into sys_dict_data values(1762520000000000461, 1, '待发送', 'PENDING', 'gis_notification_send_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待发送');
insert into sys_dict_data values(1762520000000000462, 2, '发送成功', 'SUCCESS', 'gis_notification_send_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '发送成功');
insert into sys_dict_data values(1762520000000000463, 3, '发送失败', 'FAILED', 'gis_notification_send_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '发送失败');
insert into sys_dict_data values(1762520000000000464, 4, '跳过', 'SKIPPED', 'gis_notification_send_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '跳过');
insert into sys_dict_data values(1762520000000000471, 1, 'GB28181', 'GB28181', 'gis_video_platform_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GB28181');
insert into sys_dict_data values(1762520000000000472, 2, '海康平台', 'HIKVISION', 'gis_video_platform_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '海康平台');
insert into sys_dict_data values(1762520000000000473, 3, '大华平台', 'DAHUA', 'gis_video_platform_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '大华平台');
insert into sys_dict_data values(1762520000000000474, 4, '直播流', 'STREAM_URL', 'gis_video_platform_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '直播流');
insert into sys_dict_data values(1762520000000000475, 5, '其他', 'OTHER', 'gis_video_platform_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他');
insert into sys_dict_data values(1762520000000000491, 1, '待认证', 'PENDING', 'gis_control_auth_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待认证');
insert into sys_dict_data values(1762520000000000492, 2, '认证通过', 'PASSED', 'gis_control_auth_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '认证通过');
insert into sys_dict_data values(1762520000000000493, 3, '认证失败', 'FAILED', 'gis_control_auth_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '认证失败');
insert into sys_dict_data values(1762520000000000494, 4, '无需认证', 'NOT_REQUIRED', 'gis_control_auth_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无需认证');
insert into sys_dict_data values(1762520000000000501, 1, '待执行', 'PENDING', 'gis_control_execute_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '待执行');
insert into sys_dict_data values(1762520000000000502, 2, '执行中', 'EXECUTING', 'gis_control_execute_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '执行中');
insert into sys_dict_data values(1762520000000000507, 3, '已收到回执', 'REPLIED', 'gis_control_execute_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已收到回执');
insert into sys_dict_data values(1762520000000000508, 4, '等待状态确认', 'WAITING_STATE', 'gis_control_execute_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '等待状态确认');
insert into sys_dict_data values(1762520000000000503, 5, '成功', 'SUCCESS', 'gis_control_execute_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '成功');
insert into sys_dict_data values(1762520000000000504, 6, '失败', 'FAILED', 'gis_control_execute_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '失败');
insert into sys_dict_data values(1762520000000000505, 7, '超时', 'TIMEOUT', 'gis_control_execute_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超时');
insert into sys_dict_data values(1762520000000000506, 8, '撤销', 'CANCELED', 'gis_control_execute_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '撤销');
insert into sys_dict_data values(1762520000000000808, 1, '分析中', 'ANALYZING', 'gis_topology_analyze_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析中');
insert into sys_dict_data values(1762520000000000809, 2, '已完成', 'COMPLETED', 'gis_topology_analyze_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析已完成');
insert into sys_dict_data values(1762520000000000810, 3, '失败', 'FAILED', 'gis_topology_analyze_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析失败');

-- 报警提示窗状态
insert into sys_dict_type values(1762510000000000161, 'GIS报警提示窗状态', 'gis_warning_popup_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS报警提示窗状态');
insert into sys_dict_data values(1762510000000000162, 1, '活动中', 'ACTIVE', 'gis_warning_popup_status', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '活动中');
insert into sys_dict_data values(1762510000000000163, 2, '已确认', 'CONFIRMED', 'gis_warning_popup_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已确认');
insert into sys_dict_data values(1762510000000000164, 3, '已过期', 'EXPIRED', 'gis_warning_popup_status', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '已过期');
-- 点位报警状态
insert into sys_dict_type values(1762510000000000171, 'GIS点位报警状态', 'gis_warning_point_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS点位当前报警级别与确认状态');
insert into sys_dict_data values(1762510000000000172, 1, '无风险', 'NONE', 'gis_warning_point_status', '', 'success', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '无风险');
insert into sys_dict_data values(1762510000000000173, 2, '一级风险，未确认', 'LEVEL_1_UNCONFIRMED', 'gis_warning_point_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一级风险，未确认');
insert into sys_dict_data values(1762510000000000174, 3, '二级风险，未确认', 'LEVEL_2_UNCONFIRMED', 'gis_warning_point_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '二级风险，未确认');
insert into sys_dict_data values(1762510000000000175, 4, '三级风险，未确认', 'LEVEL_3_UNCONFIRMED', 'gis_warning_point_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三级风险，未确认');
insert into sys_dict_data values(1762510000000000176, 5, '一级风险，已确认', 'LEVEL_1_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '一级风险，已确认');
insert into sys_dict_data values(1762510000000000177, 6, '二级风险，已确认', 'LEVEL_2_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '二级风险，已确认');
insert into sys_dict_data values(1762510000000000178, 7, '三级风险，已确认', 'LEVEL_3_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三级风险，已确认');

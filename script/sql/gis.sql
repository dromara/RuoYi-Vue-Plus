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

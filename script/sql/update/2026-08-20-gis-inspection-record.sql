-- GIS 管网与节点检测记录增量脚本

insert into sys_dict_type (
    dict_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762510000000000026, 'GIS节点检测缺陷类型', 'gis_inspection_node_defect_type',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点检测缺陷类型'
where not exists (
    select 1 from sys_dict_type where dict_type = 'gis_inspection_node_defect_type'
);

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000541, 1, '漏水', 'LEAK', 'gis_inspection_node_defect_type', '', 'warning',
       'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '节点检测缺陷：漏水'
where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_inspection_node_defect_type' and dict_value = 'LEAK'
);

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000542, 2, '脱落', 'DETACH', 'gis_inspection_node_defect_type', '', 'danger',
       'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '节点检测缺陷：脱落'
where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_inspection_node_defect_type' and dict_value = 'DETACH'
);

create table if not exists gis_inspection_record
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

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000531, 11, '检测记录', 'INSPECTION_RECORD', 'gis_attachment_biz_type', '',
       'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '检测记录'
where not exists (
    select 1 from sys_dict_data
    where dict_type = 'gis_attachment_biz_type' and dict_value = 'INSPECTION_RECORD'
);

insert into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762500000000000571, '检测记录查询', 1762500000000000130, 10, '', '', '', 'N', 'Y', 'F', '0', '0',
       'gis:inspectionRecord:query', '#', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''
where not exists (select 1 from sys_menu where perms = 'gis:inspectionRecord:query');
insert into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762500000000000572, '检测记录新增', 1762500000000000130, 11, '', '', '', 'N', 'Y', 'F', '0', '0',
       'gis:inspectionRecord:add', '#', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''
where not exists (select 1 from sys_menu where perms = 'gis:inspectionRecord:add');
insert into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762500000000000573, '检测记录修改', 1762500000000000130, 12, '', '', '', 'N', 'Y', 'F', '0', '0',
       'gis:inspectionRecord:edit', '#', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''
where not exists (select 1 from sys_menu where perms = 'gis:inspectionRecord:edit');
insert into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762500000000000574, '检测记录删除', 1762500000000000130, 13, '', '', '', 'N', 'Y', 'F', '0', '0',
       'gis:inspectionRecord:remove', '#', 1761000000000000103, 1761100000000000001, sysdate(), null, null, ''
where not exists (select 1 from sys_menu where perms = 'gis:inspectionRecord:remove');

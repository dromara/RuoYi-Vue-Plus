-- GIS 排口拓扑分析结果固化增量脚本
-- 背景：排口拓扑分析结果固化到 gis_outfall_topology_result 表，支持后台手动触发全量/单排口重算，
-- 重算按钮权限 gis:topology:recompute 挂排口管理菜单下，并初始化分析状态字典。

-- 1. 结果固化表（幂等：已存在时跳过）
create table if not exists gis_outfall_topology_result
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

-- 2. 排口拓扑重算按钮权限（幂等：menu_id 已存在时跳过，不覆盖管理员已做的调整）
insert ignore into sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type,
    visible, status, perms, icon, active_menu, ext, create_dept, create_by, create_time, update_by, update_time, remark
)
values (1762500000000000218, '排口拓扑重算', 1762500000000000210, 8, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology:recompute', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口拓扑分析结果重算按钮权限');

-- 3. 分析状态字典（幂等：按 dict_type / dict_type + dict_value 判重）
insert into sys_dict_type (
    dict_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762510000000000303, 'GIS排口拓扑分析状态', 'gis_topology_analyze_status',
       1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS排口拓扑分析结果固化状态'
where not exists (
    select 1 from sys_dict_type where dict_type = 'gis_topology_analyze_status'
);

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000808, 1, '分析中', 'ANALYZING', 'gis_topology_analyze_status', '', 'warning',
       'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析中'
where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_topology_analyze_status' and dict_value = 'ANALYZING'
);

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000809, 2, '已完成', 'COMPLETED', 'gis_topology_analyze_status', '', 'success',
       'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析已完成'
where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_topology_analyze_status' and dict_value = 'COMPLETED'
);

insert into sys_dict_data (
    dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class,
    is_default, create_dept, create_by, create_time, update_by, update_time, remark
)
select 1762520000000000810, 3, '失败', 'FAILED', 'gis_topology_analyze_status', '', 'danger',
       'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口拓扑分析失败'
where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_topology_analyze_status' and dict_value = 'FAILED'
);

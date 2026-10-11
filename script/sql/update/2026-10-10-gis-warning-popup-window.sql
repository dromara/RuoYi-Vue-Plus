-- ----------------------------
-- 报警提示窗（风险预警提示窗）：建表、字典、菜单权限与电导率三级定值
-- 适用数据库：MySQL 8
--
-- 设计见 openspec/changes/add-warning-popup-window/
--
-- 本脚本包含一处**行为变更**：
--   把电导率三级超标规则 wq_conductivity_severe_exceed 从「1.3×T2」改为定值 1000，
--   与需求文档《风险预警提示窗》§1 的「电导率超标（超标改为定值 1000）」一致。
--   引擎判定侧同步改为「有 threshold_value 定值时优先取定值」，因此二者必须一同上线。
--
-- 脚本可重复执行：
--   · 建表用 create table if not exists
--   · 定值更新带等值判重，重跑不重复写 update_by / update_time
--   · 字典、菜单、菜单授权均按业务键判重
--
-- 执行后若提示窗字典在前端不可见，刷新字典缓存（DELETE /system/dict/type/refreshCache）。
-- ----------------------------

set @schema_name = database();
set @seed_dept = 1761000000000000103;
set @seed_by = 1761100000000000001;
-- 监测预警菜单组
set @warning_group_menu = 1762500000000000500;
-- 预警记录菜单（提示窗权限按钮挂在其下）
set @warning_record_menu = 1762500000000000520;

-- 1. 报警提示窗表
--    本表不做逻辑删除：不设 del_flag 列，删除一律物理 DELETE（新建表，无历史数据需清理）。
create table if not exists gis_warning_popup (
    popup_id           bigint       not null comment '提示窗ID',
    popup_code         varchar(64)  not null comment '提示窗编号',
    device_id          bigint       not null comment '设备ID（点位）',
    device_code        varchar(64)           default null comment '设备编号',
    device_name        varchar(255)          default null comment '设备名称',
    dept_id            bigint                default null comment '所属园区ID（部门ID）',
    enterprise_id      bigint                default null comment '所属企业ID',
    round_no           int          not null comment '轮次，同点位自增，从1开始',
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
    key idx_gis_warning_popup_status_update (popup_status, latest_update_time)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='报警提示窗表';

-- 2. 电导率三级超标改为定值 1000
update gis_warning_rule
set threshold_value      = 1000,
    threshold_multiplier = null,
    update_by            = @seed_by,
    update_time          = sysdate()
where rule_code = 'wq_conductivity_severe_exceed'
  and (threshold_value is null or threshold_value <> 1000);

-- 3. 字典：提示窗状态
insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000161, 'GIS报警提示窗状态', 'gis_warning_popup_status',
       @seed_dept, @seed_by, sysdate(), 'GIS报警提示窗状态'
from dual where not exists (
    select 1 from sys_dict_type where dict_type = 'gis_warning_popup_status'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000162, 1, '活动中', 'ACTIVE', 'gis_warning_popup_status', '', 'warning', 'Y', @seed_dept, @seed_by, sysdate(), '活动中'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_popup_status' and dict_value = 'ACTIVE'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000163, 2, '已确认', 'CONFIRMED', 'gis_warning_popup_status', '', 'success', 'N', @seed_dept, @seed_by, sysdate(), '已确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_popup_status' and dict_value = 'CONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000164, 3, '已过期', 'EXPIRED', 'gis_warning_popup_status', '', 'default', 'N', @seed_dept, @seed_by, sysdate(), '已过期'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_popup_status' and dict_value = 'EXPIRED'
);

-- 4. 字典：点位状态
insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000171, 'GIS点位报警状态', 'gis_warning_point_status',
       @seed_dept, @seed_by, sysdate(), 'GIS点位当前报警级别与确认状态'
from dual where not exists (
    select 1 from sys_dict_type where dict_type = 'gis_warning_point_status'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000172, 1, '无风险', 'NONE', 'gis_warning_point_status', '', 'success', 'Y', @seed_dept, @seed_by, sysdate(), '无风险'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'NONE'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000173, 2, '一级风险，未确认', 'LEVEL_1_UNCONFIRMED', 'gis_warning_point_status', '', 'warning', 'N', @seed_dept, @seed_by, sysdate(), '一级风险，未确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_1_UNCONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000174, 3, '二级风险，未确认', 'LEVEL_2_UNCONFIRMED', 'gis_warning_point_status', '', 'danger', 'N', @seed_dept, @seed_by, sysdate(), '二级风险，未确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_2_UNCONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000175, 4, '三级风险，未确认', 'LEVEL_3_UNCONFIRMED', 'gis_warning_point_status', '', 'danger', 'N', @seed_dept, @seed_by, sysdate(), '三级风险，未确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_3_UNCONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000176, 5, '一级风险，已确认', 'LEVEL_1_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', @seed_dept, @seed_by, sysdate(), '一级风险，已确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_1_CONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000177, 6, '二级风险，已确认', 'LEVEL_2_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', @seed_dept, @seed_by, sysdate(), '二级风险，已确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_2_CONFIRMED'
);
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
select 1762510000000000178, 7, '三级风险，已确认', 'LEVEL_3_CONFIRMED', 'gis_warning_point_status', '', 'info', 'N', @seed_dept, @seed_by, sysdate(), '三级风险，已确认'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_warning_point_status' and dict_value = 'LEVEL_3_CONFIRMED'
);

-- 5. 菜单权限（挂在「预警记录」菜单下的隐藏按钮，供大屏确认动作与查询使用）
insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000561, '提示窗查询', @warning_record_menu, 10, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:warningPopup:list', '#',
       @seed_dept, @seed_by, sysdate(), '报警提示窗列表与活动窗查询'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:warningPopup:list'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000562, '提示窗详情', @warning_record_menu, 11, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:warningPopup:query', '#',
       @seed_dept, @seed_by, sysdate(), '报警提示窗详情'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:warningPopup:query'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000563, '提示窗确认', @warning_record_menu, 12, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:warningPopup:confirm', '#',
       @seed_dept, @seed_by, sysdate(), '报警提示窗业务确认'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:warningPopup:confirm'
);

-- 6. 授权给已拥有「监测预警」菜单组的角色
insert into sys_role_menu (role_id, menu_id)
select distinct rm.role_id, m.menu_id
from sys_role_menu rm
         join sys_menu m
              on m.menu_id in (1762500000000000561, 1762500000000000562, 1762500000000000563)
where rm.menu_id = @warning_group_menu
  and not exists (
    select 1 from sys_role_menu x where x.role_id = rm.role_id and x.menu_id = m.menu_id
);

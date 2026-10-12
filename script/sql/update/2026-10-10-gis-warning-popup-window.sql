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
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='报警提示窗表';

-- 1.1 老库补齐：gis_warning_popup 的后续版本新增列
--     ⚠️ 这是最容易漏的一步：`create table if not exists` 在「提示窗表已由早前版本建立」的库上
--     会整句跳过，新增列永远补不上，运行期报 Unknown column。因此每个后加的列都要单独守卫式加列。
--
--     适用环境：先跑过「只有 popup_id/popup_code/... 基线列」版本、后升级到本脚本的环境；
--     全新安装走上面的 create table，已经带这些列，这里为无操作。
--     幂等：先查 information_schema，不存在才 alter。
set @col_exists = (
    select count(*) from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_warning_popup'
      and column_name = 'trigger_warning_id'
);
set @ddl = if(@col_exists = 0,
    'alter table gis_warning_popup add column trigger_warning_id bigint null comment ''触发预警记录ID（本轮开窗的那条预警记录）'' after round_no',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

set @col_exists = (
    select count(*) from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_warning_popup'
      and column_name = 'latest_warning_id'
);
set @ddl = if(@col_exists = 0,
    'alter table gis_warning_popup add column latest_warning_id bigint null comment ''最近关联预警记录ID（本轮最近一次触发或升级的来源）'' after trigger_warning_id',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

set @idx_exists = (
    select count(*) from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_warning_popup'
      and index_name = 'idx_gis_warning_popup_trigger_warning'
);
set @ddl = if(@idx_exists = 0,
    'alter table gis_warning_popup add key idx_gis_warning_popup_trigger_warning (trigger_warning_id)',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

-- 1.2 清理早期中间版本可能已落在预警记录表上的 popup_id 反向链接列
--     该列已被「中间表关联」方案取代（见 1.3）。若某个环境跑过带该列的早期脚本，
--     这里守卫式删除，避免留下一条无人使用、且会误导后来人的反向外键；未加过的环境为无操作。
set @col_exists = (
    select count(*) from information_schema.columns
    where table_schema = database()
      and table_name = 'gis_warning_record'
      and column_name = 'popup_id'
);
set @ddl = if(@col_exists > 0,
    'alter table gis_warning_record drop column popup_id',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

set @idx_exists = (
    select count(*) from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_warning_record'
      and index_name = 'idx_gis_warning_record_popup'
);
set @ddl = if(@idx_exists > 0,
    'alter table gis_warning_record drop index idx_gis_warning_record_popup',
    'select 1');
prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

-- 1.3 提示窗-预警记录关联表
--     承载「提示窗本轮触发过哪些预警记录」：一轮窗对应本轮触发/升级/刷新的一条或多条记录。
--     用中间表而不是在 gis_warning_record 上加 popup_id——记录表是既有核心表，加列会影响所有写入路径，
--     且中间表能同时承载「关联类型」与「触发顺序」。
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

-- 5. 菜单：在「监测预警」菜单组下、紧跟「预警记录」新增「提示窗列表」页面
--    提示窗列表是一个独立页面（C 型菜单），其详情/确认是页内按钮（F 型菜单）。
--    排序：预警规则 1 / 预警记录 2 / 提示窗列表 3 / 视频通道 4 / 阈值核查 5 / 算法参数 6 / 监测看板 7，
--    因此把原本 order_num>=3 的同组菜单各顺延一位。
insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000560, '提示窗列表', @warning_group_menu, 3, 'warning-popup',
       'gisControl/warning-popup/index', '',
       'N', 'Y', 'C', '0', '0', 'gis:warningPopup:list', 'mdi:bell-alert',
       @seed_dept, @seed_by, sysdate(), '报警提示窗列表'
from dual where not exists (
    select 1 from sys_menu where menu_id = 1762500000000000560
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000561, '提示窗详情', 1762500000000000560, 1, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:warningPopup:query', '#',
       @seed_dept, @seed_by, sysdate(), '报警提示窗详情'
from dual where not exists (
    select 1 from sys_menu where menu_id = 1762500000000000561
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000000562, '提示窗确认', 1762500000000000560, 2, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:warningPopup:confirm', '#',
       @seed_dept, @seed_by, sysdate(), '报警提示窗业务确认'
from dual where not exists (
    select 1 from sys_menu where menu_id = 1762500000000000562
);

-- 同组菜单顺延（只在其 order_num 尚为旧值时更新，可重复执行）
update sys_menu set order_num = 4, update_by = @seed_by, update_time = sysdate()
where menu_id = 1762500000000000530 and order_num = 3;
update sys_menu set order_num = 5, update_by = @seed_by, update_time = sysdate()
where menu_id = 1762500000000002001 and order_num = 3;
update sys_menu set order_num = 6, update_by = @seed_by, update_time = sysdate()
where menu_id = 1762500000000002011 and order_num = 4;
update sys_menu set order_num = 7, update_by = @seed_by, update_time = sysdate()
where menu_id = 1762500000000000550 and order_num = 5;

-- 6. 授权给已拥有「监测预警」菜单组的角色
insert into sys_role_menu (role_id, menu_id)
select distinct rm.role_id, m.menu_id
from sys_role_menu rm
         join sys_menu m
              on m.menu_id in (1762500000000000560, 1762500000000000561, 1762500000000000562)
where rm.menu_id = @warning_group_menu
  and not exists (
    select 1 from sys_role_menu x where x.role_id = rm.role_id and x.menu_id = m.menu_id
);

-- ----------------------------
-- 水质自适应阈值：手动计算与样本明细
-- 适用数据库：MySQL 8
--
-- 设计见 openspec/changes/add-threshold-manual-calc-and-sample-detail/
--
-- 本脚本只做**附加性**变更：新增样本明细表、为既有阈值表补 calc_mode 列、补两个按钮权限点。
-- 阈值算法的剔除下界参数（COD 0.1 / 电导率 100）已并入
-- 2026-09-15-gis-water-quality-warning-engine.sql 的参数初始化段，本脚本不重复插入。
--
-- ⚠️ 通用教训：create table if not exists 不会为已存在的表补列。
--    本脚本对 gis_water_quality_threshold 的 calc_mode 单独写「查表存在 + 查列不存在」的守卫式加列，
--    保证早期版本已建表的库也能补上该列。
--
-- 脚本可重复执行：建表用 create table if not exists，加列与菜单均走「判重 + prepare/execute」。

set @schema_name = database();

-- 种子数据的创建部门与创建人，与既有 GIS 菜单保持一致
set @seed_dept = 1761000000000000103;
set @seed_by = 1761100000000000001;
-- 既有「阈值核查」菜单ID（见 2026-09-15-gis-water-quality-warning-rules.sql）
set @threshold_menu = 1762500000000002001;

-- ----------------------------
-- 1. 为既有阈值表补 calc_mode 列（守卫式）
-- ----------------------------
set @has_threshold_table = (
    select count(*) from information_schema.tables
    where table_schema = @schema_name and table_name = 'gis_water_quality_threshold');
set @has_calc_mode = (
    select count(*) from information_schema.columns
    where table_schema = @schema_name and table_name = 'gis_water_quality_threshold' and column_name = 'calc_mode');
set @sql = if(@has_threshold_table = 1 and @has_calc_mode = 0,
    'alter table gis_water_quality_threshold add column calc_mode varchar(32) default null comment ''计算方式：AUTOMATIC 自动 / MANUAL 手动'' after calc_status',
    'select 1');
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

-- ----------------------------
-- 2. 阈值计算样本明细表
--    按阈值记录关联；重算时先物理删除旧明细再写入，不保留历史版本
-- ----------------------------
create table if not exists gis_water_quality_threshold_sample (
    sample_id      bigint       not null comment '样本明细ID',
    threshold_id   bigint       not null comment '关联的阈值记录ID',
    device_id      bigint                default null comment '设备ID',
    device_code    varchar(64)           default null comment '设备编码，冗余便于排查',
    metric_code    varchar(64)           default null comment '指标编码',
    calc_mode      varchar(32)           default null comment '计算方式：AUTOMATIC 自动 / MANUAL 手动',
    window_start   datetime              default null comment '取样窗口开始时刻',
    window_end     datetime              default null comment '取样窗口结束时刻',
    sample_time    datetime              default null comment '采样时刻',
    sample_value   double                default null comment '采样值',
    participable   tinyint(1)            default null comment '是否参与T2阈值统计：1是，0否',
    exclude_reason varchar(32)           default null comment '未参与原因，取 GisWaterQualitySampleExcludeReasonEnum',
    calc_time      datetime              default null comment '本次计算时刻',
    create_dept    bigint                default null comment '创建部门',
    create_by      bigint                default null comment '创建者',
    create_time    datetime              default null comment '创建时间',
    update_by      bigint                default null comment '更新者',
    update_time    datetime              default null comment '更新时间',
    primary key (sample_id),
    key idx_gis_wq_threshold_sample_threshold (threshold_id),
    key idx_gis_wq_threshold_sample_metric (metric_code),
    key idx_gis_wq_threshold_sample_participable (participable)
) engine=innodb default charset=utf8mb4 collate=utf8mb4_general_ci comment='水质自适应阈值计算样本明细表';

-- ----------------------------
-- 3. 菜单与权限点
--    挂在既有「阈值核查」菜单下
-- ----------------------------
insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002004, '阈值手动计算', @threshold_menu, 3, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:waterQualityThreshold:manualCalc', '#',
       @seed_dept, @seed_by, sysdate(), '按用户指定日期范围手动复算阈值'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityThreshold:manualCalc'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002005, '阈值样本明细', @threshold_menu, 4, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:waterQualityThreshold:sample', '#',
       @seed_dept, @seed_by, sysdate(), '查看本次阈值计算参与的有效样本'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityThreshold:sample'
);

-- 3.1 授权给已拥有「阈值核查」菜单的角色
insert into sys_role_menu (role_id, menu_id)
select distinct rm.role_id, m.menu_id
from sys_role_menu rm
         join sys_menu m on m.menu_id in (1762500000000002004, 1762500000000002005)
where rm.menu_id = @threshold_menu
  and not exists (
    select 1 from sys_role_menu x where x.role_id = rm.role_id and x.menu_id = m.menu_id
);

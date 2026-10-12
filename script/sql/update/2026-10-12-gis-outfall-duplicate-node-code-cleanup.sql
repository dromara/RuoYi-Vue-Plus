-- GIS 排口节点编号重复数据清理增量脚本
-- 背景：2026-08-26 10 时一次批量导入（create_by = 1761100000000000001）把同一份数据写了两遍，
-- 造成 gis_outfall.outfall_node_code 出现 65 组重复、共 131 条记录；其中 47 组业务字段完全相同、
-- 18 组存在字段差异。节点表 gis_pipeline_node（39792 条）节点编号本身唯一，问题只在排口表。
-- 处理：仅清理 47 组“业务字段完全相同”的多余副本，按 (dept_id, outfall_node_code) 分组保留
-- outfall_id 最小的一条（最早插入的一条），其余物理删除，并同步删除其排口拓扑分析固化结果。
-- 18 组存在字段差异的记录不在本脚本处理范围内，步骤 5 提供审查查询，需业务确认后再单独清理。
-- 说明：
--   1) gis_outfall.del_flag 未启用逻辑删除（实体上 @TableLogic 已注释），后台删除走物理删除，
--      故本脚本与业务语义一致执行物理删除；
--   2) 排口编码规则 outfall 的断号补偿为关闭（gap_fill_enabled = N），删除后 outfall_code
--      不会回收到断号池，无需同步 sys_business_code_* 表；
--   3) 删除前请先执行步骤 0、1，确认待删除数量为 47。
-- 执行前请务必备份数据库或确认步骤 1 的备份表已生成。

-- ============================================================================
-- 步骤 0：删除前核对（只读，预期：重复 65 组 / 131 条，其中完全重复 47 组）
-- ============================================================================
select count(*) as dup_groups
from (
    select dept_id, outfall_node_code
    from gis_outfall
    where outfall_node_code is not null and outfall_node_code <> '' and del_flag = '0'
    group by dept_id, outfall_node_code
    having count(*) > 1
) t;

-- ============================================================================
-- 步骤 1：备份待删除记录（DDL 会隐式提交，故必须独立于步骤 2 的事务执行）
-- 幂等：备份表已存在时跳过创建，避免重复执行覆盖首次备份内容。
-- ============================================================================
create table if not exists gis_outfall_dup_backup_20261012 like gis_outfall;

insert into gis_outfall_dup_backup_20261012
with base as (
    select o.outfall_id, o.dept_id, o.outfall_node_code,
           md5(concat_ws('|',
               ifnull(o.outfall_name, ''), ifnull(o.target_type, ''), ifnull(o.target_id, ''),
               ifnull(o.enterprise_id, ''), ifnull(o.river_id, ''), ifnull(o.region_name, ''),
               ifnull(o.outfall_type, ''), ifnull(o.discharge_type, ''), ifnull(o.discharge_destination, ''),
               ifnull(o.stake_no, ''), ifnull(o.pipe_diameter, ''), ifnull(o.pipe_bottom_elevation, ''),
               ifnull(o.design_discharge, ''), ifnull(o.permitted_discharge, ''),
               ifnull(o.longitude, ''), ifnull(o.latitude, ''), ifnull(o.operation_unit, ''),
               ifnull(o.contact_person, ''), ifnull(o.contact_phone, ''), ifnull(o.status, ''),
               ifnull(o.remark, ''))) as biz_sig
    from gis_outfall o
    where o.outfall_node_code is not null and o.outfall_node_code <> '' and o.del_flag = '0'
),
grp as (
    select dept_id, outfall_node_code, count(*) as grp_cnt, count(distinct biz_sig) as sig_cnt
    from base
    group by dept_id, outfall_node_code
),
ranked as (
    select b.outfall_id, b.dept_id, b.outfall_node_code,
           row_number() over (partition by b.dept_id, b.outfall_node_code order by b.outfall_id) as rn
    from base b
)
select o.*
from gis_outfall o
join ranked r on r.outfall_id = o.outfall_id
join grp g on g.dept_id = r.dept_id and g.outfall_node_code = r.outfall_node_code
where g.grp_cnt > 1 and g.sig_cnt = 1 and r.rn > 1;

create table if not exists gis_outfall_topology_result_dup_backup_20261012 like gis_outfall_topology_result;

insert into gis_outfall_topology_result_dup_backup_20261012
select t.*
from gis_outfall_topology_result t
join gis_outfall_dup_backup_20261012 b on b.outfall_id = t.outfall_id;

-- 核对：待删除排口副本应为 47，对应拓扑分析结果应为 47
select (select count(*) from gis_outfall_dup_backup_20261012) as backup_outfall_rows,
       (select count(*) from gis_outfall_topology_result_dup_backup_20261012) as backup_topology_rows;

-- ============================================================================
-- 步骤 2：删除多余副本（排口与拓扑分析结果同一事务，避免留下孤儿数据）
-- 前置条件：步骤 1 的备份行数为 47；不满足时不要继续执行。
-- ============================================================================
start transaction;

delete t
from gis_outfall_topology_result t
join gis_outfall_dup_backup_20261012 b on b.outfall_id = t.outfall_id;

delete o
from gis_outfall o
join gis_outfall_dup_backup_20261012 b on b.outfall_id = o.outfall_id;

commit;

-- ============================================================================
-- 步骤 3：执行后校验（预期 remaining_exact_duplicate_groups = 0）
-- ============================================================================
select count(*) as remaining_exact_duplicate_groups
from (
    select dept_id, outfall_node_code
    from (
        select o.dept_id, o.outfall_node_code,
               md5(concat_ws('|',
                   ifnull(o.outfall_name, ''), ifnull(o.target_type, ''), ifnull(o.target_id, ''),
                   ifnull(o.enterprise_id, ''), ifnull(o.river_id, ''), ifnull(o.region_name, ''),
                   ifnull(o.outfall_type, ''), ifnull(o.discharge_type, ''), ifnull(o.discharge_destination, ''),
                   ifnull(o.stake_no, ''), ifnull(o.pipe_diameter, ''), ifnull(o.pipe_bottom_elevation, ''),
                   ifnull(o.design_discharge, ''), ifnull(o.permitted_discharge, ''),
                   ifnull(o.longitude, ''), ifnull(o.latitude, ''), ifnull(o.operation_unit, ''),
                   ifnull(o.contact_person, ''), ifnull(o.contact_phone, ''), ifnull(o.status, ''),
                   ifnull(o.remark, ''))) as biz_sig
        from gis_outfall o
        where o.outfall_node_code is not null and o.outfall_node_code <> '' and o.del_flag = '0'
    ) s
    group by dept_id, outfall_node_code
    having count(*) > 1 and count(distinct biz_sig) = 1
) t;

-- ============================================================================
-- 步骤 4：确认拓扑分析结果无孤儿记录（预期 orphan_topology = 0）
-- ============================================================================
select count(*) as orphan_topology
from gis_outfall_topology_result t
left join gis_outfall o on o.outfall_id = t.outfall_id
where o.outfall_id is null;

-- ============================================================================
-- 步骤 5：审查仍存在字段差异的 18 组（本脚本不处理，需业务确认）
-- ============================================================================
select o.dept_id,
       o.outfall_node_code,
       count(*) as cnt,
       group_concat(concat(o.outfall_code, ' / ', o.outfall_name, ' / target_id=', ifnull(o.target_id, 'NULL'))
                    order by o.outfall_id separator ' ;; ') as detail
from gis_outfall o
join (
    select dept_id, outfall_node_code
    from (
        select o2.dept_id, o2.outfall_node_code,
               md5(concat_ws('|',
                   ifnull(o2.outfall_name, ''), ifnull(o2.target_type, ''), ifnull(o2.target_id, ''),
                   ifnull(o2.enterprise_id, ''), ifnull(o2.river_id, ''), ifnull(o2.region_name, ''),
                   ifnull(o2.outfall_type, ''), ifnull(o2.discharge_type, ''), ifnull(o2.discharge_destination, ''),
                   ifnull(o2.stake_no, ''), ifnull(o2.pipe_diameter, ''), ifnull(o2.pipe_bottom_elevation, ''),
                   ifnull(o2.design_discharge, ''), ifnull(o2.permitted_discharge, ''),
                   ifnull(o2.longitude, ''), ifnull(o2.latitude, ''), ifnull(o2.operation_unit, ''),
                   ifnull(o2.contact_person, ''), ifnull(o2.contact_phone, ''), ifnull(o2.status, ''),
                   ifnull(o2.remark, ''))) as biz_sig
        from gis_outfall o2
        where o2.outfall_node_code is not null and o2.outfall_node_code <> '' and o2.del_flag = '0'
    ) s
    group by dept_id, outfall_node_code
    having count(*) > 1 and count(distinct biz_sig) > 1
) d on d.dept_id = o.dept_id and d.outfall_node_code = o.outfall_node_code
where o.del_flag = '0'
group by o.dept_id, o.outfall_node_code
order by o.dept_id, o.outfall_node_code;

-- ============================================================================
-- 回滚说明：如需恢复，执行以下语句（备份表保留至确认无误后手动清理）
-- ============================================================================
-- insert into gis_outfall select * from gis_outfall_dup_backup_20261012;
-- insert into gis_outfall_topology_result select * from gis_outfall_topology_result_dup_backup_20261012;

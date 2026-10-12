-- GIS 排口节点编号差异组清理脚本（第一批：同一所属对象的重复录入）
-- 背景：2026-10-12 已清理 47 组业务字段完全相同的重复副本，剩余 18 组存在字段差异。
-- 本脚本处理其中 9 组可确证“同一所属对象、同一排口类型”的重复录入（仅排口名称或坐标精度差异），
-- 按 (dept_id, outfall_node_code) 分组保留 outfall_id 最小的一条，其余物理删除并级联删除拓扑分析结果。
-- 剩余 8 组涉及不同企业、不同排口类型或归属冲突，需业务确认，不在本脚本范围（见配套审查查询）。

-- 本批处理的 9 组（按 dept_id + outfall_node_code 明确列举，便于复核）
--   WS061921  同一企业 安徽兴盛达制冷铜管制造有限公司，仅名称差异
--   WS066104  同一企业 玉贵管业有限公司，3 条仅名称差异
--   WS094687  同一企业 滁州冠辉新材料有限公司，仅名称差异
--   WS22721   同一企业 安徽凯普瑞特新能源科技有限公司，仅名称差异
--   WS21358   同一小区（RESIDENTIAL），名称相同仅纬度微差
--   Y21625    同一小区 北京公馆，仅名称差异
--   Y21631    同一小区 北京公馆，仅名称差异
--   WS101829  名称相同、所属对象均空，仅坐标微差
--   WS101878  名称相同、所属对象均空，仅坐标微差

-- ============================================================================
-- 步骤 1：备份待删除记录
-- ============================================================================
create table if not exists gis_outfall_diff_backup_20261012_a like gis_outfall;

insert into gis_outfall_diff_backup_20261012_a
select o.*
from gis_outfall o
join (
    select dept_id, outfall_node_code, min(outfall_id) as keep_id
    from gis_outfall
    where del_flag = '0'
      and (dept_id, outfall_node_code) in (
          (1761000000000000102, 'WS061921'),
          (1761000000000000102, 'WS066104'),
          (1761000000000000102, 'WS094687'),
          (1761000000000000102, 'WS22721'),
          (1761000000000000102, 'WS21358'),
          (1761000000000000102, 'Y21625'),
          (1761000000000000102, 'Y21631'),
          (1761000000000000102, 'WS101829'),
          (1761000000000000102, 'WS101878')
      )
    group by dept_id, outfall_node_code
) k on k.dept_id = o.dept_id and k.outfall_node_code = o.outfall_node_code
where o.del_flag = '0' and o.outfall_id <> k.keep_id;

create table if not exists gis_outfall_topology_result_diff_backup_20261012_a like gis_outfall_topology_result;

insert into gis_outfall_topology_result_diff_backup_20261012_a
select t.*
from gis_outfall_topology_result t
join gis_outfall_diff_backup_20261012_a b on b.outfall_id = t.outfall_id;

-- 核对：待删除排口副本应为 10，对应拓扑分析结果应为 10
select (select count(*) from gis_outfall_diff_backup_20261012_a) as backup_outfall_rows,
       (select count(*) from gis_outfall_topology_result_diff_backup_20261012_a) as backup_topology_rows;

-- ============================================================================
-- 步骤 2：删除（排口与拓扑结果同一事务）
-- ============================================================================
start transaction;

delete t
from gis_outfall_topology_result t
join gis_outfall_diff_backup_20261012_a b on b.outfall_id = t.outfall_id;

delete o
from gis_outfall o
join gis_outfall_diff_backup_20261012_a b on b.outfall_id = o.outfall_id;

commit;

-- ============================================================================
-- 步骤 3：校验（预期 remaining_dup_groups = 9）
-- ============================================================================
select count(*) as remaining_dup_groups
from (
    select dept_id, outfall_node_code
    from gis_outfall
    where outfall_node_code is not null and outfall_node_code <> '' and del_flag = '0'
    group by dept_id, outfall_node_code
    having count(*) > 1
) t;

select count(*) as orphan_topology
from gis_outfall_topology_result t
left join gis_outfall o on o.outfall_id = t.outfall_id
where o.outfall_id is null;

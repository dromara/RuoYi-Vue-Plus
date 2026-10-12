-- GIS 排口节点编号差异组清理脚本（第二批：剩余 9 组）
-- 背景：2026-10-12 已完成两批清理——
--   第一批 47 组“业务字段完全相同”的重复副本；
--   第二批 9 组“同一所属对象、同一排口类型”的重复录入。
-- 本脚本处理剩余 9 组（组内记录指向不同企业、不同排口类型或归属冲突），
-- 按业务确认结论执行删除：按 (dept_id, outfall_node_code) 分组保留 outfall_id 最小的一条，
-- 其余物理删除，并级联删除对应的排口拓扑分析固化结果。
-- 说明：本批删除会丢失组内非保留记录的信息，执行前已做落盘备份，必要时可用备份恢复。

-- 本批处理的 9 组（按 dept_id + outfall_node_code 明确列举，便于复核）
--   YS214662  保留 安徽沙丰新材料(COMPANY)  ，删除 河道排口(RIVER)
--   YS215002  保留 圣宝新能源排口           ，删除 昶旭电子排口
--   WS22405   保留 滁州中集新材料雨水排口    ，删除 安徽省富胜和有限公司
--   WS22632   保留 安徽优凯普电子排口        ，删除 兴阳机械排口
--   Y053580   保留 排口接入沟道             ，删除 排口
--   Y061540   保留 天祥空调科技排口(RAIN)    ，删除 安徽天祥空调科技排口(SEWAGE)
--   Y061725   保留 品生电力科技             ，删除 安徽上石生活科技排口
--   Y101765   保留 汉磨光缆排口             ，删除 旭日华新能源排口
--   Y22651B   保留 全椒双林机械雨水排口接入  ，删除 滁州智源电气科技排口

-- ============================================================================
-- 步骤 1：备份待删除记录
-- ============================================================================
create table if not exists gis_outfall_diff_backup_20261012_b like gis_outfall;

insert into gis_outfall_diff_backup_20261012_b
select o.*
from gis_outfall o
join (
    select dept_id, outfall_node_code, min(outfall_id) as keep_id
    from gis_outfall
    where del_flag = '0'
      and (dept_id, outfall_node_code) in (
          (1761000000000000101, 'YS214662'),
          (1761000000000000101, 'YS215002'),
          (1761000000000000102, 'WS22405'),
          (1761000000000000102, 'WS22632'),
          (1761000000000000102, 'Y053580'),
          (1761000000000000102, 'Y061540'),
          (1761000000000000102, 'Y061725'),
          (1761000000000000102, 'Y101765'),
          (1761000000000000102, 'Y22651B')
      )
    group by dept_id, outfall_node_code
) k on k.dept_id = o.dept_id and k.outfall_node_code = o.outfall_node_code
where o.del_flag = '0' and o.outfall_id <> k.keep_id;

create table if not exists gis_outfall_topology_result_diff_backup_20261012_b like gis_outfall_topology_result;

insert into gis_outfall_topology_result_diff_backup_20261012_b
select t.*
from gis_outfall_topology_result t
join gis_outfall_diff_backup_20261012_b b on b.outfall_id = t.outfall_id;

-- 核对：待删除排口副本应为 9，对应拓扑分析结果应为 9
select (select count(*) from gis_outfall_diff_backup_20261012_b) as backup_outfall_rows,
       (select count(*) from gis_outfall_topology_result_diff_backup_20261012_b) as backup_topology_rows;

-- ============================================================================
-- 步骤 2：删除（排口与拓扑结果同一事务）
-- ============================================================================
start transaction;

delete t
from gis_outfall_topology_result t
join gis_outfall_diff_backup_20261012_b b on b.outfall_id = t.outfall_id;

delete o
from gis_outfall o
join gis_outfall_diff_backup_20261012_b b on b.outfall_id = o.outfall_id;

commit;

-- ============================================================================
-- 步骤 3：校验（预期 remaining_dup_groups = 0，orphan_topology = 0）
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

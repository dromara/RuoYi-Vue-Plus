-- GIS 排口重复数据清理——数据库内备份表清理脚本
-- 背景：2026-10-12 分三批清理 gis_outfall 节点编号重复数据，共删除 66 条多余副本
-- （第一批 47 条 + 第二批 10 条 + 第三批 9 条），并级联删除 66 条排口拓扑分析固化结果。
-- 清理过程在库内保留了 6 张行备份表，现业务已确认清理结果无误，执行本脚本删除这些备份表。
-- 前置条件：库外落盘备份已确认可用且包含全部被删记录——
--   /Users/ahao/.codex/visualizations/2026/10/12/01a12eb4-5519-7440-aff3-eb647397a15d/backup/
--     gis_outfall_before.sql                    初始 822 条（含全部被删记录）
--     gis_outfall_before_tierA.sql              775 条
--     gis_outfall_before_tierB.sql              765 条
--     gis_outfall_topology_result_before*.sql   对应拓扑分析结果
-- 说明：本脚本执行后，库内将不再保留被删记录的副本，恢复只能依赖上述落盘备份。

drop table if exists gis_outfall_dup_backup_20261012;
drop table if exists gis_outfall_topology_result_dup_backup_20261012;
drop table if exists gis_outfall_diff_backup_20261012_a;
drop table if exists gis_outfall_topology_result_diff_backup_20261012_a;
drop table if exists gis_outfall_diff_backup_20261012_b;
drop table if exists gis_outfall_topology_result_diff_backup_20261012_b;

-- 校验：应返回 0
select count(*) as remaining_backup_tables
from information_schema.tables
where table_schema = database() and table_name like '%_20261012%';

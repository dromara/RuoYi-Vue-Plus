-- GIS 排口节点编号唯一索引增量脚本
-- 背景：2026-08-26 批量导入导致 gis_outfall.outfall_node_code 出现 65 组重复（131 条），
-- 已分三批清理完毕。为防止后续导入再次产生重复，为节点编号补充唯一约束。
-- 参照：节点表 gis_pipeline_node 已有同构唯一索引 uk_gis_pipeline_node_code (node_code)。
-- 说明：
--   1) 节点编号取全局唯一（与节点表口径一致），不按 dept_id 分组；
--      已确认当前数据无跨园区同编号情况（cross_dept_same_code = 0）。
--   2) gis_outfall.outfall_node_code 为 not null default ''，唯一索引会同时限制空串只能出现一次；
--      业务侧节点编号为必填（GisOutfallBo 上 @NotBlank），应用层已增加重复校验（提示“节点编号已存在”），
--      因此该约束不会影响正常业务，仅作为数据库最后一道防线。
--   3) 若后续允许节点编号为空，需先改为允许 NULL（NULL 不参与唯一约束）并去掉 default ''。
-- 执行前请确认：全库已无重复节点编号（下面的校验语句应返回 0）。

-- ============================================================================
-- 步骤 0：加索引前校验（预期均为 0）
-- ============================================================================
select count(*) as duplicate_node_code_groups
from (
    select outfall_node_code
    from gis_outfall
    where outfall_node_code is not null and outfall_node_code <> ''
    group by outfall_node_code
    having count(*) > 1
) t;

select count(*) as blank_node_code_rows
from gis_outfall
where outfall_node_code is null or outfall_node_code = '';

-- ============================================================================
-- 步骤 1：创建唯一索引（幂等：已存在则跳过）
-- ============================================================================
set @idx_exists := (
    select count(*)
    from information_schema.statistics
    where table_schema = database()
      and table_name = 'gis_outfall'
      and index_name = 'uk_gis_outfall_node_code'
);

set @ddl := if(@idx_exists = 0,
    'alter table gis_outfall add unique key uk_gis_outfall_node_code (outfall_node_code)',
    'select ''uk_gis_outfall_node_code already exists'' as skipped');

prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;

-- ============================================================================
-- 步骤 2：校验索引已生效
-- ============================================================================
select index_name, non_unique, column_name
from information_schema.statistics
where table_schema = database()
  and table_name = 'gis_outfall'
  and index_name = 'uk_gis_outfall_node_code';

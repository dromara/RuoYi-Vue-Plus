-- GIS 管线起终点节点占位符清理增量脚本
-- 背景：2026-08-31/09-01 批量导入的源数据把空节点字段写成了字面量 '<空>'，
-- 造成 587 条 end_node_id、166 条 start_node_id 指向节点表中不存在的"幽灵节点"，
-- 排口拓扑 BFS 沿 '<空>' 扩散，把全库无关管网拉进分析结果。
-- 处理：把占位符节点字段置 NULL（管线编号不动，保持业务标识稳定）；
-- 算法侧已同步增加节点存在性校验，置 NULL 后 BFS 按空白自动跳过。
-- 执行后需手动触发一次全量拓扑重算（勾选"同时重算已分析成功的排口"）刷新固化结果。

-- 幂等：占位符已清理后再次执行无效果
update gis_pipeline
set end_node_id = null, update_time = sysdate()
where end_node_id = '<空>';

update gis_pipeline
set start_node_id = null, update_time = sysdate()
where start_node_id = '<空>';

-- 校验：执行后应为 0
select count(*) as remaining_placeholder
from gis_pipeline
where start_node_id = '<空>' or end_node_id = '<空>';

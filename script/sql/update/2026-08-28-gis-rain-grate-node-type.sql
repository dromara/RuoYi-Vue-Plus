-- GIS 雨水篦独立节点类型升级：新增节点类型 RAIN_GRATE（雨水篦），不再依赖名称含“篦”筛选。
-- 1. 新增字典 gis_pipeline_node_type：雨水篦(RAIN_GRATE)；
-- 2. 存量数据清洗：节点名称含“篦”的雨水井(RAIN_WELL)、污水井(SEWAGE_WELL)统一转为雨水篦(RAIN_GRATE)，
--    历史数据曾以名称含不含“篦”区分雨水井与雨水篦，本次按名称清洗为独立类型。

-- 1. 新增字典数据（幂等）
insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000087, 7, '雨水篦', 'RAIN_GRATE', 'gis_pipeline_node_type', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '雨水篦'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_node_type' and dict_value = 'RAIN_GRATE');

-- 2. 存量数据清洗：名称含“篦”的雨水井转为雨水篦（幂等，可重复执行）
update gis_pipeline_node
set node_type = 'RAIN_GRATE'
where node_type = 'RAIN_WELL'
  and pipeline_node_name like '%篦%';

-- 3. 存量数据清洗：名称含“篦”的污水井转为雨水篦（历史误录为污水井的雨水篦，幂等，可重复执行）
update gis_pipeline_node
set node_type = 'RAIN_GRATE'
where node_type = 'SEWAGE_WELL'
  and pipeline_node_name like '%篦%';

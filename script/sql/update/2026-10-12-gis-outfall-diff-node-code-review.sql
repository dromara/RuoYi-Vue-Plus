-- GIS 排口节点编号差异组审查清单（剩余 9 组，需业务确认后再清理）
-- 背景：2026-10-12 已完成两批清理——
--   第一批 47 组“业务字段完全相同”的重复副本；
--   第二批 9 组“同一所属对象、同一排口类型”的重复录入。
-- 本文件为只读审查查询，用于确认剩余 9 组：这些组排口名称/所属对象/排口类型存在实质差异，
-- 可能是“同一节点挂接多个不同排口”（业务上合法）或“错误关联”（需要修正），不能自动判定。

-- 1. 剩余 9 组总览：各组记录数、名称种类数、所属对象种类数、排口类型种类数
select o.dept_id,
       o.outfall_node_code,
       count(*) as cnt,
       count(distinct o.outfall_name) as name_kinds,
       count(distinct ifnull(o.target_type, 'N')) as target_type_kinds,
       count(distinct ifnull(o.target_id, 'N')) as target_id_kinds,
       count(distinct ifnull(o.outfall_type, 'N')) as outfall_type_kinds
from gis_outfall o
where o.outfall_node_code is not null and o.outfall_node_code <> '' and o.del_flag = '0'
group by o.dept_id, o.outfall_node_code
having count(*) > 1
order by o.dept_id, o.outfall_node_code;

-- 2. 剩余 9 组逐条明细（含所属企业/河道名称，便于核对是否关联错误）
select o.dept_id,
       o.outfall_node_code,
       o.outfall_id,
       o.outfall_code,
       o.outfall_name,
       o.target_type,
       o.target_id,
       case o.target_type
           when 'COMPANY' then e.enterprise_name
           when 'RIVER' then r.river_name
           when 'RESIDENTIAL' then '小区'
           when 'PUBLIC' then '公建'
           else o.target_type
       end as target_name,
       o.outfall_type,
       o.longitude,
       o.latitude,
       o.create_time
from gis_outfall o
left join gis_enterprise e on e.enterprise_id = o.target_id and o.target_type = 'COMPANY'
left join gis_river r on r.river_id = o.target_id and o.target_type = 'RIVER'
join (
    select dept_id, outfall_node_code
    from gis_outfall
    where del_flag = '0' and outfall_node_code is not null and outfall_node_code <> ''
    group by dept_id, outfall_node_code
    having count(*) > 1
) d on d.dept_id = o.dept_id and d.outfall_node_code = o.outfall_node_code
where o.del_flag = '0'
order by o.dept_id, o.outfall_node_code, o.outfall_id;

-- 3. 关联影响：剩余重复组的排口是否已绑定监测设备/告警规则/拓扑边（决定删除前的处理方式）
select o.outfall_node_code,
       (select count(*) from gis_device_bind t where t.target_type = 'OUTFALL' and t.target_id = o.outfall_id) as device_bind,
       (select count(*) from gis_warning_rule t where t.target_type = 'OUTFALL' and t.target_id = o.outfall_id) as warning_rule,
       (select count(*) from gis_warning_record t where t.target_type = 'OUTFALL' and t.target_id = o.outfall_id) as warning_record,
       (select count(*) from gis_topology_edge t where t.target_type = 'OUTFALL' and t.target_id = o.outfall_id) as topology_edge,
       (select count(*) from gis_attachment t where t.biz_type = 'OUTFALL' and t.biz_id = o.outfall_id) as attachment,
       (select count(*) from gis_change_log t where t.biz_type = 'OUTFALL' and t.biz_id = o.outfall_id) as change_log
from gis_outfall o
join (
    select dept_id, outfall_node_code
    from gis_outfall
    where del_flag = '0' and outfall_node_code is not null and outfall_node_code <> ''
    group by dept_id, outfall_node_code
    having count(*) > 1
) d on d.dept_id = o.dept_id and d.outfall_node_code = o.outfall_node_code
where o.del_flag = '0'
order by o.outfall_node_code, o.outfall_id;

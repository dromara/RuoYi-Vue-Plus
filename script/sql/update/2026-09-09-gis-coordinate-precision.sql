-- GIS 经纬度字段精度收口：返回给前端的经纬度最多保留 6 位小数。
-- 处理方式：数据库字段层限制——七张业务表的经纬度列由 double 调整为 double(10, 6)，
-- 存量数据由 MySQL 在 ALTER 时四舍五入到 6 位小数，后续写入（含 Excel 导入、SHP 导入发布）超过 6 位时自动四舍五入。
-- 应用代码不做任何截断，接口返回值即数据库存储值。
-- 注意：排口拓扑分析固化结果 gis_outfall_topology_result.result_json 中缓存的历史经纬度不受本脚本影响，
--       需在执行后调用"全量重算拓扑分析"（勾选"同时重算已分析成功的排口"）刷新固化 JSON。

alter table gis_enterprise
    modify column longitude double(10, 6) null comment '中心点经度',
    modify column latitude double(10, 6) null comment '中心点纬度';

alter table gis_outfall
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

alter table gis_emergency_pool
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

alter table gis_hydraulic_facility
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

alter table gis_pipeline_node
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

alter table gis_monitor_device
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

alter table gis_marker
    modify column longitude double(10, 6) null comment '经度',
    modify column latitude double(10, 6) null comment '纬度';

-- GIS历史监测数据TDengine迁移说明
-- 本脚本不应在MySQL客户端执行TDengine DDL；请在taos客户端或TDengine JDBC连接中执行。
-- 应用连接配置参考uav-cloud：dynamic-datasource数据源名为tdengine，使用jdbc:TAOS-RS和REST驱动。
-- spring.datasource.dynamic.datasource.tdengine.url=jdbc:TAOS-RS://127.0.0.1:6041/gis
-- spring.datasource.dynamic.datasource.tdengine.driverClassName=com.taosdata.jdbc.rs.RestfulDriver

-- 1. 创建数据库（按部署环境调整保留周期）
-- create database if not exists gis duration 10d keep 3650d;

-- 2. 创建超级表
-- create stable if not exists gis.gis_monitor_history (
--     collect_time timestamp,
--     history_id bigint composite key,
--     device_id bigint,
--     metric_value_num double,
--     metric_value_raw varchar(128),
--     metric_name varchar(128),
--     metric_unit varchar(32),
--     data_status varchar(32),
--     source_type varchar(32),
--     raw_data_id bigint,
--     target_type varchar(32),
--     target_id bigint,
--     enterprise_id bigint,
--     dept_id bigint,
--     remark varchar(500)
-- ) tags (device_code varchar(64), metric_code varchar(64));

-- 3. 历史回填建议
-- 从MySQL gis_monitor_data_history按history_id递增批量读取，关联gis_monitor_device.device_code，
-- 按device_code + metric_code分组，每组最多1000行，使用INSERT INTO ... USING ... TAGS ... VALUES (...), (...)批量写入。
-- 应用运行时由GisTdengineMonitorDataHistoryStore在启动阶段创建database/stable，首次写入时创建对应子表语义由stable写入承载。
-- device_code为空的数据暂留MySQL并记录迁移失败清单。

-- 4. 上线顺序
-- gis.tdengine.read-enabled=false
-- 新历史数据只写TDengine，不再写入MySQL历史表。
-- 完成数量/时间范围/重复采集时间/聚合结果比对后再设置read-enabled=true。
-- 出现异常时关闭read-enabled可回退MySQL存量历史查询；本脚本不删除MySQL历史表。

# GIS 历史监测数据 TDengine 全量回填运行手册

## 1. 执行口径

本次任务将 MySQL `gis_monitor_data_history` 中 `del_flag = '0'` 的有效历史数据全量追加到 TDengine `gis.gis_monitor_history`。

- 迁移采用只追加方式，保留 TDengine 迁移前已有数据，不清理数据库、超级表或子表。
- 已确认 MySQL 历史存量与 TDengine 既有数据不存在交集，因此不做跨库去重。
- MySQL 历史表迁移后继续保留，不删除、不截断。
- 迁移期间必须保持停写，设备上报、手工录入、模拟上报和其他监测数据写入入口均不得产生新历史数据。
- 只允许一个应用实例启用迁移开关。

2026-08-21 已观测的预检样例为：MySQL 有效历史数据 `1,983,407` 条、15 台设备、118 个设备指标组合、设备编码缺失 0 条。该值仅用于对照，正式执行前必须重新运行本手册的预检 SQL。

## 2. 执行前检查

### 2.1 停写确认

逐项确认并记录负责人和确认时间：

- 停止或隔离 MQTT 消费实例。
- 停止 HJ212 TCP 和 HTTP JSON 上报入口。
- 禁止后台手工写入、模拟写入和采集任务写入。
- 确认没有其他脚本直接写 MySQL 历史表或 TDengine 历史超级表。
- 保持业务写入停止，直至迁移后全部校验完成。

### 2.2 安装状态表

只在 MySQL 执行：

```bash
mysql --host=<mysql-host> --port=3306 --user=<user> --password <database> \
  < script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql
```

脚本中的 TDengine SQL 均为注释模板，必须复制到 TDengine 客户端单独执行，不能通过 MySQL 客户端执行。

### 2.3 MySQL 源快照

在 MySQL 执行并保存结果：

```sql
select count(*) as source_total,
       coalesce(max(h.history_id), 0) as source_max_history_id,
       min(h.collect_time) as min_collect_time,
       max(h.collect_time) as max_collect_time
from gis_monitor_data_history h
where h.del_flag = '0';

select count(*) as invalid_device_code_count
from gis_monitor_data_history h
left join gis_monitor_device d on d.device_id = h.device_id
where h.del_flag = '0'
  and (d.device_id is null or d.device_code is null or trim(d.device_code) = '');
```

`invalid_device_code_count` 必须为 0。继续执行前，间隔一分钟再次查询 `source_total` 和 `source_max_history_id`，两次结果必须一致，以证明停写有效。

### 2.4 TDengine 目标基线

在 TDengine 客户端执行并保存结果：

```sql
select count(*) as target_before_count,
       min(collect_time) as min_collect_time,
       max(collect_time) as max_collect_time
from gis.gis_monitor_history;

select device_code, metric_code, count(*) as target_count
from gis.gis_monitor_history
group by device_code, metric_code
order by device_code, metric_code;
```

本次不会修改或清理这些既有记录。迁移后的预期总量为：

```text
target_after_count = target_before_count + source_total
```

## 3. 启动迁移

默认配置必须保持关闭：

```yaml
gis:
  monitor-history-migration:
    enabled: false
    batch-size: 5000
    start-history-id: 0
```

完成预检后，仅在唯一迁移实例启动时临时覆盖配置：

```bash
java -jar ruoyi-admin/target/ruoyi-admin.jar \
  --spring.profiles.active=prod \
  --gis.monitor-history-migration.enabled=true \
  --gis.monitor-history-migration.batch-size=5000 \
  --gis.monitor-history-migration.start-history-id=0
```

如果使用容器或发布平台，传入等价的 Spring 配置参数，不要直接把生产配置文件长期修改为 `enabled: true`。

## 4. 迁移监控

在 MySQL 查询任务状态：

```sql
select migration_key, status, source_total, source_max_history_id,
       migrated_count, last_history_id,
       target_before_count, target_after_count,
       error_message, started_at, finished_at
from gis_monitor_history_migration
where migration_key = 'gis-monitor-history-tdengine-backfill-v1';
```

判断标准：

- `RUNNING`：继续观察 `migrated_count` 和 `last_history_id` 增长。
- `FAILED`：保持停写，先处理 `error_message` 对应根因；不得删除已写入 TDengine 的批次。
- `SUCCESS`：必须继续完成第 6 节的真实数据校验，不能仅凭状态判定验收通过。

## 5. 失败和断点续跑

迁移游标只在整个 TDengine 批次成功后写入 MySQL。失败时 `last_history_id` 表示最后成功批次的末尾历史 ID。

续跑步骤：

1. 保持所有监测数据入口停写。
2. 查询状态表，记录 `error_message`、`migrated_count` 和 `last_history_id`。
3. 修复 TDengine 连接、容量、数据内容或设备编码问题。
4. 不修改、不删除迁移状态行，不把 `last_history_id` 重置为 0。
5. 使用相同迁移开关重新启动唯一实例；任务会从持久化的 `last_history_id` 继续。

TDengine 批次内部若发生部分提交，重新执行同一批时由现有 `collect_time + history_id` 复合主键保持同一记录写入稳定；本任务仍不做跨库去重，也不对 TDengine 既有数据执行扫描或删除。

## 6. 迁移后校验

### 6.1 状态和总量

状态必须为 `SUCCESS`，并满足：

```text
migrated_count = source_total
last_history_id = source_max_history_id
target_after_count = target_before_count + source_total
```

分别在 MySQL 与 TDengine 客户端执行升级脚本末尾的只读校验模板，核对：

- 总量增量。
- `device_code + metric_code` 分组增量。
- `source_type` 分组增量。
- 迁移源最小/最大 `collect_time`。
- 迁移源最大 `history_id`。

### 6.2 样本比对

从 MySQL 至少选择首尾历史 ID、每个来源类型和每个设备各一条样本，记录：

```sql
select h.history_id, d.device_code, h.metric_code, h.metric_value,
       h.collect_time, h.source_type, h.device_id, h.dept_id,
       h.enterprise_id, h.target_type, h.target_id, h.raw_data_id
from gis_monitor_data_history h
join gis_monitor_device d on d.device_id = h.device_id
where h.history_id in (<sample-history-ids>);
```

在 TDengine 使用同一组 `history_id` 查询并比对 `device_code`、`metric_code`、`metric_value_raw`、`metric_value_num`、`collect_time`、来源和归属字段。数值指标再抽样执行小时或日聚合，确认与 MySQL 原始数据计算结果一致。

### 6.3 保持停写的最终复核

再次查询 MySQL `source_total` 和 `source_max_history_id`，必须与迁移状态保存的源快照一致。若不一致，说明停写失效，本次不能按全量快照验收。

## 7. 关闭迁移并恢复业务

全部校验通过后：

1. 将迁移配置恢复为 `enabled: false`。
2. 重启应用，确认迁移 Runner 不再注册和执行。
3. 恢复设备写入、手工入口和协议适配器。
4. 验证恢复后的新历史数据只写入 TDengine，MySQL 历史表总量不再增长。
5. 保存迁移状态、MySQL/TDengine 查询结果、应用日志和执行时间作为验收证据。

任何校验失败时都不要恢复设备写入，也不要清理 TDengine；先保留现场并定位差异。

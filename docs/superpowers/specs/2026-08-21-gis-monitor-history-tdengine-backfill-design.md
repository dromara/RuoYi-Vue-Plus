# GIS 历史监测数据 TDengine 全量回填设计

## 1. 背景

GIS 当前已将新产生的历史监测数据写入 TDengine，MySQL `gis_monitor_data_history` 保留此前产生的历史存量。现已确认迁移期间不会继续产生新的监测数据，且 MySQL 存量不会与 TDengine 现有数据重复，因此本次采用停写窗口内的一次性全量追加回填。

当前数据画像如下：

- MySQL 历史表约 `1,983,407` 条记录。
- 数据涉及 15 台设备、118 个设备与指标组合、44 个指标编码。
- 存量历史记录均可关联到非空设备编码。
- TDengine `gis.gis_monitor_history` 已存在约 13 万条新数据，本次不删除、不覆盖、不清空。

## 2. 已确认决策

1. 迁移期间停止设备上报和其他监测数据写入，不设计高水位补偿或在线增量扫描。
2. MySQL `gis_monitor_data_history` 的有效历史记录全量迁移到 TDengine。
3. 保留 TDengine 当前已有数据，迁移采用追加写入。
4. 不按 `collect_time + history_id`、`device_code + metric_code + collect_time` 或其他业务键做跨库去重；用户已确认 MySQL 存量与 TDengine 现有数据不会重复。
5. 迁移必须复用当前实时写入使用的 `GisMonitorDataHistoryTaos.from(...)`、子表命名工具和 `GisMonitorDataHistoryTaosService.insertBatch(...)`，保证标签、字段转换、数值转换和批量 SQL 与线上写入逻辑一致。
6. MySQL 历史表迁移完成后继续保留，不执行删除、截断或结构变更。
7. 迁移失败时立即停止并保留已成功写入的数据；通过持久化游标从最后成功的 `history_id` 继续执行。由于源数据与目标现有数据不重复，断点重跑只允许从未完成的 MySQL 游标继续，不对已写成功批次做业务去重。

## 3. 总体架构

```text
MySQL gis_monitor_data_history
        │
        │ history_id 递增游标，批量关联 gis_monitor_device.device_code
        ▼
GisMonitorDataHistory
        │
        │ GisMonitorDataHistoryTaos.from(history, deviceCode)
        ▼
GisMonitorDataHistoryTaosService.insertBatch(...)
        │
        │ 按 device_code + metric_code 对应子表分组
        ▼
TDengine gis.gis_monitor_history
```

迁移器只负责读取、转换、批量提交和进度记录，不复制 TDengine SQL，不直接拼接子表名称，也不绕过现有 `GisTdengineMonitorDataHistoryStore` 的初始化和通用 Taos 服务边界。

## 4. 迁移读取和批量策略

### 4.1 游标查询

每批从 MySQL 读取固定数量记录，使用主键游标而不是 `OFFSET`：

```sql
SELECT h.*,
       d.device_code
FROM gis_monitor_data_history h
JOIN gis_monitor_device d ON d.device_id = h.device_id
WHERE h.history_id > :lastHistoryId
  AND h.del_flag = '0'
ORDER BY h.history_id
LIMIT :batchSize;
```

迁移开始前记录源表总量和最大 `history_id`，本次停写窗口内以该快照作为验收基准。每批成功后再推进 `lastHistoryId`，不能在 TDengine 写入失败前推进游标。

### 4.2 批量转换

每条 MySQL 记录转换为 `GisMonitorDataHistoryTaos`：

- `device_code` 和 `metric_code` 作为 TDengine tags。
- 子表名称继续由 `GisMonitorDataHistoryTaosTable.childTable(deviceCode, metricCode)` 生成。
- `metric_value` 原文写入 `metric_value_raw`。
- 可解析为数字的指标写入 `metric_value_num`，非数值指标写 `NULL`。
- `collect_time`、`history_id`、设备、企业、部门、目标、来源、原始数据和备注字段沿用现有转换实现。

迁移器可以一次读取 5,000 条 MySQL 数据，但交给通用 Taos 服务时继续使用现有每子表最多 1,000 条的批量边界。禁止自行构造另一套 INSERT SQL。

### 4.3 失败与断点

- 设备关联不到或设备编码为空：记录迁移失败明细并终止本次迁移，不伪造 tag，不写入无设备归属的 TDengine 记录。
- TDengine 连接、建表或批量写入失败：保留异常信息和最后成功游标，终止迁移。
- 进程重启：从最后成功的 `history_id` 继续读取。
- 迁移完成后将状态标记为 `SUCCESS`，记录源总量、目标新增量、最后游标、开始时间和结束时间。

## 5. 运行方式

采用一次性 Spring Runner，并由显式配置开关控制，默认关闭：

```yaml
gis:
  monitor-history-migration:
    enabled: false
    batch-size: 5000
    start-history-id: 0
```

启用后只执行一次完整回填；迁移成功后立即关闭开关并重启应用。迁移 Runner 不应在默认生产启动流程中自动运行，也不提供长连接 HTTP 请求来承载 198 万条记录的任务。

迁移期间必须确认：

- 设备上报入口停止接收或已由部署侧隔离。
- 手工、模拟和协议适配器写入入口不产生新的历史记录。
- TDengine 连接、数据库和超级表已可用。
- 应用实例只保留一个启用迁移开关的实例，避免重复执行。

## 6. 验收和校验

迁移前记录：

- MySQL 有效历史总量。
- MySQL 最大 `history_id`。
- MySQL 最小/最大 `collect_time`。
- MySQL 按 `device_code + metric_code` 分组数量。
- MySQL 按 `source_type` 分组数量。
- TDengine 迁移前总量和子表数量。

迁移后校验：

1. TDengine 总量增量等于 MySQL 本次迁移源总量。
2. `device_code + metric_code` 分组增量与 MySQL 逐组一致。
3. `source_type` 分组增量与 MySQL 一致。
4. 迁移新增数据的最小/最大 `collect_time` 与 MySQL 一致。
5. 按设备、指标和时间范围抽样比对 `history_id`、原始指标值、数值指标值、采集时间及来源字段。
6. 对数值指标执行小时/日聚合抽样比对，确认 TDengine 查询结果与 MySQL 基准一致。
7. 查询接口继续固定读取 TDengine；MySQL 历史表仍保留用于离线校验和应急取证。

## 7. 非目标和风险

- 不迁移 `gis_monitor_data_latest`、`gis_device_raw_data`、设备主数据、指标配置、告警和 MQTT 日志。
- 不清理 TDengine 已有数据，不尝试推断 TDengine 数据来源，也不建立跨库去重规则。
- 不删除 MySQL 历史表。
- TDengine 不提供与 MySQL 等价的事务原子性；批次失败可能留下已提交批次，断点必须以最后成功批次为准。
- 迁移完成前不得恢复设备写入；恢复写入后新历史数据仍只写 TDengine。

## 8. 验收标准

- [ ] 停写窗口已确认，迁移期间 MySQL 历史表无新增记录。
- [ ] 迁移 Runner 默认关闭，显式开启后能按游标完成全量回填。
- [ ] 迁移复用现有 Taos 实体转换、子表命名和批量写入逻辑。
- [ ] TDengine 既有数据保持不变，未执行清库或清表。
- [ ] MySQL 全量有效历史记录均完成回填，设备编码缺失记录为 0。
- [ ] 迁移失败能保留最后成功游标并从断点继续。
- [ ] 总量、分组、来源、时间范围和抽样聚合校验通过。
- [ ] 迁移完成后关闭 Runner，并恢复正常设备写入和 TDengine 查询。

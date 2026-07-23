# 监测数据时间粒度接口设计

## 背景

实时监控页面已使用 `/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 获取设备维度监测数据。现需要在同一接口中通过类型参数区分分钟值、小时值和日均值，避免前端再拼接后台列表接口或自行聚合大量历史数据。

## 目标

- `latest` 和 `history` 接口都新增可选 query 参数 `type`。
- `type=MINUTE` 或不传时保持现有行为：latest 返回设备最新数据，history 返回原始历史分钟级记录。
- `type=HOUR` 时按小时聚合历史采集值，指标值取该小时内数值型采集数据平均值。
- `type=DAY` 时按日期聚合历史采集值，指标值取当天数值型采集数据平均值。

## 非目标

- 不新增数据库表、缓存表或定时汇总任务。
- 不新增权限码，继续复用 `gis:monitorData:latest` 和 `gis:monitorData:history`。
- 不改变监测数据写入链路、latest 快照维护和历史表重复上报留存口径。

## 接口口径

### 最新指标

路径：`GET /gis/monitor-data/device/{deviceId}/latest`

新增参数：

- `type`：可选，支持 `MINUTE`、`HOUR`、`DAY`，空值和未知值默认 `MINUTE`。

查询规则：

- `MINUTE`：沿用现有 latest 表查询，并继续按设备启用指标配置补齐空值占位。
- `HOUR`：从历史表按设备和指标查询每个指标最近有数据的小时，返回该小时平均值。
- `DAY`：从历史表按设备和指标查询每个指标最近有数据的日期，返回该日平均值。
- 小时值和日均值仍以设备启用指标配置为展示基准；没有聚合数据的指标返回空值占位。

### 历史趋势

路径：`GET /gis/monitor-data/device/{deviceId}/history`

新增参数：

- `type`：可选，支持 `MINUTE`、`HOUR`、`DAY`，空值和未知值默认 `MINUTE`。

查询规则：

- `MINUTE`：沿用现有历史表分页查询，支持 `metricCode/beginTime/endTime`。
- `HOUR`：按 `deviceId + metricCode + 小时` 分组求平均，分页返回。
- `DAY`：按 `deviceId + metricCode + 日期` 分组求平均，分页返回。
- 聚合只纳入数值型 `metricValue`，非数值采集值不参与平均值计算。

## 测试

- Controller 策略测试覆盖两个设备维度接口新增 `type` 参数后路由和权限不变。
- 监测数据查询服务测试覆盖分钟值仍走原始查询，小时/日均值走聚合 Mapper。
- 使用 JDK25 运行目标测试和主代码编译，最后执行 `git diff --check`。

# GIS 监测数据分钟/小时/日均值最多保留两位小数设计

## 目标

监测数据按分钟值（`MINUTE`）、小时值（`HOUR`）、日均值（`DAY`）查询时，返回的指标值最多保留 2 位小数：四舍五入到 2 位小数并去掉无意义尾随零，非数值指标值原样返回，接口路径、参数和响应字段保持不变。

## 背景与问题

设备维度监测数据查询支持三种时间粒度：

- `/gis/monitor-data/device/{deviceId}/history`（历史趋势，`type=MINUTE/HOUR/DAY`）；
- `/gis/monitor-data/device/{deviceId}/latest` 与 `/gis/monitor-data/devices/latest`（最新指标，`type=MINUTE/HOUR/DAY`）。

当前实现存在三处精度口径不一致：

1. 历史趋势 `MINUTE` 直接返回 TDengine `metric_value_raw` 原始字符串，超过 2 位小数的采集值原样展示；
2. 历史趋势 `HOUR/DAY` 直接返回 TDengine `avg(metric_value_num)` 聚合结果，未做小数位收敛；
3. 最新指标 `HOUR/DAY` 的 Java 聚合在 `GisMonitorDataTimeAggregationSupport` 中按 6 位小数格式化。

用户要求三种粒度查询统一最多保留 2 位小数，避免页面和图表展示过长小数。

## 方案

在服务层统一收口指标值规整，TDengine SQL 聚合保持原样，不做数据库层取整，避免影响其他消费方和写入数据精度。

### 1. 聚合辅助类新增统一规整方法

`GisMonitorDataTimeAggregationSupport` 新增公共静态方法 `formatMetricValue(String)`：

- 空值原样返回；
- 数值字符串用 `BigDecimal.setScale(2, RoundingMode.HALF_UP)` 四舍五入，`stripTrailingZeros` 去掉无意义尾随零，`toPlainString` 输出普通十进制文本（例如 `7.126 → 7.13`、`8.000000 → 8`、`7.10 → 7.1`）；
- 非数值字符串（如 `正常`、`<10`）原样返回，不参与规整。

原 `AggregationBucket.formatAverage()` 从“保留 6 位小数”改为复用 `formatMetricValue`，最新指标 `HOUR/DAY` 平均值同步收敛到 2 位小数。

### 2. 历史趋势查询接入规整

`GisMonitorDataHistoryServiceImpl.queryDeviceHistory`：

- `MINUTE` 分支：查询 TDengine 原始历史后统一规整 `metricValue`；
- `HOUR/DAY` 分支：查询 TDengine 聚合结果后先规整再内存分页。

### 3. 最新指标查询接入规整

`GisMonitorDataLatestServiceImpl.queryDeviceLatest`：

- `MINUTE` 分支：按指标配置补齐响应后统一规整 `metricValue`；
- `HOUR/DAY` 分支：由 `formatAverage` 收口为 2 位小数，无需额外改动；
- `queryDevicesLatest` 复用同一私有方法，天然覆盖多设备批量查询。

## 非目标

- 不修改 `/history/list`、`/latest/list` 等无时间粒度参数的通用列表接口；
- 不修改 TDengine 存储数据、不修改 SQL 聚合语句；
- 不修改接口路径、权限码、请求参数或响应字段；
- 不修改前端页面。

## 测试

- 新增 `GisMonitorDataTimeAggregationSupportTest`：覆盖四舍五入、尾随零收敛、空值和非法数值原样返回；
- 扩展 `GisMonitorDataQueryServiceImplTest`：历史趋势 `MINUTE/HOUR` 规整、最新指标 `MINUTE` 规整、最新指标 `HOUR` 平均值规整；
- 运行 JDK 25 聚焦测试、`ruoyi-gis` 主代码编译和 `git diff --check`。

## 验收

- `MINUTE/HOUR/DAY` 三类查询返回的数值型指标值均不超过 2 位小数；
- 非数值指标值原样展示，不报错、不被丢弃；
- 既有接口契约与测试不回退（除仓库已知的控制指令基线错误）。

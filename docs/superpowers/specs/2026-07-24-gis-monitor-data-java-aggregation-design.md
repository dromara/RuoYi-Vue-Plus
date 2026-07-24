# 监测数据时间粒度代码聚合设计

## 背景

`/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 已支持 `type=MINUTE/HOUR/DAY`。现有 `HOUR/DAY` 实现把小时值、日均值计算下沉到 `GisMonitorDataHistoryMapper` 的复杂手写 SQL 中，包含日期格式化、正则数值过滤、分组平均和最近周期子查询。用户要求尽量避免手写 SQL，计算逻辑改由代码实现。

## 目标

- 删除监测数据设备维度时间粒度聚合的复杂 `@Select` SQL。
- `MINUTE` 行为保持不变，仍返回原始 latest 或 history 数据。
- `HOUR/DAY` 由 Service 层读取已过滤历史记录后在 Java 代码中完成数值过滤、时间分桶、平均值、排序和分页。
- 继续保留设备维度 latest 接口“以设备启用指标配置为展示基准并补齐空值占位”的口径。
- 继续通过 `GisDeptDataPermissionMapper.selectVoList/selectVoPage` 保留部门数据权限和逻辑删除过滤能力。

## 非目标

- 不新增数据库表、汇总表、定时预聚合任务或缓存。
- 不修改接口路径、权限码、请求参数或响应字段。
- 不改变监测数据写入、latest 快照维护、历史数据重复上报留存和预警评估链路。
- 不修改前端页面。

## 设计方案

推荐采用 Service 代码聚合方案：Mapper 只保留普通 MyBatis-Plus 查询能力，Service 使用 wrapper 查询符合条件的历史 VO 列表，再按时间粒度聚合。

### 历史趋势接口

`type=MINUTE` 继续调用 `queryPageList`，保持数据库分页原始历史记录。

`type=HOUR/DAY` 构造设备历史查询条件：

- 必须按 `deviceId` 过滤。
- `metricCode` 非空时按单指标过滤。
- `beginTime/endTime` 非空时按采集时间过滤。
- 按 `collectTime desc, historyId desc` 取数。

Service 对查询结果执行：

- 跳过 `collectTime` 为空或 `metricValue` 非数值的记录。
- `HOUR` 分桶时间截断到整点。
- `DAY` 分桶时间截断到当天零点。
- 分组键为 `deviceId + metricCode + bucketTime`。
- `metricValue` 平均值保留 6 位小数，去掉无意义尾随 0。
- 每组取组内最新采集记录作为元数据来源，覆盖 `historyId/deviceId/deptId/enterpriseId/targetType/targetId/metricCode/metricName/metricUnit/dataStatus/sourceType/remark` 等展示字段，`rawDataId` 置空，`collectTime` 设置为桶时间。
- 聚合结果按 `collectTime desc, metricCode asc` 排序后在 Java 中分页，返回 `PageResult`。

### 最新指标接口

`type=MINUTE` 保持当前 latest 表查询和指标配置占位逻辑。

`type=HOUR/DAY` 不再一次性加载设备全部历史记录，也不再通过历史表定位最新时间。继续用设备启用指标配置列表映射响应，并按每个启用指标分别处理：

- 先从 `gis_monitor_data_latest` 按 `deviceId + metricCode` 读取最新监测快照。
- 最新快照为空、采集时间为空或指标值非数值时，返回设备和指标配置字段，指标值和采集时间为空。
- 最新快照有效时，按采集时间计算小时或日期桶。
- 只查询历史表该桶 `[beginTime, endTime)` 范围内的记录并在 Java 中求平均。
- 有聚合结果时返回平均值和聚合桶时间；无桶内聚合结果时返回空值占位。

这样实时最新数据接口避免扫描全量历史，同时仍不恢复复杂手写 SQL。

## 错误处理

- `type` 空值或未知值仍由 `GisMonitorDataTimeTypeEnum.parse` 降级为 `MINUTE`。
- `deviceId` 为空或设备不存在时 latest 返回空列表；history 仍按 Controller 的 `@NotNull` 和现有 Service 入参路径处理。
- 非数值 `metricValue` 不参与平均，避免字符串采集值影响数值指标。

## 测试

- 修改 `GisMonitorDataQueryServiceImplTest`：将 HOUR/DAY 测试从“调用聚合 Mapper”改为“调用普通 `selectVoList` 后由 Service 聚合”。
- 覆盖小时分桶平均值、日分桶平均值、非数值过滤、Java 分页、latest 最近周期选择和空值占位。
- 保留 Controller 策略测试，确认接口签名、路径和权限不变。
- 运行目标测试、主代码编译和 `git diff --check`。

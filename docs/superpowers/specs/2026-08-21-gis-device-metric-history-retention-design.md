# 设备指标历史数据记录配置设计

## 背景

当前统一监测写入服务在完成原始报文处理后，会将每个指标写入 TDengine 历史数据，并按数据状态更新最新指标。部分高频指标只需要保留当前值，不需要持续进入历史数据，因此指标配置需要提供历史数据记录开关。

## 目标

- 在设备指标配置中增加“是否记录历史数据”字段。
- 新增配置默认记录历史数据，兼容现有指标配置。
- 关闭后只跳过 TDengine 历史写入，不影响原始报文、最新指标、设备最新采集时间和预警评估。
- `NORMAL`、`EXCEEDED`、`ABNORMAL` 三种数据状态都可以更新最新指标。
- 保留现有乱序保护：采集时间早于当前最新值时，不覆盖 latest。
- 前端指标配置新增表单项，并在列表、详情中展示。

## 术语与取值

字段名固定为 `history_enabled`，Java/TypeScript 属性名为 `historyEnabled`。

沿用 GIS 通用状态约定：

- `0`：是，记录历史数据（默认值）。
- `1`：否，仅保留最新数据。

不新增独立枚举或字典组；字段是现有通用二值状态的业务语义扩展，前端复用 `gisCommonStatusOptions`。

## 数据模型与迁移

### 数据库

`script/sql/gis.sql` 的 `gis_device_metric_config` 增加：

```sql
history_enabled char(1) not null default '0' comment '是否记录历史数据，0是，1否'
```

增量脚本新增同名字段。脚本需要兼容已存在的表，新增字段默认 `0`，并将历史存量配置视为“记录历史数据”。字段位置与其他展示/写入策略字段相邻，保持 SQL 可读性。

### 后端模型

以下对象增加 `historyEnabled`，并保留中文 JavaDoc：

- `GisDeviceMetricConfig` Entity
- `GisDeviceMetricConfigBo` 新增/修改请求
- `GisDeviceMetricConfigVo` 查询响应

保存前复用 `GisValidationSupport.validStatus` 校验 `historyEnabled`。当新增请求未传该字段时，服务层按默认值 `0` 处理，避免绕过数据库默认值的调用方得到空语义。

## 写入行为

统一写入入口为 `GisMonitorDataWriteServiceImpl.write`，处理顺序保持不变：校验设备和指标配置、保存或复用 raw、构建本次监测数据、按配置写历史、更新 latest、更新设备采集时间、执行预警评估。

### 历史数据

- `historyEnabled` 为空或为 `0`：构造 `GisMonitorDataHistoryTaos` 并写入 TDengine。
- `historyEnabled` 为 `1`：跳过 TDengine 历史写入。
- 关闭历史记录时不回退写入 MySQL 历史表；TDengine 不可用时，只有需要记录历史的指标才抛出历史写入异常。

### 最新数据

latest 更新不再由 `dataStatus == NORMAL` 控制。所有状态都进入 latest 更新流程；该流程仍按 `collectTime` 判断：

- 当前 latest 为空时插入。
- 新数据采集时间不早于当前 latest 时更新。
- 新数据采集时间早于当前 latest 时忽略，避免乱序数据覆盖较新的值。

### 其他链路

无论是否记录历史，均继续保存一次 raw 或复用调用方传入的 `rawDataId`，更新设备 `last_collect_time`，并执行带设备和业务归属上下文的预警评估。

## 前端设计

修改 `nanda-gis-web/src/api/gis/device-metric-config/model.d.ts` 和指标配置页面：

- 模型增加 `historyEnabled?: string`。
- 新增/编辑表单增加“记录历史数据”单选项，复用 `gisCommonStatusOptions`，默认值为 `'0'`。
- 列表增加“记录历史”列。
- 详情增加“记录历史数据”字段，并用现有字典渲染器展示“是/否”。
- 查询条件和权限不变，不新增菜单或按钮权限。

## 接口兼容性

- 现有指标配置增删改查路由和权限码不变。
- 新增响应字段不影响旧客户端读取已有字段。
- 未传 `historyEnabled` 的旧调用方按“记录历史”处理。
- 监测数据写入请求和历史/latest 查询接口不新增参数。

## 测试验收

后端聚焦测试覆盖：默认/显式开启历史、关闭历史时 raw/latest/设备采集时间/预警链路、超限和异常 latest、乱序保护、配置字段校验，以及全量/增量 SQL 字段默认值和中文注释。

前端聚焦测试覆盖：`historyEnabled` 出现在模型、表单、列表和详情配置中，表单默认值为 `'0'` 且复用通用状态选项。验证环境使用 JDK 25；前端运行指标配置页面聚焦 Vitest、触达路径类型检查和 `git diff --check`。

## 非目标

- 不删除或清理已经存在的历史数据。
- 不改变 raw、预警记录或设备状态的保留策略。
- 不增加按设备、接入配置或时间范围覆盖指标配置的第二套策略。
- 不改变 TDengine 表结构和历史查询接口。

## 设计确认

- 用户确认关闭历史记录后仍更新最新指标。
- 用户确认所有数据状态都可更新 latest。
- 用户确认保留乱序旧数据不覆盖较新 latest 的规则。
- 用户补充确认同步修改前端指标配置表单。

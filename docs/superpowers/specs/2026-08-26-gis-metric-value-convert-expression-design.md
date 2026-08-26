# GIS 指标值 SpEL 动态换算设计

## 目标

把 FBOX 适配器中硬编码的 `SCALED_FIELDS`（电压/电流/电量 ÷100）改为指标配置驱动的统一换算机制：`gis_device_metric_config` 新增 SpEL 表达式字段，所有走指标配置的协议通道（MQTT、HTTP、HJ212）在写入监测数据前统一按表达式换算，支持任意单值表达式，管理端可动态配置。

## 背景与问题

当前 FBOX 遥测解析在 `FboxJsonMqttProtocolAdapter.normalize()` 中按字段名硬编码判断 7 个字段并除以 100：

```java
private static final Set<String> SCALED_FIELDS = Set.of(
    "A_voltage", "B_voltage", "C_voltage", "A_current", "B_current", "C_current", "electricity");
```

问题：

1. 换算规则写死在代码里，新增设备型号或改变换算倍率需要改代码发版；
2. 只对 FBOX 生效，其他协议通道没有换算能力；
3. 指标配置表已有 `data_type`、`min_value`、`max_value` 等字段，但缺少“原始值如何换算成真实值”的配置项。

## 方案

在 `GisMonitorDataWriteService.write()` 统一收口换算：该方法是 MQTT、HTTP、HJ212 所有通道的汇聚点，且已能拿到指标配置，改动一处即全局生效，各适配器无需各自实现。

### 1. 数据模型新增换算表达式字段

`gis_device_metric_config` 新增可空字段：

```sql
convert_expr varchar(255) null comment '指标值换算表达式(SpEL)，变量value为原始值'
```

同步在 `GisDeviceMetricConfig`（Entity）、`GisDeviceMetricConfigBo`、`GisDeviceMetricConfigVo` 增加 `convertExpr` 字段。

### 2. 迁移 SQL 与硬编码移除

新增迁移脚本 `script/sql/update/2026-08-26-gis-device-metric-convert-expr.sql`：

- 按 `information_schema.columns` 判断后添加 `convert_expr` 列（与仓库既有迁移脚本同模式）；
- 将已有 `source_field` 命中 7 个 FBOX 字段名的配置行自动填入 `value * 0.01`；
- 主表脚本 `script/sql/gis.sql` 同步补充新列定义。

移除 `FboxJsonMqttProtocolAdapter` 中的 `SCALED_FIELDS` 常量和换算逻辑，`normalize()` 简化为原样返回字符串，换算统一由写服务按配置执行。老设备通过迁移 SQL 无感切换。

### 3. 统一换算组件

新建 `org.dromara.gis.service.support.GisMetricValueConvertService`：

- 输入：原始指标值字符串、SpEL 表达式；
- 输出：换算后的字符串；表达式为空或结果为 `null` 时原样返回；
- 使用 Spring `SpelExpressionParser`，编译结果按表达式缓存（`ConcurrentHashMap<String, Expression>`，配置量小，不做淘汰策略）；
- 评估上下文为受限 `StandardEvaluationContext`：
  - 只暴露变量 `value`（原始值，按需解析为 `BigDecimal`/字符串）；
  - 禁止 `T()` 类型引用、`new` 构造、`@bean` 引用；
  - 方法调用限制在数值/字符串常用方法白名单（如 `setScale`、`stripTrailingZeros`、`toPlainString`、`compareTo`、`trim`、`replace`、`substring`），并注册 `#round`、`#abs`、`#floor`、`#ceil` 等内置安全函数；
- 结果统一用 `BigDecimal` 或 `String.valueOf` 收敛为字符串，供监测数据写入。

表达式仅由管理员配置（与直接改数据库同权限级），但仍做上述基础防护，避免把危险构造存进配置。

### 4. 写服务接入换算

`GisMonitorDataWriteServiceImpl.write()` 在 `requireMetric()` 拿到指标配置后、构建历史数据与合法性校验（`min_value`/`max_value`）之前：

- `convert_expr` 非空时调用 `GisMetricValueConvertService` 换算，替换 `bo.metricValue`；
- 换算失败抛 `ServiceException`，错误信息包含指标编码与表达式，不写入监测数据；原始报文留档逻辑维持现状不变。

换算在合法性校验之前执行，保证 `min_value`/`max_value` 判断的是换算后的真实值。

### 5. 管理端配置与校验

- `GisDeviceMetricConfigServiceImpl` 新增/编辑时校验：`convert_expr` 非空则用样例值（如 `1`）试算，语法错误、危险构造或无法求值直接报错，不允许保存；
- 前端指标配置表单新增“换算表达式”输入框，提示语示例 `value * 0.01`，说明变量为 `value`；
- 列表/详情接口返回 `convertExpr` 字段，管理端可查看已配置表达式。

## 非目标

- 不支持多字段联动或整包上下文（本次仅单指标单值）；
- 不引入第三方表达式引擎，不改变接口路径、权限码、响应字段既有契约；
- 不改变监测数据存储格式（写入的仍是换算后的值，与现有 FBOX 行为一致）；
- 不做表达式执行超时/资源隔离（表达式仅管理员可配置，如后续开放给普通用户再评估）。

## 测试

- 新增 `GisMetricValueConvertServiceTest`：倍数/偏移换算、空表达式原样返回、非法表达式报错、危险构造（`T()`、`new`、Bean 引用）被拒绝、缓存复用；
- 扩展 `GisMonitorDataWriteServiceImplTest`：写入口对带 `convert_expr` 的配置先换算再校验 `min_value`/`max_value`；换算失败返回明确错误且不写历史/最新数据；
- 更新 `FboxJsonMqttProtocolAdapterTest`：适配器不再做 ÷100，返回原始字符串，行为由写服务统一换算；
- 运行 JDK 25 聚焦测试、`ruoyi-gis` 主代码编译、迁移 SQL 策略测试（如 `GisPhase3SqlPolicyTest`）和 `git diff --check`。

## 验收

- 新增/编辑指标配置可填写 SpEL 表达式，非法表达式无法保存；
- FBOX 老配置迁移后行为不变（电压/电流/电量仍换算为真实值），新增设备可通过配置任意表达式换算；
- MQTT、HTTP、HJ212 通道写入同一指标时统一应用 `convert_expr`；
- `min_value`/`max_value` 校验基于换算后的值；
- 代码中不再存在 `SCALED_FIELDS` 硬编码。

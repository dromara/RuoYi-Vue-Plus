## ADDED Requirements

### Requirement: 设备异常静默窗口的建立

系统 SHALL 在某个采样点被判为设备异常时，自该点起建立一个长度为 `device_abnormal_silence_minutes`
（出厂默认 30）分钟的静默窗口，窗口 SHALL 为左闭右开区间 `[触发点, 触发点 + 窗口长度)`，
且 SHALL 包含触发点自身。触发认定 SHALL 取自设备异常判据本身，SHALL NOT 依赖设备异常规则是否启用、
SHALL NOT 依赖是否已写出预警记录。

#### Scenario: 触发点及其后 30 分钟内的点进入静默

- **WHEN** 某指标在 11:20 的采样点被判为设备异常，窗口长度为 30 分钟
- **THEN** 11:20、11:30、11:40 三个采样点 SHALL 被判为因设备异常而无效

#### Scenario: 窗口右端点起不再静默

- **WHEN** 某指标在 11:20 触发静默，窗口长度为 30 分钟
- **THEN** 11:50 及其后的采样点 SHALL NOT 因该窗口被判为无效

#### Scenario: 窗口内再次判为设备异常不延长锚点

- **WHEN** 11:20 触发静默后，11:30 的采样点再次被判为设备异常
- **THEN** 窗口 SHALL 仍在 11:50 到期，SHALL NOT 顺延到 12:00

#### Scenario: 到期时仍判为设备异常则开启新窗口

- **WHEN** 11:20 触发的窗口在 11:50 到期，且 11:50 的采样点仍被判为设备异常
- **THEN** 系统 SHALL 自 11:50 起建立一个新的 30 分钟静默窗口

#### Scenario: 到期时不再判为设备异常则不再静默

- **WHEN** 11:20 触发的窗口在 11:50 到期，且 11:50 的采样点不再被判为设备异常
- **THEN** 11:50 及其后的采样点 SHALL 正常参与预警判定

#### Scenario: 触发认定不依赖规则启用状态

- **WHEN** 设备异常规则被停用，而某采样点仍满足设备异常判据
- **THEN** 系统 SHALL 照常建立静默窗口

### Requirement: 静默窗口的提前解除

系统 SHALL 在静默窗口内出现「数值合格、未被判为设备异常、且数值不超过该指标日常上界 `U_normal`」
的采样点时立即解除静默。解除点自身 SHALL 正常参与预警判定。数值合格 SHALL 指该点分类为可参与判定的
有效值。系统 SHALL NOT 在无法取得 `U_normal` 时提前解除。

#### Scenario: 数据回到日常上界即解除

- **WHEN** 11:20 触发静默，11:30 的采样点分类为有效值、未被判为设备异常、且数值不超过 `U_normal`
- **THEN** 系统 SHALL 在 11:30 解除静默，11:30 及其后的采样点 SHALL 正常参与预警判定

#### Scenario: 贴底值不构成恢复正常证据

- **WHEN** 静默窗口内的采样点数值为贴底值（COD 小于或等于 0.1，或电导率等于 0）
- **THEN** 系统 SHALL NOT 据此解除静默，窗口 SHALL 继续有效

#### Scenario: 无效值与超量程值不构成恢复正常证据

- **WHEN** 静默窗口内的采样点数值为无效值（小于 0）或超量程值（COD 大于或等于 499）
- **THEN** 系统 SHALL NOT 据此解除静默

#### Scenario: 数值相同型的设备异常不构成恢复正常证据

- **WHEN** 静默窗口内的采样点因「最近 8 个连续点数值完全相同且非贴底」被判为设备异常，且其数值不超过 `U_normal`
- **THEN** 系统 SHALL NOT 据此解除静默

#### Scenario: 无日常上界时不提前解除

- **WHEN** 该设备该指标尚无可用派生阈值（无 `U_normal`）
- **THEN** 系统 SHALL NOT 提前解除静默，窗口 SHALL 按其长度自然到期

### Requirement: 静默期的判定范围与豁免

静默窗口 SHALL 只作用于该指标，系统 SHALL NOT 让窗口内的采样点参与该指标除设备异常自身与水位异常
之外的任何水质报警判定。系统 SHALL 照常在窗口内判定设备异常与水位异常，SHALL NOT 让窗口影响另一个指标的判定。

#### Scenario: 窗口内不参与其余规则

- **WHEN** 某指标的采样点落在静默窗口内
- **THEN** 该点 SHALL NOT 参与三级严重超标、持续上涨风险、二级破阈、超阈值四条规则的判定

#### Scenario: 持续上涨风险在窗口内被挡住

- **WHEN** 某指标已形成静默窗口，且窗口内的采样点较前一点上涨
- **THEN** 该点 SHALL NOT 参与持续上涨风险判定，即使点位级的设备异常门原本放行该规则

#### Scenario: 设备异常自身照常判定

- **WHEN** 某指标的采样点落在静默窗口内且满足设备异常判据
- **THEN** 系统 SHALL 照常判定该指标设备异常

#### Scenario: 水位异常照常判定

- **WHEN** 某指标的采样点落在静默窗口内，且同一采样时刻两个指标同时贴底
- **THEN** 系统 SHALL 照常判定水位异常

#### Scenario: 另一指标不受影响

- **WHEN** COD 处于静默窗口内而电导率不处于任何窗口内
- **THEN** 电导率的水质报警判定 SHALL 照常进行

#### Scenario: 被挡规则不确认也不恢复且不自动闭环

- **WHEN** 某规则在静默窗口内的采样点上被挡住，且该规则此前已处于报警中
- **THEN** 该规则的确认与恢复计数 SHALL 一并清零，对应预警记录 SHALL 保持未闭环

### Requirement: 静默窗口的参数化与边界约束

系统 SHALL 从算法参数 `device_abnormal_silence_minutes` 读取窗口长度，该参数 SHALL 为全局作用域、
SHALL 支持在不重启服务的前提下改值生效。参数取值 SHALL NOT 超过评估上下文窗口分钟数；写入时系统
SHALL 拒绝超限取值。

#### Scenario: 参数缺行时回落出厂默认

- **WHEN** 参数表中不存在 `device_abnormal_silence_minutes` 行
- **THEN** 系统 SHALL 使用出厂默认值 30 分钟

#### Scenario: 参数置 0 关闭窗口

- **WHEN** `device_abnormal_silence_minutes` 取值为 0
- **THEN** 系统 SHALL NOT 建立任何静默窗口，设备异常的处置 SHALL 仅由点位级的门完成

#### Scenario: 拒绝超过评估上下文窗口的取值

- **WHEN** 请求把 `device_abnormal_silence_minutes` 改为大于评估上下文窗口分钟数的值
- **THEN** 系统 SHALL 拒绝该写入并给出提示

#### Scenario: 脚本初始值与代码默认值一致

- **WHEN** 检查参数初始化脚本
- **THEN** `device_abnormal_silence_minutes` 的脚本初始值 SHALL 等于代码默认值，且条数 SHALL 与已声明参数键总数一致

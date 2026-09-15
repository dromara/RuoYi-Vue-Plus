## ADDED Requirements

### Requirement: 按指标分别派生阈值

系统 SHALL 为化学需氧量（COD）与电导率分别派生阈值。两者的容差下限、阈值样本集与阈值公式 SHALL 各自独立；系统 SHALL NOT 在两个指标之间共用任何阈值或中间统计量。

#### Scenario: 两个指标各自独立计算

- **WHEN** 同一设备同时存在 COD 与电导率数据
- **THEN** 系统 SHALL 分别产出两者的 `L_mode`、`U_mode`、`U_normal`、`U_abnormal` 与 `T2`，其中任一指标的计算结果 SHALL NOT 参与另一指标的计算

#### Scenario: 容差下限按指标取值

- **WHEN** 计算 COD 的容差
- **THEN** 容差下限 SHALL 为 0.1

- **WHEN** 计算电导率的容差
- **THEN** 容差下限 SHALL 为 1.0

### Requirement: 计算 85% 众数区间

系统 SHALL 将有效样本按升序排列为 `v1 <= v2 <= ... <= vn`，以 `k = ceil(0.85n)` 作为覆盖点数，对每个起点 `i` 计算窗口宽度 `w_i = v_{i+k-1} - v_i`，取宽度最小的窗口得到 `L_mode = v_{i*}` 与 `U_mode = v_{i*+k-1}`。当出现并列最小宽度时，系统 SHALL 取起始下标最小者，SHALL NOT 采用随机或不确定的选择。

#### Scenario: 覆盖点数向上取整

- **WHEN** 有效样本数为 10
- **THEN** 覆盖点数 `k` SHALL 为 9

#### Scenario: 并列最小宽度取起始下标最小者

- **WHEN** 两个不同起点的窗口宽度同为最小
- **THEN** 系统 SHALL 选择起始下标较小的窗口，且重复计算 SHALL 得到相同结果

#### Scenario: 样本数不足以构成一个窗口

- **WHEN** 有效样本数小于 1
- **THEN** 系统 SHALL NOT 产出众数区间，并 SHALL 记录为样本不足

### Requirement: 推导容差与两级上界

系统 SHALL 以窗口宽度 `W = U_mode - L_mode` 计算容差 `ε = max(容差下限, 0.05W)`，并据此推导日常上界 `U_normal = U_mode + ε` 与异常上界 `U_abnormal = 2 × U_normal`。

#### Scenario: 容差下限生效

- **WHEN** 窗口宽度较小使得 `0.05W` 低于该指标的容差下限
- **THEN** 容差 SHALL 取容差下限

#### Scenario: 窗口宽度比例生效

- **WHEN** `0.05W` 高于该指标的容差下限
- **THEN** 容差 SHALL 取 `0.05W`

#### Scenario: 异常上界为日常上界的两倍

- **WHEN** 已得到日常上界 `U_normal`
- **THEN** 异常上界 `U_abnormal` SHALL 等于 `2 × U_normal`

### Requirement: 按中位数绝对偏差推导 COD 阈值

系统 SHALL 仅在满足 `0.1 < x <= U_abnormal` 的样本上计算 COD 阈值：`median`、`MAD = median(|x - median|)`、`σ = 1.4826 × MAD`、`T2 = median + 3σ`。当 `T2` 不落在 `0.1 < T2 < 499` 的物理范围内时，系统 SHALL NOT 产出该值。

#### Scenario: 在剔除异常上界以上数据后计算

- **WHEN** COD 有效样本中有值大于 `U_abnormal`
- **THEN** 该值 SHALL NOT 参与 `median`、`MAD` 与 `T2` 的计算

#### Scenario: 阈值落在物理范围内

- **WHEN** 计算得到的 `T2` 满足 `0.1 < T2 < 499`
- **THEN** 系统 SHALL 产出该阈值并可用于报警判定

#### Scenario: 阈值超出物理范围

- **WHEN** 计算得到的 `T2` 不满足 `0.1 < T2 < 499`
- **THEN** 系统 SHALL NOT 产出该阈值，并 SHALL 记录原因供排查

### Requirement: 取最小值推导电导率阈值

系统 SHALL 仅在满足 `L_mode <= x <= U_mode` 的样本上计算电导率阈值，且 `T2` SHALL 取 `P95`、`median + 3 × 1.4826 × MAD`、`U_normal` 三者中的最小值。分位数 SHALL 采用最近秩法，SHALL NOT 做线性插值。

#### Scenario: P95 为最小值

- **WHEN** `P95` 小于另外两者的取值
- **THEN** `T2` SHALL 等于 `P95`

#### Scenario: 中位数加三倍偏差为最小值

- **WHEN** `median + 3 × 1.4826 × MAD` 小于另外两者的取值
- **THEN** `T2` SHALL 等于 `median + 3 × 1.4826 × MAD`

#### Scenario: 日常上界为最小值

- **WHEN** `U_normal` 小于另外两者的取值
- **THEN** `T2` SHALL 等于 `U_normal`

#### Scenario: 样本集限定在众数区间内

- **WHEN** 有效样本中有值落在 `L_mode` 与 `U_mode` 之外
- **THEN** 该值 SHALL NOT 参与电导率阈值的计算

### Requirement: 阈值按 30 天周期滚动重算

系统 SHALL 按设备与指标分别维护 30 天周期：每次重算 SHALL 只读取重算时点前 30 天内的数据；重算完成后 SHALL 把下次重算时间推进 30 天。系统 SHALL NOT 在周期内按采样点或按日滚动更新阈值。

#### Scenario: 周期未到不重算

- **WHEN** 某设备某指标的阈值已计算且下次重算时间尚未到达
- **THEN** 系统 SHALL NOT 重算该阈值，判定 SHALL 继续使用当前有效阈值

#### Scenario: 周期到达后按前 30 天窗口重算

- **WHEN** 下次重算时间已到达
- **THEN** 系统 SHALL 读取该时点前 30 天内的数据重新计算，并覆盖当前有效阈值

#### Scenario: 阈值在周期内保持固定

- **WHEN** 周期内累计了新的采样点
- **THEN** 当前有效阈值 SHALL 保持不变

### Requirement: 阈值派生结果可核查

系统 SHALL 保存每次阈值派生的输入、中间量与输出，使运维可直接查看某设备某指标当前生效的阈值及其计算依据。保存内容 SHALL 至少包含计算时刻、窗口起止、有效样本数、`L_mode`、`U_mode`、容差、`U_normal`、`U_abnormal`、`T2` 与计算状态。

#### Scenario: 查看当前生效阈值

- **WHEN** 运维查询某设备某指标的阈值
- **THEN** 系统 SHALL 返回当前有效阈值及其计算窗口与样本数

#### Scenario: 阈值派生失败可排查

- **WHEN** 某设备某指标因样本不足或超出物理范围未能产出阈值
- **THEN** 系统 SHALL 保存计算状态与样本数，使该情况可从阈值记录中排查

### Requirement: 样本不足时不产出阈值

当窗口内有效样本不足以支撑统计量时，系统 SHALL NOT 产出阈值，并 SHALL 把该设备该指标标记为样本不足。在未产出阈值期间，系统 SHALL NOT 基于阈值产生任何报警。

#### Scenario: 新设备样本不足

- **WHEN** 某设备该指标在 30 天窗口内的有效样本数低于支撑统计量所需的最小样本数
- **THEN** 系统 SHALL NOT 产出阈值，该设备该指标 SHALL NOT 产生依赖阈值的报警

#### Scenario: 不依赖阈值的报警不受影响

- **WHEN** 某设备该指标尚未产出阈值
- **THEN** 水位异常、设备异常以及使用固定阈值的报警 SHALL 照常判定

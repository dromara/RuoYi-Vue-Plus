## ADDED Requirements

### Requirement: 来源字段按协议通道解析

系统 SHALL 通过统一的来源字段解析组件，按设备协议类型从原始报文中解析指标值，MQTT（FBOX_JSON/GENERIC_JSON）使用 JSON Pointer 语义，HTTP 通用 JSON 使用点路径语义，HJ212 使用污染物编码语义；同一指标配置在存量场景下的解析结果 SHALL 与现有实现一致。

#### Scenario: MQTT 使用 JSON Pointer 语义
- **WHEN** MQTT 报文为 `{"A_voltage":23717}` 且指标配置 `sourceField=A_voltage`
- **THEN** 解析出的指标值为 `23717`

#### Scenario: HTTP 使用点路径语义
- **WHEN** HTTP 报文为 `{"DATA":{"A":12.3}}` 且指标配置 `sourceField=DATA.A`
- **THEN** 解析出的指标值为 `12.3`

#### Scenario: HJ212 使用污染物编码语义
- **WHEN** HJ212 数据段包含 `a34002-Rtd=12.3` 且指标配置 `sourceField=a34002`
- **THEN** 解析出的指标值为 `12.3`

### Requirement: MQTT 来源字段支持根级与嵌套路径

MQTT 来源字段解析器 SHALL 支持两类写法：不带 `/` 的裸字段名解析为根级 JSON 字段；以 `/` 开头的字符串作为标准 JSON Pointer 解析嵌套路径。解析器 SHALL 将解析后的 JSON Pointer 编译结果缓存复用，避免每帧重复编译。

#### Scenario: 裸字段名解析为根级字段
- **WHEN** 指标配置 `sourceField=pressure` 且 MQTT 报文为 `{"pressure":12.5}`
- **THEN** 解析出的指标值为 `12.5`

#### Scenario: 斜杠开头解析为嵌套路径
- **WHEN** 指标配置 `sourceField=/values/ph` 且 MQTT 报文为 `{"values":{"ph":7.2}}`
- **THEN** 解析出的指标值为 `7.2`

#### Scenario: 指针编译结果缓存复用
- **WHEN** 同一来源字段被多次报文解析使用
- **THEN** 同一来源字段 SHALL 只编译一次 JSON Pointer

### Requirement: HTTP 来源字段大小写不敏感且支持点路径

HTTP 通用 JSON 来源字段解析器 SHALL 对字段名进行大小写不敏感的匹配，SHALL 支持以 `.` 分隔的点路径逐层解析嵌套对象；同一报文负载 SHALL 只做一次归一化构建，之后各指标按构建好的查找结构命中。

#### Scenario: 字段名大小写不敏感
- **WHEN** HTTP 报文包含 `{"FLOW":1.23}` 且指标配置 `sourceField=flow`
- **THEN** 解析出的指标值为 `1.23`

#### Scenario: 点路径逐层解析
- **WHEN** HTTP 报文包含 `{"DATA":{"A":12.3}}` 且指标配置 `sourceField=DATA.A`
- **THEN** 解析出的指标值为 `12.3`

#### Scenario: 点路径各层级均大小写不敏感
- **WHEN** HTTP 报文包含 `{"data":{"a":12.3}}` 且指标配置 `sourceField=DATA.A`
- **THEN** 解析出的指标值为 `12.3`

### Requirement: 重复来源字段按展示顺序选择

同一设备协议下多条指标配置使用相同来源字段时，系统 SHALL 按指标配置的展示顺序（`display_order`，同序按配置 ID）选择第一条作为该来源字段的唯一映射，选择规则 SHALL 显式文档化并保持稳定，不依赖隐含的列表顺序。

#### Scenario: 展示顺序靠前的配置生效
- **WHEN** 两条启用配置来源字段均为 `BAT`，`display_order` 分别为 1 和 2
- **THEN** `display_order=1` 的配置被用于解析 `BAT` 字段

#### Scenario: 展示顺序相同按配置 ID 选择
- **WHEN** 两条启用配置来源字段均为 `BAT` 且 `display_order` 相同
- **THEN** 配置 ID 较小的配置被用于解析 `BAT` 字段

### Requirement: HJ212 来源字段按污染物编码大小写不敏感匹配

HJ212 来源字段解析器 SHALL 将指标配置的 `source_field` 与 HJ212 报文中的污染物基础编码进行大小写不敏感匹配，并 SHALL 按配置列表顺序构建查找表；未匹配到的污染物编码 SHALL 记为提示且不影响其他指标写入。

#### Scenario: 污染物编码大小写不敏感
- **WHEN** HJ212 数据段包含 `A34002-Rtd=12.3` 且指标配置 `sourceField=a34002`
- **THEN** 解析出的指标值为 `12.3`

#### Scenario: 未配置的污染物编码不阻断写入
- **WHEN** HJ212 数据段包含 `b99999-Rtd=1.0` 但无对应来源字段配置
- **THEN** 该指标被记为“未配置污染物编码”提示，其余已配置指标正常写入

### Requirement: 来源字段缺失或为空时不解析

解析组件 SHALL 对来源字段为空白或原始报文中不存在的来源字段跳过取值，不得抛出异常；若某通道最终没有匹配到任何指标，SHALL 保持该通道现有的失败语义。

#### Scenario: 空来源字段被跳过
- **WHEN** 指标配置 `sourceField` 为空白
- **THEN** 该配置不参与报文取值

#### Scenario: 报文中不存在来源字段被跳过
- **WHEN** 指标配置 `sourceField=A_voltage` 但报文中不存在该字段
- **THEN** 该指标不产生值，其他可匹配指标正常解析

#### Scenario: MQTT 无任何匹配指标保持失败语义
- **WHEN** MQTT 报文与全部启用配置的来源字段均不匹配
- **THEN** 解析 SHALL 按现有逻辑抛出“未匹配到监测指标”异常

## Context

指标来源字段解析目前分散在四个位置：`FboxJsonMqttProtocolAdapter` 与 `GenericJsonMqttProtocolAdapter` 各有一份相同的 JSON Pointer 转义与逐帧解析逻辑；`GisGenericHttpJsonUploadAdapter` 依赖 `GisHttpDeviceUploadContext` 逐指标做多轮大小写扫描；`GisHj212UploadServiceImpl` 内联构建污染物编码 Map。三套语义（JSON Pointer、点路径、污染物编码）在协议上天然不同，但“按来源字段从原始报文中取一个字符串值”是共同诉求；当前实现存在重复代码、隐性选择规则与可避免的重复计算。

约束：不得改变存量 `source_field` 配置语义、不得改变接口/数据库/协议报文形态；FBOX 老配置（如 `A_voltage` 除以 100）已由 `convert_expr` 承担，本次只收敛取值环节。

## Goals / Non-Goals

**Goals:**

- 收敛 JSON 类来源字段解析：MQTT 两个适配器共用同一 JSON Pointer 工具并缓存编译结果。
- 收敛“来源字段 → 指标配置”的索引构建：HTTP 与 HJ212 共用同一确定性索引组件。
- HTTP 报文负载只归一化一次，之后各指标 O(1) 命中，消除逐指标逐层的大小写扫描。
- 把重复来源字段的“先到先得”显式化为“展示顺序优先”，不依赖 SQL 返回顺序。
- 各适配器对外行为不变，用现有测试 + 新增组件测试兜底。

**Non-Goals:**

- 不把三种协议语义统一为单一 DSL（如全部改 JSON Pointer），避免破坏存量配置与协议直觉。
- 不新增管理端校验/提示（如前端来源字段写法引导），本期只做后端收敛。
- 不改造 `GisMetricValueConvertService`、监测数据写入链路或历史数据存储。
- 不引入新依赖；仅使用仓库已有库（Jackson、Hutool）。

## Decisions

### D1: 按输入结构拆成两个支持组件，而非单一注册表

三通道的输入结构差异大：MQTT 是 `JsonNode`，HTTP 是 `Map`（Dict），HJ212 是已解析的 `GisHj212MetricValue` 列表。抽象一个“取值器策略接口 + 注册表”会引入不必要的间接层，收益低。因此拆为：

- `GisJsonSourceFieldResolver`：输入 `JsonNode` + `sourceField`，输出文本值；封装 JSON Pointer 转义与编译缓存。
- `GisMetricSourceFieldIndex`：输入指标配置列表 + 大小写归一化函数，输出 `sourceField → 配置` 的确定性索引；HTTP 与 HJ212 共用。

备选：统一策略接口 `GisMetricSourceFieldMatcher` 按协议注册实现。否决原因：接口只能表达“给定 payload 返回指标值”，但三种 payload 类型不同，接口会退化为 `Object` 参数，失去类型安全，且多一层注册查找，收益小于成本。

### D2: JSON Pointer 语义保持现状并显式文档化

`toPointer` 规则不变：以 `/` 开头按标准 JSON Pointer 使用；否则视为裸字段名，前缀 `/` 并做 RFC 6901 转义（`~`→`~0`、`/`→`~1`）。因此 `A_voltage` 解析根级字段，`/values/ph` 解析嵌套路径。

解析结果使用 `ConcurrentHashMap<String, JsonPointer>` 按 `sourceField` 缓存（沿用 `GisMetricValueConvertService` 的缓存模式），同一来源字段每帧只编译一次。配置量小，不做淘汰策略。

### D3: HTTP 负载归一化索引一次构建

`GisHttpDeviceUploadContext` 增加惰性构建的大小写不敏感索引：首次 `valueAsText` 时把 `payload` 递归归一化为小写 key 的 Map（各层用 Hutool `CaseInsensitiveMap` 或等价的“小写 key + get 小写段”），缓存在上下文内。之后 `resolveValue` 按点路径分段 `map.get(segment.toLowerCase(Locale.ROOT))` 直接命中，不再整表扫描。

保留现有行为：`valueAsText("deviceCode")` 与 `valueAsText("DEVICECODE")` 均返回同一值；点路径 `DATA.A` 各层级大小写不敏感。

### D4: 重复来源字段按展示顺序显式选择

`GisMetricSourceFieldIndex.build` 先按 `displayOrder`（空值最后）、再按 `metricConfigId` 升序排序，然后以“首个出现者生效”构建索引；调用方传 `String::toUpperCase`（HTTP）或 `String::toLowerCase`（HJ212）做归一化。这样规则与 SQL 返回顺序解耦，方法名与行为一致。

### D5: 适配器仅替换取值调用，不动协议流程

- FBOX/GENERIC：删除私有 `toPointer`，改为 `jsonSourceFieldResolver.extract(root, sourceField)`；FBOX 保留 `normalize(asString)`，GENERIC 保留 `value.asString()` 语义。
- HTTP：`selectBestMetricBySourceField` 改为 `GisMetricSourceFieldIndex.build(metrics, String::toUpperCase)`，其余流程（设备号 `ST`、时间 `TT`、ACK 回显）不动。
- HJ212：`writeMetrics` 内联的 `Collectors.toMap` 改为 `GisMetricSourceFieldIndex.build(configured, String::toLowerCase)`，`bySourceField.get(pollutantCode.toLowerCase())` 匹配逻辑不变。

## Risks / Trade-offs

- [Risk] 重构引入取值行为回归（转义、大小写、嵌套、冲突选择）→ 保留并运行现有适配器测试，新增组件级测试覆盖四种语义，所有切换与测试在同一提交内完成，单提交可整体回滚。
- [Risk] HTTP 归一化索引与原始 `Dict` 引用不一致，导致后续代码读到不同大小写的 key → 归一化只用于取值解析；ACK 回显、原始内容留存继续使用原始 `payload`，不受影响。
- [Risk] `CaseInsensitiveMap` 依赖 Hutool 版本可用性 → 若仓库版本不可用，退化为“自建小写 key HashMap”实现，行为等价，且同样只构建一次。
- [Risk] 缓存无限增长 → 来源字段配置量小且受控，与既有表达式缓存策略一致；如后续开放海量配置再评估淘汰。

## Migration Plan

1. 先新增 `GisJsonSourceFieldResolver`、`GisMetricSourceFieldIndex` 及组件测试（TDD 先行，测试直接对应 specs 场景）。
2. 切换 MQTT 两个适配器并跑 `FboxJsonMqttProtocolAdapterTest`、`GenericJsonMqttProtocolAdapterTest`。
3. 切换 HTTP 适配器与 `GisHttpDeviceUploadContext`，跑 `GisGenericHttpJsonUploadAdapterTest`、`GisHttpDeviceUploadServiceImplTest`。
4. 切换 HJ212 适配器，跑 `GisHj212UploadServiceImplTest`。
5. 全量运行 `ruoyi-gis` 测试、主代码编译与 `openspec validate refactor-metric-source-field-matching --strict`。
6. 回滚：本次为纯后端实现重构，无数据迁移；回滚即还原提交，行为回到当前基线。

## Open Questions

无。三种协议语义、冲突选择规则与兼容边界均已在本设计与 specs 中明确。

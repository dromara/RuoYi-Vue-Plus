## 1. 测试约束（先行）

- [x] 1.1 新增 `GisJsonSourceFieldResolverTest`：裸字段名、`/` 开头嵌套路径、空/缺失字段跳过、未匹配返回空
- [x] 1.2 新增 `GisMetricSourceFieldIndexTest`：空白来源字段跳过、大小写归一化、`displayOrder` 优先、同序按 `metricConfigId`、首条生效
- [x] 1.3 扩展 `GisHttpDeviceUploadContextTest`：`valueAsText` 对大小写混合、点路径多层级、归一化索引只构建一次的断言
- [x] 1.4 更新现有适配器测试断言以覆盖重构后行为（MQTT 裸字段/嵌套、HTTP 点路径/大小写、HJ212 编码匹配）

## 2. 公共解析组件

- [x] 2.1 新增 `GisJsonSourceFieldResolver`：实现 `toPointer` 转义与 `ConcurrentHashMap<String, JsonPointer>` 编译缓存，暴露 `extract(JsonNode, String)`
- [x] 2.2 新增 `GisMetricSourceFieldIndex`：按 `displayOrder`、`metricConfigId` 排序后构建 `sourceField → 配置` 索引，支持注入大小写归一化函数

## 3. MQTT 适配器收敛

- [x] 3.1 `FboxJsonMqttProtocolAdapter` 删除私有 `toPointer`，改用 `GisJsonSourceFieldResolver.extract`，保留 `normalize(asString)` 行为
- [x] 3.2 `GenericJsonMqttProtocolAdapter` 删除私有 `toPointer`，改用 `GisJsonSourceFieldResolver.extract`，保持 `value.asString()` 语义

## 4. HTTP 适配器收敛

- [x] 4.1 `GisHttpDeviceUploadContext` 增加惰性归一化索引（Hutool `CaseInsensitiveMap` 或等价小写 key Map），`valueAsText` 按点路径 O(1) 命中
- [x] 4.2 `GisGenericHttpJsonUploadAdapter` 的 `selectBestMetricBySourceField` 改为 `GisMetricSourceFieldIndex.build(metrics, String::toUpperCase)`，删除内联先到先得逻辑

## 5. HJ212 适配器收敛

- [x] 5.1 `GisHj212UploadServiceImpl.writeMetrics` 内联 `Collectors.toMap` 改为 `GisMetricSourceFieldIndex.build(configured, String::toLowerCase)`，匹配逻辑不变

## 6. 验证

- [x] 6.1 运行 `ruoyi-gis` 新增与受影响测试（组件测试 + 三个通道适配器测试）全部通过
- [x] 6.2 运行 `openspec validate refactor-metric-source-field-matching --strict`、主代码编译和 `git diff --check`

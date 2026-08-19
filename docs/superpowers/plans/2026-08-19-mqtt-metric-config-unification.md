# MQTT指标配置统一与上报记录关联 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 删除 MQTT 专用指标映射，复用设备指标配置的 `sourceField`，并让 MQTT 原始上报记录关联接入配置。

**Architecture:** Topic 规则仅解析设备编号、消息类型和适配器编码；遥测服务查询设备品牌/型号下启用的设备指标配置，将 `sourceField` 转换为适配器所需的 JSON Pointer，并把指标配置 ID传入统一写入服务。原始数据写入设备的 `accessConfigId`，现有查询层负责回填配置名称。

**Tech Stack:** Java 17, Spring Boot, MyBatis-Plus, JUnit 5, Mockito。

## Global Constraints

- 保持现有 MQTT Topic 路由和适配器行为。
- 删除 `GisMqttMetricMapping` 相关 Java、SQL、测试引用。
- 复用现有 `GisDeviceMetricConfigCacheService`，不新增重复缓存。

### Task 1: 删除专用映射并改造路由接口

**Files:** `GisMqttRouteService.java`, `GisMqttTelemetryConsumer.java`, `GisFboxMqttInboundListener.java`, `GisMqttTelemetryService.java`, `GisMqttProtocolAdapter.java`

- 移除 `metricMappingMapper` 注入和 `metricPaths` 参数。
- `ResolvedRoute` 只保留 `context`。
- 遥测接口改为 `handle(context, payload)`；适配器解析接口改为接收设备指标配置列表或等价的字段映射。

### Task 2: 复用设备指标配置并关联接入配置

**Files:** `GisMqttTelemetryServiceImpl.java`, `GenericJsonMqttProtocolAdapter.java`, `FboxJsonMqttProtocolAdapter.java`

- 注入 `GisDeviceMetricConfigCacheService`。
- 按设备品牌型号查询启用指标配置，按 `sourceField` 生成 JSON Pointer 映射。
- 写入 `GisMonitorDataWriteBo` 时设置 `metricConfigId`、指标名称和单位。
- 写入 `GisDeviceRawData` 时设置设备 `accessConfigId`。

### Task 3: 清理模型、SQL、前端及测试引用

**Files:** 删除 `GisMqttMetricMapping*`；更新 SQL、策略测试、路由/监听测试、遥测测试及相关文档。

- 删除表定义和初始化数据。
- 更新测试验证新路由和 sourceField 解析，并增加接入配置 ID 断言。

### Task 4: 验证

- 运行 `mvn -pl ruoyi-modules/ruoyi-gis -DskipTests=false -Dtest='*GisMqtt*' test`。
- 运行 `mvn -pl ruoyi-modules/ruoyi-gis -DskipTests=false test`。

# 水泵、闸门和电柜 FBOX MQTT 接入实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 2 台水泵、2 台闸门和 1 台电柜按 FBOX JSON 协议接入现有 GIS MQTT 遥测与控制闭环。

**Architecture:** 新增 `FBOX_JSON` 专用适配器，复用 Topic matcher、适配器注册表、原始消息日志、统一监测写入、控制 Outbox 和回执表。mica-mqtt 通过两个共享订阅入口接收 `osd` 与 `server_reply`；控制回执只确认设备响应，最终成功由后续 `osd` 状态确认。

**Tech Stack:** JDK 25、Spring Boot、mica-mqtt、Jackson、MyBatis-Plus、MySQL、JUnit 5、Mockito、AssertJ。

## Global Constraints

- GIS 代码位于 `ruoyi-modules/ruoyi-gis`；公共日志脱敏修改位于 `ruoyi-common-mqtt`。
- 全量 SQL 同步 `script/sql/gis.sql`，增量 SQL 为 `script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`。
- 类、属性和方法补齐 JavaDoc，类注释包含 `@author Liu Hao`。
- MQTT 连接统一使用 `mqtt.client.*`；`gis.mqtt.*` 只保存业务订阅、超时、重试和成功码。
- 订阅固定为 `$share/gis-access/device/+/osd` 与 `$share/gis-access/device/+/server_reply`，QoS 为 1。
- `fbox_password` 不写入指标，不输出到 INFO 日志。
- 电压、电流和电量除以 `100`；状态和模式保留原始 `0/1`。
- 控制请求携带 UUID `flexem_message_id` 和毫秒级 `flexem_timestamp`。
- 成功码未配置时，合法回执只能推进到等待状态确认。
- 不在自动测试或实施命令中向真实设备发布控制消息。
- Maven 测试显式使用 JDK 25 和 `-Dmaven.test.skip=false`。

---

### Task 1: FBOX 设备类型、接入配置和初始化 SQL

**Files:**
- Create: `script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`
- Modify: `script/sql/gis.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceTypeEnum.java`
- Modify: `ruoyi-admin/src/main/resources/application.yml`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttProperties.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/config/GisMqttPropertiesTest.java`

**Interfaces:**
- Consumes: 现有设备、接入配置、指标配置和 MQTT 规则表。
- Produces: `ELECTRIC_CABINET`、`FBOX_MQTT`、两条 Topic 规则、指标/控制映射、5 台 SN 设备和 `getFboxSuccessErrorCodes()`。

- [ ] **Step 1: 写失败的 SQL 与属性测试**

```java
@Test
void initializesFboxDevicesTopicsMetricsAndCommands() throws IOException {
    String sql = Files.readString(Path.of("../../script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql"));
    assertThat(sql).contains("FBOX_MQTT", "FBOX_JSON", "device/{deviceCode}/osd",
        "device/{deviceCode}/server_reply", "device/{deviceCode}/server");
    assertThat(sql).contains("SN1787116630", "SN1787123452", "SN1787118957",
        "SN1787124341", "SN1787123482");
    assertThat(sql).contains("A_VOLTAGE", "A_CURRENT", "ELECTRICITY",
        "PUMP_START", "PUMP_STOP", "GATE_ASCENT", "GATE_STOP", "GATE_DESCENT");
}

@Test
void bindsFboxSuccessErrorCodesAndSharedTopics() {
    GisMqttProperties p = bind(Map.of(
        "gis.mqtt.receive-topic-filters[0]", "$share/gis-access/device/+/osd",
        "gis.mqtt.receive-topic-filters[1]", "$share/gis-access/device/+/server_reply",
        "gis.mqtt.fbox-success-error-codes[0]", "0"));
    assertThat(p.getReceiveTopicFilters()).containsExactly(
        "$share/gis-access/device/+/osd", "$share/gis-access/device/+/server_reply");
    assertThat(p.getFboxSuccessErrorCodes()).containsExactly("0");
}
```

- [ ] **Step 2: 运行测试并确认 RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttSqlPolicyTest,GisMqttPropertiesTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，增量 SQL 和成功码属性不存在。

- [ ] **Step 3: 增加枚举、配置和幂等 SQL**

```java
/** 电柜设备。 */
ELECTRIC_CABINET("ELECTRIC_CABINET", "电柜设备"),

/** FBOX控制回执成功错误码；空集合表示现场成功码尚未确认。 */
private List<String> fboxSuccessErrorCodes = new ArrayList<>();
```

```yaml
receive-topic-filters:
  - '$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/osd'
  - '$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/server_reply'
fbox-success-error-codes: []
```

增量 SQL 使用稳定 ID 和 `on duplicate key update`。接入配置固定为 `FBOX_MQTT`、品牌 `FLEXEM`、型号 `FBOX_PUMP/FBOX_GATE/FBOX_CABINET`；5 台设备 `device_code` 使用 SN。指标编码使用大写下划线；电柜单位为 `V/A/kWh`。不写入未知成功码。

- [ ] **Step 4: 同步全量 SQL 并验证 GREEN**

在 `gis.sql` 同步字典：

```sql
insert into sys_dict_data values(1762520000000000099, 9, '电柜设备', 'ELECTRIC_CABINET',
 'gis_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001,
 sysdate(), null, null, '电柜设备');
```

Run: Step 2 命令。Expected: PASS，`git diff --check` 无输出。

- [ ] **Step 5: 提交**

```bash
git add script/sql/gis.sql script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql ruoyi-admin/src/main/resources/application.yml ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisDeviceTypeEnum.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttProperties.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/config/GisMqttPropertiesTest.java
git commit -m "feat(gis): 增加 FBOX MQTT 设备接入配置"
```

### Task 2: FBOX 遥测、控制和回执协议适配器

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttReplyMessage.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapterTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapterTest.java`

**Interfaces:**
- Consumes: `GisMqttProtocolAdapter` 和成功码配置。
- Produces: `FBOX_JSON` Bean；`GisMqttReplyMessage(String messageId, Boolean success, boolean stateConfirmationRequired, String reason, String errorCode, Long deviceTimestamp)`。

- [ ] **Step 1: 写失败的适配器测试**

```java
@Test
void scalesCabinetValuesAndPreservesBinaryStates() {
    GisMqttTelemetryMessage cabinet = adapter.parseTelemetry(cabinetContext,
        "{\"A_voltage\":23717,\"A_current\":1234,\"electricity\":1111,\"hour\":15,\"minute\":32,\"second\":27}",
        Map.of("A_VOLTAGE", "/A_voltage", "A_CURRENT", "/A_current", "ELECTRICITY", "/electricity"));
    assertThat(cabinet.metrics()).containsEntry("A_VOLTAGE", "237.17")
        .containsEntry("A_CURRENT", "12.34").containsEntry("ELECTRICITY", "11.11");
}

@Test
void buildsFlexemControlAndParsesUnknownReplyCode() {
    GisMqttCommandMessage command = adapter.buildCommand(commandContext, "550e8400-e29b-41d4-a716-446655440000",
        Map.of("remote_ascent", 1));
    assertThat(command.topic()).isEqualTo("device/SN1787116630/server");
    assertThat(command.payload()).contains("\"remote_ascent\":1", "\"flexem_message_id\"", "\"flexem_timestamp\"");
    GisMqttReplyMessage reply = adapter.parseReply(
        "{\"flexem_message_id\":\"550e8400-e29b-41d4-a716-446655440000\",\"flexem_error_code\":7,\"flexem_message\":\"已处理\",\"flexem_timestamp\":1787112345678}");
    assertThat(reply.success()).isNull();
    assertThat(reply.stateConfirmationRequired()).isTrue();
    assertThat(reply.errorCode()).isEqualTo("7");
}
```

- [ ] **Step 2: 运行测试并确认 RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=FboxJsonMqttProtocolAdapterTest,GenericJsonMqttProtocolAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，FBOX 适配器和扩展回执不存在。

- [ ] **Step 3: 实现最小适配器**

```java
@Component
public class FboxJsonMqttProtocolAdapter implements GisMqttProtocolAdapter {
    private static final Set<String> SCALED_FIELDS = Set.of(
        "A_voltage", "B_voltage", "C_voltage", "A_current", "B_current", "C_current", "electricity");
    @Override public String code() { return "FBOX_JSON"; }
    private String normalize(String pointer, JsonNode value) {
        String field = pointer.substring(pointer.lastIndexOf('/') + 1);
        return SCALED_FIELDS.contains(field)
            ? value.decimalValue().movePointLeft(2).stripTrailingZeros().toPlainString()
            : value.asText();
    }
}
```

采集时间从 `hour/minute/second` 生成当天、前一天、后一天候选并选择距当前最近者。内部消息 ID 使用设备、Topic、载荷和采集时间 SHA-256。`buildCommand()` 只允许一个值为 `1` 的 `remote_*` 字段，Topic 固定 `device/{deviceCode}/server`，并添加 UUID 与当前毫秒时间戳。错误码数字/字符串统一转字符串；成功码集合为空时 `success=null`，非空时按集合判断。通用适配器返回 `stateConfirmationRequired=false`。

- [ ] **Step 4: 运行测试并提交**

Run: Step 2 命令。Expected: PASS。

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttReplyMessage.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapterTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapterTest.java
git commit -m "feat(gis): 增加 FBOX MQTT 协议适配器"
```

### Task 3: 数据库规则加载与 mica-mqtt 共享订阅入口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/router/GisMqttRouteService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer/GisFboxMqttInboundListener.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqttTopicRuleMapper.java`
- Modify: `ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/listener/MqttClientGlobalMessageListener.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/router/GisMqttRouteServiceTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/consumer/GisFboxMqttInboundListenerTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/GisMqttAuthBoundaryPolicyTest.java`

**Interfaces:**
- Consumes: 启用 Topic 规则、指标映射、遥测服务和回执消费者。
- Produces: `GisMqttRouteService#resolve(String)` 返回 `ResolvedRoute(context, metricPaths)`；两个 QoS 1 订阅回调。

- [ ] **Step 1: 写失败的路由与订阅测试**

```java
@Test
void resolvesHighestPriorityEnabledRuleAndMetricPaths() {
    when(topicRuleMapper.selectEnabledRules()).thenReturn(List.of(osdRule));
    when(metricMappingMapper.selectEnabledByRuleId(osdRule.getRuleId())).thenReturn(List.of(statusMapping));
    ResolvedRoute route = service.resolve("device/SN1787118957/osd");
    assertThat(route.context().deviceCode()).isEqualTo("SN1787118957");
    assertThat(route.context().adapterCode()).isEqualTo("FBOX_JSON");
    assertThat(route.metricPaths()).containsEntry("PUMP_STATUS", "/status");
}

@Test
void delegatesOsdAndReplyToDifferentConsumers() {
    listener.onTelemetry("device/SN1787118957/osd", pumpPayload.getBytes(UTF_8));
    verify(telemetryService).handle(any(), eq(pumpPayload), anyMap());
    listener.onReply("device/SN1787118957/server_reply", replyPayload.getBytes(UTF_8));
    verify(replyConsumer).consume(eq("SN1787118957"), eq("FBOX_JSON"),
        eq("device/SN1787118957/server_reply"), eq(replyPayload));
}
```

- [ ] **Step 2: 运行测试并确认 RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttRouteServiceTest,GisFboxMqttInboundListenerTest,GisMqttAuthBoundaryPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，真实路由服务和订阅入口不存在。

- [ ] **Step 3: 实现规则加载、订阅回调和日志脱敏**

```java
default List<GisMqttTopicRuleVo> selectEnabledRules() {
    return selectVoList(Wrappers.lambdaQuery(GisMqttTopicRule.class)
        .eq(GisMqttTopicRule::getStatus, "0")
        .orderByAsc(GisMqttTopicRule::getPriority, GisMqttTopicRule::getRuleId));
}
```

```java
@Component
@ConditionalOnProperty(prefix = "gis.mqtt", name = "enabled", havingValue = "true")
public class GisFboxMqttInboundListener {
    @MqttClientSubscribe(value = "$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/osd", qos = MqttQoS.QOS1)
    public void onTelemetry(String topic, byte[] payload) {
        GisMqttRouteService.ResolvedRoute route = routeService.resolve(topic);
        if (route != null) {
            telemetryService.handle(route.context(), new String(payload, StandardCharsets.UTF_8), route.metricPaths());
        }
    }
    @MqttClientSubscribe(value = "$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/server_reply", qos = MqttQoS.QOS1)
    public void onReply(String topic, byte[] payload) {
        GisMqttRouteService.ResolvedRoute route = routeService.resolve(topic);
        if (route != null) {
            replyConsumer.consume(route.context().deviceCode(), route.context().adapterCode(), topic,
                new String(payload, StandardCharsets.UTF_8));
        }
    }
}
```

路由服务每次按数据库优先级构建 matcher，并加载命中规则的启用指标映射。回调不输出完整 payload。公共全局监听器改为：

```java
log.debug("MqttGlobalMessageEvent => topic: {}, payloadSize: {}", topic,
    payload == null ? 0 : payload.length);
```

- [ ] **Step 4: 运行测试并提交**

Run: Step 2 命令。Expected: PASS，策略测试确认不存在 INFO 完整 payload 日志。

```bash
git add ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/listener/MqttClientGlobalMessageListener.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/router/GisMqttRouteService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer/GisFboxMqttInboundListener.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqttTopicRuleMapper.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/router/GisMqttRouteServiceTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/consumer/GisFboxMqttInboundListenerTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/GisMqttAuthBoundaryPolicyTest.java
git commit -m "feat(gis): 接通 FBOX MQTT 共享订阅入口"
```

### Task 4: FBOX 控制映射驱动的 Outbox 构建

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxMqttCommandFactory.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqttTopicRuleMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxMqttCommandFactoryTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceImplTest.java`

**Interfaces:**
- Consumes: FBOX 设备、控制映射和适配器注册表。
- Produces: `GisFboxMqttCommandFactory#create(GisMonitorDeviceVo,String,String)`；`send()` 写入真实 Topic 和 JSON。

- [ ] **Step 1: 写失败的控制工厂测试**

```java
@ParameterizedTest
@CsvSource({
    "PUMP_STATION,START,remote_open", "PUMP_STATION,STOP,remote_stop",
    "GATE,OPEN,remote_ascent", "GATE,STOP,remote_stop", "GATE,CLOSE,remote_descent"
})
void mapsSystemCommandToFboxField(String deviceType, String commandType, String field) {
    device.setDeviceType(deviceType);
    GisMqttCommandMessage result = factory.create(device, commandType, "m-1");
    assertThat(result.topic()).isEqualTo("device/" + device.getDeviceCode() + "/server");
    assertThat(result.payload()).contains("\"" + field + "\":1", "\"flexem_message_id\":\"m-1\"");
}
```

服务测试捕获 Outbox，断言 Topic 不再是 `gis/control/{deviceId}`。

- [ ] **Step 2: 运行测试并确认 RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisFboxMqttCommandFactoryTest,GisControlCommandServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，`send()` 仍写默认 Topic 和原始 payload。

- [ ] **Step 3: 实现控制工厂并接入 send()**

```java
private static final Map<String, String> PUMP_COMMANDS = Map.of(
    "START", "remote_open", "STOP", "remote_stop");
private static final Map<String, String> GATE_COMMANDS = Map.of(
    "OPEN", "remote_ascent", "STOP", "remote_stop", "CLOSE", "remote_descent");
```

工厂必须查到启用的 `FBOX_JSON` Topic 规则和对应 `gis_mqtt_command_mapping`；缺失时抛 `ServiceException`，不得回退默认 Topic。`send()` 先生成 UUID，再调用工厂；同一 UUID 写入 Outbox `messageId` 和 payload。`commandPayload` 保存实际 JSON，超时使用 `GisMqttProperties#getCommandTimeoutSeconds()`。

- [ ] **Step 4: 运行测试并提交**

Run: Step 2 命令。Expected: PASS。

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxMqttCommandFactory.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMqttTopicRuleMapper.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxMqttCommandFactoryTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceImplTest.java
git commit -m "feat(gis): 按 FBOX 映射构建 MQTT 控制指令"
```

### Task 5: 控制回执与 OSD 状态双阶段确认

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlExecuteStatusEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmerTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java`

**Interfaces:**
- Consumes: 扩展回执、等待确认 Outbox 和标准化遥测指标。
- Produces: `REPLIED/WAITING_STATE`；`confirm(Long,Map<String,String>,LocalDateTime)`。

- [ ] **Step 1: 写失败的回执和状态确认测试**

```java
@Test
void unknownCodeReplyWaitsForStateInsteadOfCompleting() {
    when(adapter.parseReply(anyString())).thenReturn(
        new GisMqttReplyMessage("m1", null, true, "已处理", "7", 1787112345678L));
    assertThat(consumer.consume("SN1787116630", "FBOX_JSON", replyTopic, payload)).isTrue();
    verify(commands).updateById(argThat(c -> "WAITING_STATE".equals(c.getExecuteStatus())));
    verify(outboxes).updateById(argThat(o -> "WAITING_STATE".equals(o.getExecuteStatus())));
}

@ParameterizedTest
@MethodSource("confirmationCases")
void confirmsOnlyWhenTelemetryReachesTarget(String payload, Map<String,String> metrics) {
    waitingOutbox.setPayload(payload);
    assertThat(confirmer.confirm(2L, metrics, LocalDateTime.now())).isTrue();
}

static Stream<Arguments> confirmationCases() {
    return Stream.of(
        arguments("{\"remote_open\":1}", Map.of("PUMP_STATUS", "1")),
        arguments("{\"remote_stop\":1}", Map.of("PUMP_STATUS", "0")),
        arguments("{\"remote_ascent\":1}", Map.of("GATE_ASCENDING_STATE", "1")),
        arguments("{\"remote_descent\":1}", Map.of("GATE_DESCENDING_STATE", "1")),
        arguments("{\"remote_stop\":1}", Map.of("GATE_ASCENDING_STATE", "0", "GATE_DESCENDING_STATE", "0")));
}
```

- [ ] **Step 2: 运行测试并确认 RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest,GisFboxCommandStateConfirmerTest,GisMqttTelemetryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，现有回执消费者直接写最终状态。

- [ ] **Step 3: 实现双阶段状态机**

```java
REPLIED("REPLIED", "设备已回复"),
WAITING_STATE("WAITING_STATE", "等待设备状态确认"),
```

回执消费者签名为：

```java
public boolean consume(String deviceCode, String adapterCode, String topic, String payload)
```

它按设备编码校验 Topic 设备，通过注册表选择适配器：`success=false` 写 `FAILED`；FBOX 的 `success=null/true` 写命令和 Outbox `WAITING_STATE`、回执 `REPLIED`；通用协议 `success=true && !stateConfirmationRequired` 保持最终 `SUCCESS`。

Mapper 增加：

```java
default GisControlCommandOutbox selectLatestWaitingStateByDeviceId(Long deviceId) {
    return selectOne(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
        .eq(GisControlCommandOutbox::getDeviceId, deviceId)
        .eq(GisControlCommandOutbox::getExecuteStatus, "WAITING_STATE")
        .orderByDesc(GisControlCommandOutbox::getPublishedTime, GisControlCommandOutbox::getOutboxId)
        .last("limit 1"));
}
```

确认器解析 Outbox payload：水泵启停匹配 `PUMP_STATUS=1/0`；闸门升降匹配对应状态 `1`；闸门停止要求两个状态均为 `0`。采集时间早于发布时间不确认。命中后命令和 Outbox 写 `SUCCESS`、反馈时间和中文结果。遥测全部写入成功后调用：

```java
stateConfirmer.confirm(device.getDeviceId(), telemetry.metrics(), telemetry.collectTime());
```

- [ ] **Step 4: 补充等待状态超时并验证 GREEN**

```java
.in(GisControlCommandOutbox::getExecuteStatus, "PENDING", "SENT", "REPLIED", "WAITING_STATE")
```

Run: Step 2 命令，并运行 `GisMqttCommandOutboxSchedulerTest`。Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlExecuteStatusEnum.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmer.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmerTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java
git commit -m "feat(gis): 增加 FBOX 控制状态确认闭环"
```

### Task 6: MQTT 回归、部署文档和开发复盘

**Files:**
- Modify: `docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Tasks 1-5 实现。
- Produces: 部署配置、联调清单、台账、验收记录和会话断点。

- [ ] **Step 1: 运行 MQTT 聚焦回归**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttSqlPolicyTest,GisMqttCommentPolicyTest,GisMqttAuthBoundaryPolicyTest,GisMqttPropertiesTest,GisMqttTopicMatcherTest,GenericJsonMqttProtocolAdapterTest,FboxJsonMqttProtocolAdapterTest,GisMqttRouteServiceTest,GisFboxMqttInboundListenerTest,GisMqttTelemetryServiceImplTest,GisFboxMqttCommandFactoryTest,GisMqttCommandPublisherTest,GisMqttCommandReplyConsumerTest,GisFboxCommandStateConfirmerTest,GisMqttCommandOutboxSchedulerTest,GisMqttMetricsTest,GisMqttLoopbackTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 全部 PASS，0 failure、0 error。

- [ ] **Step 2: 运行编译和静态检查**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
rg -n "log\.info\([^\n]*payload|fbox_password" ruoyi-common/ruoyi-common-mqtt/src/main/java ruoyi-modules/ruoyi-gis/src/main/java
```

Expected: reactor 编译成功；diff 检查无输出；生产代码不存在完整 payload INFO 日志或 `fbox_password` 指标映射。

- [ ] **Step 3: 更新部署文档和现场清单**

```yaml
mqtt.client:
  enabled: true
  ip: 36.138.207.41
  port: 11883
  username:
  password:
gis:
  mqtt:
    enabled: true
    shared-subscription-group: gis-access
    receive-topic-filters:
      - '$share/gis-access/device/+/osd'
      - '$share/gis-access/device/+/server_reply'
    fbox-success-error-codes: []
```

现场只由人工选择一台设备，优先发送停止命令；记录 `server_reply.flexem_error_code`；确认成功码后通过 `gis.mqtt.fbox-success-error-codes[0]` 配置实际值并重启，再验证 `WAITING_STATE -> SUCCESS`。本计划不执行真实发布。

- [ ] **Step 4: 完成复盘和台账收口**

在 `GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”追加 FBOX 无 messageId、完整 payload 日志、共享订阅和双阶段控制确认问题。将 `GIS-CHANGE-0127` 更新为已处理；三期台账填写实际测试数量、编译结果和仍待确认的成功码；更新 `.codex/skills/gis/SKILL.md` 当前进度和已知问题。

- [ ] **Step 5: 提交文档复盘**

```bash
git add docs/superpowers/gis-phase3/mqtt-emqx-deployment.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs(gis): 完成 FBOX MQTT 接入复盘"
```

## 最终验收标准

- ✅ 五个 SN 均能通过 `device/{SN}/osd` 路由到系统设备。
- ✅ 电压、电流、电量除以 100 后写入历史/latest，状态字段保持 `0/1`。
- ✅ 控制发布到 `device/{SN}/server`，包含 UUID 和毫秒时间戳。
- ✅ `server_reply` 按 Topic SN 和 UUID 双重校验并幂等保存。
- ✅ 成功码未知时不误判；成功码配置后可区分失败回执。
- ✅ 最终成功由 `osd` 目标状态确认，等待状态可超时。
- ✅ 共享订阅支持多实例，数据库保留 QoS 1 幂等。
- ✅ 普通日志不输出 `fbox_password` 或完整 payload。
- ❌ 真实设备控制联调不属于自动实施范围，必须由人工授权执行。

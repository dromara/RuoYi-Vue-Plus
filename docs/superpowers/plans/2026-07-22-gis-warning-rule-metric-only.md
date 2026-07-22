# GIS Warning Rule Metric Only Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 三期预警规则收口为只按标准指标编码匹配，并让真实设备上报触发的监测数据和预警记录补齐业务对象归属。

**Architecture:** 后端先调整规则模型、SQL 和规则评估查询，再在统一监测写入服务中按设备启用绑定补齐 `targetType/targetId/enterpriseId`。前端把预警规则的指标编码改为设备指标配置弹窗选择，规则页面不再暴露对象类型、对象 ID 和设备类型。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、MapstructUtils、JUnit 5、Mockito、Vue 3、TypeScript、antdv-next、VXE Grid、Vitest、pnpm。

## Global Constraints

- GIS 相关后端变更在 `ruoyi-modules/ruoyi-gis` 中完成。
- GIS 表使用 `gis_` 前缀，SQL 表和字段注释使用中文。
- Java 类注释添加 `@author Liu Hao`，字段和方法保持 JavaDoc。
- 预警规则匹配只按启用状态、规则状态和 `metricCode`，不按对象类型、对象 ID 或设备类型。
- `gis_warning_record` 保留 `targetType/targetId/enterpriseId`，这些字段只表示预警结果归属。
- HTTP 主动上报继续统一走 `/data/upload`，设备编码字段固定为顶层 `ST`，采集时间字段固定为顶层 `TT`。
- 前端使用 `nanda-gis-web` 现有 GIS 原生表单、`GisRelationSelector` 和三期 `Phase3CrudPage`，不恢复旧 adapter。
- 不修改真实 GIS 一张图、`gisControl/home`、Mars3D/Cesium 或 `components/map`。
- 每个任务完成后运行目标测试和 `git diff --check`，提交信息使用中文。

---

## File Structure

- `script/sql/gis.sql`：全量 SQL 删除 `gis_warning_rule.target_type/target_id/device_type`，指标索引改为 `metric_code`。
- `script/sql/update/2026-07-22-gis-warning-rule-metric-only.sql`：已有库的增量迁移脚本。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java`：移除规则对象和设备类型字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java`：移除规则对象和设备类型字段，保留查询 `metricCode`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java`：移除规则对象和设备类型字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java`：`selectEnabledRules(String metricCode)` 只按指标编码查启用规则。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java`：规则列表查询和保存校验不再处理 `deviceType`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`：下线设备类型查询依赖，评估时调用新的 `selectEnabledRules(metricCode)`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：写历史数据前根据设备启用绑定补齐业务归属。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`：覆盖规则只按指标编码查询。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`：覆盖写入服务补齐绑定对象和企业归属。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java`：覆盖真实 HTTP 上报触发带归属预警。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`：覆盖 SQL 不再保留规则对象/设备类型字段。
- `nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`：注册 `deviceMetricConfig` 选择资源。
- `nanda-gis-web/src/views/gisControl/_shared/__tests__/relation-resources.test.ts`：覆盖指标配置选择资源。
- `nanda-gis-web/src/views/gisControl/warning-rule/index.vue`：移除对象/设备类型字段，指标编码改为 `GisRelationSelector`。
- `nanda-gis-web/src/api/gis/warning-rule/model.d.ts`：移除 `targetType/targetId/deviceType`。
- `nanda-gis-web/src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts`：新增规则页面 schema 回归测试。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase3/README.md`、`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`、`.codex/skills/gis/SKILL.md`：完成后复盘和台账收口。

---

### Task 1: 后端预警规则模型和 SQL 收口

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-22-gis-warning-rule-metric-only.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**Interfaces:**
- Consumes: Existing `GisMonitorDataHistoryVo#getMetricCode()`.
- Produces: `GisWarningRuleMapper.selectEnabledRules(String metricCode): List<GisWarningRuleVo>`.

- [x] **Step 1: Write failing mapper/evaluator test**

In `GisWarningServiceImplTest`, update the threshold test to verify rule lookup no longer receives device type:

```java
@Test
void evaluateCreatesWarningByMetricCodeOnly() {
    GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
    GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
    when(ruleMapper.selectEnabledRules("FLOW")).thenReturn(List.of(rule));
    when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "FLOW", null, null)).thenReturn(null);
    when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
        GisWarningRecord record = invocation.getArgument(0);
        record.setWarningId(100L);
        return 1;
    });
    when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

    service.evaluateMonitorData(history);

    verify(ruleMapper).selectEnabledRules("FLOW");
    verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
        "LEVEL_2".equals(record.getWarningLevel())
            && "FLOW".equals(record.getMetricCode())
            && "PENDING".equals(record.getWarningStatus())
    ));
}
```

- [x] **Step 2: Write failing SQL contract test**

In `GisPhase3SqlPolicyTest`, add assertions around `gis_warning_rule`:

```java
@Test
void warningRuleSqlUsesMetricOnlyScope() {
    String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
    String table = tableBlock(sql, "gis_warning_rule");

    assertThat(table).doesNotContain("target_type");
    assertThat(table).doesNotContain("target_id");
    assertThat(table).doesNotContain("device_type");
    assertThat(table).contains("metric_code");
    assertThat(table).contains("key idx_gis_warning_rule_metric (metric_code)");
}
```

Use the existing `repositoryRoot()` and `tableBlock(String sql, String table)` helpers in `GisPhase3SqlPolicyTest`.

- [x] **Step 3: Run backend tests and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisWarningRuleMapper.selectEnabledRules(String)` does not exist and SQL still contains `target_type/target_id/device_type` in `gis_warning_rule`.

- [x] **Step 4: Update warning rule Java model**

Remove these fields from `GisWarningRule`, `GisWarningRuleBo`, and `GisWarningRuleVo`:

```java
/** 规则对象类型。 */
private String targetType;
/** 规则对象ID。 */
private Long targetId;
/** 设备类型。 */
private String deviceType;
```

Keep `metricCode` and its JavaDoc unchanged.

- [x] **Step 5: Update warning rule mapper and evaluator**

Change `GisWarningRuleMapper` default method to:

```java
/**
 * 查询启用的指标预警规则。
 *
 * @param metricCode 指标编码
 * @return 预警规则列表
 */
default List<GisWarningRuleVo> selectEnabledRules(String metricCode) {
    return selectVoList(Wrappers.lambdaQuery(GisWarningRule.class)
        .eq(GisWarningRule::getEnabled, "0")
        .eq(GisWarningRule::getStatus, "0")
        .eq(GisWarningRule::getMetricCode, metricCode)
        .orderByAsc(GisWarningRule::getRuleId));
}
```

In `GisWarningEvaluateServiceImpl`, remove the `monitorDeviceMapper` field and the `GisMonitorDeviceMapper` / `GisMonitorDeviceVo` imports. In `evaluateMonitorData`, replace:

```java
GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(history.getDeviceId());
String deviceType = device == null ? null : device.getDeviceType();
List<GisWarningRuleVo> rules = ruleMapper.selectEnabledRules(deviceType, history.getDeviceId(), history.getMetricCode());
```

with:

```java
List<GisWarningRuleVo> rules = ruleMapper.selectEnabledRules(history.getMetricCode());
```

Update `GisWarningServiceImplTest.TestConfig.warningEvaluateService(...)` so it constructs:

```java
return new GisWarningEvaluateServiceImpl(ruleMapper, recordMapper, notificationLogMapper);
```

- [x] **Step 6: Update warning rule service query wrapper**

In `GisWarningRuleServiceImpl.buildQueryWrapper`, remove:

```java
.eq(StringUtils.isNotBlank(query.getDeviceType()), GisWarningRule::getDeviceType, query.getDeviceType())
```

Keep rule name, rule code, metric code, warning level and status filters.

- [x] **Step 7: Update SQL**

In `script/sql/gis.sql`, change `gis_warning_rule` table by deleting:

```sql
    target_type      varchar(32)  null comment '规则对象类型',
    target_id        bigint       null comment '规则对象ID',
    device_type      varchar(32)  null comment '设备类型',
```

Change:

```sql
    key idx_gis_warning_rule_metric (device_type, metric_code),
```

to:

```sql
    key idx_gis_warning_rule_metric (metric_code),
```

Create `script/sql/update/2026-07-22-gis-warning-rule-metric-only.sql`:

```sql
-- GIS预警规则按指标编码匹配调整

alter table gis_warning_rule drop index idx_gis_warning_rule_metric;

alter table gis_warning_rule
    drop column target_type,
    drop column target_id,
    drop column device_type;

alter table gis_warning_rule
    add key idx_gis_warning_rule_metric (metric_code);
```

- [x] **Step 8: Run backend tests and verify pass**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for targeted warning and SQL tests.

- [x] **Step 9: Commit backend rule model changes**

```bash
git add script/sql/gis.sql script/sql/update/2026-07-22-gis-warning-rule-metric-only.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisWarningRuleMapper.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java
git commit -m "update(gis): 收口预警规则指标匹配"
```

---

### Task 2: 监测写入补齐设备绑定归属

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java`

**Interfaces:**
- Consumes: `GisDeviceBindMapper.selectEnabledByDeviceId(Long deviceId): List<GisDeviceBindVo>`.
- Produces: `GisMonitorDataHistory.enterpriseId/targetType/targetId` and `GisMonitorDataLatest.enterpriseId/targetType/targetId` are populated before warning evaluation.

- [x] **Step 1: Write failing write-service attribution test**

In `GisMonitorDataWriteServiceImplTest`, add a test:

```java
@Test
void writeFillsTargetAndEnterpriseFromEnabledDeviceBind() {
    GisMonitorDataWriteBo bo = writeBo("FLOW", "15");
    GisMonitorDeviceVo device = enabledDevice();
    GisDeviceMetricConfigVo metric = metric("FLOW", 0D, 10D);
    GisDeviceBindVo bind = new GisDeviceBindVo();
    bind.setTargetType("OUTFALL");
    bind.setTargetId(1001L);
    GisOutfallVo outfall = new GisOutfallVo();
    outfall.setOutfallId(1001L);
    outfall.setEnterpriseId(2001L);

    when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
    when(metricConfigMapper.selectEnabledByDeviceTypeAndMetricCode("FLOW", "FLOW")).thenReturn(metric);
    when(deviceBindMapper.selectEnabledByDeviceId(10L)).thenReturn(List.of(bind));
    when(outfallMapper.selectVoById(1001L)).thenReturn(outfall);
    when(rawDataMapper.insert(any())).thenAnswer(invocation -> {
        GisDeviceRawData raw = invocation.getArgument(0);
        raw.setRawDataId(3001L);
        return 1;
    });
    when(historyMapper.insert(any())).thenAnswer(invocation -> {
        GisMonitorDataHistory history = invocation.getArgument(0);
        history.setHistoryId(4001L);
        return 1;
    });

    service.write(bo);

    verify(historyMapper).insert(org.mockito.ArgumentMatchers.<GisMonitorDataHistory>argThat(history ->
        "OUTFALL".equals(history.getTargetType())
            && Long.valueOf(1001L).equals(history.getTargetId())
            && Long.valueOf(2001L).equals(history.getEnterpriseId())
    ));
    verify(warningEvaluateService).evaluateMonitorData(org.mockito.ArgumentMatchers.<GisMonitorDataHistoryVo>argThat(history ->
        "OUTFALL".equals(history.getTargetType())
            && Long.valueOf(1001L).equals(history.getTargetId())
            && Long.valueOf(2001L).equals(history.getEnterpriseId())
    ));
}
```

Add these imports to `GisMonitorDataWriteServiceImplTest`:

```java
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;

import java.util.List;
```

Add fields:

```java
@Autowired
private GisDeviceBindMapper deviceBindMapper;

@Autowired
private GisEnterpriseMapper enterpriseMapper;

@Autowired
private GisOutfallMapper outfallMapper;

@Autowired
private GisEmergencyPoolMapper emergencyPoolMapper;
```

Update `resetMock()`:

```java
reset(rawDataMapper, historyMapper, latestMapper, monitorDeviceMapper, metricConfigMapper,
    warningEvaluateService, deviceBindMapper, enterpriseMapper, outfallMapper, emergencyPoolMapper);
```

Add beans in `TestConfig`:

```java
@Bean
GisDeviceBindMapper deviceBindMapper() {
    return mock(GisDeviceBindMapper.class);
}

@Bean
GisEnterpriseMapper enterpriseMapper() {
    return mock(GisEnterpriseMapper.class);
}

@Bean
GisOutfallMapper outfallMapper() {
    return mock(GisOutfallMapper.class);
}

@Bean
GisEmergencyPoolMapper emergencyPoolMapper() {
    return mock(GisEmergencyPoolMapper.class);
}
```

Then construct the service with the new dependencies:

```java
return new GisMonitorDataWriteServiceImpl(
    rawDataMapper,
    historyMapper,
    latestMapper,
    monitorDeviceMapper,
    metricConfigMapper,
    warningEvaluateService,
    deviceBindMapper,
    enterpriseMapper,
    outfallMapper,
    emergencyPoolMapper
);
```

- [x] **Step 2: Run write-service test and confirm failure**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisMonitorDataWriteServiceImpl` does not inject `GisDeviceBindMapper` and does not populate target fields.

- [x] **Step 3: Implement attribution helper**

In `GisMonitorDataWriteServiceImpl`, inject:

```java
private final GisDeviceBindMapper deviceBindMapper;
private final GisEnterpriseMapper enterpriseMapper;
private final GisOutfallMapper outfallMapper;
private final GisEmergencyPoolMapper emergencyPoolMapper;
```

Add a private record:

```java
private record MonitorTarget(String targetType, Long targetId, Long enterpriseId) {
}
```

Add helper:

```java
private MonitorTarget resolveMonitorTarget(Long deviceId) {
    List<GisDeviceBindVo> binds = deviceBindMapper.selectEnabledByDeviceId(deviceId);
    if (binds.isEmpty()) {
        return new MonitorTarget(null, null, null);
    }
    GisDeviceBindVo bind = binds.get(0);
    Long enterpriseId = resolveEnterpriseId(bind.getTargetType(), bind.getTargetId());
    return new MonitorTarget(bind.getTargetType(), bind.getTargetId(), enterpriseId);
}

private Long resolveEnterpriseId(String targetType, Long targetId) {
    if (targetType == null || targetId == null) {
        return null;
    }
    return switch (targetType) {
        case "ENTERPRISE" -> targetId;
        case "OUTFALL" -> {
            GisOutfallVo outfall = outfallMapper.selectVoById(targetId);
            yield outfall == null ? null : outfall.getEnterpriseId();
        }
        case "EMERGENCY_POOL" -> {
            GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(targetId);
            yield pool == null ? null : pool.getEnterpriseId();
        }
        default -> null;
    };
}
```

Import `List`, `GisDeviceBindVo`, `GisOutfallVo`, `GisEmergencyPoolVo`, and the mapper types.

- [x] **Step 4: Apply attribution in history construction**

In `write(...)`, resolve target after device and metric:

```java
MonitorTarget target = resolveMonitorTarget(device.getDeviceId());
GisMonitorDataHistory history = buildHistory(bo, device, metric, raw.getRawDataId(), collectTime, target);
```

Change `buildHistory(...)` signature to include `MonitorTarget target`, then set:

```java
history.setEnterpriseId(target.enterpriseId());
history.setTargetType(target.targetType());
history.setTargetId(target.targetId());
```

Keep `buildLatest(history)` unchanged because it already copies these fields from history.

- [x] **Step 5: Write failing HTTP upload to write-service test**

In `GisHttpDeviceUploadServiceImplTest`, add a focused test that proves the HTTP adapter passes the real device ID, metric config ID, raw data ID and metric value into `IGisMonitorDataWriteService`. The warning creation and target attribution are covered by `GisMonitorDataWriteServiceImplTest` and `GisWarningServiceImplTest`.

```java
@Test
void handleUploadPassesMetricWriteToUnifiedServiceForWarningEvaluation() {
    GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
    GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
    IGisMonitorDataWriteService monitorDataWriteService = mock(IGisMonitorDataWriteService.class);
    GisHttpDeviceAccessConfigResolver accessConfigResolver = accessConfigResolver();
    GisGenericHttpJsonUploadAdapter adapter = new GisGenericHttpJsonUploadAdapter(
        monitorDeviceMapper,
        metricConfigMapper,
        rawDataMapper,
        monitorDataWriteService,
        accessConfigResolver
    );
    GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(
        List.of(adapter),
        rawDataMapper,
        accessConfigResolver
    );
    doAnswer(invocation -> {
        GisDeviceRawData raw = invocation.getArgument(0);
        raw.setRawDataId(9001L);
        return 1;
    }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
    when(monitorDeviceMapper.selectByDeviceCode("GIS-SIM-A-001"))
        .thenReturn(device(10L, "GIS-SIM-A-001", "A品牌", "A-100"));
    GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "Q", "m3/h", "A品牌");
    metric.setMetricConfigId(6001L);
    when(metricConfigMapper.selectEnabledByDeviceScope(
        ArgumentMatchers.any(GisMonitorDeviceVo.class),
        ArgumentMatchers.eq(300L)
    )).thenReturn(List.of(metric));
    when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

    Map<String, Object> ack = service.handleUpload("""
        {"ST":"GIS-SIM-A-001","TT":"2026-07-22 10:00:00","Q":15,"SERIAL":2201}
        """);

    assertThat(ack).containsEntry("ST", "GIS-SIM-A-001").containsEntry("MARK", 1).containsEntry("SERIAL", 2201);
    verify(monitorDataWriteService).write(ArgumentMatchers.<GisMonitorDataWriteBo>argThat(bo ->
        Long.valueOf(10L).equals(bo.getDeviceId())
            && Long.valueOf(6001L).equals(bo.getMetricConfigId())
            && Long.valueOf(9001L).equals(bo.getRawDataId())
            && "FLOW".equals(bo.getMetricCode())
            && "15".equals(bo.getMetricValue())
            && LocalDateTime.of(2026, 7, 22, 10, 0).equals(bo.getCollectTime())
    ));
}
```

- [x] **Step 6: Run attribution tests and verify pass**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest,GisHttpDeviceUploadServiceImplTest,GisWarningServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for write-service, HTTP upload and warning service tests.

- [x] **Step 7: Commit write attribution changes**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java
git commit -m "update(gis): 补齐监测预警业务归属"
```

---

### Task 3: 前端预警规则指标选择器

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/relation-resources.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/__tests__/relation-resources.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/warning-rule/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts`

**Interfaces:**
- Consumes: `deviceMetricConfigList(params): Promise<PageResult<GisDeviceMetricConfigVO>>`.
- Produces: `GisRelationTarget` includes `'deviceMetricConfig'`; warning rule form field `metricCode` uses `GisRelationSelector` with `valueField: 'metricCode'`.

- [x] **Step 1: Write failing relation resource test**

In `relation-resources.test.ts`, add:

```ts
it('registers device metric config relation resource for metric code selection', () => {
  const resource = getGisRelationResource('deviceMetricConfig');

  expect(resource.idField).toBe('metricConfigId');
  expect(resource.codeField).toBe('metricCode');
  expect(resource.nameField).toBe('metricName');
  expect(resource.extraField).toBe('unit');
  expect(resource.title).toBe('选择指标配置');
  expect(resource.queryBuilder({ code: 'FLOW', name: '流量' }, { pageNum: 1, pageSize: 10 })).toMatchObject({
    pageNum: 1,
    pageSize: 10,
    metricCode: 'FLOW',
    metricName: '流量',
    status: '0',
  });
});
```

- [x] **Step 2: Write failing warning-rule schema test**

Create `warning-rule-schema.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const viewPath = resolve(__dirname, '../index.vue');
const modelPath = resolve(
  __dirname,
  '../../../../api/gis/warning-rule/model.d.ts',
);

describe('warning rule schema', () => {
  it('uses metric config selector and removes object/device scope fields', () => {
    const source = readFileSync(viewPath, 'utf8');
    const formBlock = source.slice(
      source.indexOf('const formSchema'),
      source.indexOf('const config'),
    );
    const queryBlock = source.slice(
      source.indexOf('const querySchema'),
      source.indexOf('const formSchema'),
    );

    expect(formBlock).toContain("component: 'GisRelationSelector'");
    expect(formBlock).toContain("fieldName: 'metricCode'");
    expect(formBlock).toContain("target: 'deviceMetricConfig'");
    expect(formBlock).toContain("valueField: 'metricCode'");
    expect(formBlock).not.toContain("fieldName: 'targetType'");
    expect(formBlock).not.toContain("fieldName: 'targetId'");
    expect(formBlock).not.toContain("fieldName: 'deviceType'");
    expect(queryBlock).not.toContain("fieldName: 'deviceType'");
    expect(source).not.toContain("title: '设备类型'");
    expect(source).not.toContain("label: '对象类型'");
    expect(source).not.toContain("label: '对象ID'");
  });

  it('removes object and device scope from warning rule model', () => {
    const source = readFileSync(modelPath, 'utf8');

    expect(source).not.toContain('targetType');
    expect(source).not.toContain('targetId');
    expect(source).not.toContain('deviceType');
    expect(source).toContain('metricCode?: string');
  });
});
```

- [x] **Step 3: Run frontend tests and confirm failure**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/relation-resources.test.ts src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts
```

Expected: FAIL because `deviceMetricConfig` resource and warning rule schema changes do not exist.

- [x] **Step 4: Add deviceMetricConfig relation target**

In `relation-resources.ts`, import:

```ts
import type { GisDeviceMetricConfigQuery } from '@/api/gis/device-metric-config/model';
import {
  deviceMetricConfigInfo,
  deviceMetricConfigList,
} from '@/api/gis/device-metric-config';
```

Add `'deviceMetricConfig'` to `GisRelationTarget`.

Add `GisDeviceMetricConfigQuery` to the `queryBuilder` union.

Add resource:

```ts
deviceMetricConfig: {
  codeField: 'metricCode',
  codeLabel: '指标编码',
  detail: deviceMetricConfigInfo as (id: ID) => Promise<GisRelationRow>,
  idField: 'metricConfigId',
  list: deviceMetricConfigList as (
    params: Record<string, any>,
  ) => Promise<PageResult<GisRelationRow>>,
  nameField: 'metricName',
  nameLabel: '指标名称',
  queryBuilder: (search, page) => ({
    pageNum: page.pageNum,
    pageSize: page.pageSize,
    metricCode: cleanSearchText(search.code),
    metricName: cleanSearchText(search.name),
    status: '0',
  }),
  extraField: 'unit',
  extraLabel: '单位',
  target: 'deviceMetricConfig',
  title: '选择指标配置',
},
```

- [x] **Step 5: Update warning rule model**

In `src/api/gis/warning-rule/model.d.ts`, remove:

```ts
targetType?: string;
targetId?: number | string;
deviceType?: string;
```

- [x] **Step 6: Update warning rule page**

In `warning-rule/index.vue`:

Remove imports:

```ts
gisDeviceBindTargetTypeOptions,
gisDeviceTypeOptions,
```

Add:

```ts
const metricCodeSelectorProps = {
  target: 'deviceMetricConfig',
  valueField: 'metricCode',
};
```

Change query schema metric code field to the same selector:

```ts
{ component: 'GisRelationSelector', componentProps: metricCodeSelectorProps, fieldName: 'metricCode', label: '指标编码' },
```

Change form schema metric field to:

```ts
{ component: 'GisRelationSelector', componentProps: metricCodeSelectorProps, fieldName: 'metricCode', label: '指标编码', rules: 'selectRequired' },
```

Remove form fields:

```ts
{ component: 'Select', componentProps: { getPopupContainer, options: gisDeviceBindTargetTypeOptions }, fieldName: 'targetType', label: '对象类型' },
{ component: 'InputNumber', fieldName: 'targetId', label: '对象ID' },
{ component: 'Select', componentProps: { getPopupContainer, options: gisDeviceTypeOptions }, fieldName: 'deviceType', label: '设备类型' },
```

Remove columns and detail fields for `targetType`、`targetId`、`deviceType`.

- [x] **Step 7: Run frontend tests and verify pass**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/relation-resources.test.ts src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
```

Expected: PASS for relation resources, warning rule schema and phase3 contract tests.

- [x] **Step 8: Run frontend type filter**

Run:

```bash
pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0 2>&1 | rg "src/(views/gisControl/warning-rule|views/gisControl/_shared|api/gis/warning-rule|api/gis/device-metric-config)"
```

Expected: no output. If full typecheck fails elsewhere, record it as existing non-GIS baseline and keep the filtered output empty.

- [x] **Step 9: Commit frontend warning rule changes**

```bash
git add src/views/gisControl/_shared/relation-resources.ts src/views/gisControl/_shared/__tests__/relation-resources.test.ts src/views/gisControl/warning-rule/index.vue src/api/gis/warning-rule/model.d.ts src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts
git commit -m "update(gis): 调整预警规则指标选择"
```

---

### Task 4: 验证、复盘和台账收口

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Task 1-3 commits and verification output.
- Produces: GIS-CHANGE-0099 状态收口，三期台账记录实现提交和验证命令，复盘记录可供下一次会话继续。

- [x] **Step 1: Run combined backend verification**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest,GisHttpDeviceUploadServiceImplTest,GisPhase3SqlPolicyTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. Record number of tests run.

- [x] **Step 2: Run backend compile and static checks**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
rg -n "targetType|targetId|deviceType" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisWarningRule.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisWarningRuleBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisWarningRuleVo.java /dev/null
```

Expected: compile PASS, `git diff --check` no output, final `rg` no output.

- [x] **Step 3: Run combined frontend verification**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/relation-resources.test.ts src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0 2>&1 | rg "src/(views/gisControl/warning-rule|views/gisControl/_shared|api/gis/warning-rule|api/gis/device-metric-config)"
git diff --check
```

Expected: Vitest PASS, typecheck filtered output empty, `git diff --check` no output.

- [x] **Step 4: Update GIS design change record**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, change `GIS-CHANGE-0099` result and status:

```md
| GIS-CHANGE-0099 | 2026-07-22 | 用户 | 三期/预警规则 | 规则口径调整 | 用户确认预警规则只按标准指标编码匹配，不再按对象类型、对象 ID 或设备类型配置规则；指标编码在前端通过设备指标配置弹窗选择 | `gis_warning_rule`、预警规则评估、监测数据写入归属补齐、预警规则前端页面、设备指标配置选择器资源、全量 SQL 和三期增量 SQL | 已完成规则模型、SQL、评估链路、写入归属补齐和前端指标配置选择器调整；真实 HTTP 上报命中阈值后可生成带设备绑定对象和企业归属的预警记录；后端与前端目标测试通过 | ✅ 已处理 |
```

- [x] **Step 5: Update phase3 ledger**

In `docs/superpowers/gis-phase3/README.md`, update the `预警增强` task row:

```md
| 预警增强 | 规则按指标编码匹配 | 预警规则不再配置对象类型、对象 ID 和设备类型，指标编码通过设备指标配置弹窗选择；真实上报触发预警时仍补齐业务对象归属 | [设计](../specs/2026-07-22-gis-warning-rule-metric-only-design.md) / [计划](../plans/2026-07-22-gis-warning-rule-metric-only.md) / [GIS-CHANGE-0099](../GIS-DESIGN-CHANGES.md) | 后端本轮提交；前端仓库本轮提交 | 后端目标测试、前端聚焦测试、类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
```

Also append one validation row under `验收记录` with the actual commands and results from Steps 1-3.

- [x] **Step 6: Append pitfall record**

Append to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-07-22 预警规则指标匹配与业务归属

**现象**
预警规则原模型同时包含对象类型、对象 ID、设备类型和指标编码。真实设备上报已通过 `sourceField -> metricCode` 标准化，但规则配置仍暴露多余作用域，容易造成规则命中和展示归属口径混淆。

**根因**
三期底座首轮为未来扩展预留了规则对象范围字段，但真实设备联调后确认当前业务只需要按标准指标编码触发规则；企业、排口等对象维度应来自设备绑定关系，而不是规则配置。

**解决方案**
预警规则下线对象类型、对象 ID 和设备类型，只按启用状态、规则状态和指标编码查询规则；统一监测写入服务按设备启用绑定补齐历史数据、最新数据和预警记录的业务对象归属；前端预警规则指标编码改为设备指标配置弹窗选择。

**相关文件**
`GisWarningRuleMapper`、`GisWarningEvaluateServiceImpl`、`GisMonitorDataWriteServiceImpl`、`script/sql/gis.sql`、`warning-rule/index.vue`、`relation-resources.ts`
```

- [x] **Step 7: Update GIS skill progress**

In `.codex/skills/gis/SKILL.md`, append one current progress bullet:

```md
- 2026-07-22：GIS 三期预警规则收口为只按标准指标编码匹配；规则模型下线对象类型、对象 ID 和设备类型，前端指标编码通过设备指标配置弹窗选择，真实上报触发预警时由设备启用绑定补齐业务对象和企业归属。
```

Append one known issue bullet:

```md
- 预警规则只按标准 `metricCode` 匹配；后续如需按设备品牌、型号、具体设备或业务对象配置差异化阈值，需要重新设计规则作用域，不能把已下线的 `targetType/targetId/deviceType` 临时加回规则表。
```

- [x] **Step 8: Commit docs and review diff**

Run:

```bash
git diff --check
git status --short
```

Then commit backend docs:

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md docs/superpowers/plans/2026-07-22-gis-warning-rule-metric-only.md
git commit -m "docs(gis): 收口预警规则指标匹配台账"
```

If frontend docs are not modified in `nanda-gis-web`, no frontend docs commit is needed.

---

## Final Verification Checklist

- [x] 后端规则模型不再包含 `targetType/targetId/deviceType`。
- [x] `GisWarningRuleMapper.selectEnabledRules` 只按 `metricCode` 查询。
- [x] 真实 HTTP 上报超阈值能生成预警记录。
- [x] 预警记录保留设备、指标、业务对象和企业归属。
- [x] 前端预警规则页面不再展示对象类型、对象 ID 和设备类型。
- [x] 前端指标编码通过设备指标配置弹窗选择，提交值为 `metricCode`。
- [x] 后端目标测试通过。
- [x] 前端聚焦 Vitest 通过。
- [x] 前端触达路径 typecheck 过滤无诊断。
- [x] 前后端 `git diff --check` 通过。

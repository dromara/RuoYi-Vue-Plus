# GIS Attachment Biz Resolver Dual ID Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让 `GisAttachmentBizResolver.resolve` 对九类带业务编码的 GIS 对象同时支持业务编码和主键，并保持编码优先及现有权限语义。

**Architecture:** 保持解析器公开签名、附件表结构和调用方不变。每个带编码的业务分支先执行原有编码查询，未命中时仅在 `bizId` 可解析为 `Long` 的情况下调用现有 `queryById`；用一个私有泛型辅助方法统一该流程，运维记录继续保持仅按主键解析。

**Tech Stack:** Java 25、Spring Boot、JUnit 5、Mockito、AssertJ、Maven

## Global Constraints

- 编码优先，纯数字业务编码命中后不得继续按主键查询。
- `GisAttachmentBizContext.bizId` 保留调用方传入的原始文本。
- 不修改 `resolve(String bizType, String bizId)` 签名、数据库结构、Controller 或前端接口。
- 对象不存在和无权访问统一抛出 `ServiceException("业务对象不存在或无权访问")`。
- `OPERATION_RECORD` 继续仅支持主键，非数字值继续抛出 `ServiceException("业务标识不正确")`。
- 主键解析必须复用各业务 Service 的 `queryById`，不得绕过现有数据权限和标注可见范围校验。

---

## File Structure

- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java` — 覆盖九类业务的主键兜底、数字编码优先和失败语义。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java` — 实现编码优先、主键兜底的统一解析流程。

### Task 1: 支持业务编码和主键双模式解析

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java`

**Interfaces:**
- Consumes: `IGisEnterpriseService` 等九个业务 Service 的 `queryList(Bo)` 与 `queryById(Long)`；现有 `resolve(String, String)`。
- Produces: 行为增强后的 `GisAttachmentBizResolver.resolve(String bizType, String bizId): GisAttachmentBizContext`，公开签名不变。

- [ ] **Step 1: 为主键兜底写失败测试**

在 `GisAttachmentBizResolverTest` 中补齐九类 VO import，并新增一个行为矩阵测试。每个编码查询返回空列表，对应主键查询返回对象；断言最终上下文名称来自主键对象：

```java
@Test
void resolveCodeBasedBusinessesByPrimaryKeyWhenCodeDoesNotExist() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseName("主键企业");
    when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
    when(enterpriseService.queryById(1001L)).thenReturn(enterprise);

    GisOutfallVo outfall = new GisOutfallVo();
    outfall.setOutfallName("主键排口");
    when(outfallService.queryList(any(GisOutfallBo.class))).thenReturn(List.of());
    when(outfallService.queryById(1002L)).thenReturn(outfall);

    GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
    pool.setPoolName("主键应急池");
    when(emergencyPoolService.queryList(any(GisEmergencyPoolBo.class))).thenReturn(List.of());
    when(emergencyPoolService.queryById(1003L)).thenReturn(pool);

    GisRiverVo river = new GisRiverVo();
    river.setRiverName("主键河道");
    when(riverService.queryList(any(GisRiverBo.class))).thenReturn(List.of());
    when(riverService.queryById(1004L)).thenReturn(river);

    GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
    facility.setFacilityName("主键水利设施");
    when(hydraulicFacilityService.queryList(any(GisHydraulicFacilityBo.class))).thenReturn(List.of());
    when(hydraulicFacilityService.queryById(1005L)).thenReturn(facility);

    GisPipelineVo pipeline = new GisPipelineVo();
    pipeline.setPipelineName("主键管网");
    when(pipelineService.queryList(any(GisPipelineBo.class))).thenReturn(List.of());
    when(pipelineService.queryById(1006L)).thenReturn(pipeline);

    GisPipelineNodeVo node = new GisPipelineNodeVo();
    node.setPipelineNodeName("主键节点");
    when(pipelineNodeService.queryList(any(GisPipelineNodeBo.class))).thenReturn(List.of());
    when(pipelineNodeService.queryById(1007L)).thenReturn(node);

    GisMonitorDeviceVo device = new GisMonitorDeviceVo();
    device.setDeviceName("主键设备");
    when(monitorDeviceService.queryList(any(GisMonitorDeviceBo.class))).thenReturn(List.of());
    when(monitorDeviceService.queryById(1008L)).thenReturn(device);

    GisMarkerVo marker = new GisMarkerVo();
    marker.setMarkerName("主键标注");
    marker.setLongitude(120.11);
    marker.setLatitude(30.22);
    when(markerService.queryList(any(GisMarkerBo.class))).thenReturn(List.of());
    when(markerService.queryById(1009L)).thenReturn(marker);

    assertThat(resolver.resolve("ENTERPRISE", "1001").bizName()).isEqualTo("主键企业");
    assertThat(resolver.resolve("OUTFALL", "1002").bizName()).isEqualTo("主键排口");
    assertThat(resolver.resolve("EMERGENCY_POOL", "1003").bizName()).isEqualTo("主键应急池");
    assertThat(resolver.resolve("RIVER", "1004").bizName()).isEqualTo("主键河道");
    assertThat(resolver.resolve("HYDRAULIC_FACILITY", "1005").bizName()).isEqualTo("主键水利设施");
    assertThat(resolver.resolve("PIPELINE", "1006").bizName()).isEqualTo("主键管网");
    assertThat(resolver.resolve("PIPELINE_NODE", "1007").bizName()).isEqualTo("主键节点");
    assertThat(resolver.resolve("MONITOR_DEVICE", "1008").bizName()).isEqualTo("主键设备");
    GisAttachmentBizContext markerContext = resolver.resolve("MARKER", "1009");
    assertThat(markerContext.bizId()).isEqualTo("1009");
    assertThat(markerContext.bizName()).isEqualTo("主键标注");
    assertThat(markerContext.longitude()).isEqualTo(120.11);
    assertThat(markerContext.latitude()).isEqualTo(30.22);
}
```

- [ ] **Step 2: 运行测试并确认按主键解析失败**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis \
  -Dmaven.test.skip=false \
  -Dtest=GisAttachmentBizResolverTest \
  -Dgroups=dev \
  test
```

Expected: FAIL；`resolveCodeBasedBusinessesByPrimaryKeyWhenCodeDoesNotExist` 抛出“业务对象不存在或无权访问”，证明当前实现没有主键兜底。

- [ ] **Step 3: 实现统一的编码优先、主键兜底逻辑**

在 `GisAttachmentBizResolver` 增加 import：

```java
import java.util.function.Function;
import java.util.function.Supplier;
```

将九个带编码的解析方法从 `firstAccessible(service.queryList(bo))` 改为如下模式；每个方法使用其对应 Service：

```java
GisEnterpriseVo vo = resolveByCodeOrId(
    bizId,
    () -> enterpriseService.queryList(bo),
    enterpriseService::queryById
);
```

对应关系必须完整：

```java
GisOutfallVo vo = resolveByCodeOrId(bizId, () -> outfallService.queryList(bo), outfallService::queryById);
GisEmergencyPoolVo vo = resolveByCodeOrId(bizId, () -> emergencyPoolService.queryList(bo), emergencyPoolService::queryById);
GisRiverVo vo = resolveByCodeOrId(bizId, () -> riverService.queryList(bo), riverService::queryById);
GisHydraulicFacilityVo vo = resolveByCodeOrId(bizId, () -> hydraulicFacilityService.queryList(bo), hydraulicFacilityService::queryById);
GisPipelineVo vo = resolveByCodeOrId(bizId, () -> pipelineService.queryList(bo), pipelineService::queryById);
GisPipelineNodeVo vo = resolveByCodeOrId(bizId, () -> pipelineNodeService.queryList(bo), pipelineNodeService::queryById);
GisMonitorDeviceVo vo = resolveByCodeOrId(bizId, () -> monitorDeviceService.queryList(bo), monitorDeviceService::queryById);
GisMarkerVo vo = resolveByCodeOrId(bizId, () -> markerService.queryList(bo), markerService::queryById);
```

用以下两个私有方法替代只会抛异常的 `firstAccessible`：

```java
private <T> T resolveByCodeOrId(String bizId, Supplier<List<T>> codeQuery, Function<Long, T> idQuery) {
    List<T> records = codeQuery.get();
    if (records != null && !records.isEmpty()) {
        return records.getFirst();
    }
    Long primaryKey = tryParseLongBizId(bizId);
    if (primaryKey != null) {
        T record = idQuery.apply(primaryKey);
        if (record != null) {
            return record;
        }
    }
    throw new ServiceException("业务对象不存在或无权访问");
}

private Long tryParseLongBizId(String bizId) {
    try {
        return Long.valueOf(bizId);
    } catch (NumberFormatException e) {
        return null;
    }
}
```

保留 `parseLongBizId` 给 `OPERATION_RECORD` 使用，避免改变其非数字异常语义。

- [ ] **Step 4: 运行测试并确认九类主键解析通过**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis \
  -Dmaven.test.skip=false \
  -Dtest=GisAttachmentBizResolverTest \
  -Dgroups=dev \
  test
```

Expected: PASS，原有编码、标注可见范围、运维记录测试以及新增九类主键测试全部通过。

- [ ] **Step 5: 为数字编码优先和失败边界写测试**

新增 Mockito 静态 import：

```java
import static org.mockito.Mockito.never;
```

新增测试，证明纯数字编码命中时不触发主键查询：

```java
@Test
void resolvePrefersNumericBusinessCodeOverPrimaryKey() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseCode("1001");
    enterprise.setEnterpriseName("数字编码企业");
    when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of(enterprise));

    GisAttachmentBizContext result = resolver.resolve("ENTERPRISE", "1001");

    assertThat(result.bizId()).isEqualTo("1001");
    assertThat(result.bizName()).isEqualTo("数字编码企业");
    verify(enterpriseService, never()).queryById(any());
}
```

扩展现有拒绝测试，覆盖非数字编码不触发主键查询，以及数字值双重未命中：

```java
when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "ENT-404"))
    .isInstanceOf(ServiceException.class)
    .hasMessage("业务对象不存在或无权访问");
verify(enterpriseService, never()).queryById(any());

when(enterpriseService.queryById(404L)).thenReturn(null);
assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "404"))
    .isInstanceOf(ServiceException.class)
    .hasMessage("业务对象不存在或无权访问");
verify(enterpriseService).queryById(404L);
```

- [ ] **Step 6: 运行边界测试并确认通过**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis \
  -Dmaven.test.skip=false \
  -Dtest=GisAttachmentBizResolverTest \
  -Dgroups=dev \
  test
```

Expected: PASS；删除编码优先分支、错误地对非数字值调用主键查询或遗漏空结果异常时，至少一个测试会失败。

- [ ] **Step 7: 运行附件回归测试与 GIS 模块编译**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis \
  -Dmaven.test.skip=false \
  -Dtest=GisAttachmentPolicyTest,GisAttachmentBizResolverTest,GisAttachmentServiceImplTest \
  -Dgroups=dev \
  test
```

Expected: PASS，三个附件相关测试类无失败。

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: BUILD SUCCESS。

Run:

```bash
git diff --check
```

Expected: 无输出，退出码为 0。

- [ ] **Step 8: 提交实现**

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java \
  docs/superpowers/plans/2026-08-06-gis-attachment-biz-resolver-dual-id.md
git commit -m "feat(gis): 支持附件业务主键和编码解析"
```

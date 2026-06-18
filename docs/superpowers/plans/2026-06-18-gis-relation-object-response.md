# GIS Relation Object Response Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make GIS list, page, and detail responses keep existing relation ID fields while also returning the actual related business VO objects.

**Architecture:** Add display-only relation object fields to existing GIS VO classes. Add a GIS response assembler that batch-loads related VO objects through existing `BaseMapperPlus#selectVoByIds(Collection)` mapper APIs, then wire the assembler into the relevant services before responses are returned.

**Tech Stack:** Java 25, Spring Boot, MyBatis-Plus, RuoYi `BaseMapperPlus`, JUnit 5, Mockito, AssertJ.

## Global Constraints

- GIS business code stays in `ruoyi-modules/ruoyi-gis`.
- Keep existing relation ID fields such as `enterpriseId`, `riverId`, `pipelineId`, `deviceId`, and `targetId`.
- Relation object content must use actual existing VO classes, not a fixed `id/name/code` summary DTO.
- Nested relation objects are not recursively enriched.
- Add JavaDoc to new public classes, methods, and VO fields with `@author Liu Hao` on classes.
- Do not change create, update, import, export, or query BO request contracts.
- `MEASURE_POINT` has no一期业务 VO in this codebase, so device-bind `target` remains `null` for that type.

---

## File Structure

- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`
  Add `enterprise` and `river` display fields.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`
  Add `enterprise` display field.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`
  Add `river` display field.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`
  Add `pipeline` display field.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`
  Add `device` and dynamic `target` display fields.
- Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`
  Batch-enrich related objects for response VOs. Keep it package-local service infrastructure, not a public controller API.
- Modify service impls:
  - `GisOutfallServiceImpl.java`
  - `GisEmergencyPoolServiceImpl.java`
  - `GisHydraulicFacilityServiceImpl.java`
  - `GisPipelineNodeServiceImpl.java`
  - `GisDeviceBindServiceImpl.java`
- Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`
  Reflection policy test for expected VO relation fields.
- Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java`
  Direct assembler tests for batch enrichment, missing relation handling, dynamic target handling, and non-recursion.
- Modify existing service tests:
  - `GisOutfallServiceImplTest.java`
  - `GisEmergencyPoolServiceImplTest.java`
  - `GisHydraulicFacilityServiceImplTest.java`
  - `GisPipelineNodeServiceImplTest.java`
  - `GisDeviceBindServiceImplTest.java`
  Add assembler mock beans and verify service return paths call the assembler.
- Modify docs after implementation:
  - `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - `docs/superpowers/gis-phase1/README.md`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

---

### Task 1: Add VO Relation Object Fields

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`

**Interfaces:**
- Produces: `GisOutfallVo#getEnterprise()`, `GisOutfallVo#getRiver()`, `GisEmergencyPoolVo#getEnterprise()`, `GisHydraulicFacilityVo#getRiver()`, `GisPipelineNodeVo#getPipeline()`, `GisDeviceBindVo#getDevice()`, `GisDeviceBindVo#getTarget()`.
- Consumes: Existing VO classes `GisEnterpriseVo`, `GisRiverVo`, `GisPipelineVo`, and `GisMonitorDeviceVo`.

- [ ] **Step 1: Write the failing VO policy test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`:

```java
package org.dromara.gis;

import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS关联对象响应VO字段策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisRelationObjectVoPolicyTest {

    @Test
    void relationObjectFieldsUseActualVoTypesAndAreNotExcelFields() throws NoSuchFieldException {
        assertRelationField(GisOutfallVo.class, "enterprise", GisEnterpriseVo.class);
        assertRelationField(GisOutfallVo.class, "river", GisRiverVo.class);
        assertRelationField(GisEmergencyPoolVo.class, "enterprise", GisEnterpriseVo.class);
        assertRelationField(GisHydraulicFacilityVo.class, "river", GisRiverVo.class);
        assertRelationField(GisPipelineNodeVo.class, "pipeline", GisPipelineVo.class);
        assertRelationField(GisDeviceBindVo.class, "device", GisMonitorDeviceVo.class);
        assertRelationField(GisDeviceBindVo.class, "target", Object.class);
    }

    private static void assertRelationField(Class<?> voClass, String fieldName, Class<?> expectedType) throws NoSuchFieldException {
        var field = voClass.getDeclaredField(fieldName);
        assertThat(field.getType()).isEqualTo(expectedType);
        assertThat(field.getAnnotation(ExcelProperty.class)).isNull();
    }
}
```

- [ ] **Step 2: Run the policy test and verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because relation object fields do not exist yet.

- [ ] **Step 3: Add relation object fields to VO classes**

Add imports and fields exactly as display-only fields without `@ExcelProperty`.

In `GisOutfallVo.java` import:

```java
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisRiverVo;
```

Then add after `private Long riverId;`:

```java
    /**
     * 所属企业对象。
     */
    private GisEnterpriseVo enterprise;

    /**
     * 接入河道对象。
     */
    private GisRiverVo river;
```

In `GisEmergencyPoolVo.java` add after `private Long enterpriseId;`:

```java
    /**
     * 所属企业对象。
     */
    private GisEnterpriseVo enterprise;
```

In `GisHydraulicFacilityVo.java` add after `private Long riverId;`:

```java
    /**
     * 所属河道对象。
     */
    private GisRiverVo river;
```

In `GisPipelineNodeVo.java` add after `private Long pipelineId;`:

```java
    /**
     * 所属管网对象。
     */
    private GisPipelineVo pipeline;
```

In `GisDeviceBindVo.java` add after `private Long deviceId;`:

```java
    /**
     * 监测设备对象。
     */
    private GisMonitorDeviceVo device;
```

Then add after `private Long targetId;`:

```java
    /**
     * 绑定目标对象，按 targetType 返回对应 GIS 业务 VO。
     */
    private Object target;
```

- [ ] **Step 4: Run the policy test and verify it passes**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, unless the existing abstract test-class compile baseline blocks test compilation. If blocked, capture the compiler error and continue only after confirming the new policy test source itself compiles under `test-compile`.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java
git commit -m "feat: GIS响应VO增加关联对象字段"
```

---

### Task 2: Implement Batch Relation Response Assembler

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`

**Interfaces:**
- Consumes: Relation fields produced by Task 1.
- Consumes: Mapper methods `selectVoByIds(Collection<? extends Serializable> idList)`.
- Produces:
  - `void enrichOutfalls(List<GisOutfallVo> records)`
  - `void enrichEmergencyPools(List<GisEmergencyPoolVo> records)`
  - `void enrichHydraulicFacilities(List<GisHydraulicFacilityVo> records)`
  - `void enrichPipelineNodes(List<GisPipelineNodeVo> records)`
  - `void enrichDeviceBinds(List<GisDeviceBindVo> records)`

- [ ] **Step 1: Write failing assembler tests**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java` with these test cases:

```java
package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS关联对象响应补全组件测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisRelationResponseAssemblerTest {

    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);
    private final GisPipelineMapper pipelineMapper = mock(GisPipelineMapper.class);
    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisOutfallMapper outfallMapper = mock(GisOutfallMapper.class);
    private final GisEmergencyPoolMapper emergencyPoolMapper = mock(GisEmergencyPoolMapper.class);
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper = mock(GisHydraulicFacilityMapper.class);
    private final GisPipelineNodeMapper pipelineNodeMapper = mock(GisPipelineNodeMapper.class);
    private GisRelationResponseAssembler assembler;

    @BeforeEach
    void setUp() {
        reset(enterpriseMapper, riverMapper, pipelineMapper, monitorDeviceMapper, outfallMapper,
            emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper);
        assembler = new GisRelationResponseAssembler(enterpriseMapper, riverMapper, pipelineMapper,
            monitorDeviceMapper, outfallMapper, emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper);
    }

    @Test
    void enrichOutfallsLoadsEnterpriseAndRiverByBatchIds() {
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setEnterpriseId(1L);
        outfall.setRiverId(2L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("企业A");
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(2L);
        river.setRiverName("河道A");
        when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(riverMapper.selectVoByIds(List.of(2L))).thenReturn(List.of(river));

        assembler.enrichOutfalls(List.of(outfall));

        assertThat(outfall.getEnterprise()).isSameAs(enterprise);
        assertThat(outfall.getRiver()).isSameAs(river);
    }

    @Test
    void enrichEmergencyPoolsLeavesEnterpriseNullWhenIdIsEmpty() {
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();

        assembler.enrichEmergencyPools(List.of(pool));

        assertThat(pool.getEnterprise()).isNull();
        verify(enterpriseMapper, never()).selectVoByIds(anyCollection());
    }

    @Test
    void enrichHydraulicFacilitiesLoadsRiver() {
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setRiverId(3L);
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(3L);
        when(riverMapper.selectVoByIds(List.of(3L))).thenReturn(List.of(river));

        assembler.enrichHydraulicFacilities(List.of(facility));

        assertThat(facility.getRiver()).isSameAs(river);
    }

    @Test
    void enrichPipelineNodesLoadsPipeline() {
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setPipelineId(4L);
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(4L);
        when(pipelineMapper.selectVoByIds(List.of(4L))).thenReturn(List.of(pipeline));

        assembler.enrichPipelineNodes(List.of(node));

        assertThat(node.getPipeline()).isSameAs(pipeline);
    }

    @Test
    void enrichDeviceBindsLoadsDeviceAndDynamicOutfallTargetWithoutRecursiveRelations() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setDeviceId(5L);
        bind.setTargetType("OUTFALL");
        bind.setTargetId(6L);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(5L);
        GisOutfallVo target = new GisOutfallVo();
        target.setOutfallId(6L);
        target.setEnterpriseId(1L);
        target.setRiverId(2L);
        when(monitorDeviceMapper.selectVoByIds(List.of(5L))).thenReturn(List.of(device));
        when(outfallMapper.selectVoByIds(List.of(6L))).thenReturn(List.of(target));

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getDevice()).isSameAs(device);
        assertThat(bind.getTarget()).isSameAs(target);
        assertThat(target.getEnterprise()).isNull();
        assertThat(target.getRiver()).isNull();
    }

    @Test
    void enrichDeviceBindsLeavesUnsupportedMeasurePointTargetNull() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType("MEASURE_POINT");
        bind.setTargetId(99L);

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getTarget()).isNull();
    }
}
```

- [ ] **Step 2: Run assembler tests and verify they fail**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisRelationResponseAssembler` does not exist.

- [ ] **Step 3: Implement `GisRelationResponseAssembler`**

Create `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`:

```java
package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS响应关联对象批量补全组件。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Component
public class GisRelationResponseAssembler {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisRiverMapper riverMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;

    /**
     * 补全排口响应中的企业和河道对象。
     *
     * @param records 排口响应列表
     */
    public void enrichOutfalls(List<GisOutfallVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisEnterpriseVo> enterprises = selectEnterpriseMap(records.stream()
            .map(GisOutfallVo::getEnterpriseId)
            .collect(Collectors.toSet()));
        Map<Long, GisRiverVo> rivers = selectRiverMap(records.stream()
            .map(GisOutfallVo::getRiverId)
            .collect(Collectors.toSet()));
        records.forEach(item -> {
            item.setEnterprise(enterprises.get(item.getEnterpriseId()));
            item.setRiver(rivers.get(item.getRiverId()));
        });
    }

    /**
     * 补全应急池响应中的企业对象。
     *
     * @param records 应急池响应列表
     */
    public void enrichEmergencyPools(List<GisEmergencyPoolVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisEnterpriseVo> enterprises = selectEnterpriseMap(records.stream()
            .map(GisEmergencyPoolVo::getEnterpriseId)
            .collect(Collectors.toSet()));
        records.forEach(item -> item.setEnterprise(enterprises.get(item.getEnterpriseId())));
    }

    /**
     * 补全水利设施响应中的河道对象。
     *
     * @param records 水利设施响应列表
     */
    public void enrichHydraulicFacilities(List<GisHydraulicFacilityVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisRiverVo> rivers = selectRiverMap(records.stream()
            .map(GisHydraulicFacilityVo::getRiverId)
            .collect(Collectors.toSet()));
        records.forEach(item -> item.setRiver(rivers.get(item.getRiverId())));
    }

    /**
     * 补全排水节点响应中的管网对象。
     *
     * @param records 排水节点响应列表
     */
    public void enrichPipelineNodes(List<GisPipelineNodeVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisPipelineVo> pipelines = selectPipelineMap(records.stream()
            .map(GisPipelineNodeVo::getPipelineId)
            .collect(Collectors.toSet()));
        records.forEach(item -> item.setPipeline(pipelines.get(item.getPipelineId())));
    }

    /**
     * 补全设备绑定响应中的设备对象和动态目标对象。
     *
     * @param records 设备绑定响应列表
     */
    public void enrichDeviceBinds(List<GisDeviceBindVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceVo> devices = selectMonitorDeviceMap(records.stream()
            .map(GisDeviceBindVo::getDeviceId)
            .collect(Collectors.toSet()));
        records.forEach(item -> item.setDevice(devices.get(item.getDeviceId())));
        enrichDeviceBindTargets(records);
    }

    private void enrichDeviceBindTargets(List<GisDeviceBindVo> records) {
        setTargets(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode(), selectEnterpriseMap(targetIds(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.RIVER.getCode(), selectRiverMap(targetIds(records, GisDeviceBindTargetTypeEnum.RIVER.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode(), selectPipelineMap(targetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode(), selectOutfallMap(targetIds(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode(), selectEmergencyPoolMap(targetIds(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode(), selectHydraulicFacilityMap(targetIds(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode(), selectPipelineNodeMap(targetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode())));
    }

    private Set<Long> targetIds(List<GisDeviceBindVo> records, String targetType) {
        return records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .map(GisDeviceBindVo::getTargetId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    private <T> void setTargets(List<GisDeviceBindVo> records, String targetType, Map<Long, T> targetMap) {
        if (targetMap.isEmpty()) {
            return;
        }
        records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .forEach(item -> item.setTarget(targetMap.get(item.getTargetId())));
    }

    private Map<Long, GisEnterpriseVo> selectEnterpriseMap(Collection<Long> ids) {
        return toMap(enterpriseMapper.selectVoByIds(cleanIds(ids)), GisEnterpriseVo::getEnterpriseId);
    }

    private Map<Long, GisRiverVo> selectRiverMap(Collection<Long> ids) {
        return toMap(riverMapper.selectVoByIds(cleanIds(ids)), GisRiverVo::getRiverId);
    }

    private Map<Long, GisPipelineVo> selectPipelineMap(Collection<Long> ids) {
        return toMap(pipelineMapper.selectVoByIds(cleanIds(ids)), GisPipelineVo::getPipelineId);
    }

    private Map<Long, GisMonitorDeviceVo> selectMonitorDeviceMap(Collection<Long> ids) {
        return toMap(monitorDeviceMapper.selectVoByIds(cleanIds(ids)), GisMonitorDeviceVo::getDeviceId);
    }

    private Map<Long, GisOutfallVo> selectOutfallMap(Collection<Long> ids) {
        return toMap(outfallMapper.selectVoByIds(cleanIds(ids)), GisOutfallVo::getOutfallId);
    }

    private Map<Long, GisEmergencyPoolVo> selectEmergencyPoolMap(Collection<Long> ids) {
        return toMap(emergencyPoolMapper.selectVoByIds(cleanIds(ids)), GisEmergencyPoolVo::getPoolId);
    }

    private Map<Long, GisHydraulicFacilityVo> selectHydraulicFacilityMap(Collection<Long> ids) {
        return toMap(hydraulicFacilityMapper.selectVoByIds(cleanIds(ids)), GisHydraulicFacilityVo::getFacilityId);
    }

    private Map<Long, GisPipelineNodeVo> selectPipelineNodeMap(Collection<Long> ids) {
        return toMap(pipelineNodeMapper.selectVoByIds(cleanIds(ids)), GisPipelineNodeVo::getNodeId);
    }

    private static List<Long> cleanIds(Collection<Long> ids) {
        if (ids == null) {
            return Collections.emptyList();
        }
        return ids.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    private static <T> Map<Long, T> toMap(List<T> records, Function<T, Long> idGetter) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyMap();
        }
        return records.stream()
            .filter(Objects::nonNull)
            .filter(item -> idGetter.apply(item) != null)
            .collect(Collectors.toMap(idGetter, Function.identity(), (left, right) -> left));
    }
}
```

If `BaseMapperPlus#selectVoByIds(emptyList)` is found to query unnecessarily in runtime tests, update each `select*Map` method to return `Collections.emptyMap()` when `cleanIds(ids).isEmpty()` before calling the mapper.

- [ ] **Step 4: Run assembler tests and verify they pass**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for the new focused tests.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java
git commit -m "feat: 增加GIS关联对象响应补全组件"
```

---

### Task 3: Wire Assembler Into Service Return Paths

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`
- Modify test files for the same five services.

**Interfaces:**
- Consumes: Task 2 assembler methods.
- Produces: Existing service methods return enriched VO records for `queryById`, `queryPageList`, `queryList`, plus `queryByDeviceId` and `queryByTarget` through `queryList`.

- [ ] **Step 1: Update service tests to require assembler calls**

For each existing service test configuration, add a mock bean and constructor injection.

Example for `GisOutfallServiceImplTest`:

```java
@Autowired
private GisRelationResponseAssembler relationResponseAssembler;
```

Update `resetMock()`:

```java
reset(outfallMapper, relationResponseAssembler);
```

Add this test:

```java
@Test
void queryListEnrichesRelationObjects() {
    GisOutfallVo vo = new GisOutfallVo();
    when(outfallMapper.selectVoList(any())).thenReturn(List.of(vo));

    List<GisOutfallVo> result = service.queryList(new GisOutfallBo());

    assertThat(result).containsExactly(vo);
    verify(relationResponseAssembler).enrichOutfalls(result);
}
```

Add bean wiring:

```java
@Bean
GisRelationResponseAssembler relationResponseAssembler() {
    return mock(GisRelationResponseAssembler.class);
}

@Bean
GisOutfallServiceImpl gisOutfallService(GisOutfallMapper outfallMapper, GisRelationResponseAssembler relationResponseAssembler) {
    return new GisOutfallServiceImpl(outfallMapper, relationResponseAssembler);
}
```

Repeat the same pattern with exact method names:

- `GisEmergencyPoolServiceImplTest`: verify `relationResponseAssembler.enrichEmergencyPools(result)`.
- `GisHydraulicFacilityServiceImplTest`: verify `relationResponseAssembler.enrichHydraulicFacilities(result)`.
- `GisPipelineNodeServiceImplTest`: verify `relationResponseAssembler.enrichPipelineNodes(result)`.
- `GisDeviceBindServiceImplTest`: verify `relationResponseAssembler.enrichDeviceBinds(result)`.

- [ ] **Step 2: Run service tests and verify they fail**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because services do not inject or call `GisRelationResponseAssembler`.

- [ ] **Step 3: Modify service constructors and read paths**

In each service, add:

```java
private final GisRelationResponseAssembler relationResponseAssembler;
```

Use the corresponding enrichment method in all read paths.

For `GisOutfallServiceImpl`:

```java
@Override
public GisOutfallVo queryById(Long outfallId) {
    GisOutfallVo vo = outfallMapper.selectVoById(outfallId);
    relationResponseAssembler.enrichOutfalls(vo == null ? List.of() : List.of(vo));
    return vo;
}

@Override
public PageResult<GisOutfallVo> queryPageList(GisOutfallBo bo, PageQuery pageQuery) {
    Page<GisOutfallVo> result = outfallMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
    relationResponseAssembler.enrichOutfalls(result.getRecords());
    return PageResult.build(result.getRecords(), result.getTotal());
}

@Override
public List<GisOutfallVo> queryList(GisOutfallBo bo) {
    List<GisOutfallVo> records = outfallMapper.selectVoList(buildQueryWrapper(bo));
    relationResponseAssembler.enrichOutfalls(records);
    return records;
}
```

For `GisEmergencyPoolServiceImpl`, use `enrichEmergencyPools`.

For `GisHydraulicFacilityServiceImpl`, use `enrichHydraulicFacilities`.

For `GisPipelineNodeServiceImpl`, use `enrichPipelineNodes`.

For `GisDeviceBindServiceImpl`, use `enrichDeviceBinds`.

- [ ] **Step 4: Run service tests and verify they pass**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest,GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for the selected tests unless the existing abstract test-class compile baseline blocks test compilation.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisOutfallServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java
git commit -m "feat: GIS查询响应接入关联对象补全"
```

---

### Task 4: Verify Response Behavior and Non-Recursive Target Contract

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`

**Interfaces:**
- Consumes: Task 2 assembler.
- Produces: Verified target behavior for all supported `GisDeviceBindTargetTypeEnum` values that have一期业务 VO classes.

- [ ] **Step 1: Add complete dynamic target coverage tests**

Append tests to `GisRelationResponseAssemblerTest`:

```java
@Test
void enrichDeviceBindsSupportsAllImplementedTargetVoTypes() {
    GisDeviceBindVo enterpriseBind = bind("ENTERPRISE", 1L);
    GisDeviceBindVo riverBind = bind("RIVER", 2L);
    GisDeviceBindVo pipelineBind = bind("PIPELINE", 3L);
    GisDeviceBindVo poolBind = bind("EMERGENCY_POOL", 4L);
    GisDeviceBindVo facilityBind = bind("HYDRAULIC_FACILITY", 5L);
    GisDeviceBindVo nodeBind = bind("PIPELINE_NODE", 6L);
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(1L);
    GisRiverVo river = new GisRiverVo();
    river.setRiverId(2L);
    GisPipelineVo pipeline = new GisPipelineVo();
    pipeline.setPipelineId(3L);
    GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
    pool.setPoolId(4L);
    GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
    facility.setFacilityId(5L);
    GisPipelineNodeVo node = new GisPipelineNodeVo();
    node.setNodeId(6L);
    when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));
    when(riverMapper.selectVoByIds(List.of(2L))).thenReturn(List.of(river));
    when(pipelineMapper.selectVoByIds(List.of(3L))).thenReturn(List.of(pipeline));
    when(emergencyPoolMapper.selectVoByIds(List.of(4L))).thenReturn(List.of(pool));
    when(hydraulicFacilityMapper.selectVoByIds(List.of(5L))).thenReturn(List.of(facility));
    when(pipelineNodeMapper.selectVoByIds(List.of(6L))).thenReturn(List.of(node));

    assembler.enrichDeviceBinds(List.of(enterpriseBind, riverBind, pipelineBind, poolBind, facilityBind, nodeBind));

    assertThat(enterpriseBind.getTarget()).isSameAs(enterprise);
    assertThat(riverBind.getTarget()).isSameAs(river);
    assertThat(pipelineBind.getTarget()).isSameAs(pipeline);
    assertThat(poolBind.getTarget()).isSameAs(pool);
    assertThat(facilityBind.getTarget()).isSameAs(facility);
    assertThat(nodeBind.getTarget()).isSameAs(node);
}

@Test
void enrichDeviceBindsLeavesTargetNullWhenRelatedRecordIsMissing() {
    GisDeviceBindVo bind = bind("ENTERPRISE", 404L);
    when(enterpriseMapper.selectVoByIds(List.of(404L))).thenReturn(List.of());

    assembler.enrichDeviceBinds(List.of(bind));

    assertThat(bind.getTarget()).isNull();
}

private static GisDeviceBindVo bind(String targetType, Long targetId) {
    GisDeviceBindVo bind = new GisDeviceBindVo();
    bind.setTargetType(targetType);
    bind.setTargetId(targetId);
    return bind;
}
```

- [ ] **Step 2: Run assembler target tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. If any target map calls `selectVoByIds` with empty IDs and Mockito expectations fail, update `select*Map` methods to skip mapper calls for empty ID lists.

- [ ] **Step 3: Harden empty-ID mapper calls if needed**

If Step 2 shows mapper calls with empty lists, update every `select*Map` method to follow this exact pattern:

```java
private Map<Long, GisEnterpriseVo> selectEnterpriseMap(Collection<Long> ids) {
    List<Long> cleanIds = cleanIds(ids);
    if (cleanIds.isEmpty()) {
        return Collections.emptyMap();
    }
    return toMap(enterpriseMapper.selectVoByIds(cleanIds), GisEnterpriseVo::getEnterpriseId);
}
```

Apply the same pattern to `selectRiverMap`, `selectPipelineMap`, `selectMonitorDeviceMap`, `selectOutfallMap`, `selectEmergencyPoolMap`, `selectHydraulicFacilityMap`, and `selectPipelineNodeMap`.

- [ ] **Step 4: Re-run all new focused tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java
git commit -m "test: 覆盖GIS设备绑定动态目标补全"
```

---

### Task 5: Final Verification and GIS Documentation Review

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: Completed code and test results from Tasks 1-4.
- Produces: Final documented status and known issues.

- [ ] **Step 1: Run main compile**

Run with the approved JDK 25-style command used in this repository:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 2: Run focused tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for selected tests. If blocked by existing `GisAuditLogServiceTest` or `GisExcelImportServiceTest` abstract-class compile baseline, record the exact compiler failure in final notes and in the phase README verification row.

- [ ] **Step 3: Run whitespace check**

Run:

```bash
git diff --check
```

Expected: no output.

- [ ] **Step 4: Update global design change status**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, change `GIS-CHANGE-0017` result from planned wording to implementation wording:

```md
已在 GIS 后端响应 VO 中增加实际业务对象字段，并通过 `GisRelationResponseAssembler` 批量补全排口、应急池、水利设施、排水节点和设备绑定的关联对象；设备绑定 `target` 按 `targetType` 动态返回，`MEASURE_POINT` 因一期无对应 VO 暂返回 `null`；嵌套对象不递归补全内部关联
```

Set status to `✅ 已处理`.

- [ ] **Step 5: Update phase README task and verification rows**

In `docs/superpowers/gis-phase1/README.md`, update the “响应增强 / 关联对象响应补全” row:

```md
| 响应增强 | 关联对象响应补全 | 排口、应急池、水利设施、排水节点、设备绑定在保留关联 ID 的同时，额外返回对应实际业务 VO 对象；设备绑定 `target` 按 `targetType` 动态返回，嵌套对象不递归补全 | [设计](../specs/2026-06-18-gis-relation-object-response-design.md) / [GIS-CHANGE-0017](../GIS-DESIGN-CHANGES.md) | 本次提交 | 主代码编译；关联对象补全目标测试 | ✅ 已完成 |
```

Append verification rows with the exact commands and actual result from Steps 1-3.

- [ ] **Step 6: Update GIS skill progress and pitfalls**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-18：GIS 后端关联对象响应补全完成设计和实现；排口、应急池、水利设施、排水节点、设备绑定保留原 ID 字段并额外返回实际业务 VO 对象，设备绑定 `target` 按 `targetType` 动态补全，嵌套对象不递归补全。
```

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 关联对象响应补全避免递归膨胀

**现象**：前端需要企业、河道等关联对象字段，但如果直接把嵌套 VO 继续递归补全，会导致设备绑定 target 为排口时继续展开企业、河道，响应体不可控。

**根因**：GIS 一期多个 VO 互有关联，响应增强如果没有边界，容易从“展示关联对象”演变为无限层级聚合。

**解决方案**：只在顶层业务响应中调用 `GisRelationResponseAssembler`，嵌套对象使用 Mapper 直接映射出的 VO，不递归补全内部关联字段；不存在或暂未落地的 target 类型返回 `null`。

**相关文件**：`GisRelationResponseAssembler.java`、`GisDeviceBindVo.java`、`GisOutfallVo.java`。
```

- [ ] **Step 7: Commit docs and final verification notes**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase1/README.md \
  .codex/skills/gis/SKILL.md \
  .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs: 记录GIS关联对象响应补全"
```

- [ ] **Step 8: Final status check**

Run:

```bash
git status --short
git log --oneline -5
```

Expected: `git status --short` has no output. Recent commits include Tasks 1-5.

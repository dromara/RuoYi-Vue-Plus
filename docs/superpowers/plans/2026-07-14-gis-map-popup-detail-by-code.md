# GIS 地图弹窗详情按业务编码查询实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让真实地图和后台模拟弹窗都能通过 `bizType + bizCode` 查询统一地图要素详情，同时保留 `bizType + bizId` 的既有兼容能力。

**Architecture:** 在后端新增一个只负责“九类业务编码映射为当前用户可见业务主键”的解析器，现有地图详情服务先按编码解析主键，再复用原有详情组装逻辑。前端模拟弹窗把首次详情上下文改为业务编码，详情响应返回主键后，收藏、关联、编辑、删除、导出等内部操作继续使用现有主键协议。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi 数据权限、JUnit 5、Mockito、Vue 3、TypeScript、alova、Vitest、pnpm 11。

## Global Constraints

- GIS 后端代码只修改 `ruoyi-modules/ruoyi-gis`，业务表结构和唯一索引不变。
- Java 类、字段和公共方法必须使用中文 JavaDoc，并保留 `@author Liu Hao`。
- `/gis/map/feature-detail` 路径、`gis:map:query` 权限和响应结构保持不变。
- `bizCode` 非空时优先于 `bizId`；两者均为空时返回“业务对象编码或ID不能为空”。
- 编码查询必须经过 `GisDeptDataPermissionMapper.selectVoList`，不能绕过 GIS 部门数据权限。
- `MARKER` 编码查询后仍必须执行现有标注可见范围校验。
- 模拟弹窗首次详情查询必须使用业务编码；详情加载后的收藏、关联、编辑、删除、导出和子资源继续使用响应中的 `bizId`。
- 前端不修改 `src/views/gisControl/home`、`src/components/map` 或真实地图渲染代码。
- 前端包管理器固定使用 pnpm，后端测试固定使用 JDK 25。
- 实施完成后必须同步 `GIS-INTEGRATION-PITFALLS.md`、GIS skill 当前进度/已知问题、全局设计变更和二期台账。

---

## 文件结构

### 后端仓库 `nanda-gis`

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFeatureDetailBo.java`：增加兼容查询参数 `bizCode`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureCodeResolver.java`：新增九类业务编码到可见业务主键的单一职责解析器。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：应用编码优先规则并复用既有详情分派。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFeatureDetailPolicyTest.java`：约束详情查询对象公开 `bizCode`。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisMapFeatureCodeResolverTest.java`：覆盖九类编码字段映射和查无数据。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`：覆盖编码优先、主键兼容和异常语义。

### 前端仓库 `nanda-gis-web`

- `src/api/gis/map-popup-simulator/model.d.ts`：把弹窗首次打开上下文改为 `bizCode`。
- `src/api/gis/map-popup-simulator/index.ts`：详情 API 提交 `bizType + bizCode`。
- `src/views/gisControl/map-popup-simulator/index.vue`：检索、收藏、最近打开和嵌套弹窗传递业务编码。
- `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`：按编码加载详情，并按关系摘要编码加载关联管网详情。
- `src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts`：新增编码协议聚焦测试。
- `src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`：更新嵌套节点弹窗事件契约。
- `src/api/gis/codemap.md`、`src/views/gisControl/codemap.md`：按前端仓库规则刷新目录地图。

---

### Task 1: 建立后端业务编码解析器

**Files:**

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFeatureDetailBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureCodeResolver.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFeatureDetailPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisMapFeatureCodeResolverTest.java`

**Interfaces:**

- Consumes: `GisMapBizTypeEnum`、九类 GIS Mapper 的 `selectVoList(Wrapper)` 数据权限查询入口。
- Produces: `Long GisMapFeatureCodeResolver.resolveBizId(GisMapBizTypeEnum bizType, String bizCode)`；找不到或无权访问时返回 `null`。

- [ ] **Step 1: 先写失败的查询对象与解析器测试**

在 `GisMapFeatureDetailPolicyTest.featureDetailModelsExposeRequiredFields` 中增加：

```java
assertThat(GisMapFeatureDetailBo.class.getDeclaredField("bizCode").getType()).isEqualTo(String.class);
```

新增 `GisMapFeatureCodeResolverTest`，用九个 Mapper mock 构造解析器。测试必须逐类设置 VO 主键、调用解析器并验证结果：

```java
@Test
void resolveBizIdSupportsAllBusinessCodeFields() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(1L);
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));

    GisOutfallVo outfall = new GisOutfallVo();
    outfall.setOutfallId(2L);
    when(outfallMapper.selectVoList(any())).thenReturn(List.of(outfall));

    GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
    pool.setPoolId(3L);
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of(pool));

    GisRiverVo river = new GisRiverVo();
    river.setRiverId(4L);
    when(riverMapper.selectVoList(any())).thenReturn(List.of(river));

    GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
    facility.setFacilityId(5L);
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of(facility));

    GisPipelineVo pipeline = new GisPipelineVo();
    pipeline.setPipelineId(6L);
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));

    GisPipelineNodeVo node = new GisPipelineNodeVo();
    node.setNodeId(7L);
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of(node));

    GisMonitorDeviceVo device = new GisMonitorDeviceVo();
    device.setDeviceId(8L);
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(device));

    GisMarkerVo marker = new GisMarkerVo();
    marker.setMarkerId(9L);
    when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));

    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.ENTERPRISE, "ENT-001")).isEqualTo(1L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.OUTFALL, "OF-001")).isEqualTo(2L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.EMERGENCY_POOL, "POOL-001")).isEqualTo(3L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.RIVER, "RIVER-001")).isEqualTo(4L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.HYDRAULIC_FACILITY, "HF-001")).isEqualTo(5L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.PIPELINE, "PIPE-001")).isEqualTo(6L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.PIPELINE_NODE, "NODE-001")).isEqualTo(7L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.MONITOR_DEVICE, "DEV-001")).isEqualTo(8L);
    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.MARKER, "MK-001")).isEqualTo(9L);

    verify(enterpriseMapper).selectVoList(any());
    verify(outfallMapper).selectVoList(any());
    verify(emergencyPoolMapper).selectVoList(any());
    verify(riverMapper).selectVoList(any());
    verify(hydraulicFacilityMapper).selectVoList(any());
    verify(pipelineMapper).selectVoList(any());
    verify(pipelineNodeMapper).selectVoList(any());
    verify(monitorDeviceMapper).selectVoList(any());
    verify(markerMapper).selectVoList(any());
}

@Test
void resolveBizIdReturnsNullWhenCodeIsNotVisible() {
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());

    assertThat(resolver.resolveBizId(GisMapBizTypeEnum.ENTERPRISE, "ENT-404")).isNull();
}
```

再分别捕获九个 wrapper 的 SQL 片段，断言包含正确列名，防止类型与编码字段错配。测试类增加通用 captor 工具：

```java
@SuppressWarnings({"rawtypes", "unchecked"})
private static <T> ArgumentCaptor<Wrapper<T>> wrapperCaptor() {
    return (ArgumentCaptor) ArgumentCaptor.forClass(Wrapper.class);
}

ArgumentCaptor<Wrapper<GisEnterprise>> enterpriseQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisOutfall>> outfallQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisEmergencyPool>> poolQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisRiver>> riverQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisHydraulicFacility>> facilityQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisPipeline>> pipelineQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisPipelineNode>> nodeQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisMonitorDevice>> deviceQuery = wrapperCaptor();
ArgumentCaptor<Wrapper<GisMarker>> markerQuery = wrapperCaptor();

verify(enterpriseMapper).selectVoList(enterpriseQuery.capture());
verify(outfallMapper).selectVoList(outfallQuery.capture());
verify(emergencyPoolMapper).selectVoList(poolQuery.capture());
verify(riverMapper).selectVoList(riverQuery.capture());
verify(hydraulicFacilityMapper).selectVoList(facilityQuery.capture());
verify(pipelineMapper).selectVoList(pipelineQuery.capture());
verify(pipelineNodeMapper).selectVoList(nodeQuery.capture());
verify(monitorDeviceMapper).selectVoList(deviceQuery.capture());
verify(markerMapper).selectVoList(markerQuery.capture());

assertThat(enterpriseQuery.getValue().getSqlSegment()).contains("enterprise_code");
assertThat(outfallQuery.getValue().getSqlSegment()).contains("outfall_code");
assertThat(poolQuery.getValue().getSqlSegment()).contains("pool_code");
assertThat(riverQuery.getValue().getSqlSegment()).contains("river_code");
assertThat(facilityQuery.getValue().getSqlSegment()).contains("facility_code");
assertThat(pipelineQuery.getValue().getSqlSegment()).contains("pipeline_code");
assertThat(nodeQuery.getValue().getSqlSegment()).contains("node_code");
assertThat(deviceQuery.getValue().getSqlSegment()).contains("device_code");
assertThat(markerQuery.getValue().getSqlSegment()).contains("marker_code");
```

- [ ] **Step 2: 运行测试确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisMapFeatureCodeResolverTest,GisMapFeatureDetailPolicyTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，原因是 `bizCode` 字段和 `GisMapFeatureCodeResolver` 尚不存在。

- [ ] **Step 3: 增加 `bizCode` 和最小解析器实现**

在 `GisMapFeatureDetailBo` 中增加：

```java
/**
 * 业务对象编码。
 * 非空时优先于业务对象ID，用于真实地图图层点击查询。
 */
private String bizCode;
```

创建 `GisMapFeatureCodeResolver`，实现必须使用 `selectVoList`：

```java
package org.dromara.gis.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * GIS地图要素业务编码解析器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisMapFeatureCodeResolver {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRiverMapper riverMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisMarkerMapper markerMapper;

    /**
     * 按业务类型和业务编码解析当前用户可见对象的主键。
     *
     * @param bizType 业务类型
     * @param bizCode 业务编码
     * @return 业务主键，查无可见对象时返回null
     */
    public Long resolveBizId(GisMapBizTypeEnum bizType, String bizCode) {
        return switch (bizType) {
            case ENTERPRISE -> firstId(enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(GisEnterprise::getEnterpriseCode, bizCode)), GisEnterpriseVo::getEnterpriseId);
            case OUTFALL -> firstId(outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                .eq(GisOutfall::getOutfallCode, bizCode)), GisOutfallVo::getOutfallId);
            case EMERGENCY_POOL -> firstId(emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                .eq(GisEmergencyPool::getPoolCode, bizCode)), GisEmergencyPoolVo::getPoolId);
            case RIVER -> firstId(riverMapper.selectVoList(Wrappers.lambdaQuery(GisRiver.class)
                .eq(GisRiver::getRiverCode, bizCode)), GisRiverVo::getRiverId);
            case HYDRAULIC_FACILITY -> firstId(hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                .eq(GisHydraulicFacility::getFacilityCode, bizCode)), GisHydraulicFacilityVo::getFacilityId);
            case PIPELINE -> firstId(pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
                .eq(GisPipeline::getPipelineCode, bizCode)), GisPipelineVo::getPipelineId);
            case PIPELINE_NODE -> firstId(pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                .eq(GisPipelineNode::getNodeCode, bizCode)), GisPipelineNodeVo::getNodeId);
            case MONITOR_DEVICE -> firstId(monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                .eq(GisMonitorDevice::getDeviceCode, bizCode)), GisMonitorDeviceVo::getDeviceId);
            case MARKER -> firstId(markerMapper.selectVoList(Wrappers.lambdaQuery(GisMarker.class)
                .eq(GisMarker::getMarkerCode, bizCode)), GisMarkerVo::getMarkerId);
        };
    }

    /**
     * 获取唯一编码查询结果中的业务主键。
     *
     * @param records 查询结果
     * @param idGetter 主键读取函数
     * @param <T> 视图对象类型
     * @return 业务主键，查无数据时返回null
     */
    private <T> Long firstId(List<T> records, Function<T, Long> idGetter) {
        return records == null || records.isEmpty() ? null : idGetter.apply(records.getFirst());
    }
}
```

- [ ] **Step 4: 运行解析器测试确认通过**

重复 Step 2 命令。

Expected: `GisMapFeatureCodeResolverTest` 和 `GisMapFeatureDetailPolicyTest` 全部 PASS。

- [ ] **Step 5: 提交后端解析器任务**

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFeatureDetailBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureCodeResolver.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFeatureDetailPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisMapFeatureCodeResolverTest.java
git commit -m "feat(gis): 新增地图要素编码解析器"
```

---

### Task 2: 将编码优先规则接入统一地图详情服务

**Files:**

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

**Interfaces:**

- Consumes: `GisMapFeatureCodeResolver.resolveBizId(...)`。
- Produces: `IGisMapService.queryFeatureDetail(GisMapFeatureDetailBo)` 支持编码优先并保持主键兼容。

- [ ] **Step 1: 先写失败的服务行为测试**

在测试配置中注册真实解析器并注入 `GisMapServiceImpl`：

```java
@Bean
GisMapFeatureCodeResolver gisMapFeatureCodeResolver(
    GisEnterpriseMapper enterpriseMapper,
    GisOutfallMapper outfallMapper,
    GisEmergencyPoolMapper emergencyPoolMapper,
    GisRiverMapper riverMapper,
    GisHydraulicFacilityMapper hydraulicFacilityMapper,
    GisPipelineMapper pipelineMapper,
    GisPipelineNodeMapper pipelineNodeMapper,
    GisMonitorDeviceMapper monitorDeviceMapper,
    GisMarkerMapper markerMapper
) {
    return new GisMapFeatureCodeResolver(
        enterpriseMapper,
        outfallMapper,
        emergencyPoolMapper,
        riverMapper,
        hydraulicFacilityMapper,
        pipelineMapper,
        pipelineNodeMapper,
        monitorDeviceMapper,
        markerMapper
    );
}
```

给 `gisMapService(...)` 增加 `GisMapFeatureCodeResolver featureCodeResolver` 参数，并把它作为 `new GisMapServiceImpl(...)` 的最后一个构造参数。

增加以下测试：

```java
@Test
void queryFeatureDetailResolvesBusinessCodeBeforeLoadingDetail() {
    GisEnterpriseVo codeMatch = enterprise(1L, "ENT-001", "编码命中企业");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(codeMatch));
    when(enterpriseMapper.selectVoById(1L)).thenReturn(codeMatch);
    GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", 999L);
    bo.setBizCode("  ENT-001  ");

    GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

    assertThat(detail.getBizId()).isEqualTo(1L);
    assertThat(detail.getCode()).isEqualTo("ENT-001");
    verify(enterpriseMapper).selectVoById(1L);
    verify(enterpriseMapper, never()).selectVoById(999L);
}

@Test
void queryFeatureDetailKeepsBizIdCompatibility() {
    GisEnterpriseVo enterprise = enterprise(1L, "ENT-001", "主键企业");
    when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);

    GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("ENTERPRISE", 1L));

    assertThat(detail.getBizId()).isEqualTo(1L);
    verify(enterpriseMapper, never()).selectVoList(any());
}

@Test
void queryFeatureDetailRejectsMissingBusinessIdentifier() {
    GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", null);

    assertThatThrownBy(() -> service.queryFeatureDetail(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("业务对象编码或ID不能为空");
}

@Test
void queryFeatureDetailRejectsMissingBusinessCode() {
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
    GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", null);
    bo.setBizCode("ENT-404");

    assertThatThrownBy(() -> service.queryFeatureDetail(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("地图要素不存在或无权访问");
}
```

保留现有 `queryFeatureDetailReturnsMarkerDetail` 和标注可见范围相关回归，确保编码解析只改变对象定位方式，不绕过 `ensureMarkerVisible`。

- [ ] **Step 2: 运行服务测试确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisMapServiceImplTest,GisMapFeatureCodeResolverTest,GisMapFeatureDetailPolicyTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 新增服务测试 FAIL，原因是 `GisMapServiceImpl` 尚未注入解析器和应用 `bizCode`。

- [ ] **Step 3: 实现编码优先和主键兼容**

在 `GisMapServiceImpl` 增加依赖：

```java
private final GisMapFeatureCodeResolver featureCodeResolver;
```

将 `queryFeatureDetail` 的标识解析部分改为：

```java
String bizTypeCode = bo == null ? null : StringUtils.trim(bo.getBizType());
GisMapBizTypeEnum bizType = GisMapBizTypeEnum.fromCode(bizTypeCode)
    .orElseThrow(() -> new ServiceException("不支持的地图业务类型"));
String bizCode = bo == null ? null : StringUtils.trim(bo.getBizCode());
Long bizId = bo == null ? null : bo.getBizId();
if (StringUtils.isNotBlank(bizCode)) {
    bizId = featureCodeResolver.resolveBizId(bizType, bizCode);
    ensureFeatureExists(bizId);
}
if (bizId == null) {
    throw new ServiceException("业务对象编码或ID不能为空");
}
```

后面的 `switch (bizType)` 保持原样，继续调用 `enterpriseDetail(bizId)`、`pipelineDetail(bizId)` 等既有详情方法。

- [ ] **Step 4: 运行后端详情和相关地图接口回归**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisMapFeatureCodeResolverTest,GisMapServiceImplTest,GisMapFeatureDetailPolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFavoritePolicyTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 所有指定测试 PASS；原有 `bizId` 收藏、关联和周边链路不回归。

- [ ] **Step 5: 提交后端详情接入任务**

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "feat(gis): 支持按业务编码查询地图详情"
```

---

### Task 3: 调整前端地图弹窗详情 API 契约

**Files:**

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts`

**Interfaces:**

- Consumes: 后端 `/gis/map/feature-detail?bizType=...&bizCode=...`。
- Produces: `mapPopupFeatureDetail(bizType: GisMapPopupBizType, bizCode: string)`；`GisMapPopupDrawerContext.bizCode: string`。

- [ ] **Step 1: 写前端失败测试**

创建 `detail-by-code.test.ts`：

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const simulatorDir = resolve(import.meta.dirname, '..');
const srcRoot = resolve(simulatorDir, '../../..');

describe('map popup detail by business code', () => {
  const apiSource = () =>
    readFileSync(resolve(srcRoot, 'api/gis/map-popup-simulator/index.ts'), 'utf8');
  const modelSource = () =>
    readFileSync(resolve(srcRoot, 'api/gis/map-popup-simulator/model.d.ts'), 'utf8');

  it('requests feature detail with bizType and bizCode', () => {
    const source = apiSource();

    const detailFunction = source.slice(
      source.indexOf('export function mapPopupFeatureDetail'),
      source.indexOf('export function mapPopupFavoriteList'),
    );

    expect(detailFunction).toContain('bizType: GisMapPopupBizType');
    expect(detailFunction).toContain('bizCode: string');
    expect(source).toContain('params: { bizCode, bizType }');
    expect(source).not.toContain('params: { bizId, bizType }');
  });

  it('uses bizCode as the drawer opening identifier', () => {
    const source = modelSource();
    const contextBlock = source.slice(
      source.indexOf('export interface GisMapPopupDrawerContext'),
    );

    expect(contextBlock).toContain('bizCode: string;');
    expect(contextBlock).not.toContain('bizId: ID;');
  });
});
```

- [ ] **Step 2: 运行前端测试确认失败**

Run from `nanda-gis-web`:

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts
```

Expected: 2 个测试 FAIL，当前 API 和上下文仍使用 `bizId`。

- [ ] **Step 3: 修改 API 和模型**

将详情 API 改为：

```ts
export function mapPopupFeatureDetail(
  bizType: GisMapPopupBizType,
  bizCode: string,
) {
  return alovaInstance.get<GisMapPopupFeatureDetail>(Api.featureDetail, {
    params: { bizCode, bizType },
  });
}
```

将弹窗上下文改为：

```ts
export interface GisMapPopupDrawerContext {
  bizCode: string;
  bizType: GisMapPopupBizType;
  openedFrom: GisMapPopupOpenSource;
}
```

不要修改 `GisMapPopupFavoriteForm.bizId`、`GisMapPopupNearbySource.bizId` 或关系接口的主键协议。

- [ ] **Step 4: 运行 API 契约测试确认通过**

重复 Step 2 命令。

Expected: 2 个测试 PASS。

- [ ] **Step 5: 提交前端 API 契约任务**

Run from `nanda-gis-web`:

```bash
git add \
  src/api/gis/map-popup-simulator/index.ts \
  src/api/gis/map-popup-simulator/model.d.ts \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts
git commit -m "feat(gis): 调整地图弹窗详情编码协议"
```

---

### Task 4: 迁移模拟弹窗入口和嵌套详情到业务编码

**Files:**

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**

- Consumes: `GisMapPopupSummary.code` 和 Task 3 的编码详情 API。
- Produces: 所有模拟弹窗首次打开事件 `{ bizCode, bizType }`；详情响应后的业务操作继续输出 `{ bizId, bizType }`。

- [ ] **Step 1: 扩展失败测试覆盖所有编码入口**

在 `detail-by-code.test.ts` 增加源码读取和断言：

```ts
const indexSource = () =>
  readFileSync(resolve(simulatorDir, 'index.vue'), 'utf8');
const drawerSource = () =>
  readFileSync(resolve(simulatorDir, 'map-popup-detail-drawer.vue'), 'utf8');

it('opens search favorite recent and nested popups by code', () => {
  const source = indexSource();

  expect(source).toContain('if (!isMapPopupSupportedBizType(item.bizType) || !item.code)');
  expect(source).toContain('bizCode: item.code');
  expect(source).toContain("window.message.warning('当前要素缺少业务编码，无法打开详情')");
  expect(source).toContain('payload: { bizCode: string; bizType: GisMapPopupBizType }');
  expect(source).toContain('code: payload.bizCode');
  expect(source).not.toContain('bizId: item.bizId,\n    bizType: item.bizType,\n    openedFrom');
});

it('loads initial and related pipeline details by code', () => {
  const source = drawerSource();

  expect(source).toContain('context.value.bizCode');
  expect(source).toContain("mapPopupFeatureDetail('PIPELINE', item.code!)");
  expect(source).toContain("item.bizType === 'PIPELINE' && item.code");
  expect(source).toContain('bizCode: record.code');
  expect(source).toContain("当前节点缺少业务编码，无法打开详情");
});

it('keeps post-detail business operations on response bizId', () => {
  const source = drawerSource();

  expect(source).toContain('mapPopupRelations(bizType, detail.value.bizId)');
  expect(source).toContain('bizId: detail.value.bizId');
  expect(source).toContain("emit('openBusinessDetail'");
  expect(source).toContain("emit('openBusinessEdit'");
});
```

更新 `pipeline-ops-drawer.test.ts` 的事件契约断言：

```ts
expect(source).toContain(
  'openMapPopup: [payload: { bizCode: string; bizType: GisMapPopupBizType }]',
);
expect(source).toContain('bizCode: record.code');
```

- [ ] **Step 2: 运行模拟弹窗测试确认失败**

Run from `nanda-gis-web`:

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: 新增断言 FAIL，现有入口和嵌套详情仍传 `bizId`。

- [ ] **Step 3: 修改父页面打开上下文**

`openPopup` 改为校验并传递编码：

```ts
if (!isMapPopupSupportedBizType(item.bizType) || !item.code) {
  window.message.warning('当前要素缺少业务编码，无法打开详情');
  return;
}
addRecent(item);
drawerApi.setData({
  bizCode: item.code,
  bizType: item.bizType,
  openedFrom,
});
```

`openMapPopup` 改为：

```ts
function openMapPopup(payload: {
  bizCode: string;
  bizType: GisMapPopupBizType;
}) {
  addRecent({
    bizType: payload.bizType,
    code: payload.bizCode,
  });
  nestedDrawerApi.setData({
    bizCode: payload.bizCode,
    bizType: payload.bizType,
    openedFrom: 'search',
  });
  nestedDrawerApi.open();
}
```

`addRecent` 的可用性判断改为要求 `item.bizType && item.code`，去重键改为 `bizType + code`，避免最近打开再次依赖主键：

```ts
if (!item.bizType || !item.code) return;
recentItems.value = [
  item,
  ...recentItems.value.filter(
    (recent) =>
      recent.bizType !== item.bizType || recent.code !== item.code,
  ),
].slice(0, 10);
```

- [ ] **Step 4: 修改详情抽屉首次加载和嵌套节点事件**

修改事件类型：

```ts
openMapPopup: [payload: { bizCode: string; bizType: GisMapPopupBizType }];
```

首次加载详情改为：

```ts
detail.value = await mapPopupFeatureDetail(
  context.value.bizType,
  context.value.bizCode,
);
```

关联管网筛选和详情查询改为：

```ts
function relatedPipelineItems(data?: GisMapPopupRelations) {
  return (data?.groups || [])
    .flatMap((group) => group.items || [])
    .filter((item) => item.bizType === 'PIPELINE' && item.code);
}

const results = await Promise.allSettled(
  relatedPipelineItems(relationData).map((item) =>
    mapPopupFeatureDetail('PIPELINE', item.code!),
  ),
);
```

嵌套节点打开改为：

```ts
function handleOpenPipelineNodePopup(record: GisMapPopupSummary) {
  if (record.bizType !== 'PIPELINE_NODE' || !record.code) {
    window.message.warning('当前节点缺少业务编码，无法打开详情');
    return;
  }
  emit('openMapPopup', {
    bizCode: record.code,
    bizType: 'PIPELINE_NODE',
  });
}
```

不要修改 `loadRelations`、`loadNearby`、`handleFavorite`、`handleBusinessDetail`、`handleBusinessEdit`、`handleBusinessDelete` 和 `handleBusinessExport` 使用详情响应 `bizId` 的逻辑。

- [ ] **Step 5: 运行前端测试和聚焦静态检查**

Run from `nanda-gis-web`:

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts

pnpm exec eslint \
  src/api/gis/map-popup-simulator/index.ts \
  src/api/gis/map-popup-simulator/model.d.ts \
  src/views/gisControl/map-popup-simulator/index.vue \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: 目标 Vitest 全部 PASS，ESLint 无输出。

- [ ] **Step 6: 提交前端调用链任务**

Run from `nanda-gis-web`:

```bash
git add \
  src/views/gisControl/map-popup-simulator/index.vue \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
git commit -m "feat(gis): 模拟弹窗改用业务编码加载详情"
```

---

### Task 5: 全量验证、codemap 刷新和 GIS 文档治理收口

**Files:**

- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/codemap.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/codemap.md`

**Interfaces:**

- Consumes: Tasks 1-4 的已提交代码和测试结果。
- Produces: 可复查的最终验证记录、完成状态和完整实施复盘。

- [ ] **Step 1: 运行后端最终回归**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisMapFeatureCodeResolverTest,GisMapServiceImplTest,GisMapFeatureDetailPolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFavoritePolicyTest,GisMarkerServiceImplTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 所有指定测试 PASS，记录测试类和测试总数。

- [ ] **Step 2: 运行前端最终回归和相关路径类型检查**

Run from `nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__

pnpm exec eslint \
  src/api/gis/map-popup-simulator \
  src/views/gisControl/map-popup-simulator

pnpm typecheck 2>&1 | rg \
  "src/api/gis/map-popup-simulator|src/views/gisControl/map-popup-simulator"
```

Expected: 模拟弹窗测试全部 PASS；ESLint 无输出；过滤 typecheck 无相关路径新增错误。若全量 typecheck 仍被既有非 GIS 基线阻塞，只记录真实基线，不把它误报为本次通过。

- [ ] **Step 3: 刷新前端 codemap**

Run from `nanda-gis-web`:

```bash
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs changes --root ./
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs update --root ./
```

确认只保留深度不超过 4 的 `codemap.md`，不创建 `map-popup-simulator` 叶子目录 codemap。

- [ ] **Step 4: 按四段式追加 GIS 集成复盘**

在 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` 追加：

```markdown
## 地图弹窗详情不能依赖数据库主键

**现象：** 后台模拟弹窗可通过检索摘要中的 `bizId` 打开详情，但真实地图图层只提供 `bizType + 业务编码`，无法直接复用 `/gis/map/feature-detail`。

**根因：** 统一地图详情接口最初按后台检索场景设计，只接受数据库主键；模拟页也把主键固化在抽屉上下文和嵌套详情事件中。

**解决方案：** 保留现有接口路径并增加 `bizCode`，编码非空时通过带部门数据权限的九类业务 Mapper 精确解析主键，再复用原详情组装；模拟页首次详情统一传业务编码，详情响应后的内部操作继续使用主键。

**相关文件：** `GisMapFeatureDetailBo.java`、`GisMapFeatureCodeResolver.java`、`GisMapServiceImpl.java`、`src/api/gis/map-popup-simulator`、`src/views/gisControl/map-popup-simulator`。
```

- [ ] **Step 5: 更新 GIS skill 和设计台账**

在 `.codex/skills/gis/SKILL.md` 的“当前进度”增加本次完成记录，并在“已知问题”增加以下约束：

```markdown
- GIS 真实地图图层详情首次查询使用 `bizType + bizCode`；`/gis/map/feature-detail` 仍兼容 `bizId`，但编码非空时优先按九类业务唯一编码字段解析。模拟弹窗首次加载和嵌套详情不得重新依赖主键，详情响应后的收藏、关联和后台业务操作仍可使用返回的 `bizId`。
```

将 `GIS-CHANGE-0064` 和二期任务“地图弹窗详情按业务编码查询”更新为 ✅ 已处理/✅ 已完成，补充后端、前端提交号和真实测试结果；在二期验收记录追加本次验证命令与结果。

- [ ] **Step 6: 做双仓库最终空白和状态检查**

```bash
git diff --check
git status --short
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
```

Expected: `diff --check` 均无输出；状态只包含本任务尚未提交的文档/codemap 文件。

- [ ] **Step 7: 提交前端 codemap 和后端治理文档**

前端仓库：

```bash
git add src/api/gis/codemap.md src/views/gisControl/codemap.md
git commit -m "docs(gis): 更新地图弹窗编码协议索引"
```

后端仓库：

```bash
git add \
  docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase2/README.md \
  .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md
git commit -m "docs(gis): 收口地图弹窗编码查询改造"
```

---

## 最终验收清单

- [ ] `GET /gis/map/feature-detail?bizType=PIPELINE&bizCode=PIPE-001` 返回统一详情响应。
- [ ] `GET /gis/map/feature-detail?bizType=PIPELINE&bizId=<id>` 仍兼容。
- [ ] 同时传 `bizCode + bizId` 时使用编码对应对象。
- [ ] 九类编码查询均经过带部门数据权限的 `selectVoList`。
- [ ] 标注点编码查询仍遵守可见范围。
- [ ] 模拟弹窗检索、收藏、最近打开和嵌套节点详情均以编码打开。
- [ ] 详情后的收藏、关联、编辑、删除、导出和处理记录仍使用响应主键。
- [ ] 后端 JDK 25 目标回归通过。
- [ ] 前端模拟弹窗 Vitest 和聚焦 ESLint 通过。
- [ ] 相关路径无新增 TypeScript 错误。
- [ ] codemap、设计变更、二期台账、GIS skill 和集成复盘全部更新。
- [ ] 两个仓库 `git diff --check` 无输出。

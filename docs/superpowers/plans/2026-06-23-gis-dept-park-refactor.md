# GIS 所属园区字段收口 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 业务数据中的“所属区域”统一收口为“所属园区”，接口和数据库字段继续使用 `deptId/dept_id` 表示部门 ID。

**Architecture:** 后端先收口数据模型、查询条件、SQL 和测试，保证 `dept_id` 仍是业务归属和数据权限的唯一列。前端再增加 GIS 共享园区部门树能力，将所有 GIS 页面和关联选择器从 `regionName/regionId` 切换到 `deptId`。最后同步台账、复盘和验证结果。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi-Plus 数据权限、Vue 3、Vben Admin 5、TypeScript、Vitest、Ant Design Vue next。

## Global Constraints

- 默认使用中文文档、中文注释和中文提交说明。
- GIS 后端改动在 `ruoyi-modules/ruoyi-gis` 内完成，表前缀保持 `gis_`。
- GIS 业务归属字段继续使用 `deptId/dept_id`，不新增 `parkId/park_id`。
- `dept_id` 语义统一为“所属园区ID（部门ID）”，继续承载部门数据权限。
- 前端部门下拉仅展示 `deptCategory === 'region'` 的部门，不展示其他类别下级部门。
- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home` 或 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不自动按旧 `region_name` 字符串匹配部门 ID。
- 每个任务完成后运行任务内列出的验证命令，并单独提交。

---

## File Structure

后端仓库 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`：

- `script/sql/gis.sql`：移除 `region_name` / `region_id` 归属字段，更新 `dept_id` 注释和索引。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`、`GisRiver.java`、`GisPipeline.java`、`GisOutfall.java`、`GisEmergencyPool.java`、`GisHydraulicFacility.java`、`GisPipelineNode.java`、`GisMonitorDevice.java`、`GisMarker.java`：Entity 移除 `regionName/regionId`，更新 `deptId` JavaDoc。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`、`GisRiverBo.java`、`GisPipelineBo.java`、`GisOutfallBo.java`、`GisEmergencyPoolBo.java`、`GisHydraulicFacilityBo.java`、`GisPipelineNodeBo.java`、`GisMonitorDeviceBo.java`、`GisMarkerBo.java`：BO 移除旧字段，`deptId` Excel 表头改为所属园区。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`、`GisRiverVo.java`、`GisPipelineVo.java`、`GisOutfallVo.java`、`GisEmergencyPoolVo.java`、`GisHydraulicFacilityVo.java`、`GisPipelineNodeVo.java`、`GisMonitorDeviceVo.java`、`GisMarkerVo.java`：VO 移除旧字段，补 `deptName` 只读展示字段，`deptId` Excel 表头改为所属园区。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`GisRiverServiceImpl.java`、`GisPipelineServiceImpl.java`、`GisOutfallServiceImpl.java`、`GisEmergencyPoolServiceImpl.java`、`GisHydraulicFacilityServiceImpl.java`、`GisPipelineNodeServiceImpl.java`、`GisMonitorDeviceServiceImpl.java`：查询 wrapper 改为 `deptId`，移除旧区域条件。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：地图摘要文案和标注摘要从 `regionName` 切到 `deptId/deptName`。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDeptParkFieldPolicyTest.java`、`GisPermissionIsolationPolicyTest.java`、`GisMapFeatureAssemblerTest.java`、`service/impl/GisEnterpriseServiceImplTest.java`、`GisRiverServiceImplTest.java`、`GisPipelineServiceImplTest.java`、`GisOutfallServiceImplTest.java`、`GisEmergencyPoolServiceImplTest.java`、`GisHydraulicFacilityServiceImplTest.java`、`GisPipelineNodeServiceImplTest.java`、`GisMonitorDeviceServiceImplTest.java`、`GisMarkerServiceImplTest.java`、`GisMapServiceImplTest.java`：后端服务、策略和地图测试同步更新。
- `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`、`docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase1/README.md`、`docs/superpowers/gis-phase2/README.md`：复盘和台账收口。

前端仓库 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`：

- `apps/web-antd/src/api/system/user/index.ts`：扩展 `getDeptTree` 参数。
- `apps/web-antd/src/api/system/user/model.d.ts`：确保部门树节点带 `deptCategory` 或通过兼容类型允许该字段。
- `apps/web-antd/src/views/gisControl/_shared/park-dept.ts`：新增 GIS 园区部门树工具。
- `apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`、`relation-selector.vue`：关联选择器去掉 `regionName` 查询，区域列改为所属园区。
- `apps/web-antd/src/views/gisControl/{enterprise,river,pipeline,outfall,emergency-pool,hydraulic-facility,pipeline-node,monitor-device,marker}/data.tsx`：查询/表格/表单 schema 切到 `deptId` 和 `TreeSelect`。
- `apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue`、`river/river-detail-modal.vue`、`pipeline/pipeline-detail-modal.vue`、`outfall/outfall-detail-modal.vue`、`emergency-pool/emergency-pool-detail-modal.vue`、`hydraulic-facility/hydraulic-facility-detail-modal.vue`、`pipeline-node/pipeline-node-detail-modal.vue`、`monitor-device/monitor-device-detail-modal.vue`、`marker/marker-detail-modal.vue`：详情标签改为所属园区，展示 `deptName ?? deptId`。
- `apps/web-antd/src/api/gis/enterprise/model.d.ts`、`river/model.d.ts`、`pipeline/model.d.ts`、`outfall/model.d.ts`、`emergency-pool/model.d.ts`、`hydraulic-facility/model.d.ts`、`pipeline-node/model.d.ts`、`monitor-device/model.d.ts`、`marker/model.d.ts`：移除 `regionName/regionId`，补 `deptName`。
- `apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`、`_shared/__tests__/relation-selector.test.ts`、`_shared/__tests__/relation-selector-schema.test.ts`、`_shared/__tests__/park-dept.test.ts`：更新单测。

---

### Task 1: 后端字段模型、SQL 和查询条件收口

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisRiver.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipeline.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisOutfall.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisHydraulicFacility.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorDevice.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarker.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisRiverBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisOutfallBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisHydraulicFacilityBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisRiverVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisOutfallVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/*ServiceImplTest.java`

**Interfaces:**
- Consumes: existing `deptId` fields on GIS BO/VO/Entity.
- Produces: backend APIs no longer accept or return `regionName` / `regionId` as GIS business ownership fields; `deptId` remains the query and write field.

- [ ] **Step 1: Write failing backend model policy test**

Add or extend `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDeptParkFieldPolicyTest.java`:

```java
package org.dromara.gis;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GisDeptParkFieldPolicyTest {

    private static final Path GIS_MAIN = Path.of("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
    private static final Path GIS_SQL = Path.of("script/sql/gis.sql");

    @Test
    void gisBusinessOwnershipShouldNotUseLegacyRegionFields() throws Exception {
        List<Path> files = Files.walk(GIS_MAIN)
            .filter(path -> path.toString().endsWith(".java"))
            .filter(path -> path.toString().contains("/domain/") || path.toString().contains("/service/"))
            .toList();

        for (Path file : files) {
            String content = Files.readString(file);
            assertThat(content)
                .as(file.toString())
                .doesNotContain("regionName")
                .doesNotContain("RegionName")
                .doesNotContain("regionId")
                .doesNotContain("RegionId")
                .doesNotContain("所属区域");
        }
    }

    @Test
    void gisSqlShouldOnlyUseDeptIdAsParkOwnership() throws Exception {
        String sql = Files.readString(GIS_SQL);

        assertThat(sql)
            .doesNotContain("region_name")
            .doesNotContain("region_id")
            .doesNotContain("所属区域");
        assertThat(sql).contains("dept_id");
        assertThat(sql).contains("所属园区ID（部门ID）");
    }
}
```

- [ ] **Step 2: Run the failing policy test**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeptParkFieldPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because current code and SQL still contain `regionName`, `regionId`, `region_name`, `region_id`, and “所属区域”.

- [ ] **Step 3: Update SQL ownership fields**

Edit `script/sql/gis.sql`:

```sql
dept_id bigint null comment '所属园区ID（部门ID）',
```

Apply that comment to every GIS business table that currently has `dept_id`. Remove these field definitions:

```sql
region_name varchar(128) null comment '所属区域名称',
region_id bigint null comment '所属区域或园区ID',
```

Remove this monitor-device index:

```sql
key idx_gis_monitor_device_region_id (region_id),
```

Keep or add `dept_id` indexes for tables that need ownership filtering:

```sql
key idx_gis_monitor_device_dept_id (dept_id),
```

- [ ] **Step 4: Update Entity, BO and VO fields**

For each affected Entity remove legacy fields. Example for `GisEnterprise.java`:

```java
/**
 * 所属园区ID（部门ID）。
 */
private Long deptId;
```

Delete this block from entities that have it:

```java
/**
 * 所属区域名称。
 */
private String regionName;
```

For `GisMonitorDevice.java`, delete:

```java
/**
 * 所属区域或园区ID。
 */
private Long regionId;
```

For BO/VO classes, update `deptId` and delete `regionName/regionId`:

```java
/**
 * 所属园区ID（部门ID）。
 */
@ExcelProperty(value = "所属园区ID（部门ID）")
private Long deptId;
```

For VO classes that need display names, add:

```java
/**
 * 所属园区名称。
 */
@ExcelProperty(value = "所属园区名称")
private String deptName;
```

- [ ] **Step 5: Update service query wrappers**

Replace legacy region conditions with `deptId`. Example for `GisEnterpriseServiceImpl`:

```java
private LambdaQueryWrapper<GisEnterprise> buildQueryWrapper(GisEnterpriseBo bo) {
    return Wrappers.lambdaQuery(GisEnterprise.class)
        .like(StringUtils.isNotBlank(bo.getEnterpriseName()), GisEnterprise::getEnterpriseName, bo.getEnterpriseName())
        .eq(StringUtils.isNotBlank(bo.getEnterpriseCode()), GisEnterprise::getEnterpriseCode, bo.getEnterpriseCode())
        .eq(StringUtils.isNotBlank(bo.getCreditCode()), GisEnterprise::getCreditCode, bo.getCreditCode())
        .eq(StringUtils.isNotBlank(bo.getIndustry()), GisEnterprise::getIndustry, bo.getIndustry())
        .eq(bo.getDeptId() != null, GisEnterprise::getDeptId, bo.getDeptId())
        .eq(StringUtils.isNotBlank(bo.getStatus()), GisEnterprise::getStatus, bo.getStatus())
        .orderByAsc(GisEnterprise::getEnterpriseId);
}
```

For `GisMonitorDeviceServiceImpl`, ensure the wrapper contains:

```java
.eq(bo.getDeptId() != null, GisMonitorDevice::getDeptId, bo.getDeptId())
```

and does not contain `GisMonitorDevice::getRegionId`.

- [ ] **Step 6: Update backend service tests**

Replace test setup like:

```java
bo.setRegionName("江北新区");
```

with:

```java
bo.setDeptId(1761000000000000101L);
```

Replace monitor-device setup like:

```java
bo.setRegionId(100L);
```

with:

```java
bo.setDeptId(1761000000000000101L);
```

- [ ] **Step 7: Run backend tests for this task**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeptParkFieldPolicyTest,GisEnterpriseServiceImplTest,GisRiverServiceImplTest,GisPipelineServiceImplTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisMonitorDeviceServiceImplTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: BUILD SUCCESS.

- [ ] **Step 8: Commit backend field model changes**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "refactor: GIS所属园区归属字段收口到部门ID"
```

---

### Task 2: 后端园区名称展示和地图摘要收口

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisRelationResponseAssembler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/*.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFeatureAssemblerTest.java`

**Interfaces:**
- Consumes: `deptId` and optional `deptName` fields produced by Task 1.
- Produces: response payloads use “所属园区” labels and `deptName` / `deptId` fallback for display.

- [ ] **Step 1: Write failing map summary assertions**

Update `GisMapFeatureAssemblerTest` so enterprise, river and marker summaries expect “所属园区”:

```java
assertThat(feature.getSummary()).containsEntry("所属园区", "1761000000000000101");
assertThat(feature.getSummary()).doesNotContainKey("所属区域");
```

If the test object has `deptName`, assert the name:

```java
vo.setDeptId(1761000000000000101L);
vo.setDeptName("江北园区");
assertThat(feature.getSummary()).containsEntry("所属园区", "江北园区");
```

- [ ] **Step 2: Run failing map summary tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFeatureAssemblerTest,GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because map summaries still contain “所属区域” or `regionName`.

- [ ] **Step 3: Update map feature summary helpers**

In `GisMapFeatureAssembler`, replace summary entries:

```java
"所属区域", enterprise.getRegionName(),
```

with:

```java
"所属园区", displayDept(enterprise.getDeptName(), enterprise.getDeptId()),
```

Add this helper in the same class:

```java
private String displayDept(String deptName, Long deptId) {
    if (StringUtils.isNotBlank(deptName)) {
        return deptName;
    }
    return deptId == null ? null : String.valueOf(deptId);
}
```

Use the project `StringUtils` import:

```java
import org.dromara.common.core.utils.StringUtils;
```

- [ ] **Step 4: Update map service marker payloads**

In `GisMapServiceImpl`, replace marker extra payload:

```java
summary.put("regionName", marker.getRegionName());
```

with:

```java
summary.put("deptId", marker.getDeptId());
summary.put("deptName", marker.getDeptName());
```

For keyword matching, remove `item.getRegionName()` and use:

```java
.filter(item -> matches(keyword, item.getMarkerName(), item.getMarkerCode(), item.getDescription(), item.getDeptName(), String.valueOf(item.getDeptId())))
```

- [ ] **Step 5: Ensure deptName is populated where relation assembler already batches references**

If `GisRelationResponseAssembler` already has department-name loading, call it for top-level GIS VO lists. If it does not, add a focused helper:

```java
private void fillDeptName(GisEnterpriseVo vo, Map<Long, String> deptNames) {
    if (vo != null && vo.getDeptId() != null) {
        vo.setDeptName(deptNames.get(vo.getDeptId()));
    }
}
```

Use the existing `ISysDeptService#selectDeptNamesByIds(Collection<Long>)` if available through a service dependency. Do not query departments one row at a time.

- [ ] **Step 6: Run backend map tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFeatureAssemblerTest,GisMapServiceImplTest,GisMapSearchPolicyTest,GisMapFeatureDetailPolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: BUILD SUCCESS.

- [ ] **Step 7: Commit map and display changes**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "refactor: GIS地图摘要展示所属园区"
```

---

### Task 3: 前端共享园区部门树能力

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/system/user/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/system/user/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/park-dept.ts`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts`

**Interfaces:**
- Consumes: `/system/user/deptTree` accepting `deptCategory=region`.
- Produces: `getGisParkDeptTree(): Promise<DeptTree[]>` and `gisParkDeptTreeSelectProps(deptTree: DeptTree[])`.

- [ ] **Step 1: Write failing shared helper test**

Create `apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import {
  filterRegionDeptTree,
  gisParkDeptTreeSelectProps,
} from '../park-dept';

describe('GIS park dept helpers', () => {
  it('keeps only region dept nodes and promotes region children when parent is not region', () => {
    const tree = [
      {
        children: [
          { id: 11, label: '普通部门', deptCategory: 'dept' },
          { id: 12, label: '江北园区', deptCategory: 'region' },
        ],
        deptCategory: 'company',
        id: 1,
        label: '集团',
      },
      {
        children: [{ id: 21, label: '下级部门', deptCategory: 'dept' }],
        deptCategory: 'region',
        id: 2,
        label: '江南园区',
      },
    ] as any[];

    expect(filterRegionDeptTree(tree)).toEqual([
      { id: 12, label: '江北园区', deptCategory: 'region' },
      { id: 2, label: '江南园区', deptCategory: 'region' },
    ]);
  });

  it('builds TreeSelect props for deptId forms', () => {
    const props = gisParkDeptTreeSelectProps([{ id: 1, label: '江北园区' }] as any[]);

    expect(props.fieldNames).toEqual({ children: 'children', key: 'id', value: 'id' });
    expect(props.treeNodeFilterProp).toBe('label');
    expect(props.treeNodeLabelProp).toBe('fullName');
    expect(props.placeholder).toBe('请选择所属园区');
  });
});
```

- [ ] **Step 2: Run failing shared helper test**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts
```

Expected: FAIL because `park-dept.ts` does not exist.

- [ ] **Step 3: Extend department tree API typing**

In `apps/web-antd/src/api/system/user/model.d.ts`, ensure `DeptTree` accepts department category:

```ts
export interface DeptTree {
  children?: DeptTree[];
  deptCategory?: string;
  disabled?: boolean;
  fullName?: string;
  id: number | string;
  label: string;
}
```

In `apps/web-antd/src/api/system/user/index.ts`, update `getDeptTree`:

```ts
export interface DeptTreeParams {
  deptCategory?: string;
  deptName?: string;
  status?: string;
}

export function getDeptTree(params?: DeptTreeParams) {
  return alovaInstance.get<DeptTree[]>(Api.deptTree, { params });
}
```

- [ ] **Step 4: Implement GIS park dept helper**

Create `apps/web-antd/src/views/gisControl/_shared/park-dept.ts`:

```ts
import type { DeptTree } from '#/api/system/user/model';

import { addFullName, getPopupContainer } from '@vben/utils';

import { getDeptTree } from '#/api/system/user';

function cloneNodeWithoutChildren(node: DeptTree): DeptTree {
  const { children: _children, ...rest } = node;
  return { ...rest };
}

export function filterRegionDeptTree(nodes: DeptTree[] = []): DeptTree[] {
  const result: DeptTree[] = [];
  for (const node of nodes) {
    const children = filterRegionDeptTree(node.children ?? []);
    if (node.deptCategory === 'region') {
      const next = cloneNodeWithoutChildren(node);
      if (children.length > 0) {
        next.children = children;
      }
      result.push(next);
    } else {
      result.push(...children);
    }
  }
  return result;
}

export async function getGisParkDeptTree() {
  const tree = await getDeptTree({ deptCategory: 'region' });
  const regionTree = filterRegionDeptTree(tree);
  addFullName(regionTree, 'label', ' / ');
  return regionTree;
}

export function gisParkDeptTreeSelectProps(treeData: DeptTree[]) {
  return {
    allowClear: true,
    class: 'w-full',
    fieldNames: {
      children: 'children',
      key: 'id',
      value: 'id',
    },
    getPopupContainer,
    placeholder: '请选择所属园区',
    showSearch: true,
    treeData,
    treeDefaultExpandAll: true,
    treeLine: { showLeafIcon: false },
    treeNodeFilterProp: 'label',
    treeNodeLabelProp: 'fullName',
  };
}
```

- [ ] **Step 5: Run shared helper test**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit frontend shared helper**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git add apps/web-antd/src/api/system/user/index.ts apps/web-antd/src/api/system/user/model.d.ts apps/web-antd/src/views/gisControl/_shared/park-dept.ts apps/web-antd/src/views/gisControl/_shared/__tests__/park-dept.test.ts
git commit -m "feat: GIS新增所属园区部门树工具"
```

---

### Task 4: 前端 GIS 页面字段和详情展示替换

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/{enterprise,river,pipeline,outfall,emergency-pool,hydraulic-facility,pipeline-node,monitor-device,marker}/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/**/*detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/**/model.d.ts`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`

**Interfaces:**
- Consumes: `getGisParkDeptTree` and `gisParkDeptTreeSelectProps` from Task 3.
- Produces: all GIS business forms submit `deptId` for 所属园区 and no longer submit `regionName/regionId`.

- [ ] **Step 1: Write failing schema tests**

Update schema tests to assert the new field. Example assertion:

```ts
expect(querySchema().some((item) => item.fieldName === 'deptId' && item.label === '所属园区')).toBe(true);
expect(querySchema().some((item) => item.fieldName === 'regionName')).toBe(false);
expect(modalSchema().some((item) => item.fieldName === 'deptId' && item.component === 'TreeSelect')).toBe(true);
expect(modalSchema().some((item) => item.fieldName === 'regionId')).toBe(false);
```

For marker tests replace existing expected field names:

```ts
expect(fields).toContain('deptId');
expect(fields).not.toContain('regionName');
```

- [ ] **Step 2: Run failing frontend schema tests**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: FAIL because pages still use `regionName` / `regionId`.

- [ ] **Step 3: Add reusable schema helper**

Append to `apps/web-antd/src/views/gisControl/_shared/park-dept.ts`:

```ts
export function parkDeptTreeSelectSchema(fieldName = 'deptId') {
  return {
    component: 'TreeSelect',
    componentProps: async () =>
      gisParkDeptTreeSelectProps(await getGisParkDeptTree()),
    fieldName,
    label: '所属园区',
  };
}

export function renderDeptName(record: Record<string, any>) {
  return record.deptName ?? record.deptId ?? '';
}
```

- [ ] **Step 4: Replace data.tsx region schemas**

For each affected `data.tsx`, import:

```ts
import { parkDeptTreeSelectSchema, renderDeptName } from '../_shared/park-dept';
```

Use `../../_shared/park-dept` only when the relative path requires it from nested files; for current module `data.tsx` files under `gisControl/<module>`, `../_shared/park-dept` is correct.

Replace query schema entries:

```ts
{ component: 'Input', fieldName: 'regionName', label: '所属区域' }
```

with:

```ts
parkDeptTreeSelectSchema()
```

Replace table columns:

```ts
{ field: 'regionName', minWidth: 120, title: '所属区域' }
```

with:

```ts
{ field: 'deptName', minWidth: 120, formatter: ({ row }) => renderDeptName(row), title: '所属园区' }
```

Replace modal schema entries:

```ts
{ component: 'Input', fieldName: 'regionName', label: '所属区域' }
```

and monitor-device entries:

```ts
{ component: 'InputNumber', fieldName: 'regionId', label: '区域 ID' }
{ component: 'InputNumber', fieldName: 'deptId', label: '所属部门 ID' }
```

with:

```ts
parkDeptTreeSelectSchema()
```

- [ ] **Step 5: Replace detail modal labels**

In each `*-detail-modal.vue`, replace:

```ts
{ field: 'regionName', label: '所属区域' }
```

with:

```ts
{ field: 'deptName', label: '所属园区', render: (record) => record.deptName ?? record.deptId ?? '' }
```

For monitor-device replace:

```ts
{ field: 'regionId', label: '区域 ID' }
```

with the same `deptName` detail item.

- [ ] **Step 6: Update frontend GIS API models**

For every affected `model.d.ts`, remove:

```ts
regionName?: string;
regionId?: number | string;
```

Ensure the model has:

```ts
deptId?: number | string;
deptName?: string;
```

- [ ] **Step 7: Run frontend page tests**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/marker/__tests__
```

Expected: PASS.

- [ ] **Step 8: Static grep for old region fields in GIS frontend**

Run:

```bash
rg -n "regionName|regionId|所属区域|区域 ID|所属部门 ID" apps/web-antd/src/views/gisControl apps/web-antd/src/api/gis
```

Expected: no output, except intentionally retained historical test fixture text if a test documents migration behavior. If fixture text remains, rename it to `deptName` in the same task.

- [ ] **Step 9: Commit frontend page replacement**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git add apps/web-antd/src/views/gisControl apps/web-antd/src/api/gis
git commit -m "refactor: GIS页面所属区域改为所属园区"
```

---

### Task 5: 前端关联选择器所属园区收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

**Interfaces:**
- Consumes: `deptId`, `deptName`, and `renderDeptName` from Task 4.
- Produces: relation selector no longer sends `regionName`; table/search labels use 所属园区.

- [ ] **Step 1: Update failing relation selector expectations**

In `relation-selector.test.ts`, replace config:

```ts
regionField: 'regionName',
regionLabel: '所属区域',
regionSearchField: 'regionName',
```

with:

```ts
deptField: 'deptName',
deptLabel: '所属园区',
deptSearchField: 'deptId',
```

Update sample rows:

```ts
{ deptId: 1761000000000000101, deptName: '江北园区' }
```

Assert query params:

```ts
expect(query).not.toHaveProperty('regionName');
expect(query).toHaveProperty('deptId', 1761000000000000101);
```

- [ ] **Step 2: Run failing relation selector tests**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts
```

Expected: FAIL until resources and selector are updated.

- [ ] **Step 3: Update relation resource types and query builder**

In `relation-resources.ts`, replace search state:

```ts
regionName?: string;
```

with:

```ts
deptId?: number | string;
```

Replace query construction:

```ts
regionName: cleanSearchText(search.regionName),
```

with:

```ts
deptId: search.deptId,
```

Replace resource display fields:

```ts
regionField: 'regionName',
regionLabel: '所属区域',
regionSearchField: 'regionName',
```

with:

```ts
deptField: 'deptName',
deptLabel: '所属园区',
deptSearchField: 'deptId',
```

- [ ] **Step 4: Update relation selector component**

In `relation-selector.vue`, replace local search state:

```ts
regionName: undefined,
```

with:

```ts
deptId: undefined,
```

Replace reset:

```ts
search.regionName = undefined;
```

with:

```ts
search.deptId = undefined;
```

Render the column label as “所属园区” and cell value as:

```ts
record.deptName ?? record.deptId ?? ''
```

If the selector keeps a search control for ownership, use `parkDeptTreeSelectSchema('deptId')` or the helper props from Task 3.

- [ ] **Step 5: Run relation selector tests**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit relation selector changes**

```bash
git add apps/web-antd/src/views/gisControl/_shared/relation-resources.ts apps/web-antd/src/views/gisControl/_shared/relation-selector.vue apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
git commit -m "refactor: GIS关联选择器使用所属园区"
```

---

### Task 6: 全量验证、文档复盘和台账收口

**Files:**
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: all implementation commits from Tasks 1-5.
- Produces: verified final state and updated GIS process memory.

- [ ] **Step 1: Run backend compile and target regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeptParkFieldPolicyTest,GisPermissionIsolationPolicyTest,GisEnterpriseServiceImplTest,GisRiverServiceImplTest,GisPipelineServiceImplTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisMonitorDeviceServiceImplTest,GisMarkerServiceImplTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest,GisMapSearchPolicyTest,GisMapFeatureDetailPolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: BUILD SUCCESS.

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile
```

Expected: BUILD SUCCESS.

- [ ] **Step 2: Run frontend GIS regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/topology-edge/__tests__
```

Expected: PASS.

Run:

```bash
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/api/system/user"
```

Expected: no output. If existing project baseline errors appear outside these paths, record that as a known baseline and do not claim full typecheck success.

- [ ] **Step 3: Run static cleanup checks**

Backend:

```bash
rg -n "regionName|regionId|region_name|region_id|所属区域" ruoyi-modules/ruoyi-gis/src/main/java ruoyi-modules/ruoyi-gis/src/test/java script/sql/gis.sql
git diff --check
```

Expected: no output.

Frontend:

```bash
rg -n "regionName|regionId|所属区域|区域 ID|所属部门 ID" apps/web-antd/src/views/gisControl apps/web-antd/src/api/gis
git diff --check
```

Expected: no output.

- [ ] **Step 4: Update GIS review and progress docs**

Append to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## 所属园区字段收口到 dept_id

**现象**：GIS 页面和部分后端模型以“所属区域”表达业务归属，同时保留 `region_name` 或 `region_id`，但数据权限已经基于 `dept_id`。

**根因**：早期业务建模把展示区域和部门权限字段分开维护，后续权限隔离收口到部门后，旧展示字段未同步清理。

**解决方案**：业务归属统一使用 `deptId/dept_id`，页面文案改为“所属园区”，前端使用 `deptCategory=region` 的部门树下拉，后端移除 `region_name/region_id` 并保留 `dept_id` 数据权限。

**相关文件**：`script/sql/gis.sql`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis`、`nanda-gis-web/apps/web-antd/src/views/gisControl`。
```

Update `.codex/skills/gis/SKILL.md` 当前进度 with:

```md
- 2026-06-23：GIS 所属园区字段收口完成；业务归属继续使用 `deptId/dept_id`，前端所属园区改为部门类别 `region` 的部门树下拉，后端移除旧 `region_name/region_id` 归属字段并保持 `dept_id` 数据权限。
```

Update `GIS-DESIGN-CHANGES.md` row `GIS-CHANGE-0039` status from `🔄 处理中` to `✅ 已处理` and add implementation summary with the backend/frontend commit hashes.

Update phase1 and phase2 README task rows from `❌ 未开始` to `✅ 已完成`, with validation commands and commit hashes.

- [ ] **Step 5: Commit documentation and verification records**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
git add docs/superpowers/GIS-INTEGRATION-PITFALLS.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase1/README.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md
git commit -m "docs: 收口GIS所属园区字段实施记录"
```

- [ ] **Step 6: Final status summary**

Collect:

```bash
git status --short
git log --oneline -5
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web log --oneline -5
```

Expected: both worktrees clean except unrelated user changes. Report backend and frontend commit hashes plus verification commands.

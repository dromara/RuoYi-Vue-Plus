# GIS Map Summary English Contract Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace every GIS map `summary` key with a canonical English camelCase field name and migrate the popup simulator away from Chinese-key access.

**Architecture:** Change both backend summary producers—`GisMapFeatureAssembler` for located features and `GisMapServiceImpl` fallback summaries—under one static contract test and focused runtime tests. Then simplify the frontend node-type formatter to consume only `summary.nodeType`, followed by cross-repository regression verification.

**Tech Stack:** Java 21+, Spring Boot, JUnit 5, AssertJ, Maven, Vue 3, TypeScript, Vitest, pnpm 11.2.2.

## Global Constraints

- Backend summary keys are English camelCase only; do not dual-write Chinese compatibility keys.
- Keep `Map<String, Object>` and `Record<string, unknown>` as the outer summary types.
- Do not change database tables, business VO fields, endpoint paths, permissions, geometry handling, or summary values.
- Modify only GIS map summary producers and their tests in `nanda-gis`, plus popup summary consumption and tests in `nanda-gis-web`.
- Preserve the user's unstaged frontend wording changes in `popup-config.ts` and `map-popup-detail-drawer.vue` and the user's unstaged `vite.config.ts` change.
- Use TDD: tests must fail for Chinese keys before production code changes.
- Use direct focused Vitest commands; `pnpm test:unit -- <file>` executes the repository-wide suite in this frontend.

---

## File Structure

- Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java`
  - Static contract preventing known Chinese summary keys in both backend producers.
- Modify `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java`
  - Runtime assertions for English located-feature summaries, including pipeline nodes.
- Modify `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
  - Runtime assertion for English summary propagation through favorites/details.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
  - Canonical English keys for nine located feature types.
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
  - Canonical English name/code keys for detail, search, relation, nearby, and favorite fallback summaries.
- Modify `nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`
  - Read only `summary.nodeType`.
- Modify `nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`
  - Remove Chinese-key compatibility expectations and assert the hard contract switch.

---

### Task 1: Enforce And Implement Backend English Summary Keys

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Produces: English-only summary keys across located and fallback map paths.
- Consumes: existing entity/VO getters and existing `summary(...)` / `searchSummary(...)` helpers.

- [ ] **Step 1: Add a failing source contract test**

Create `GisMapSummaryContractTest.java`:

```java
package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图摘要英文键契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapSummaryContractTest {

    private static final List<String> FORBIDDEN_CHINESE_KEYS = List.of(
        "企业名称", "所属园区", "所属行业", "企业编号",
        "排口名称", "所属企业", "接入河道", "排口编号",
        "应急池名称", "总容量", "应急池编号",
        "河道名称", "河道长度", "河道编号",
        "设施名称", "所属河道", "设施类型", "设施编号",
        "管网名称", "管网类型", "总长度", "管网编号",
        "节点名称", "节点类型", "节点编号",
        "设备名称", "设备类型", "健康状态", "设备编号",
        "标注名称", "标注类型", "处理状态", "可见范围"
    );

    @Test
    void mapSummaryProducersUseEnglishCamelCaseKeysOnly() throws Exception {
        Path root = repositoryRoot();
        String assembler = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java"
        ));
        String service = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java"
        ));

        FORBIDDEN_CHINESE_KEYS.forEach(key -> {
            assertThat(assembler).doesNotContain("\"" + key + "\"");
            assertThat(service).doesNotContain("\"" + key + "\"");
        });
        assertThat(assembler).contains(
            "\"enterpriseName\"", "\"outfallName\"", "\"poolName\"",
            "\"riverName\"", "\"facilityName\"", "\"pipelineName\"",
            "\"pipelineNodeName\"", "\"nodeType\"", "\"deviceName\"",
            "\"markerName\""
        );
        assertThat(service).contains(
            "searchSummary(\"enterpriseName\"",
            "searchSummary(\"pipelineNodeName\"",
            "\"enterpriseCode\"", "\"nodeCode\"", "\"deviceCode\""
        );
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
```

- [ ] **Step 2: Change runtime tests to the English contract**

In `GisMapFeatureAssemblerTest`, add `GisPipelineNodeVo` to the imports and replace existing summary assertions as follows:

```java
assertThat(feature.getSummary()).containsEntry("enterpriseName", "测试企业");
assertThat(feature.getSummary()).containsEntry("deptName", null);

assertThat(feature.getSummary()).containsEntry("deptName", "江北园区");

assertThat(feature.getSummary()).containsEntry("outfallName", "测试排口");

assertThat(feature.getSummary()).containsEntry("deptName", "1761000000000000101");

assertThat(feature.getSummary()).containsEntry("pipelineName", "测试管网");

assertThat(feature.getSummary()).containsEntry("deptName", "江北园区");
```

Add a runtime pipeline-node case:

```java
@Test
void pipelineNodeSummaryUsesEnglishKeys() {
    GisPipelineNodeVo node = new GisPipelineNodeVo();
    node.setNodeId(6L);
    node.setNodeCode("NODE-001");
    node.setPipelineNodeName("一号节点");
    node.setNodeType("INSPECTION_WELL");
    node.setLongitude(118.8D);
    node.setLatitude(32.06D);

    GisMapFeatureVo feature = GisMapFeatureAssembler.fromPipelineNodeOrNull(node, "pipeline_node");

    assertThat(feature).isNotNull();
    assertThat(feature.getSummary())
        .containsEntry("pipelineNodeName", "一号节点")
        .containsEntry("nodeType", "INSPECTION_WELL")
        .doesNotContainKeys("节点名称", "节点类型");
}
```

In `GisMapServiceImplTest`, replace the favorite assertion:

```java
assertThat(result.getSummary()).containsEntry("enterpriseName", "测试企业");
```

- [ ] **Step 3: Run backend tests and verify RED**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dtest=GisMapSummaryContractTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because production sources still contain Chinese summary keys and runtime summaries still return Chinese keys.

- [ ] **Step 4: Replace located-feature summary keys**

In `GisMapFeatureAssembler.java`, apply these exact key replacements while preserving every value expression:

```text
企业名称 -> enterpriseName
所属园区 -> deptName
所属行业 -> industry
排口名称 -> outfallName
所属企业 -> enterpriseName
接入河道 -> riverName
应急池名称 -> poolName
总容量 -> totalCapacity
河道名称 -> riverName
河道长度 -> length
设施名称 -> facilityName
所属河道 -> riverName
设施类型 -> facilityType
管网名称 -> pipelineName
管网类型 -> pipelineType
总长度 -> totalLength
节点名称 -> pipelineNodeName
节点类型 -> nodeType
设备名称 -> deviceName
设备类型 -> deviceType
健康状态 -> healthStatus
标注名称 -> markerName
标注类型 -> markerType
处理状态 -> processStatus
可见范围 -> visibilityScope
```

The enterprise block must become:

```java
Map<String, Object> summary = summary(
    "enterpriseName", enterprise.getEnterpriseName(),
    "deptName", displayDept(enterprise.getDeptName(), enterprise.getDeptId()),
    "industry", enterprise.getIndustry()
);
```

The pipeline-node block must become:

```java
Map<String, Object> summary = summary(
    "pipelineNodeName", node.getPipelineNodeName(),
    "nodeType", node.getNodeType()
);
```

- [ ] **Step 5: Replace fallback summary keys**

In every `GisMapServiceImpl.searchSummary(...)` call, apply these exact replacements:

```text
企业名称 -> enterpriseName
企业编号 -> enterpriseCode
排口名称 -> outfallName
排口编号 -> outfallCode
应急池名称 -> poolName
应急池编号 -> poolCode
河道名称 -> riverName
河道编号 -> riverCode
设施名称 -> facilityName
设施编号 -> facilityCode
管网名称 -> pipelineName
管网编号 -> pipelineCode
节点名称 -> pipelineNodeName
节点编号 -> nodeCode
设备名称 -> deviceName
设备编号 -> deviceCode
```

For example, all enterprise fallback calls must use:

```java
searchSummary(
    "enterpriseName", enterprise.getEnterpriseName(),
    "enterpriseCode", enterprise.getEnterpriseCode()
)
```

All pipeline-node fallback calls must use:

```java
searchSummary(
    "pipelineNodeName", node.getPipelineNodeName(),
    "nodeCode", node.getNodeCode()
)
```

Do not change `markerSummary(...)`; it already uses English keys.

- [ ] **Step 6: Run backend tests and verify GREEN**

Run the Maven command from Step 3.

Expected: `GisMapSummaryContractTest`, `GisMapFeatureAssemblerTest`, and `GisMapServiceImplTest` pass.

- [ ] **Step 7: Run backend map regression tests**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dtest=GisMapPolicyTest,GisMapSummaryContractTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFavoritePolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: all selected GIS map tests pass.

- [ ] **Step 8: Commit backend contract change**

```bash
git diff --check
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "refactor(gis): 统一地图摘要英文键"
```

---

### Task 2: Migrate Frontend To English Node Type Key

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`

**Interfaces:**
- Consumes: backend `summary.nodeType` contract from Task 1.
- Produces: frontend formatter with no Chinese-key dependency.

- [ ] **Step 1: Write the failing hard-switch test**

Replace the current node-type formatter test with:

```ts
it('formats pipeline node type from the English summary contract only', () => {
  expect(
    formatPipelineNodeType({
      summary: { nodeType: 'gis_pipeline_node_type-value' },
    }),
  ).toBe('gis_pipeline_node_type-label');
  expect(
    formatPipelineNodeType({
      summary: { '节点类型': 'gis_pipeline_node_type-value' },
    }),
  ).toBe('-');
  expect(formatPipelineNodeType({ summary: {} })).toBe('-');
});
```

- [ ] **Step 2: Run frontend test and verify RED**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: FAIL because the formatter still accepts `summary['节点类型']`.

- [ ] **Step 3: Remove Chinese-key fallback**

Change `formatPipelineNodeType` to:

```ts
export function formatPipelineNodeType(record: GisMapPopupSummary) {
  const value = record.summary?.nodeType;
  if (isEmpty(value)) return '-';
  return getMapPopupFieldValue(undefined, 'nodeType', value, {});
}
```

- [ ] **Step 4: Run frontend focused and regression tests**

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__ \
  src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: all selected tests pass.

- [ ] **Step 5: Verify frontend type path and dirty-file boundary**

```bash
pnpm exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \
  | rg "map-popup-simulator" || true
git diff --check
git status --short
```

Expected: no `map-popup-simulator` type diagnostics. The user's unstaged `map-popup-detail-drawer.vue`, `popup-config.ts`, and `vite.config.ts` changes remain present and untouched.

- [ ] **Step 6: Commit frontend contract migration**

```bash
git add \
  src/views/gisControl/map-popup-simulator/popup-formatters.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
git diff --cached --check
git commit -m "refactor(gis): 使用英文地图摘要键"
```

- [ ] **Step 7: Confirm user changes remain unstaged**

```bash
git status --short
git diff -- \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/popup-config.ts \
  vite.config.ts
```

Expected: only the user's pre-existing wording and Vite proxy changes remain unstaged.

---

### Task 3: Cross-Repository Contract Verification

**Files:**
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis`
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator`

**Interfaces:**
- Consumes: backend and frontend commits from Tasks 1-2.
- Produces: verified English-only contract across both repositories.

- [ ] **Step 1: Scan backend producers for forbidden Chinese keys**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
rg -n '"(企业名称|所属园区|所属行业|企业编号|排口名称|所属企业|接入河道|排口编号|应急池名称|总容量|应急池编号|河道名称|河道长度|河道编号|设施名称|所属河道|设施类型|设施编号|管网名称|管网类型|总长度|管网编号|节点名称|节点类型|节点编号|设备名称|设备类型|健康状态|设备编号|标注名称|标注类型|处理状态|可见范围)"' \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
```

Expected: no output.

- [ ] **Step 2: Scan frontend for Chinese summary access**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
rg -n "summary.*节点类型|summary\?\.\['节点类型'\]" \
  src/views/gisControl/map-popup-simulator \
  src/api/gis/map-popup-simulator
```

Expected: the only `节点类型` occurrence may be the negative compatibility test fixture; production source has no Chinese summary access.

- [ ] **Step 3: Verify commits and worktree scope**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis show --stat --oneline -1
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web show --stat --oneline -1
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check HEAD~1..HEAD
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check HEAD~1..HEAD
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
```

Expected: backend commit contains only GIS summary producers/tests; frontend commit contains only formatter/test; user frontend changes remain unstaged.

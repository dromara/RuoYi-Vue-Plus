# GIS 地图弹窗管网节点扩展列 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在地图弹窗模拟页的管网节点列表中展示合并后的 GPS 坐标、井深和管径，同时保持现有状态列并避免额外详情请求。

**Architecture:** 后端在现有管网节点地图摘要 `summary` 中增加 `wellDepth` 和 `pipeDiameter`，经纬度继续使用摘要顶层字段。前端复用现有 `formatCoordinate` 合并 GPS 坐标，新增一个只负责读取管网节点摘要数值的格式化函数，并由 `pipelineNodeColumns` 使用这些格式化函数。

**Tech Stack:** JDK 25（Maven 运行时，项目按 Java release 21 编译）、Spring Boot、JUnit 5、AssertJ、Vue 3、TypeScript、antdv-next Table、Vitest、pnpm 11。

**Execution Status:** ✅ 已完成。后端提交 `4486a035f`；前端提交 `1cd69139e`、`2328e3398`。实际执行按用户要求使用 JDK 25，并将管网节点列断言放入独立的 `map-popup-pipeline-node-columns.test.ts`，避免修改已有失败的主题测试。

## Global Constraints

- GPS 坐标合并为一列，显示顺序为经度、纬度。
- 井深和管径从 `/gis/map/relations` 返回的管网节点摘要读取。
- 不新增在线状态列；现有启用/禁用状态列保持不变。
- 坐标任一值缺失或无效时显示 `-`；井深、管径空值显示 `-`，数值 `0` 正常显示。
- 不新增逐行详情请求，不修改其他关系标签页的数据加载和列定义。
- 前端仓库位于相邻目录 `../nanda-gis-web`，后端与前端分别提交。

---

## File Map

- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java`：锁定管网节点摘要英文键和对应 VO getter。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：把井深、管径加入管网节点地图摘要。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`：验证摘要数值格式化的空值和零值行为。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`：提供管网节点摘要数值格式化函数，继续复用现有 GPS 格式化函数。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-pipeline-node-columns.test.ts`：锁定管网节点专用列标题、字段来源、GPS 合并方式和在线状态边界。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`：调整 `pipelineNodeColumns` 和专用横向滚动宽度。

### Task 1: 扩展后端管网节点地图摘要

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java:1806`

**Interfaces:**
- Consumes: `GisPipelineNodeVo#getWellDepth()`、`GisPipelineNodeVo#getPipeDiameter()`。
- Produces: `pipelineNodeSummary(GisPipelineNodeVo)` 返回包含 `wellDepth`、`pipeDiameter` 的 `Map<String, Object>`。

- [ ] **Step 1: 写入失败的后端契约断言**

在 `mapSummaryProducersUseEnglishCamelCaseKeysOnly` 的 `service` 断言中加入实际 getter 对应关系：

```java
assertThat(service).contains(
    "searchSummary(\"enterpriseName\"",
    "searchSummary(\"pipelineNodeName\"",
    "\"enterpriseCode\"", "\"nodeCode\"", "\"deviceCode\"",
    "\"wellDepth\", node.getWellDepth()",
    "\"pipeDiameter\", node.getPipeDiameter()"
);
```

- [ ] **Step 2: 运行测试并确认因摘要字段缺失而失败**

Run:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dtest=GisMapSummaryContractTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `GisMapSummaryContractTest` FAIL，失败信息指出 `GisMapServiceImpl.java` 不包含 `"wellDepth", node.getWellDepth()` 或 `"pipeDiameter", node.getPipeDiameter()`。

- [ ] **Step 3: 最小实现后端摘要字段**

将 `pipelineNodeSummary` 修改为：

```java
private Map<String, Object> pipelineNodeSummary(GisPipelineNodeVo node) {
    return searchSummary("pipelineNodeName", node.getPipelineNodeName(),
        "nodeCode", node.getNodeCode(),
        "nodeType", node.getNodeType(),
        "wellDepth", node.getWellDepth(),
        "pipeDiameter", node.getPipeDiameter()
    );
}
```

- [ ] **Step 4: 运行后端聚焦测试并确认通过**

Run:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dtest=GisMapSummaryContractTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: reactor `BUILD SUCCESS`，`GisMapSummaryContractTest` 0 failures。

- [ ] **Step 5: 提交后端契约与实现**

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSummaryContractTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
git commit -m "feat(gis): 补充管网节点地图摘要指标"
```

### Task 2: 增加前端管网节点摘要值格式化

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`

**Interfaces:**
- Consumes: `GisMapPopupSummary.summary: Record<string, unknown> | undefined`。
- Produces: `formatPipelineNodeSummaryValue(record, field): string`，其中 `field` 仅允许 `'wellDepth' | 'pipeDiameter'`。

- [ ] **Step 1: 写入失败的摘要格式化测试**

在测试导入中增加 `formatPipelineNodeSummaryValue`，并添加：

```ts
it('formats pipeline node numeric summary values without dropping zero', () => {
  const record = {
    summary: { pipeDiameter: 600, wellDepth: 0 },
  };

  expect(formatPipelineNodeSummaryValue(record, 'wellDepth')).toBe('0');
  expect(formatPipelineNodeSummaryValue(record, 'pipeDiameter')).toBe('600');
  expect(
    formatPipelineNodeSummaryValue({ summary: {} }, 'wellDepth'),
  ).toBe('-');
});
```

- [ ] **Step 2: 运行测试并确认函数缺失**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: FAIL，提示 `formatPipelineNodeSummaryValue` 未导出或不是函数。

- [ ] **Step 3: 实现最小摘要格式化函数**

在 `popup-formatters.ts` 的 `formatPipelineNodeType` 附近增加：

```ts
type PipelineNodeSummaryField = 'pipeDiameter' | 'wellDepth';

export function formatPipelineNodeSummaryValue(
  record: GisMapPopupSummary,
  field: PipelineNodeSummaryField,
) {
  const value = record.summary?.[field];
  return isEmpty(value) ? '-' : String(value);
}
```

- [ ] **Step 4: 运行格式化测试并确认通过**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: test file PASS，0 failures。

- [ ] **Step 5: 提交前端格式化函数**

Run from `../nanda-gis-web`:

```bash
git add \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/popup-formatters.ts
git commit -m "feat(gis): 增加管网节点摘要值格式化"
```

### Task 3: 调整管网节点专用表格列

**Files:**
- Create: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-pipeline-node-columns.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue:126-150`

**Interfaces:**
- Consumes: `formatCoordinate(longitude, latitude)`、`formatPipelineNodeSummaryValue(record, field)`、`formatPipelineNodeType(record)`。
- Produces: 包含节点名称、节点编号、节点类型、状态、GPS坐标、井深、管径的 `pipelineNodeColumns`。

- [ ] **Step 1: 写入失败的专用列源码测试**

在 `map-popup-base-drawer.test.ts` 增加：

```ts
it('shows combined GPS coordinates, well depth and pipe diameter for pipeline nodes', () => {
  const pipelineNodeColumnSource = source.slice(
    source.indexOf('const pipelineNodeColumns'),
    source.indexOf('const nearbyColumns'),
  );

  expect(pipelineNodeColumnSource).toContain("title: 'GPS坐标'");
  expect(pipelineNodeColumnSource).toContain("title: '井深'");
  expect(pipelineNodeColumnSource).toContain("title: '管径'");
  expect(pipelineNodeColumnSource).not.toContain("title: '经度'");
  expect(pipelineNodeColumnSource).not.toContain("title: '纬度'");
  expect(pipelineNodeColumnSource).toContain(
    'formatCoordinate(record.longitude, record.latitude)',
  );
  expect(pipelineNodeColumnSource).toContain(
    "formatPipelineNodeSummaryValue(record, 'wellDepth')",
  );
  expect(pipelineNodeColumnSource).toContain(
    "formatPipelineNodeSummaryValue(record, 'pipeDiameter')",
  );
  expect(source).toContain(
    "tab.key === 'pipelineNodes' ? 1000 : 820",
  );
});
```

- [ ] **Step 2: 运行抽屉测试并确认新列缺失**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: FAIL，提示缺少“GPS坐标”“井深”或“管径”。

- [ ] **Step 3: 导入格式化函数并替换管网节点坐标列**

将格式化函数导入调整为：

```ts
import {
  buildMapPopupBaseItems,
  classifyNodePipelines,
  formatCoordinate,
  formatPipelineNodeSummaryValue,
  formatPipelineNodeType,
} from './popup-formatters';
```

在现有状态列之后，用以下三列替换独立经纬度列：

```ts
  {
    key: 'gpsCoordinate',
    title: 'GPS坐标',
    width: 210,
    render: (_value: unknown, record: GisMapPopupSummary) =>
      formatCoordinate(record.longitude, record.latitude),
  },
  {
    key: 'wellDepth',
    title: '井深',
    width: 100,
    render: (_value: unknown, record: GisMapPopupSummary) =>
      formatPipelineNodeSummaryValue(record, 'wellDepth'),
  },
  {
    key: 'pipeDiameter',
    title: '管径',
    width: 100,
    render: (_value: unknown, record: GisMapPopupSummary) =>
      formatPipelineNodeSummaryValue(record, 'pipeDiameter'),
  },
```

将关系表格的滚动配置改为：

```vue
:scroll="{ x: tab.key === 'pipelineNodes' ? 1000 : 820 }"
```

- [ ] **Step 4: 运行前端聚焦测试和类型检查**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
pnpm typecheck
```

Expected: 两个 Vitest 文件全部 PASS；`vue-tsc` exit 0。

- [ ] **Step 5: 提交前端列调整**

Run from `../nanda-gis-web`:

```bash
git add \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
git commit -m "feat(gis): 扩展管网节点列表列"
```

### Task 4: 跨仓库最终验证

**Files:**
- Verify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Verify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`

**Interfaces:**
- Consumes: Task 1 的摘要字段和 Task 2、Task 3 的前端格式化与列定义。
- Produces: 后端关系摘要到前端表格展示的完整数据链路验证结果。

- [ ] **Step 1: 运行后端聚焦测试**

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dtest=GisMapSummaryContractTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `BUILD SUCCESS`，0 failures。

- [ ] **Step 2: 运行前端聚焦测试与类型检查**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
pnpm typecheck
```

Expected: Vitest 0 failures；`vue-tsc` exit 0。

- [ ] **Step 3: 检查补丁和仓库状态**

Run from each repository root:

```bash
git diff --check
git status --short
```

Expected: `git diff --check` 无输出；状态只包含本计划明确产生且尚未提交的文件，如所有任务均已提交则状态为空。

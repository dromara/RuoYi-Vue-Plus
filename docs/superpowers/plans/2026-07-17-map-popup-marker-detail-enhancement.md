# 地图模拟弹窗标注详情增强 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 增强地图模拟弹窗标注详情，支持现场图片预览、处理记录弹窗新增与时间轴展示、周边设施卡片和标注专属操作按钮。

**Architecture:** 复用既有地图详情、附件、标注处理记录和周边设施接口；后端只扩展 `/gis/map/nearby` 的管网候选和处理记录 VO 展示字段，不新增标注聚合接口。前端在地图模拟弹窗内新增标注专用分支和处理记录新增弹窗，保持后台标注详情页不变。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、Vue 3、TypeScript、Vitest、antdv-next `Image`/`Timeline`/`Modal`。

## Global Constraints

- 只修改地图模拟弹窗标注详情相关前端文件，不修改真实地图底座、图层绘制或定位动画。
- 后端 GIS 业务只在 `ruoyi-modules/ruoyi-gis` 内增量修改。
- 不新增数据库表、字段、索引或标注专用聚合接口。
- 标注附件继续使用 `MARKER + markerCode + MARKER_IMAGE`，不回退旧 `gis_marker_attachment` 协议。
- 管网周边距离使用管网起点/终点节点坐标的最近距离，不实现线段投影或空间索引。
- 项目使用 JDK25，Maven 测试也使用 JDK25。

---

## File Structure

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：扩展 nearby 管网候选，按端点距离生成周边结果。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerProcessRecordVo.java`：增加 `processUserName` 翻译字段。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`：增加管网周边查询测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java`：增加处理记录 VO 展示字段策略测试。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`：实现标注图片墙、时间轴、周边设施卡片和操作按钮。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/marker-process-record-modal.vue`：新增标注处理记录弹窗。
- `../nanda-gis-web/src/api/gis/marker/model.d.ts`：补充 `processUserName` 和可选 `processTime` 表单字段类型。
- `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts`：新增标注弹窗源码契约测试。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase2/README.md`、`.codex/skills/gis/SKILL.md`、`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：完成后更新台账和复盘。

---

### Task 1: 后端周边管网与处理人字段

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerProcessRecordVo.java`

**Interfaces:**
- Consumes: `GisMapNearbyBo.bizTypes`, `GisPipelineVo.startNode/endNode`, `GisMarkerProcessRecordVo.processUserId`.
- Produces: `/gis/map/nearby` 返回 `PIPELINE` 周边项；`GisMarkerProcessRecordVo.processUserName?: String`。

- [ ] **Step 1: Write failing backend tests**

在 `GisMapServiceImplTest` 增加：

```java
@Test
void queryNearbyReturnsPipelinesByEndpointDistanceWhenRequested() {
    GisPipelineNodeVo nearStart = pipelineNode(101L, "PN-101", "近端点", 118.796877D, 32.060255D);
    GisPipelineNodeVo farEnd = pipelineNode(102L, "PN-102", "远端点", 118.900000D, 32.100000D);
    GisPipelineVo pipeline = pipeline(10L, "PL-010", "周边管网");
    pipeline.setStartNodeId("PN-101");
    pipeline.setEndNodeId("PN-102");
    pipeline.setStartNode(nearStart);
    pipeline.setEndNode(farEnd);
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
    when(pipelineNodeMapper.selectVoByNodeCode("PN-101")).thenReturn(nearStart);
    when(pipelineNodeMapper.selectVoByNodeCode("PN-102")).thenReturn(farEnd);

    GisMapNearbyBo bo = new GisMapNearbyBo();
    bo.setLongitude(118.796900D);
    bo.setLatitude(32.060260D);
    bo.setRadiusMeters(100);
    bo.setBizTypes(List.of("PIPELINE"));

    GisMapNearbyResultVo result = service.queryNearby(bo);

    assertThat(result.getGroups()).hasSize(1);
    assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("PIPELINE");
    assertThat(result.getGroups().getFirst().getItems())
        .extracting(GisMapNearbyItemVo::getCode)
        .containsExactly("PL-010");
    assertThat(result.getGroups().getFirst().getItems().getFirst().getDistanceMeters()).isLessThan(10D);
}
```

在 `GisMarkerPolicyTest` 增加：

```java
@Test
void markerProcessRecordVoTranslatesProcessUserName() throws Exception {
    Field field = GisMarkerProcessRecordVo.class.getDeclaredField("processUserName");
    assertThat(field.getType()).isEqualTo(String.class);
    Translation translation = field.getAnnotation(Translation.class);
    assertThat(translation.type()).isEqualTo(TransConstant.USER_ID_TO_NAME);
    assertThat(translation.mapper()).isEqualTo("processUserId");
}
```

- [ ] **Step 2: Run tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMarkerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: fails because `processUserName` does not exist and nearby currently excludes `PIPELINE`.

- [ ] **Step 3: Implement backend minimal code**

Update `GisMarkerProcessRecordVo`:

```java
/**
 * 处理人姓名。
 */
@Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "processUserId")
private String processUserName;
```

Update `GisMapServiceImpl`:

```java
case PIPELINE -> nearbyPipelineCandidates(includeDisabled);
```

Add helpers:

```java
private List<GisMapSearchItemVo> nearbyPipelineCandidates(boolean includeDisabled) {
    return safeList(pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
        .eq(!includeDisabled, GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
        .peek(this::enrichPipelineEndpoints)
        .filter(this::hasPipelineNearbyAnchor)
        .map(this::pipelineSearchItem)
        .toList();
}

private boolean hasPipelineNearbyAnchor(GisPipelineVo pipeline) {
    return pipeline != null && pipelineNearbyAnchors(pipeline).stream().anyMatch(this::isValidNearbyAnchor);
}
```

Add `PIPELINE` to `nearbyBizTypes` supported list.

- [ ] **Step 4: Run backend tests to verify GREEN**

Run the same Maven command from Step 2.

Expected: `GisMapServiceImplTest,GisMarkerPolicyTest` pass.

---

### Task 2: 前端标注弹窗专用 UI

**Files:**
- Create: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/marker-process-record-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `../nanda-gis-web/src/api/gis/marker/model.d.ts`

**Interfaces:**
- Consumes: `attachmentList`, `markerProcessRecordList`, `markerProcessRecordAdd`, `mapPopupNearby`.
- Produces: 标注专用现场图片墙、处理记录 Timeline、新增处理记录弹窗、周边设施卡片和操作按钮。

- [ ] **Step 1: Write failing frontend source-contract tests**

Create `marker-detail-drawer.test.ts` with assertions:

```ts
it('renders marker site images with sorted preview thumbnails', () => {
  const source = drawerSource();
  expect(source).toContain("import { attachmentList } from '@/api/gis/attachment'");
  expect(source).toContain('markerSiteImages');
  expect(source).toContain('loadMarkerSiteImages');
  expect(source).toContain("bizType: 'MARKER'");
  expect(source).toContain("attachmentType: 'MARKER_IMAGE'");
  expect(source).toContain('sortMarkerAttachmentsByUploadTime');
  expect(source).toContain('<Image');
  expect(source).toContain(':src="image.fileUrl"');
  expect(source).toContain(':fallback="image.thumbnailUrl"');
  expect(source).toContain(':width="80"');
  expect(source).toContain(':height="80"');
});

it('uses modal add and Timeline for marker process records', () => {
  const source = drawerSource();
  const modalSource = markerProcessModalSource();
  expect(source).toContain('Timeline');
  expect(source).toContain('markerProcessRecords');
  expect(source).toContain('loadMarkerProcessRecords');
  expect(source).toContain('handleOpenMarkerProcessRecordModal');
  expect(source).toContain('MarkerProcessRecordModal');
  expect(source).not.toContain('<MarkerProcessRecordPanel');
  expect(modalSource).toContain('markerProcessRecordAdd');
  expect(modalSource).toContain('<BasicModal');
  expect(modalSource).toContain('<DatePicker');
  expect(modalSource).toContain('处理后状态');
});

it('renders marker nearby facilities as cards and marker-specific actions', () => {
  const source = drawerSource();
  const markerActionBlock = source.slice(
    source.indexOf("detail?.bizType === 'MARKER'"),
    source.indexOf("detail?.bizType === 'OUTFALL'"),
  );
  expect(source).toContain('markerNearbyGroups');
  expect(source).toContain('getMarkerNearbyCardFields');
  expect(source).toContain('mapPopupNearby');
  expect(source).toContain('周边设施');
  expect(markerActionBlock).toContain('编辑');
  expect(markerActionBlock).toContain('删除');
  expect(markerActionBlock).toContain('收藏');
  expect(markerActionBlock).toContain('刷新数据');
  expect(markerActionBlock).toContain('查看地图定位');
  expect(markerActionBlock).not.toContain('查看业务详情');
  expect(markerActionBlock).not.toContain('模拟定位');
});
```

- [ ] **Step 2: Run frontend test to verify RED**

Run in `../nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts
```

Expected: fails because the new test file expectations are not implemented.

- [ ] **Step 3: Create marker process record modal**

Create `marker-process-record-modal.vue` using `useVbenModal`, `Form`, `DatePicker`, `Select`, `Input`, `markerProcessRecordAdd`, and emit `reload` after save. Validate `processContent` and `afterStatus` before submit.

- [ ] **Step 4: Implement marker drawer state and loaders**

In `map-popup-detail-drawer.vue` add refs:

```ts
const markerSiteImages = ref<GisAttachmentVO[]>([]);
const markerSiteImageLoading = ref(false);
const markerProcessRecords = ref<GisMarkerProcessRecordVO[]>([]);
const markerProcessRecordLoading = ref(false);
```

Add loaders:

```ts
async function loadMarkerSiteImages() {
  if (detail.value?.bizType !== 'MARKER' || !attachmentBizId.value) {
    markerSiteImages.value = [];
    return;
  }
  markerSiteImageLoading.value = true;
  try {
    markerSiteImages.value = sortMarkerAttachmentsByUploadTime(await attachmentList({
      attachmentType: 'MARKER_IMAGE',
      bizId: attachmentBizId.value,
      bizType: 'MARKER',
    }));
  } finally {
    markerSiteImageLoading.value = false;
  }
}
```

Add `loadMarkerProcessRecords`, `sortMarkerAttachmentsByUploadTime`, `getMarkerNearbyCardFields`, and modal open handler.

- [ ] **Step 5: Replace marker tab rendering**

For marker `attachments`, render image cards with `Image`. For marker `operationRecords`, render a `Timeline :items="markerProcessTimelineItems"` or direct `Timeline` usage following antdv-next current API. For marker `markerRelations`, render nearby groups as card list and label it as 周边设施.

- [ ] **Step 6: Add marker action branch**

Add a `detail?.bizType === 'MARKER'` footer branch before `OUTFALL` with edit/delete/favorite/refresh/locate buttons and correct permissions.

- [ ] **Step 7: Run frontend tests to verify GREEN**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts
```

Expected: selected tests pass.

---

### Task 3: 验证、台账与收口

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: implemented backend/frontend changes and verification outputs.
- Produces: updated GIS design change record, phase 2 validation record, and lessons learned.

- [ ] **Step 1: Run full focused verification**

Backend:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMarkerPolicyTest,GisMapNearbyPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
```

Frontend:

```bash
cd ../nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/marker-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts
pnpm exec eslint src/views/gisControl/map-popup-simulator src/api/gis/marker src/api/gis/attachment
git diff --check
```

- [ ] **Step 2: Update design change and phase records**

Append `GIS-CHANGE-0080` to `docs/superpowers/GIS-DESIGN-CHANGES.md` describing marker popup enhancement, backend nearby pipeline support, and verification commands. Append one validation row to `docs/superpowers/gis-phase2/README.md`.

- [ ] **Step 3: Update skill memory files**

Append current progress to `.codex/skills/gis/SKILL.md` and add a four-part pitfall entry to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-07-17 标注地图弹窗关联设施不是直接关系，而是周边要素

**现象**：标注详情页签如果复用 `/gis/map/relations`，只能展示直接关系，无法满足周边管网、排口、节点等设施展示。

**根因**：标注点本身没有稳定的业务直接关系模型，产品语义是空间周边设施；而 `/gis/map/nearby` 历史上只返回点要素，排除了管网线要素。

**解决方案**：标注弹窗关联设施页签改用 `/gis/map/nearby` 卡片展示；后端 nearby 将管网作为候选时用起终点节点坐标计算最近距离，缺有效端点坐标的管网不返回。

**相关文件**：`GisMapServiceImpl.java`、`map-popup-detail-drawer.vue`
```

- [ ] **Step 4: Final status check**

Run:

```bash
git status --porcelain=v1
git -C ../nanda-gis-web status --porcelain=v1
```

Expected: only intended files changed.

## Plan Self-Review

- Spec coverage: Task 1 covers backend field and nearby pipeline support; Task 2 covers all marker drawer UI requirements; Task 3 covers verification and GIS台账。
- Placeholder scan: no TBD/TODO placeholders; each task has exact files and commands.
- Type consistency: frontend uses existing `GisAttachmentVO`, `GisMarkerProcessRecordVO`, `GisMapPopupNearbyGroup`; backend uses existing VO/BO names and mapper services.

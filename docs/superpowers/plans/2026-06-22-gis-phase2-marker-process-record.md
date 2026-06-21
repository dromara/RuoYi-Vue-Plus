# GIS Marker Process Record Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建设 GIS 二期第 8 步标注处理记录后端接口，并让标注状态变化保留处理记录审计。

**Architecture:** 新增 `gis_marker_process_record` 独立 CRUD 读写分层，处理记录服务通过 `IGisMarkerService.queryById(markerId)` 复用标注点数据权限和存在性校验。新增处理记录会写入 before/after 状态并更新标注点状态，既有 `/gis/marker/status` 保持协议不变但委托处理记录服务写默认记录。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、JUnit 5、Mockito、AssertJ、RuoYi-Plus 权限与审计注解。

## Global Constraints

- 默认使用中文注释、中文文档和中文提交信息。
- GIS 业务只修改 `ruoyi-modules/ruoyi-gis`、`script/sql/gis.sql`、`docs/superpowers` 和 `.codex/skills/gis`。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗或移动端页面代码。
- 新 Java 类必须包含类注释和 `@author Liu Hao`。
- Java 字段和方法必须有 JavaDoc。
- 新表必须使用 `gis_` 前缀，表和字段必须有中文注释。
- 除金额或高精度计算外，GIS 小数字段避免使用 `decimal`。
- 新枚举字段必须有对应 `*Enum`；本步复用 `GisMarkerProcessStatusEnum`，不新增枚举。
- 必须遵守 TDD：先写失败测试并确认 RED，再写生产代码，再 GREEN。
- Maven 使用 JDK25：`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。

---

## 任务总览

| 任务 | 内容 | 状态 |
| --- | --- | --- |
| Task 1 | 处理记录接口契约、模型契约和 SQL 契约 RED/GREEN | ✅ 已完成 |
| Task 2 | 处理记录服务新增记录并同步状态 RED/GREEN | ✅ 已完成 |
| Task 3 | 标注状态接口自动写处理记录 RED/GREEN | ✅ 已完成 |
| Task 4 | 文档台账、全局变更、最终验证和提交 | ✅ 已完成 |

### Task 1: 处理记录接口与 SQL 契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarkerProcessRecord.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerProcessRecordBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerProcessRecordVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerProcessRecordMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerProcessRecordService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerProcessRecordController.java`
- Modify: `script/sql/gis.sql`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerProcessRecordPolicyTest.java`

**Interfaces:**
- Produces: `IGisMarkerProcessRecordService.queryListByMarkerId(Long markerId): List<GisMarkerProcessRecordVo>`
- Produces: `IGisMarkerProcessRecordService.insertByBo(GisMarkerProcessRecordBo bo): Boolean`
- Produces: `GisMarkerProcessRecordController.list(Long markerId): R<List<GisMarkerProcessRecordVo>>`
- Produces: `GisMarkerProcessRecordController.add(Long markerId, GisMarkerProcessRecordBo bo): R<Void>`

- [x] **Step 1: Write the failing policy test**

Create `GisMarkerProcessRecordPolicyTest` with assertions for routes, permissions, model fields, service contract, mapper base type, and SQL text:

```java
Method list = GisMarkerProcessRecordController.class.getDeclaredMethod("list", Long.class);
assertThat(list.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:processRecord:list");
assertThat(list.getAnnotation(GetMapping.class).value())
    .containsExactly("/{markerId}/process-records");

Method add = GisMarkerProcessRecordController.class.getDeclaredMethod(
    "add",
    Long.class,
    GisMarkerProcessRecordBo.class
);
assertThat(add.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:processRecord:add");
assertThat(add.getAnnotation(PostMapping.class).value())
    .containsExactly("/{markerId}/process-record");

assertThat(GisMarkerProcessRecord.class.getDeclaredField("recordId").getType()).isEqualTo(Long.class);
assertThat(GisMarkerProcessRecord.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
assertThat(GisMarkerProcessRecord.class.getDeclaredField("processTime").getType()).isEqualTo(LocalDateTime.class);
assertThat(IGisMarkerProcessRecordService.class
    .getDeclaredMethod("queryListByMarkerId", Long.class).getReturnType()).isEqualTo(List.class);
assertThat(GisMarkerProcessRecordMapper.class.getInterfaces()[0].getSimpleName())
    .isEqualTo("BaseMapperPlus");

String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
assertThat(sql).contains("create table gis_marker_process_record");
assertThat(sql).contains("comment = 'GIS标注处理记录表'");
assertThat(sql).contains("gis:marker:processRecord:list");
assertThat(sql).contains("gis:marker:processRecord:add");
```

- [x] **Step 2: Run the policy test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compilation fails because `GisMarkerProcessRecordController` and related model/service classes do not exist.

- [x] **Step 3: Implement the minimal contracts**

Create the domain, BO and VO with these fields: `recordId`、`markerId`、`processUserId`、`processTime`、`processContent`、`processResult`、`beforeStatus`、`afterStatus`、`remark`。

Create mapper:

```java
@Mapper
public interface GisMarkerProcessRecordMapper extends BaseMapperPlus<GisMarkerProcessRecord, GisMarkerProcessRecordVo> {
}
```

Create service interface:

```java
List<GisMarkerProcessRecordVo> queryListByMarkerId(Long markerId);

Boolean insertByBo(GisMarkerProcessRecordBo bo);
```

Create controller under `@RequestMapping("/gis/marker")` with list and add routes from the test.

Append `gis_marker_process_record` table and two button permissions to `script/sql/gis.sql` with Chinese comments.

- [x] **Step 4: Run the policy test to verify GREEN**

Run the same Maven command as Step 2.

Expected: `GisMarkerProcessRecordPolicyTest` passes.

- [x] **Step 5: Commit Task 1**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerProcessRecordPolicyTest.java
git commit -m "新增GIS标注处理记录接口契约"
```

### Task 2: 处理记录新增服务

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImplTest.java`

**Interfaces:**
- Consumes: `IGisMarkerService.queryById(Long markerId): GisMarkerVo`
- Consumes: `IGisMarkerService.updateStatus(Long markerId, String processStatus): Boolean`
- Produces: `GisMarkerProcessRecordServiceImpl.insertByBo(GisMarkerProcessRecordBo bo): Boolean`

- [x] **Step 1: Write the failing service tests**

Create tests covering success and validation:

```java
when(markerService.queryById(1L)).thenReturn(markerVo("PENDING"));
when(recordMapper.insert(any(GisMarkerProcessRecord.class))).thenReturn(1);
when(markerService.updateStatus(1L, "PROCESSING")).thenReturn(true);

GisMarkerProcessRecordBo bo = buildBo();
bo.setMarkerId(1L);
bo.setAfterStatus("PROCESSING");
bo.setProcessContent("已派发处理");
bo.setProcessUserId(null);
bo.setProcessTime(null);

Boolean result = service.insertByBo(bo);

assertThat(result).isTrue();
ArgumentCaptor<GisMarkerProcessRecord> captor = ArgumentCaptor.forClass(GisMarkerProcessRecord.class);
verify(recordMapper).insert(captor.capture());
assertThat(captor.getValue().getBeforeStatus()).isEqualTo("PENDING");
assertThat(captor.getValue().getAfterStatus()).isEqualTo("PROCESSING");
assertThat(captor.getValue().getProcessUserId()).isEqualTo(0L);
assertThat(captor.getValue().getProcessTime()).isNotNull();
verify(markerService).updateStatus(1L, "PROCESSING");
```

Add failures for:

```java
assertThatThrownBy(() -> service.insertByBo(null)).hasMessage("处理记录不能为空");
assertThatThrownBy(() -> service.insertByBo(boWithoutMarkerId)).hasMessage("标注点ID不能为空");
assertThatThrownBy(() -> service.insertByBo(boWithoutContent)).hasMessage("处理内容不能为空");
assertThatThrownBy(() -> service.insertByBo(boWithBadStatus)).hasMessage("处理后状态不正确");
assertThatThrownBy(() -> service.insertByBo(boWhenMarkerMissing)).hasMessage("标注点不存在或无权访问");
```

- [x] **Step 2: Run the service test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compilation fails because `GisMarkerProcessRecordServiceImpl` does not exist, or the test fails because behavior is missing.

- [x] **Step 3: Implement the minimal service**

Create `GisMarkerProcessRecordServiceImpl` with constructor dependencies:

```java
private final GisMarkerProcessRecordMapper recordMapper;
private final IGisMarkerService markerService;
```

Implementation rules:

```java
GisMarkerVo marker = markerService.queryById(bo.getMarkerId());
if (marker == null) {
    throw new ServiceException("标注点不存在或无权访问");
}
GisMarkerProcessRecord add = MapstructUtils.convert(bo, GisMarkerProcessRecord.class);
add.setBeforeStatus(marker.getProcessStatus());
fillDefaultsBeforeInsert(add);
boolean saved = recordMapper.insert(add) > 0;
if (!saved) {
    throw new ServiceException("处理记录保存失败");
}
Boolean updated = markerService.updateStatus(add.getMarkerId(), add.getAfterStatus());
if (!Boolean.TRUE.equals(updated)) {
    throw new ServiceException("标注处理状态更新失败");
}
return true;
```

Query list should validate marker existence, then call `recordMapper.selectVoList(...)` ordered by `processTime` and `recordId` descending.

Register `GisMarkerProcessRecordBo -> GisMarkerProcessRecord` in `GisTestConverterFactory`.

- [x] **Step 4: Run the service test to verify GREEN**

Run the same Maven command as Step 2.

Expected: `GisMarkerProcessRecordServiceImplTest` passes.

- [x] **Step 5: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java
git commit -m "实现GIS标注处理记录服务"
```

### Task 3: 标注状态接口联动处理记录

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerProcessRecordService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerProcessRecordServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`

**Interfaces:**
- Produces: `IGisMarkerService.updateStatusDirect(Long markerId, String processStatus): Boolean`
- Produces: `IGisMarkerProcessRecordService.insertStatusChangeRecord(Long markerId, String afterStatus): Boolean`
- Consumes: `IGisMarkerProcessRecordService.insertStatusChangeRecord(Long markerId, String afterStatus): Boolean`

- [x] **Step 1: Write the failing status linkage test**

Modify `GisMarkerServiceImplTest` configuration to inject `IGisMarkerProcessRecordService` mock into `GisMarkerServiceImpl`.

Add:

```java
when(processRecordService.insertStatusChangeRecord(1L, "PROCESSING")).thenReturn(true);

Boolean result = service.updateStatus(1L, "PROCESSING");

assertThat(result).isTrue();
verify(processRecordService).insertStatusChangeRecord(1L, "PROCESSING");
verify(markerMapper, never()).updateById(any(GisMarker.class));
```

Also add direct update coverage:

```java
when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

Boolean result = service.updateStatusDirect(1L, "PROCESSING");

assertThat(result).isTrue();
verify(markerMapper).updateById(any(GisMarker.class));
```

- [x] **Step 2: Run marker service test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: fails because `updateStatusDirect` and process record dependency do not exist.

- [x] **Step 3: Implement status linkage**

Change `GisMarkerServiceImpl` dependencies:

```java
private final GisMarkerMapper markerMapper;
private final IGisMarkerProcessRecordService processRecordService;
```

Update methods:

```java
public Boolean updateStatus(Long markerId, String processStatus) {
    if (markerId == null) {
        throw new ServiceException("标注点ID不能为空");
    }
    validProcessStatus(processStatus);
    return processRecordService.insertStatusChangeRecord(markerId, processStatus);
}

public Boolean updateStatusDirect(Long markerId, String processStatus) {
    if (markerId == null) {
        throw new ServiceException("标注点ID不能为空");
    }
    validProcessStatus(processStatus);
    GisMarker update = new GisMarker();
    update.setMarkerId(markerId);
    update.setProcessStatus(processStatus);
    return markerMapper.updateById(update) > 0;
}
```

In `GisMarkerProcessRecordServiceImpl.insertByBo`, call `markerService.updateStatusDirect(...)` instead of `markerService.updateStatus(...)` to avoid recursion.

Implement `insertStatusChangeRecord` to build a BO:

```java
bo.setMarkerId(markerId);
bo.setAfterStatus(afterStatus);
bo.setProcessContent("更新标注处理状态");
bo.setProcessResult("状态更新为" + GisMarkerProcessStatusEnum.getInfoByCode(afterStatus));
return insertByBo(bo);
```

If the enum lacks an info lookup method, add `getInfoByCode(String code)` to `GisMarkerProcessStatusEnum` and cover it in existing enum policy assertions.

- [x] **Step 4: Run marker and process-record service tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerServiceImplTest,GisMarkerProcessRecordServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 4 个测试类通过。

- [x] **Step 5: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "联动GIS标注状态处理记录"
```

### Task 4: 文档台账与最终验收

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Optional modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: commits from Task 1-3.
- Produces: 第 8 步台账记录、全局设计变更记录和最终验收证据。

- [x] **Step 1: Update docs**

Add a new GIS design change item:

```md
### GIS-CHANGE-0030：GIS 二期第 8 步标注处理记录后端接口
```

Update phase2 README:

```md
| 移动标注 | 第 8 步标注处理记录后端接口 | 新增 `gis_marker_process_record` 表、处理记录列表/新增接口，并让标注状态更新自动写入处理记录；标注图片和移动端页面后续单独设计 | [设计](../specs/2026-06-22-gis-phase2-marker-process-record-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-process-record.md) / [GIS-CHANGE-0030](../GIS-DESIGN-CHANGES.md) | ... | ... | ✅ 已完成 |
```

Update `.codex/skills/gis/SKILL.md` 当前进度 with one bullet for 2026-06-22.

Only append `GIS-INTEGRATION-PITFALLS.md` if implementation reveals a new durable pitfall.

- [x] **Step 2: Run final verification**

Run:

```bash
git diff --check
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: diff check has no output, Maven target tests pass with 0 failures and 0 errors.

- [x] **Step 3: Commit docs and final polish**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS标注处理记录文档"
```

If `GIS-INTEGRATION-PITFALLS.md` was not changed, omit it from `git add`.

- [x] **Step 4: Report final status**

Report:

- Completed commits.
- Final verification command and pass count.
- Any residual risk, especially that marker images and mobile pages remain out of scope.

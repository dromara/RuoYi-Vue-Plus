# GIS Marker Attachment Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建设 GIS 二期第 9 步标注图片后端接口，支持标注图片上传、列表、鉴权下载和删除。

**Architecture:** 新增 `gis_marker_attachment` 业务表保存标注点与 OSS 对象的绑定关系，文件内容继续复用系统 `ISysOssService` 上传、下载和删除。所有列表、上传、下载、删除都先通过 `IGisMarkerService.queryById(markerId)` 校验标注点存在和访问权限，再处理附件业务。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、JUnit 5、Mockito、AssertJ、RuoYi-Plus OSS 与权限注解。

## Global Constraints

- 默认使用中文注释、中文文档和中文提交信息。
- GIS 业务只修改 `ruoyi-modules/ruoyi-gis`、`script/sql/gis.sql`、`docs/superpowers` 和 `.codex/skills/gis`。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗或移动端页面代码。
- 新 Java 类必须包含类注释和 `@author Liu Hao`。
- Java 字段和方法必须有 JavaDoc。
- 新表必须使用 `gis_` 前缀，表和字段必须有中文注释。
- 除金额或高精度计算外，GIS 小数字段避免使用 `decimal`。
- 新枚举字段必须有对应 `*Enum`；本步不新增枚举，附件状态沿用 GIS 通用状态字符串。
- 必须遵守 TDD：先写失败测试并确认 RED，再写生产代码，再 GREEN。
- Maven 使用 JDK25：`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。

---

## 任务总览

| 任务 | 内容 | 状态 |
| --- | --- | --- |
| Task 1 | 标注图片接口契约、模型契约和 SQL 契约 RED/GREEN | ✅ 已完成，提交 `c73b8042d` |
| Task 2 | 标注图片上传和列表服务 RED/GREEN | ✅ 已完成，提交 `a47f42dcc` |
| Task 3 | 标注图片鉴权下载和删除服务 RED/GREEN | ✅ 已完成，提交 `e615fc612` |
| Task 4 | 文档台账、全局变更、复盘、最终验证和提交 | ✅ 已完成 |

### Task 1: 标注图片接口与 SQL 契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarkerAttachment.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerAttachmentBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerAttachmentVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerAttachmentMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerAttachmentService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerAttachmentController.java`
- Modify: `script/sql/gis.sql`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerAttachmentPolicyTest.java`

**Interfaces:**
- Produces: `IGisMarkerAttachmentService.queryListByMarkerId(Long markerId): List<GisMarkerAttachmentVo>`
- Produces: `IGisMarkerAttachmentService.upload(Long markerId, MultipartFile file): GisMarkerAttachmentVo`
- Produces: `IGisMarkerAttachmentService.download(Long attachmentId): ResponseEntity<byte[]>`
- Produces: `IGisMarkerAttachmentService.deleteWithValidByIds(Collection<Long> attachmentIds): Boolean`
- Produces: `GisMarkerAttachmentController.list(Long markerId): R<List<GisMarkerAttachmentVo>>`
- Produces: `GisMarkerAttachmentController.upload(Long markerId, MultipartFile file): R<GisMarkerAttachmentVo>`
- Produces: `GisMarkerAttachmentController.download(Long attachmentId): ResponseEntity<byte[]>`
- Produces: `GisMarkerAttachmentController.remove(Long[] attachmentIds): R<Void>`

- [ ] **Step 1: Write the failing policy test**

Create `GisMarkerAttachmentPolicyTest` with these assertions:

```java
Method list = GisMarkerAttachmentController.class.getDeclaredMethod("list", Long.class);
assertThat(list.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:attachment:list");
assertThat(list.getAnnotation(GetMapping.class).value())
    .containsExactly("/{markerId}/attachments");

Method upload = GisMarkerAttachmentController.class.getDeclaredMethod("upload", Long.class, MultipartFile.class);
assertThat(upload.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:attachment:upload");
assertThat(upload.getAnnotation(PostMapping.class).value())
    .containsExactly("/{markerId}/attachments");
assertThat(upload.getAnnotation(PostMapping.class).consumes())
    .containsExactly(MediaType.MULTIPART_FORM_DATA_VALUE);

Method download = GisMarkerAttachmentController.class.getDeclaredMethod("download", Long.class);
assertThat(download.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:attachment:download");
assertThat(download.getAnnotation(GetMapping.class).value())
    .containsExactly("/attachments/{attachmentId}/download");

Method remove = GisMarkerAttachmentController.class.getDeclaredMethod("remove", Long[].class);
assertThat(remove.getAnnotation(SaCheckPermission.class).value())
    .containsExactly("gis:marker:attachment:remove");
assertThat(remove.getAnnotation(DeleteMapping.class).value())
    .containsExactly("/attachments/{attachmentIds}");
```

Add model and SQL assertions:

```java
assertThat(GisMarkerAttachment.class.getDeclaredField("attachmentId").getType()).isEqualTo(Long.class);
assertThat(GisMarkerAttachment.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
assertThat(GisMarkerAttachment.class.getDeclaredField("ossId").getType()).isEqualTo(Long.class);
assertThat(GisMarkerAttachment.class.getDeclaredField("fileSize").getType()).isEqualTo(Long.class);
assertThat(GisMarkerAttachment.class.getDeclaredField("uploadTime").getType()).isEqualTo(LocalDateTime.class);
assertThat(GisMarkerAttachmentVo.class.getDeclaredField("downloadUrl").getType()).isEqualTo(String.class);
assertThat(GisMarkerAttachmentMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("BaseMapperPlus");
assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("queryListByMarkerId", Long.class).getReturnType())
    .isEqualTo(List.class);
assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("upload", Long.class, MultipartFile.class).getReturnType())
    .isEqualTo(GisMarkerAttachmentVo.class);
assertThat(IGisMarkerAttachmentService.class.getDeclaredMethod("download", Long.class).getReturnType())
    .isEqualTo(ResponseEntity.class);

String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
assertThat(sql).contains("create table gis_marker_attachment");
assertThat(sql).contains("comment = 'GIS标注图片表'");
assertThat(sql).contains("comment 'OSS对象ID'");
assertThat(sql).contains("gis:marker:attachment:list");
assertThat(sql).contains("gis:marker:attachment:upload");
assertThat(sql).contains("gis:marker:attachment:download");
assertThat(sql).contains("gis:marker:attachment:remove");
```

- [ ] **Step 2: Run the policy test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compilation fails because `GisMarkerAttachmentController` and related model/service classes do not exist.

- [ ] **Step 3: Implement the minimal contracts**

Create domain, BO and VO with these fields:

`attachmentId`、`markerId`、`ossId`、`fileName`、`fileUrl`、`thumbnailUrl`、`fileSize`、`contentType`、`watermarkText`、`uploadUserId`、`uploadTime`、`sortOrder`、`status`、`remark`。

Add `downloadUrl` only to `GisMarkerAttachmentVo`.

Create mapper:

```java
@Mapper
public interface GisMarkerAttachmentMapper extends BaseMapperPlus<GisMarkerAttachment, GisMarkerAttachmentVo> {
}
```

Create service interface:

```java
List<GisMarkerAttachmentVo> queryListByMarkerId(Long markerId);

GisMarkerAttachmentVo upload(Long markerId, MultipartFile file);

ResponseEntity<byte[]> download(Long attachmentId);

Boolean deleteWithValidByIds(Collection<Long> attachmentIds);
```

Create controller under `@RequestMapping("/gis/marker")`:

```java
@SaCheckPermission("gis:marker:attachment:list")
@GetMapping("/{markerId}/attachments")
public R<List<GisMarkerAttachmentVo>> list(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId) {
    return R.ok(attachmentService.queryListByMarkerId(markerId));
}

@SaCheckPermission("gis:marker:attachment:upload")
@Log(title = "GIS标注图片", businessType = BusinessType.INSERT)
@RepeatSubmit
@PostMapping(value = "/{markerId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public R<GisMarkerAttachmentVo> upload(@NotNull(message = "标注点ID不能为空") @PathVariable Long markerId,
                                       @RequestPart("file") MultipartFile file) {
    return R.ok(attachmentService.upload(markerId, file));
}

@SaCheckPermission("gis:marker:attachment:download")
@GetMapping("/attachments/{attachmentId}/download")
public ResponseEntity<byte[]> download(@NotNull(message = "标注图片ID不能为空") @PathVariable Long attachmentId) {
    return attachmentService.download(attachmentId);
}

@SaCheckPermission("gis:marker:attachment:remove")
@Log(title = "GIS标注图片", businessType = BusinessType.DELETE)
@DeleteMapping("/attachments/{attachmentIds}")
public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] attachmentIds) {
    return toAjax(attachmentService.deleteWithValidByIds(List.of(attachmentIds)));
}
```

Append `gis_marker_attachment` table and four button permissions to `script/sql/gis.sql` with Chinese comments.

- [ ] **Step 4: Run the policy test to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `GisMarkerAttachmentPolicyTest` passes.

- [ ] **Step 5: Commit Task 1**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerAttachmentPolicyTest.java
git commit -m "新增GIS标注图片接口契约"
```

### Task 2: 标注图片上传和列表服务

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java`

**Interfaces:**
- Consumes: `IGisMarkerService.queryById(Long markerId): GisMarkerVo`
- Consumes: `ISysOssService.upload(MultipartFile file, SysOssExt ossExt): SysOssVo`
- Consumes: `ISysOssService.deleteWithValidByIds(Collection<Long> ids, Boolean isValid): Boolean`
- Produces: `GisMarkerAttachmentServiceImpl.queryListByMarkerId(Long markerId): List<GisMarkerAttachmentVo>`
- Produces: `GisMarkerAttachmentServiceImpl.upload(Long markerId, MultipartFile file): GisMarkerAttachmentVo`

- [ ] **Step 1: Write the failing service tests**

Create `GisMarkerAttachmentServiceImplTest` with a light Spring config that mocks `GisMarkerAttachmentMapper`、`IGisMarkerService` and `ISysOssService`.

Add upload success test:

```java
when(markerService.queryById(1L)).thenReturn(markerVo());
when(attachmentMapper.countByMarkerId(1L)).thenReturn(0L);
when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo());
when(attachmentMapper.insert(any(GisMarkerAttachment.class))).thenAnswer(invocation -> {
    GisMarkerAttachment attachment = invocation.getArgument(0);
    attachment.setAttachmentId(10L);
    return 1;
});

GisMarkerAttachmentVo result = service.upload(1L, imageFile("site.jpg", "image/jpeg", 128));

assertThat(result.getAttachmentId()).isEqualTo(10L);
assertThat(result.getMarkerId()).isEqualTo(1L);
assertThat(result.getOssId()).isEqualTo(99L);
assertThat(result.getFileName()).isEqualTo("site.jpg");
assertThat(result.getDownloadUrl()).isEqualTo("/gis/marker/attachments/10/download");
ArgumentCaptor<SysOssExt> extCaptor = ArgumentCaptor.forClass(SysOssExt.class);
verify(ossService).upload(any(MultipartFile.class), extCaptor.capture());
assertThat(extCaptor.getValue().getBizType()).isEqualTo("gis_marker_attachment");
assertThat(extCaptor.getValue().getRefType()).isEqualTo("GIS_MARKER");
assertThat(extCaptor.getValue().getRefId()).isEqualTo("1");
```

Add validation tests:

```java
assertThatThrownBy(() -> service.upload(null, imageFile("site.jpg", "image/jpeg", 128)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注点ID不能为空");

assertThatThrownBy(() -> service.upload(1L, null))
    .isInstanceOf(ServiceException.class)
    .hasMessage("上传文件不能为空");

assertThatThrownBy(() -> service.upload(1L, imageFile("site.gif", "image/gif", 128)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片格式不正确");

assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 2 * 1024 * 1024 + 1)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片大小不能超过2MB");

when(markerService.queryById(1L)).thenReturn(markerVo());
when(attachmentMapper.countByMarkerId(1L)).thenReturn(9L);
assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 128)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片数量不能超过9张");
```

Add list test:

```java
when(markerService.queryById(1L)).thenReturn(markerVo());
GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
when(attachmentMapper.selectVoList(any())).thenReturn(List.of(attachment));

List<GisMarkerAttachmentVo> result = service.queryListByMarkerId(1L);

assertThat(result).hasSize(1);
assertThat(result.getFirst().getDownloadUrl()).isEqualTo("/gis/marker/attachments/10/download");
verify(markerService).queryById(1L);
```

Add save failure cleanup test:

```java
when(markerService.queryById(1L)).thenReturn(markerVo());
when(attachmentMapper.countByMarkerId(1L)).thenReturn(0L);
when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo());
when(attachmentMapper.insert(any(GisMarkerAttachment.class))).thenReturn(0);

assertThatThrownBy(() -> service.upload(1L, imageFile("site.jpg", "image/jpeg", 128)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片保存失败");
verify(ossService).deleteWithValidByIds(List.of(99L), true);
```

- [ ] **Step 2: Run the service test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compilation fails because `GisMarkerAttachmentServiceImpl` behavior does not exist or mapper helper methods are missing.

- [ ] **Step 3: Implement upload and list service**

Create `GisMarkerAttachmentServiceImpl` with constructor dependencies:

```java
private static final long MAX_IMAGE_SIZE = 2 * 1024 * 1024L;
private static final long MAX_IMAGE_COUNT = 9L;
private static final String DOWNLOAD_PATH_PREFIX = "/gis/marker/attachments/";

private final GisMarkerAttachmentMapper attachmentMapper;
private final IGisMarkerService markerService;
private final ISysOssService ossService;
```

Add mapper default helper:

```java
default Long countByMarkerId(Long markerId) {
    return selectCount(Wrappers.lambdaQuery(GisMarkerAttachment.class)
        .eq(GisMarkerAttachment::getMarkerId, markerId));
}
```

Implement list:

```java
public List<GisMarkerAttachmentVo> queryListByMarkerId(Long markerId) {
    ensureMarkerExists(markerId);
    List<GisMarkerAttachmentVo> list = attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisMarkerAttachment.class)
        .eq(GisMarkerAttachment::getMarkerId, markerId)
        .orderByAsc(GisMarkerAttachment::getSortOrder)
        .orderByAsc(GisMarkerAttachment::getAttachmentId));
    list.forEach(this::fillDownloadUrl);
    return list;
}
```

Implement upload:

```java
public GisMarkerAttachmentVo upload(Long markerId, MultipartFile file) {
    GisMarkerVo marker = ensureMarkerExists(markerId);
    validateFile(file);
    if (attachmentMapper.countByMarkerId(markerId) >= MAX_IMAGE_COUNT) {
        throw new ServiceException("标注图片数量不能超过9张");
    }
    SysOssVo oss = ossService.upload(file, buildOssExt(markerId));
    GisMarkerAttachment add = buildAttachment(marker, file, oss);
    boolean saved = attachmentMapper.insert(add) > 0;
    if (!saved) {
        cleanupOss(oss.getOssId());
        throw new ServiceException("标注图片保存失败");
    }
    GisMarkerAttachmentVo vo = MapstructUtils.convert(add, GisMarkerAttachmentVo.class);
    fillDownloadUrl(vo);
    return vo;
}
```

Register `GisMarkerAttachmentBo -> GisMarkerAttachment` in `GisTestConverterFactory`.

- [ ] **Step 4: Run upload and list tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: upload and list service tests pass.

- [ ] **Step 5: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "实现GIS标注图片上传列表"
```

### Task 3: 标注图片下载和删除服务

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java`

**Interfaces:**
- Consumes: `ISysOssService.download(Long ossId): ResponseEntity<byte[]>`
- Consumes: `ISysOssService.deleteWithValidByIds(Collection<Long> ids, Boolean isValid): Boolean`
- Produces: `GisMarkerAttachmentServiceImpl.download(Long attachmentId): ResponseEntity<byte[]>`
- Produces: `GisMarkerAttachmentServiceImpl.deleteWithValidByIds(Collection<Long> attachmentIds): Boolean`

- [ ] **Step 1: Write the failing download and delete tests**

Add download success test:

```java
GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
when(attachmentMapper.selectVoById(10L)).thenReturn(attachment);
when(markerService.queryById(1L)).thenReturn(markerVo());
ResponseEntity<byte[]> response = ResponseEntity.ok("image".getBytes(StandardCharsets.UTF_8));
when(ossService.download(99L)).thenReturn(response);

ResponseEntity<byte[]> result = service.download(10L);

assertThat(result.getBody()).isEqualTo("image".getBytes(StandardCharsets.UTF_8));
verify(markerService).queryById(1L);
verify(ossService).download(99L);
```

Add download validation test:

```java
when(attachmentMapper.selectVoById(10L)).thenReturn(null);

assertThatThrownBy(() -> service.download(10L))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片不存在");
```

Add delete success test:

```java
GisMarkerAttachmentVo attachment = attachmentVo(10L, 1L, 99L);
when(attachmentMapper.selectVoById(10L)).thenReturn(attachment);
when(markerService.queryById(1L)).thenReturn(markerVo());
when(attachmentMapper.deleteByIds(List.of(10L))).thenReturn(1);
when(ossService.deleteWithValidByIds(List.of(99L), true)).thenReturn(true);

Boolean result = service.deleteWithValidByIds(List.of(10L));

assertThat(result).isTrue();
verify(attachmentMapper).deleteByIds(List.of(10L));
verify(ossService).deleteWithValidByIds(List.of(99L), true);
```

Add delete validation tests:

```java
assertThatThrownBy(() -> service.deleteWithValidByIds(List.of()))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片ID不能为空");

when(attachmentMapper.selectVoById(10L)).thenReturn(null);
assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(10L)))
    .isInstanceOf(ServiceException.class)
    .hasMessage("标注图片不存在");
```

- [ ] **Step 2: Run the download and delete tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: tests fail because download and delete behavior is not implemented.

- [ ] **Step 3: Implement download and delete**

Implement:

```java
public ResponseEntity<byte[]> download(Long attachmentId) {
    GisMarkerAttachmentVo attachment = ensureAttachmentExists(attachmentId);
    ensureMarkerExists(attachment.getMarkerId());
    return ossService.download(attachment.getOssId());
}

public Boolean deleteWithValidByIds(Collection<Long> attachmentIds) {
    if (CollUtil.isEmpty(attachmentIds)) {
        throw new ServiceException("标注图片ID不能为空");
    }
    List<GisMarkerAttachmentVo> attachments = attachmentIds.stream()
        .map(this::ensureAttachmentExists)
        .toList();
    attachments.forEach(item -> ensureMarkerExists(item.getMarkerId()));
    boolean deleted = attachmentMapper.deleteByIds(attachmentIds) > 0;
    if (deleted) {
        List<Long> ossIds = attachments.stream()
            .map(GisMarkerAttachmentVo::getOssId)
            .filter(Objects::nonNull)
            .toList();
        if (CollUtil.isNotEmpty(ossIds)) {
            ossService.deleteWithValidByIds(ossIds, true);
        }
    }
    return deleted;
}
```

Keep `ensureAttachmentExists` private:

```java
private GisMarkerAttachmentVo ensureAttachmentExists(Long attachmentId) {
    if (attachmentId == null) {
        throw new ServiceException("标注图片ID不能为空");
    }
    GisMarkerAttachmentVo attachment = attachmentMapper.selectVoById(attachmentId);
    if (attachment == null) {
        throw new ServiceException("标注图片不存在");
    }
    return attachment;
}
```

- [ ] **Step 4: Run attachment service tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentServiceImplTest,GisMarkerAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: attachment policy and service tests pass.

- [ ] **Step 5: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "实现GIS标注图片下载删除"
```

### Task 4: 文档台账与最终验收

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/plans/2026-06-22-gis-phase2-marker-attachment.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Optional modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: commits from Task 1-3.
- Produces: 第 9 步台账记录、全局设计变更记录、复盘和最终验收证据。

- [x] **Step 1: Update docs**

Add a new GIS design change row:

```md
| GIS-CHANGE-0031 | 2026-06-22 | 下一步任务 | 二期/移动标注图片 | 新增后端接口 | 二期需求要求标注点支持现场图片上传、预览、下载和删除；第 9 步只建设图片后端接口和鉴权下载，不把前端移动端页面、图片压缩或真实水印绘制混入本步 | `gis_marker_attachment`、`GisMarkerAttachmentController`、`IGisMarkerAttachmentService`、`GisMarkerAttachmentServiceImpl`、系统 `ISysOssService`、菜单权限 SQL、二期台账和目标测试 | 已新增 `gis_marker_attachment` 表、标注图片列表/上传/下载/删除接口；上传复用系统 OSS，列表返回 GIS 鉴权下载路径；本步不修改前端地图代码，不实现移动端页面、客户端压缩、缩略图或真实水印绘制 | ✅ 已处理 |
```

Update phase2 README:

```md
| 移动标注 | 第 9 步标注图片后端接口 | 新增 `gis_marker_attachment` 表，支持标注图片列表、上传、鉴权下载和删除；复用系统 OSS 存储，前端和移动端页面后续人工处理 | [设计](../specs/2026-06-22-gis-phase2-marker-attachment-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-attachment.md) / [GIS-CHANGE-0031](../GIS-DESIGN-CHANGES.md) | 设计 `38ebd992b`；计划 `91b09183e`；实现 `c73b8042d`、`a47f42dcc`、`e615fc612` | 最终回归见验收记录 | ✅ 已完成 |
```

Update `.codex/skills/gis/SKILL.md` 当前进度 with one bullet for 2026-06-22.

Append `GIS-INTEGRATION-PITFALLS.md` only if implementation reveals a durable pitfall.

- [x] **Step 2: Run final verification**

Run:

```bash
git diff --check
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: diff check has no output, Maven target tests pass with 0 failures and 0 errors.

- [x] **Step 3: Commit docs and final polish**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-22-gis-phase2-marker-attachment.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS标注图片后端文档"
```

If `GIS-INTEGRATION-PITFALLS.md` was not changed, omit it from `git add`.

- [x] **Step 4: Report final status**

Report:

- Completed commits.
- Final verification command and pass count.
- Residual scope: front-end/mobile pages, client-side compression, thumbnail generation and real image watermark drawing remain out of scope.

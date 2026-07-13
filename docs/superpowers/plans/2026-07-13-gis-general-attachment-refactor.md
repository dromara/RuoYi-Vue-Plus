# GIS 通用附件重构实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将标注专用附件完整重构为支持企业、管网、排口、标注等 GIS 业务对象的通用附件能力，并交付全新初始化 SQL 和存量升级 SQL。

**Architecture:** 使用 `gis_attachment + bizType + String bizId + attachmentType` 保存通用附件元数据，由 `GisAttachmentBizResolver` 按业务编码调用现有 GIS Service 校验对象存在性、部门数据权限和标注可见范围。`GisAttachmentServiceImpl` 统一处理 OSS 上传、列表、鉴权下载、删除和标注图片专用限制，旧 `GisMarkerAttachment*` 和旧接口全部移除。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、Sa-Token、RuoYi-Plus OSS、JUnit 5、Mockito、AssertJ、MySQL 8。

## 全局约束

- GIS 后端代码必须位于 `ruoyi-modules/ruoyi-gis`，数据库表使用 `gis_` 前缀。
- 所有新增类、字段和方法必须使用中文 JavaDoc，并标注 `@author Liu Hao`。
- `bizId` 在 Java 中必须为 `String`，数据库中必须为 `varchar(128)`。
- 同一种 `bizType` 固定使用业务编码；本次支持的九类 GIS 对象均使用现有业务编码。
- `attachmentType` 表示附件业务用途，不表示 MIME 类型、图片原图或缩略图类型。
- 删除 `uploadUserId/uploadTime`，上传审计统一使用 `createBy/createTime`。
- 当前不生成缩略图，`thumbnailUrl` 为空，不得用原图 URL 冒充缩略图。
- 不保留 `/gis/marker/.../attachments` 兼容接口和 `GisMarkerAttachment*` 类型别名。
- 标注图片继续限制 JPG/JPEG/PNG、2 MB、单标注最多 9 张。
- 所有 Maven 测试使用 JDK 25。
- GIS 初始化结构、权限和字典同步修改 `script/sql/gis.sql`；存量升级脚本保存到 `script/sql/update/2026-07-13-gis-attachment-refactor.sql`。
- 不修改 GIS 地图前端目录；当前仓库未发现通用附件旧接口消费者，本次只改后端、SQL、测试和文档。
- 每个执行步骤使用 `- [ ] ❌` 标识未完成，完成后改为 `- [x] ✅`。

## 文件结构

### 新增

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisAttachment.java`：通用附件实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`：附件查询业务对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisAttachmentVo.java`：附件响应对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java`：附件业务类型枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisAttachmentMapper.java`：附件 Mapper 和业务维度计数。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizContext.java`：已校验业务对象上下文。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java`：业务编码解析与权限校验。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java`：通用附件服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`：通用附件服务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java`：通用附件接口。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`：模型、接口和 SQL 契约测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java`：业务解析与权限测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`：附件服务测试。
- `script/sql/update/2026-07-13-gis-attachment-refactor.sql`：存量数据库升级 SQL。

### 修改

- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`：测试转换器改为通用附件类型。
- `script/sql/gis.sql`：通用附件表、权限和附件类型字典。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`：将 `GIS-CHANGE-0059` 更新为已完成并记录提交与验证。
- `docs/superpowers/gis-phase2/README.md`：更新计划、实现和验收状态。
- `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`：追加本轮复盘。
- `.codex/skills/gis/SKILL.md`：追加当前进度和已知问题。

### 删除

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarkerAttachment.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerAttachmentBo.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerAttachmentVo.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerAttachmentMapper.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerAttachmentService.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImpl.java`
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerAttachmentController.java`
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerAttachmentPolicyTest.java`
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java`

---

### Task 1：建立通用附件模型和接口契约

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisAttachment.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisAttachmentVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisAttachmentMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java`

**Interfaces:**
- Consumes: `BaseEntity`、`BaseMapperPlus`、`GisMapBizTypeEnum`、`MultipartFile`、`ResponseEntity<byte[]>`。
- Produces: `GisAttachment`、`GisAttachmentBo`、`GisAttachmentVo`、`GisAttachmentTypeEnum`、`GisAttachmentMapper`、`IGisAttachmentService`、`GisAttachmentController`。

- [ ] ❌ **Step 1：编写失败的通用附件策略测试**

将旧测试的反射契约改为以下核心断言：

```java
@Test
void attachmentModelsExposeGeneralBusinessFields() throws Exception {
    assertThat(GisAttachment.class.getAnnotation(TableName.class).value()).isEqualTo("gis_attachment");
    assertThat(GisAttachment.class.getDeclaredField("attachmentId").getType()).isEqualTo(Long.class);
    assertThat(GisAttachment.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
    assertThat(GisAttachment.class.getDeclaredField("bizId").getType()).isEqualTo(String.class);
    assertThat(GisAttachment.class.getDeclaredField("attachmentType").getType()).isEqualTo(String.class);
    assertThat(GisAttachment.class.getDeclaredField("fileExtension").getType()).isEqualTo(String.class);
    assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("markerId"))
        .isInstanceOf(NoSuchFieldException.class);
    assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("uploadUserId"))
        .isInstanceOf(NoSuchFieldException.class);
    assertThatThrownBy(() -> GisAttachment.class.getDeclaredField("uploadTime"))
        .isInstanceOf(NoSuchFieldException.class);
}

@Test
void attachmentControllerUsesGeneralRoutesAndPermissions() throws Exception {
    assertThat(GisAttachmentController.class.getAnnotation(RequestMapping.class).value())
        .containsExactly("/gis/attachment");

    Method list = GisAttachmentController.class.getDeclaredMethod("list", String.class, String.class, String.class);
    assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:list");
    assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

    Method upload = GisAttachmentController.class.getDeclaredMethod(
        "upload", String.class, String.class, String.class, MultipartFile.class);
    assertThat(upload.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:upload");
    assertThat(upload.getAnnotation(PostMapping.class).value()).containsExactly("/upload");

    Method download = GisAttachmentController.class.getDeclaredMethod("download", Long.class);
    assertThat(download.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:download");
    assertThat(download.getAnnotation(GetMapping.class).value()).containsExactly("/{attachmentId}/download");

    Method remove = GisAttachmentController.class.getDeclaredMethod("remove", Long[].class);
    assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:attachment:remove");
    assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{attachmentIds}");
}
```

- [ ] ❌ **Step 2：运行策略测试确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，原因是 `GisAttachment`、`GisAttachmentController` 等类型尚不存在。

- [ ] ❌ **Step 3：创建附件业务类型枚举**

```java
@Getter
@AllArgsConstructor
public enum GisAttachmentTypeEnum {
    MARKER_IMAGE("MARKER_IMAGE", "标注图片"),
    ENTERPRISE_ATTACHMENT("ENTERPRISE_ATTACHMENT", "企业附件"),
    INTERNAL_MATERIAL("INTERNAL_MATERIAL", "内部资料"),
    EXTERNAL_FILE("EXTERNAL_FILE", "对外文件"),
    OTHER("OTHER", "其他附件");

    private final String code;
    private final String info;

    public static boolean isValid(String code) {
        return Arrays.stream(values()).anyMatch(item -> item.code.equals(code));
    }
}
```

为枚举类、枚举项、字段和 `isValid` 补齐中文 JavaDoc。

- [ ] ❌ **Step 4：创建 Entity、BO 和 VO**

`GisAttachment` 的字段必须精确为：

```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_attachment")
public class GisAttachment extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "attachment_id")
    private Long attachmentId;
    private String bizType;
    private String bizId;
    private String attachmentType;
    private Long ossId;
    private String fileName;
    private String fileExtension;
    private String fileUrl;
    private String thumbnailUrl;
    private Long fileSize;
    private String contentType;
    private String watermarkText;
    private Integer sortOrder;
    private String status;
    private String remark;
    @TableLogic
    private String delFlag;
}
```

`GisAttachmentBo` 使用 `@AutoMapper(target = GisAttachment.class, reverseConvertGenerate = false)`，声明同名查询和写入字段，但不声明 `delFlag`、`createBy`、`createTime`。`GisAttachmentVo` 使用 `@AutoMapper(target = GisAttachment.class)`，声明所有响应字段，并额外声明：

```java
private String downloadUrl;
private Long createDept;
private Long createBy;
private LocalDateTime createTime;
private Long updateBy;
private LocalDateTime updateTime;
```

所有属性逐一添加中文 JavaDoc；BO/VO 保留附近代码一致的 `@ExcelProperty` 注解。

- [ ] ❌ **Step 5：创建 Mapper、Service 接口和 Controller**

`GisAttachmentMapper`：

```java
@Mapper
public interface GisAttachmentMapper extends BaseMapperPlus<GisAttachment, GisAttachmentVo> {
    default Long countByBiz(String bizType, String bizId, String attachmentType) {
        return selectCount(Wrappers.lambdaQuery(GisAttachment.class)
            .eq(GisAttachment::getBizType, bizType)
            .eq(GisAttachment::getBizId, bizId)
            .eq(GisAttachment::getAttachmentType, attachmentType));
    }
}
```

`IGisAttachmentService`：

```java
List<GisAttachmentVo> queryList(String bizType, String bizId, String attachmentType);

GisAttachmentVo upload(String bizType, String bizId, String attachmentType, MultipartFile file);

ResponseEntity<byte[]> download(Long attachmentId);

Boolean deleteWithValidByIds(Collection<Long> attachmentIds);
```

`GisAttachmentController` 精确使用以下映射：

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/attachment")
public class GisAttachmentController extends BaseController {
    private final IGisAttachmentService attachmentService;

    @SaCheckPermission("gis:attachment:list")
    @GetMapping("/list")
    public R<List<GisAttachmentVo>> list(
        @NotBlank(message = "业务类型不能为空") @RequestParam String bizType,
        @NotBlank(message = "业务标识不能为空") @RequestParam String bizId,
        @RequestParam(required = false) String attachmentType) {
        return R.ok(attachmentService.queryList(bizType, bizId, attachmentType));
    }

    @SaCheckPermission("gis:attachment:upload")
    @Log(title = "GIS通用附件", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<GisAttachmentVo> upload(
        @NotBlank(message = "业务类型不能为空") @RequestParam String bizType,
        @NotBlank(message = "业务标识不能为空") @RequestParam String bizId,
        @NotBlank(message = "附件类型不能为空") @RequestParam String attachmentType,
        @RequestPart("file") MultipartFile file) {
        return R.ok(attachmentService.upload(bizType, bizId, attachmentType, file));
    }

    @SaCheckPermission("gis:attachment:download")
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> download(@NotNull(message = "附件ID不能为空") @PathVariable Long attachmentId) {
        return attachmentService.download(attachmentId);
    }

    @SaCheckPermission("gis:attachment:remove")
    @Log(title = "GIS通用附件", businessType = BusinessType.DELETE)
    @DeleteMapping("/{attachmentIds}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] attachmentIds) {
        return toAjax(attachmentService.deleteWithValidByIds(List.of(attachmentIds)));
    }
}
```

此时只创建接口，不创建实现；Spring 全量启动不在本步骤执行。

- [ ] ❌ **Step 6：运行策略测试确认模型和接口契约通过**

Run: Task 1 Step 2 的 Maven 命令。

Expected: `GisAttachmentPolicyTest` PASS；若编译因接口暂时没有实现而失败，确认没有组件扫描启动 Spring 上下文，策略测试只做反射契约。

- [ ] ❌ **Step 7：提交模型和接口契约**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisAttachment.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisAttachmentVo.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisAttachmentMapper.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java \
ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java
git commit -m "feat(gis): 建立通用附件模型和接口"
```

---

### Task 2：实现业务编码解析和访问权限校验

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizContext.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java`

**Interfaces:**
- Consumes: 九个现有 `IGis*Service.queryList(Bo)` 方法和 `GisMapBizTypeEnum.fromCode(String)`。
- Produces: `GisAttachmentBizResolver.resolve(String bizType, String bizId): GisAttachmentBizContext`。

- [ ] ❌ **Step 1：编写失败的解析器测试**

覆盖企业、标注、无效类型和无权访问：

```java
@Test
void resolveEnterpriseByBusinessCode() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseCode("ENT-001");
    enterprise.setEnterpriseName("示例企业");
    when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of(enterprise));

    GisAttachmentBizContext result = resolver.resolve("ENTERPRISE", "ENT-001");

    assertThat(result.bizType()).isEqualTo("ENTERPRISE");
    assertThat(result.bizId()).isEqualTo("ENT-001");
    assertThat(result.bizName()).isEqualTo("示例企业");
    ArgumentCaptor<GisEnterpriseBo> captor = ArgumentCaptor.forClass(GisEnterpriseBo.class);
    verify(enterpriseService).queryList(captor.capture());
    assertThat(captor.getValue().getEnterpriseCode()).isEqualTo("ENT-001");
}

@Test
void resolveMarkerKeepsVisibilityScopeCheck() {
    GisMarkerVo marker = new GisMarkerVo();
    marker.setMarkerCode("MARKER-001");
    marker.setMarkerName("现场标注");
    marker.setLongitude(120.11);
    marker.setLatitude(30.22);
    when(markerService.queryList(any(GisMarkerBo.class))).thenReturn(List.of(marker));

    GisAttachmentBizContext result = resolver.resolve("MARKER", "MARKER-001");

    assertThat(result.longitude()).isEqualTo(120.11);
    assertThat(result.latitude()).isEqualTo(30.22);
    verify(markerService).queryList(any(GisMarkerBo.class));
}

@Test
void resolveRejectsUnsupportedOrInvisibleBusiness() {
    assertThatThrownBy(() -> resolver.resolve("UNKNOWN", "1"))
        .isInstanceOf(ServiceException.class)
        .hasMessage("附件业务类型不正确");

    when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
    assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "ENT-404"))
        .isInstanceOf(ServiceException.class)
        .hasMessage("业务对象不存在或无权访问");
}
```

- [ ] ❌ **Step 2：运行解析器测试确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentBizResolverTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，原因是解析器和上下文尚不存在。

- [ ] ❌ **Step 3：创建已校验业务上下文**

```java
public record GisAttachmentBizContext(
    String bizType,
    String bizId,
    String bizName,
    Double longitude,
    Double latitude
) {
}
```

为 record 和每个参数补充中文 JavaDoc，标注 `@author Liu Hao`。

- [ ] ❌ **Step 4：实现九类业务编码解析**

`resolve` 主流程：

```java
public GisAttachmentBizContext resolve(String bizType, String bizId) {
    if (StringUtils.isBlank(bizType) || GisMapBizTypeEnum.fromCode(bizType).isEmpty()) {
        throw new ServiceException("附件业务类型不正确");
    }
    if (StringUtils.isBlank(bizId)) {
        throw new ServiceException("业务标识不能为空");
    }
    return switch (GisMapBizTypeEnum.fromCode(bizType).orElseThrow()) {
        case ENTERPRISE -> resolveEnterprise(bizId);
        case OUTFALL -> resolveOutfall(bizId);
        case EMERGENCY_POOL -> resolveEmergencyPool(bizId);
        case RIVER -> resolveRiver(bizId);
        case HYDRAULIC_FACILITY -> resolveHydraulicFacility(bizId);
        case PIPELINE -> resolvePipeline(bizId);
        case PIPELINE_NODE -> resolvePipelineNode(bizId);
        case MONITOR_DEVICE -> resolveMonitorDevice(bizId);
        case MARKER -> resolveMarker(bizId);
    };
}
```

每个私有方法必须构造对应 BO 的编码字段，调用现有 Service `queryList`，读取第一条并返回上下文。例如：

```java
private GisAttachmentBizContext resolveEnterprise(String bizId) {
    GisEnterpriseBo bo = new GisEnterpriseBo();
    bo.setEnterpriseCode(bizId);
    GisEnterpriseVo vo = firstAccessible(enterpriseService.queryList(bo));
    return context(GisMapBizTypeEnum.ENTERPRISE, bizId, vo.getEnterpriseName(), null, null);
}

private GisAttachmentBizContext resolveMarker(String bizId) {
    GisMarkerBo bo = new GisMarkerBo();
    bo.setMarkerCode(bizId);
    GisMarkerVo vo = firstAccessible(markerService.queryList(bo));
    return context(GisMapBizTypeEnum.MARKER, bizId, vo.getMarkerName(), vo.getLongitude(), vo.getLatitude());
}

private <T> T firstAccessible(List<T> records) {
    if (records == null || records.isEmpty()) {
        throw new ServiceException("业务对象不存在或无权访问");
    }
    return records.getFirst();
}
```

其余名称字段固定使用：`outfallName`、`poolName`、`riverName`、`facilityName`、`pipelineName`、`pipelineNodeName`、`deviceName`。

- [ ] ❌ **Step 5：运行解析器测试确认通过**

Run: Task 2 Step 2 的 Maven 命令。

Expected: PASS，至少覆盖企业编码查询、标注可见范围查询路径、非法类型和无权限结果。

- [ ] ❌ **Step 6：提交业务解析器**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizContext.java \
ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisAttachmentBizResolver.java \
ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisAttachmentBizResolverTest.java
git commit -m "feat(gis): 增加附件业务编码解析"
```

---

### Task 3：实现通用附件服务并移除标注专用代码

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTestConverterFactory.java`
- Delete: 全部 `GisMarkerAttachment*` 生产和测试文件。

**Interfaces:**
- Consumes: `GisAttachmentBizResolver.resolve`、`GisAttachmentMapper`、`ISysOssService`、`GisAttachmentTypeEnum`。
- Produces: 可运行的 `IGisAttachmentService` 实现和无旧标注附件类型的代码树。

- [ ] ❌ **Step 1：编写失败的通用附件服务测试**

至少覆盖以下行为：

```java
@Test
void uploadPersistsGeneralAttachmentMetadata() {
    when(bizResolver.resolve("ENTERPRISE", "ENT-001"))
        .thenReturn(new GisAttachmentBizContext("ENTERPRISE", "ENT-001", "示例企业", null, null));
    when(attachmentMapper.countByBiz("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL")).thenReturn(0L);
    when(ossService.upload(any(MultipartFile.class), any(SysOssExt.class))).thenReturn(ossVo(".pdf"));
    when(attachmentMapper.insert(any(GisAttachment.class))).thenAnswer(invocation -> {
        GisAttachment attachment = invocation.getArgument(0);
        attachment.setAttachmentId(10L);
        return 1;
    });

    GisAttachmentVo result = service.upload(
        "ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL", file("report.pdf", "application/pdf", 128));

    assertThat(result.getBizType()).isEqualTo("ENTERPRISE");
    assertThat(result.getBizId()).isEqualTo("ENT-001");
    assertThat(result.getAttachmentType()).isEqualTo("INTERNAL_MATERIAL");
    assertThat(result.getFileExtension()).isEqualTo(".pdf");
    assertThat(result.getThumbnailUrl()).isNull();
    assertThat(result.getDownloadUrl()).isEqualTo("/gis/attachment/10/download");

    ArgumentCaptor<SysOssExt> captor = ArgumentCaptor.forClass(SysOssExt.class);
    verify(ossService).upload(any(MultipartFile.class), captor.capture());
    assertThat(captor.getValue().getBizType()).isEqualTo("gis_attachment");
    assertThat(captor.getValue().getRefType()).isEqualTo("ENTERPRISE");
    assertThat(captor.getValue().getRefId()).isEqualTo("ENT-001");
}

@Test
void markerImageKeepsOriginalLimits() {
    when(bizResolver.resolve("MARKER", "MARKER-001"))
        .thenReturn(new GisAttachmentBizContext("MARKER", "MARKER-001", "现场标注", 120.11, 30.22));

    assertThatThrownBy(() -> service.upload(
        "MARKER", "MARKER-001", "MARKER_IMAGE", file("site.gif", "image/gif", 128)))
        .isInstanceOf(ServiceException.class)
        .hasMessage("标注图片格式不正确");

    when(attachmentMapper.countByBiz("MARKER", "MARKER-001", "MARKER_IMAGE")).thenReturn(9L);
    assertThatThrownBy(() -> service.upload(
        "MARKER", "MARKER-001", "MARKER_IMAGE", file("site.jpg", "image/jpeg", 128)))
        .isInstanceOf(ServiceException.class)
        .hasMessage("标注图片数量不能超过9张");
}

@Test
void nonMarkerAttachmentDoesNotUseImageWhitelist() {
    when(bizResolver.resolve("ENTERPRISE", "ENT-001"))
        .thenReturn(new GisAttachmentBizContext("ENTERPRISE", "ENT-001", "示例企业", null, null));
    when(attachmentMapper.countByBiz("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL")).thenReturn(0L);
    when(ossService.upload(any(), any())).thenReturn(ossVo(".zip"));
    when(attachmentMapper.insert(any())).thenReturn(1);

    assertThatCode(() -> service.upload(
        "ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL", file("archive.zip", "application/zip", 128)))
        .doesNotThrowAnyException();
}
```

继续迁移旧测试中的：列表排序和下载地址、保存失败清理 OSS、附件不存在、下载前业务权限校验、批量删除全部权限校验、删除 OSS 对象。

- [ ] ❌ **Step 2：运行服务测试确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，原因是 `GisAttachmentServiceImpl` 尚不存在。

- [ ] ❌ **Step 3：实现查询、上传、下载和删除主流程**

查询必须使用：

```java
public List<GisAttachmentVo> queryList(String bizType, String bizId, String attachmentType) {
    bizResolver.resolve(bizType, bizId);
    if (StringUtils.isNotBlank(attachmentType) && !GisAttachmentTypeEnum.isValid(attachmentType)) {
        throw new ServiceException("附件类型不正确");
    }
    List<GisAttachmentVo> list = attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisAttachment.class)
        .eq(GisAttachment::getBizType, bizType)
        .eq(GisAttachment::getBizId, bizId)
        .eq(StringUtils.isNotBlank(attachmentType), GisAttachment::getAttachmentType, attachmentType)
        .orderByAsc(GisAttachment::getSortOrder)
        .orderByAsc(GisAttachment::getAttachmentId));
    list.forEach(this::fillDownloadUrl);
    return list;
}
```

上传流程固定为：解析业务对象 → 校验附件类型 → 校验文件 → 计数 → 上传 OSS → 构建 Entity → 插入 → 失败清理 OSS → 转 VO。

构建 OSS 扩展信息：

```java
private SysOssExt buildOssExt(String bizType, String bizId, MultipartFile file) {
    SysOssExt ext = new SysOssExt();
    ext.setBizType("gis_attachment");
    ext.setRefType(bizType);
    ext.setRefId(bizId);
    ext.setSource("gis");
    ext.setIsTemp(false);
    ext.setFileSize(file.getSize());
    ext.setContentType(file.getContentType());
    return ext;
}
```

构建实体：

```java
private GisAttachment buildAttachment(String bizType, String bizId, String attachmentType,
                                      MultipartFile file, SysOssVo oss, Long count,
                                      GisAttachmentBizContext context) {
    GisAttachment attachment = new GisAttachment();
    attachment.setBizType(bizType);
    attachment.setBizId(bizId);
    attachment.setAttachmentType(attachmentType);
    attachment.setOssId(oss.getOssId());
    attachment.setFileName(StringUtils.isNotBlank(oss.getOriginalName())
        ? oss.getOriginalName() : file.getOriginalFilename());
    attachment.setFileExtension(resolveFileExtension(oss.getFileSuffix(), file.getOriginalFilename()));
    attachment.setFileUrl(oss.getUrl());
    attachment.setThumbnailUrl(null);
    attachment.setFileSize(file.getSize());
    attachment.setContentType(file.getContentType());
    attachment.setWatermarkText(buildWatermarkText(attachmentType, context));
    attachment.setSortOrder(count == null ? 1 : Math.toIntExact(count + 1));
    attachment.setStatus(GisCommonStatusEnum.ENABLED.getCode());
    return attachment;
}
```

`resolveFileExtension` 返回带前导点的小写扩展名；无扩展名时返回空字符串。`buildWatermarkText` 仅对 `MARKER_IMAGE` 返回“标注点、创建时间、坐标”文本，其他类型返回 `null`。

- [ ] ❌ **Step 4：实现标注图片专用校验**

```java
private void validateFile(String attachmentType, MultipartFile file) {
    if (file == null || file.isEmpty()) {
        throw new ServiceException("上传文件不能为空");
    }
    if (!GisAttachmentTypeEnum.MARKER_IMAGE.getCode().equals(attachmentType)) {
        return;
    }
    if (file.getSize() > MAX_MARKER_IMAGE_SIZE) {
        throw new ServiceException("标注图片大小不能超过2MB");
    }
    if (!isAllowedMarkerImage(file)) {
        throw new ServiceException("标注图片格式不正确");
    }
}
```

上传时只有 `MARKER_IMAGE` 才检查 `count >= 9`。其他附件类型只校验文件非空。

- [ ] ❌ **Step 5：实现下载和批量删除权限闭环**

```java
public ResponseEntity<byte[]> download(Long attachmentId) {
    GisAttachmentVo attachment = ensureAttachmentExists(attachmentId);
    bizResolver.resolve(attachment.getBizType(), attachment.getBizId());
    return ossService.download(attachment.getOssId());
}

@Transactional(rollbackFor = Exception.class)
public Boolean deleteWithValidByIds(Collection<Long> attachmentIds) {
    if (attachmentIds == null || attachmentIds.isEmpty()) {
        throw new ServiceException("附件ID不能为空");
    }
    List<GisAttachmentVo> attachments = attachmentIds.stream()
        .map(this::ensureAttachmentExists)
        .toList();
    attachments.forEach(item -> bizResolver.resolve(item.getBizType(), item.getBizId()));
    boolean deleted = attachmentMapper.deleteByIds(attachmentIds) > 0;
    if (deleted) {
        List<Long> ossIds = attachments.stream()
            .map(GisAttachmentVo::getOssId)
            .filter(Objects::nonNull)
            .toList();
        if (!ossIds.isEmpty()) {
            ossService.deleteWithValidByIds(ossIds, true);
        }
    }
    return deleted;
}
```

- [ ] ❌ **Step 6：更新测试转换器并删除旧标注附件代码**

`GisTestConverterFactory` 替换为：

```java
register(GisAttachmentBo.class, GisAttachment.class, new GisAttachmentBoToGisAttachmentMapperImpl());
register(GisAttachment.class, GisAttachmentVo.class, new GisAttachmentToGisAttachmentVoMapperImpl());
```

删除所有 `GisMarkerAttachment*` import、注册和文件。确认生产代码中不再存在旧 Controller、Service、Mapper、Entity、BO、VO。

- [ ] ❌ **Step 7：运行附件服务和策略测试确认通过**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentPolicyTest,GisAttachmentBizResolverTest,GisAttachmentServiceImplTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 3 个测试类全部 PASS。

- [ ] ❌ **Step 8：提交通用附件服务重构**

```bash
git add -A ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis \
ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis
git commit -m "refactor(gis): 重构标注附件为通用附件"
```

---

### Task 4：同步初始化 SQL 并生成存量升级 SQL

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-07-13-gis-attachment-refactor.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`

**Interfaces:**
- Consumes: Task 1-3 确定的表名、字段、权限和枚举值。
- Produces: 全新初始化 SQL 和可终止异常数据迁移的存量升级 SQL。

- [ ] ❌ **Step 1：补充失败的 SQL 策略测试**

```java
@Test
void attachmentSqlDeclaresGeneralTablePermissionsDictionaryAndUpgrade() throws Exception {
    Path root = repositoryRoot();
    String initSql = Files.readString(root.resolve("script/sql/gis.sql"));
    String updateSql = Files.readString(root.resolve(
        "script/sql/update/2026-07-13-gis-attachment-refactor.sql"));

    assertThat(initSql).contains("create table gis_attachment");
    assertThat(initSql).contains("biz_id          varchar(128)");
    assertThat(initSql).contains("attachment_type varchar(64)");
    assertThat(initSql).contains("file_extension  varchar(32)");
    assertThat(initSql).contains("gis:attachment:list");
    assertThat(initSql).contains("gis_attachment_type");
    assertThat(initSql).doesNotContain("create table gis_marker_attachment");
    assertThat(initSql).doesNotContain("gis:marker:attachment:");

    assertThat(updateSql).contains("rename table gis_marker_attachment to gis_attachment");
    assertThat(updateSql).contains("signal sqlstate '45000'");
    assertThat(updateSql).contains("set a.biz_type = 'MARKER'");
    assertThat(updateSql).contains("a.biz_id = m.marker_code");
    assertThat(updateSql).contains("a.attachment_type = 'MARKER_IMAGE'");
    assertThat(updateSql).contains("drop column upload_user_id");
    assertThat(updateSql).contains("drop column upload_time");
}
```

- [ ] ❌ **Step 2：运行 SQL 策略测试确认失败**

Run: Task 1 Step 2 的 Maven 命令。

Expected: FAIL，原因是 `gis.sql` 仍为旧表且升级 SQL 不存在。

- [ ] ❌ **Step 3：将 gis.sql 建表段改为通用附件表**

建表字段和索引使用：

```sql
drop table if exists gis_attachment;
create table gis_attachment
(
    attachment_id  bigint        not null comment '附件ID',
    biz_type       varchar(32)   not null comment '关联业务类型',
    biz_id         varchar(128)  not null comment '关联业务标识，优先使用业务编码',
    attachment_type varchar(64)  not null comment '附件业务类型',
    oss_id         bigint        not null comment 'OSS对象ID',
    file_name      varchar(255)  null comment '文件名称',
    file_extension varchar(32)   null comment '文件扩展名',
    file_url       varchar(500)  null comment '原文件地址',
    thumbnail_url varchar(500)  null comment '缩略图地址',
    file_size      bigint        null comment '文件大小，单位字节',
    content_type   varchar(128)  null comment '文件MIME类型',
    watermark_text varchar(1000) null comment '水印文本',
    sort_order     int           not null default 0 comment '排序号',
    status         char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark         varchar(500)  null comment '备注',
    create_dept    bigint        null comment '创建部门',
    create_by      bigint        null comment '创建者',
    create_time    datetime      null comment '创建时间',
    update_by      bigint        null comment '更新者',
    update_time    datetime      null comment '更新时间',
    del_flag       char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (attachment_id),
    key idx_gis_attachment_biz (biz_type, biz_id, attachment_type),
    key idx_gis_attachment_oss_id (oss_id)
) comment = 'GIS通用附件表';
```

对齐现有 SQL 列宽格式，不保留 `marker_id/upload_user_id/upload_time`。

- [ ] ❌ **Step 4：替换权限并新增附件类型字典**

删除旧四条标注附件权限插入，使用未占用 ID `1762500000000000501` 至 `1762500000000000504`，父级为 GIS 根菜单 `2065264435655626754`：

```sql
insert into sys_menu values(1762500000000000501, '通用附件查询', 2065264435655626754, 91, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000502, '通用附件上传', 2065264435655626754, 92, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:upload', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000503, '通用附件下载', 2065264435655626754, 93, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:download', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000504, '通用附件删除', 2065264435655626754, 94, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:attachment:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

在字典删除列表中加入 `gis_attachment_type`，使用字典类型 ID `1762510000000000024`，字典数据 ID `1762520000000000221` 至 `1762520000000000225`，值依次为 `MARKER_IMAGE`、`ENTERPRISE_ATTACHMENT`、`INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER`。

- [ ] ❌ **Step 5：创建存量升级 SQL**

升级脚本必须先失败保护，再执行 DDL：

```sql
drop procedure if exists migrate_gis_attachment;
delimiter $$

create procedure migrate_gis_attachment()
begin
    if exists (
        select 1
        from gis_marker_attachment a
        left join gis_marker m on m.marker_id = a.marker_id and m.del_flag = '0'
        where m.marker_id is null or nullif(trim(m.marker_code), '') is null
    ) then
        signal sqlstate '45000'
            set message_text = 'GIS附件升级失败：存在无法关联标注或标注编号为空的数据，请先补齐 gis_marker.marker_code';
    end if;

    rename table gis_marker_attachment to gis_attachment;

    alter table gis_attachment
        add column biz_type varchar(32) null comment '关联业务类型' after attachment_id,
        add column biz_id varchar(128) null comment '关联业务标识，优先使用业务编码' after biz_type,
        add column attachment_type varchar(64) null comment '附件业务类型' after biz_id,
        add column file_extension varchar(32) null comment '文件扩展名' after file_name;

    update gis_attachment a
        inner join gis_marker m on m.marker_id = a.marker_id
    set a.biz_type = 'MARKER',
        a.biz_id = m.marker_code,
        a.attachment_type = 'MARKER_IMAGE',
        a.file_extension = case
            when a.file_name is null or instr(a.file_name, '.') = 0 then ''
            else lower(concat('.', substring_index(a.file_name, '.', -1)))
        end;

    alter table gis_attachment
        drop index idx_gis_marker_attachment_marker_id,
        drop index idx_gis_marker_attachment_oss_id,
        drop index idx_gis_marker_attachment_upload_user,
        drop column marker_id,
        drop column upload_user_id,
        drop column upload_time,
        modify column biz_type varchar(32) not null comment '关联业务类型',
        modify column biz_id varchar(128) not null comment '关联业务标识，优先使用业务编码',
        modify column attachment_type varchar(64) not null comment '附件业务类型',
        add key idx_gis_attachment_biz (biz_type, biz_id, attachment_type),
        add key idx_gis_attachment_oss_id (oss_id),
        comment = 'GIS通用附件表';
end$$

delimiter ;
call migrate_gis_attachment();
drop procedure migrate_gis_attachment;
```

随后追加旧权限删除、新权限写入、`gis_attachment_type` 字典幂等删除和重建 SQL。升级脚本只面向 MySQL，不混入 Oracle、PostgreSQL 或 SQL Server 方言。

- [ ] ❌ **Step 6：运行 SQL 策略测试和静态 SQL 检查**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Run:

```bash
rg -n "create table gis_marker_attachment|gis:marker:attachment:|upload_user_id|upload_time" script/sql/gis.sql
```

Expected: 策略测试 PASS；静态扫描无输出。

- [ ] ❌ **Step 7：提交初始化和升级 SQL**

```bash
git add script/sql/gis.sql script/sql/update/2026-07-13-gis-attachment-refactor.sql \
ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java
git commit -m "feat(gis): 同步通用附件数据库脚本"
```

---

### Task 5：文档复盘和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/plans/2026-07-13-gis-general-attachment-refactor.md`

**Interfaces:**
- Consumes: Tasks 1-4 的实际提交、测试数量和验证结果。
- Produces: 已收口台账、复盘和最终可交付状态。

- [ ] ❌ **Step 1：运行旧标注附件静态清理检查**

Run:

```bash
rg -n -S "GisMarkerAttachment|gis_marker_attachment|gis:marker:attachment" \
ruoyi-modules/ruoyi-gis/src/main ruoyi-modules/ruoyi-gis/src/test script/sql/gis.sql
```

Expected: 无输出。独立升级 SQL 和历史文档允许保留旧名称，因为迁移脚本必须引用旧表，历史文档必须保留历史事实。

- [ ] ❌ **Step 2：运行附件和标注权限目标测试**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisAttachmentPolicyTest,GisAttachmentBizResolverTest,GisAttachmentServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest \
-Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 5 个测试类全部 PASS。若依赖解析被已知 `imagen-core`、`utilities` 或 `jgridshift-core` 阻塞，记录完整 Maven 错误，不得声称测试通过。

- [ ] ❌ **Step 3：运行 GIS 主代码编译**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `BUILD SUCCESS`；若外部依赖解析失败，按真实输出记录限制。

- [ ] ❌ **Step 4：执行差异和 SQL 一致性检查**

Run:

```bash
git diff --check
```

Run:

```bash
rg -n "gis_attachment_type|gis:attachment:(list|upload|download|remove)|create table gis_attachment" script/sql/gis.sql
```

Expected: `git diff --check` 无输出；SQL 检查命中新表、四个权限和附件类型字典。

- [ ] ❌ **Step 5：更新设计变更、二期台账和开发复盘**

文档必须写入实际结果：

- `GIS-CHANGE-0059` 状态改为 `✅ 已处理`，记录设计、计划、实现提交和测试结果。
- 二期台账“通用附件”行补齐计划链接、实现提交、验证数量和完成状态。
- `GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”追加通用附件重构复盘，重点记录业务编码迁移前置校验和通用接口权限解析。
- `.codex/skills/gis/SKILL.md` 当前进度追加本次完成情况；如果 Maven 仍受外部依赖阻塞，只追加本次真实复现结果，不复制过期结论。
- 将本计划所有已完成步骤从 `- [ ] ❌` 改为 `- [x] ✅`。

- [ ] ❌ **Step 6：提交文档收口**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md \
docs/superpowers/gis-phase2/README.md \
docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
.codex/skills/gis/SKILL.md \
docs/superpowers/plans/2026-07-13-gis-general-attachment-refactor.md
git commit -m "docs(gis): 收口通用附件重构记录"
```

- [ ] ❌ **Step 7：最终状态核对**

Run:

```bash
git status --short
```

Expected: 工作区无未提交变更。

Run:

```bash
git log -5 --oneline
```

Expected: 能看到模型接口、业务解析器、通用附件服务、SQL 和文档收口的中文规范提交。

## 计划自检

- 规格覆盖：Task 1 覆盖模型、枚举和接口；Task 2 覆盖业务编码和权限；Task 3 覆盖 OSS、标注限制和旧代码移除；Task 4 覆盖初始化及升级 SQL；Task 5 覆盖验证、台账和复盘。
- 类型一致：所有任务统一使用 `String bizId`、`GisAttachmentVo`、`GisAttachmentBizResolver.resolve(String, String)` 和 `/gis/attachment/{attachmentId}/download`。
- 迁移一致：初始化 SQL 不保留旧表；升级 SQL 仅为迁移目的引用旧表，并在标注编码缺失时终止。
- 范围一致：不生成缩略图、不修改地图前端、不保留旧接口兼容层。

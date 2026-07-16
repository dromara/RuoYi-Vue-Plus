# GIS Remove System Dependency Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 移除 `ruoyi-gis` 对 `ruoyi-system` 的直接依赖，让 GIS 通过 `ruoyi-api` service 契约调用表单锁、OSS 和部门能力。

**Architecture:** 在 `ruoyi-api` 增加缺失的窄接口和 DTO 字段，由 `ruoyi-system` 现有实现类适配这些接口。`ruoyi-gis` 只引用 `org.dromara.system.api` 与 `api.domain`，并用策略测试禁止重新引入 system 内部包。

**Tech Stack:** Java 25、Spring Boot、Maven、JUnit 5、Mockito、AssertJ、RuoYi-Plus 模块化 Maven 工程。

## Global Constraints

- 默认使用中文编写说明、文档和提交描述。
- GIS 相关后端改动在 `ruoyi-modules/ruoyi-gis`，跨模块 system 契约只放在 `ruoyi-api`。
- `ruoyi-gis` 不得依赖 `ruoyi-system`。
- `ruoyi-gis/src/main/java` 不得引用 `org.dromara.system.service`、`org.dromara.system.domain`、`org.dromara.system.domain.vo`。
- system 能力由 `org.dromara.system.api` 暴露窄接口，由 `ruoyi-system` 适配实现。
- 每个任务先写失败测试，再写生产代码。
- 验收使用 JDK 25。

---

## File Structure

- `ruoyi-api/src/main/java/org/dromara/system/api/FormLockService.java`：新增跨模块表单锁保存校验契约，只暴露 `checkOwned(String bizType, String bizId)`。
- `ruoyi-api/src/main/java/org/dromara/system/api/OssService.java`：扩展 OSS 上传、下载和删除契约。
- `ruoyi-api/src/main/java/org/dromara/system/api/DeptService.java`：扩展单部门和批量部门查询契约。
- `ruoyi-api/src/main/java/org/dromara/system/api/domain/DeptDTO.java`：补充 `deptCategory`、`leader`。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`：继承 `FormLockService`。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`：实现 api OSS 上传、下载、删除方法和 DTO 转换。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysDeptServiceImpl.java`：实现 api 部门查询方法并转换 `DeptDTO`。
- `ruoyi-modules/ruoyi-gis/pom.xml`：删除 `ruoyi-system` 依赖。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/*.java`：表单锁注入类型改为 `FormLockService`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`：OSS 依赖改为 `OssService`、`OssDTO`、`OssExtDTO`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisParkDeptResolver.java`：部门依赖改为 `DeptService`、`DeptDTO`。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`：部门依赖改为 `DeptService`、`DeptDTO`。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisFormLockPolicyTest.java`：断言 Controller 使用 `FormLockService`。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java`：新增模块边界策略测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`：改用 api OSS 契约。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java`：改用 api 部门契约。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`、`GisPipelineNodeServiceImplTest.java`：园区解析相关 Mock 改用 `DeptService`。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`：实现完成后将 `GIS-CHANGE-0074` 状态改为已处理。
- `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`、`.codex/skills/gis/SKILL.md`：复盘本轮模块边界治理。

---

### Task 1: API 契约与 system 适配

**Files:**
- Create: `ruoyi-api/src/main/java/org/dromara/system/api/FormLockService.java`
- Modify: `ruoyi-api/src/main/java/org/dromara/system/api/OssService.java`
- Modify: `ruoyi-api/src/main/java/org/dromara/system/api/DeptService.java`
- Modify: `ruoyi-api/src/main/java/org/dromara/system/api/domain/DeptDTO.java`
- Modify: `ruoyi-api/pom.xml`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysDeptServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java`

**Interfaces:**
- Produces: `org.dromara.system.api.FormLockService#checkOwned(String bizType, String bizId)`.
- Produces: `OssService#upload(MultipartFile file, OssExtDTO ossExt): OssDTO`.
- Produces: `OssService#download(Long ossId): ResponseEntity<byte[]>`.
- Produces: `OssService#deleteWithValidByIds(Collection<Long> ids, Boolean isValid): Boolean`.
- Produces: `DeptService#selectDeptDtoById(Long deptId): DeptDTO`.
- Produces: `DeptService#selectDeptDtoByIds(Collection<Long> deptIds): List<DeptDTO>`.
- Produces: `DeptDTO#getDeptCategory()` and `DeptDTO#getLeader()`.

- [ ] **Step 1: Write the failing API boundary test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java` with:

```java
package org.dromara.gis;

import org.dromara.system.api.DeptService;
import org.dromara.system.api.FormLockService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.DeptDTO;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS模块边界策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisModuleBoundaryPolicyTest {

    @Test
    void systemApiExposesOnlyContractsRequiredByGis() throws Exception {
        assertThat(FormLockService.class.getDeclaredMethod("checkOwned", String.class, String.class).getReturnType())
            .isEqualTo(Void.TYPE);

        Method upload = OssService.class.getDeclaredMethod("upload", MultipartFile.class, OssExtDTO.class);
        assertThat(upload.getReturnType()).isEqualTo(OssDTO.class);
        assertThat(OssService.class.getDeclaredMethod("download", Long.class).getReturnType())
            .isEqualTo(ResponseEntity.class);
        assertThat(OssService.class.getDeclaredMethod("deleteWithValidByIds", Collection.class, Boolean.class)
            .getReturnType()).isEqualTo(Boolean.class);

        assertThat(DeptService.class.getDeclaredMethod("selectDeptDtoById", Long.class).getReturnType())
            .isEqualTo(DeptDTO.class);
        assertThat(DeptService.class.getDeclaredMethod("selectDeptDtoByIds", Collection.class).getReturnType())
            .isEqualTo(List.class);
        assertThat(DeptDTO.class.getDeclaredField("deptCategory").getType()).isEqualTo(String.class);
        assertThat(DeptDTO.class.getDeclaredField("leader").getType()).isEqualTo(Long.class);
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisModuleBoundaryPolicyTest test
```

Expected: FAIL at compilation because `FormLockService` does not exist and `OssService`/`DeptService` do not expose the new methods.

- [ ] **Step 3: Implement api contracts**

Create `ruoyi-api/src/main/java/org/dromara/system/api/FormLockService.java`:

```java
package org.dromara.system.api;

/**
 * 表单编辑锁跨模块服务契约。
 *
 * @author Liu Hao
 */
public interface FormLockService {

    /**
     * 检查当前登录用户是否仍持有指定业务编辑锁。
     *
     * @param bizType 业务类型
     * @param bizId   业务ID
     */
    void checkOwned(String bizType, String bizId);
}
```

Modify `ruoyi-api/src/main/java/org/dromara/system/api/OssService.java`:

```java
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
```

Add methods before the closing brace:

```java
    /**
     * 上传 MultipartFile 到对象存储服务。
     *
     * @param file   上传文件
     * @param ossExt 扩展信息
     * @return OSS文件信息
     */
    OssDTO upload(MultipartFile file, OssExtDTO ossExt);

    /**
     * 下载OSS文件。
     *
     * @param ossId OSS对象ID
     * @return 文件响应
     */
    ResponseEntity<byte[]> download(Long ossId);

    /**
     * 删除OSS对象存储。
     *
     * @param ids     OSS对象ID集合
     * @param isValid 是否校验
     * @return 删除结果
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
```

Modify `ruoyi-api/src/main/java/org/dromara/system/api/DeptService.java`:

```java
    /**
     * 根据部门ID查询部门。
     *
     * @param deptId 部门ID
     * @return 部门信息
     */
    DeptDTO selectDeptDtoById(Long deptId);

    /**
     * 根据部门ID集合查询部门。
     *
     * @param deptIds 部门ID集合
     * @return 部门信息列表
     */
    List<DeptDTO> selectDeptDtoByIds(Collection<Long> deptIds);
```

Modify `ruoyi-api/src/main/java/org/dromara/system/api/domain/DeptDTO.java`:

```java
    /**
     * 部门类别编码
     */
    private String deptCategory;

    /**
     * 负责人ID
     */
    private Long leader;
```

Modify `ruoyi-api/pom.xml` and add the minimum dependency required by the new API method signatures:

```xml
        <dependency>
            <groupId>org.springframework</groupId>
            <artifactId>spring-web</artifactId>
        </dependency>
```

- [ ] **Step 4: Implement system adapters**

Modify `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`:

```java
import org.dromara.system.api.FormLockService;
```

Change the interface declaration:

```java
public interface ISysFormLockService extends FormLockCleanService, FormLockService {
```

Modify `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java`:

Add a new api upload method beside the existing `upload(MultipartFile, SysOssExt)` method:

```java
    /**
     * 上传 MultipartFile 到对象存储服务，并返回跨模块OSS DTO。
     *
     * @param file   上传文件
     * @param ossExt 扩展信息
     * @return OSS文件信息
     */
    @Override
    public OssDTO upload(MultipartFile file, OssExtDTO ossExt) {
        SysOssVo vo = upload(file, BeanUtil.toBean(ossExt, SysOssExt.class));
        return buildOssDto(vo);
    }
```

No duplicate `download` or `deleteWithValidByIds` methods are needed because existing methods already match the new `OssService` signatures.

Modify `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysDeptServiceImpl.java`:

Replace the existing api `selectDeptsByList` body with a projection that includes `deptCategory` and `leader`:

```java
    @Override
    public List<DeptDTO> selectDeptsByList() {
        List<SysDeptVo> list = deptMapper.selectDeptList(deptMapper.lambda()
            .select(SysDept::getDeptId, SysDept::getDeptName, SysDept::getParentId,
                SysDept::getDeptCategory, SysDept::getLeader)
            .eq(SysDept::getStatus, SystemConstants.NORMAL)
            .build());
        return BeanUtil.copyToList(list, DeptDTO.class);
    }
```

Add api-compatible methods near existing `selectDeptById` and `selectDeptByIds` methods:

```java
    /**
     * 根据部门ID查询跨模块部门信息。
     *
     * @param deptId 部门ID
     * @return 部门信息
     */
    @Override
    public DeptDTO selectDeptDtoById(Long deptId) {
        return BeanUtil.toBean(SpringUtils.getAopProxy(this).selectDeptById(deptId), DeptDTO.class);
    }

    @Override
    public List<DeptDTO> selectDeptDtoByIds(Collection<Long> deptIds) {
        return BeanUtil.copyToList(selectDeptByIds(deptIds), DeptDTO.class);
    }
```

- [ ] **Step 5: Run API boundary test to verify it passes**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisModuleBoundaryPolicyTest test
```

Expected: PASS.

- [ ] **Step 6: Commit Task 1**

```bash
git add ruoyi-api ruoyi-modules/ruoyi-system ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java
git commit -m "feat: 补齐系统能力api契约"
```

---

### Task 2: GIS 主代码迁移到 api 契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisFormLockPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisRelationResponseAssemblerTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisOutfallController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisHydraulicFacilityController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapLayerConfigController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisParkDeptResolver.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRelationResponseAssembler.java`

**Interfaces:**
- Consumes: Task 1 api contracts.
- Produces: GIS main code compiles without `org.dromara.system.service` and `org.dromara.system.domain` references.

- [ ] **Step 1: Update failing tests for the new api contracts**

Modify `GisFormLockPolicyTest`:

```java
import org.dromara.system.api.FormLockService;
```

Replace:

```java
assertThat(field.getType()).isEqualTo(ISysFormLockService.class);
```

With:

```java
assertThat(field.getType()).isEqualTo(FormLockService.class);
```

Modify `GisAttachmentServiceImplTest` imports and fields:

```java
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
```

Replace `ISysOssService` with `OssService`, `SysOssVo` with `OssDTO`, and `SysOssExt` with `OssExtDTO`. Replace captor usage:

```java
ArgumentCaptor<OssExtDTO> captor = ArgumentCaptor.forClass(OssExtDTO.class);
verify(ossService).upload(any(MultipartFile.class), captor.capture());
```

Rename helper:

```java
private OssDTO ossDto(String fileName, String suffix) {
    OssDTO oss = new OssDTO();
    oss.setOssId(99L);
    oss.setOriginalName(fileName);
    oss.setFileName(fileName);
    oss.setFileSuffix(suffix);
    oss.setUrl("https://oss.example/" + fileName);
    return oss;
}
```

Modify `GisRelationResponseAssemblerTest` imports and mock:

```java
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
```

Use `DeptService deptService = mock(DeptService.class)` and create `DeptDTO` objects.

Modify `GisPipelineServiceImplTest` and `GisPipelineNodeServiceImplTest` to use `DeptService` and `DeptDTO` in the `GisParkDeptResolver` test configuration. Stubs must use:

```java
when(sysDeptService.selectDeptDtoById(200L)).thenReturn(dept(200L, 100L, "enterprise"));
```

- [ ] **Step 2: Run tests to verify they fail against current production code**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest,GisAttachmentServiceImplTest,GisRelationResponseAssemblerTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest test
```

Expected: FAIL because GIS production code still injects `ISysFormLockService`、`ISysOssService` and `ISysDeptService`.

- [ ] **Step 3: Replace GIS Controller form lock dependency**

In each listed GIS Controller, replace:

```java
import org.dromara.system.service.ISysFormLockService;
```

With:

```java
import org.dromara.system.api.FormLockService;
```

Replace field type:

```java
private final FormLockService formLockService;
```

Do not change `formLockService.checkOwned(...)` calls.

- [ ] **Step 4: Replace GIS attachment OSS dependency**

Modify `GisAttachmentServiceImpl` imports:

```java
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
```

Replace field:

```java
private final OssService ossService;
```

Replace upload local type:

```java
OssDTO oss = ossService.upload(file, buildOssExt(bizType, bizId, remark, file));
```

Replace helper signatures:

```java
private OssExtDTO buildOssExt(String bizType, String bizId, String remark, MultipartFile file)
```

```java
private GisAttachment buildAttachment(String bizType, String bizId, String attachmentType,
                                      String remark, MultipartFile file, OssDTO oss, Long count,
                                      GisAttachmentBizContext context)
```

Inside `buildOssExt`, instantiate `OssExtDTO`:

```java
OssExtDTO ext = new OssExtDTO();
```

- [ ] **Step 5: Replace GIS department dependencies**

Modify `GisParkDeptResolver` imports:

```java
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
```

Replace field:

```java
private final DeptService deptService;
```

Use:

```java
DeptDTO dept = deptService.selectDeptDtoById(cursor);
```

Modify `GisRelationResponseAssembler` imports:

```java
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
```

Replace constructor field type with `DeptService`. In `selectDeptNameMap`, call `deptService.selectDeptDtoByIds(cleanIds)`, use `List<DeptDTO>` and collect with:

```java
.collect(Collectors.toMap(DeptDTO::getDeptId, DeptDTO::getDeptName, (left, right) -> left));
```

- [ ] **Step 6: Run focused tests to verify migration passes**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest,GisAttachmentServiceImplTest,GisRelationResponseAssemblerTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest test
```

Expected: PASS.

- [ ] **Step 7: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java ruoyi-modules/ruoyi-gis/src/test/java
git commit -m "refactor: GIS改为通过api调用system能力"
```

---

### Task 3: 删除 Maven 依赖并收口边界验证

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/pom.xml`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Task 2 GIS source has no direct system internal imports.
- Produces: `ruoyi-gis` no longer depends on `ruoyi-system` and has a policy test enforcing it.

- [ ] **Step 1: Extend boundary test for Maven and source imports**

Append to `GisModuleBoundaryPolicyTest`:

```java
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
```

Add tests:

```java
    @Test
    void gisPomDoesNotDependOnRuoyiSystem() throws IOException {
        String pom = Files.readString(Path.of("pom.xml"));
        assertThat(pom).doesNotContain("<artifactId>ruoyi-system</artifactId>");
    }

    @Test
    void gisMainSourceDoesNotImportSystemInternalPackages() throws IOException {
        Path sourceRoot = Path.of("src/main/java");
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            List<String> violations = files
                .filter(path -> path.toString().endsWith(".java"))
                .filter(path -> {
                    try {
                        String source = Files.readString(path);
                        return source.contains("org.dromara.system.service")
                            || source.contains("org.dromara.system.domain");
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .map(Path::toString)
                .toList();
            assertThat(violations).isEmpty();
        }
    }
```

- [ ] **Step 2: Run boundary test to verify it fails before pom removal**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisModuleBoundaryPolicyTest test
```

Expected: FAIL because `ruoyi-gis/pom.xml` still contains `ruoyi-system`.

- [ ] **Step 3: Remove ruoyi-system dependency**

Modify `ruoyi-modules/ruoyi-gis/pom.xml` and remove this block:

```xml
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-system</artifactId>
        </dependency>
```

- [ ] **Step 4: Run full target verification**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisModuleBoundaryPolicyTest,GisFormLockPolicyTest,GisAttachmentServiceImplTest,GisRelationResponseAssemblerTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest test
```

Expected: PASS.

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: SUCCESS.

Run:

```bash
rg -n "org\\.dromara\\.system\\.(service|domain)" ruoyi-modules/ruoyi-gis/src/main/java
rg -n "<artifactId>ruoyi-system</artifactId>" ruoyi-modules/ruoyi-gis/pom.xml
git diff --check
```

Expected: both `rg` commands have no output and `git diff --check` exits 0.

- [ ] **Step 5: Update design change record**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0074` result to mention implementation and verification, and change status to:

```md
✅ 已处理
```

- [ ] **Step 6: Add integration pitfall**

Append to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## GIS 模块不能直接依赖 system 模块

**现象**  
`ruoyi-gis` 直接依赖 `ruoyi-system`，并在 Controller 和 Service 中引用 `ISysFormLockService`、`ISysOssService`、`ISysDeptService`、`SysOssVo`、`SysOssExt`、`SysDeptVo` 等 system 内部类型。

**根因**  
早期 GIS 为了快速复用系统能力，绕过 `ruoyi-api` 直接注入 system 内部 Service，导致模块边界被打穿，system 内部 VO/Entity 变动会影响 GIS 编译。

**解决方案**  
跨模块能力必须先在 `ruoyi-api` 暴露窄接口和 DTO，再由 `ruoyi-system` 实现。GIS 主代码只允许引用 `org.dromara.system.api` 与 `org.dromara.system.api.domain`，并通过策略测试禁止 `org.dromara.system.service` 和 `org.dromara.system.domain` 回流。

**相关文件**  
- `ruoyi-api/src/main/java/org/dromara/system/api/*`
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/*`
- `ruoyi-modules/ruoyi-gis/pom.xml`
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java`
```

- [ ] **Step 7: Update GIS skill progress**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-07-16：GIS 模块边界治理完成，`ruoyi-gis` 移除对 `ruoyi-system` 的 Maven 依赖；表单锁、OSS、部门能力统一通过 `ruoyi-api` service 契约调用，并新增策略测试禁止 GIS 主代码直接引用 system 内部 service/domain 包。
```

Append to known issues or notes:

```md
- GIS 后端如需复用 system 能力，必须先补 `ruoyi-api` 窄接口和 DTO，再由 `ruoyi-system` 实现；不得在 `ruoyi-gis` 中新增 `org.dromara.system.service`、`org.dromara.system.domain` 或 `ruoyi-system` Maven 依赖。
```

- [ ] **Step 8: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/pom.xml ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisModuleBoundaryPolicyTest.java docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "refactor: 移除GIS对system模块依赖"
```

---

## Final Verification

- [ ] Run focused tests:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisModuleBoundaryPolicyTest,GisFormLockPolicyTest,GisAttachmentServiceImplTest,GisRelationResponseAssemblerTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest test
```

- [ ] Run compile:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

- [ ] Run boundary scans:

```bash
rg -n "org\\.dromara\\.system\\.(service|domain)" ruoyi-modules/ruoyi-gis/src/main/java
rg -n "<artifactId>ruoyi-system</artifactId>" ruoyi-modules/ruoyi-gis/pom.xml
git diff --check
```

- [ ] Confirm `git status --short` contains only intended files before final report.

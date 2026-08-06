# GIS 通用附件列表查询对象化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `GET /gis/attachment/list` 的入参从三个平铺 `@RequestParam` 收敛为单一查询对象，取消必传校验，新增创建时间范围过滤，并为枚举字段补充可选值 JavaDoc 说明。

**Architecture:** 新增只读查询对象 `GisAttachmentQueryBo`（五字段，不参与实体映射），`IGisAttachmentService.queryList` 签名收敛为单参数。数据权限校验降级为条件触发：仅当 `bizType` 与 `bizId` 同时非空时才调用 `GisAttachmentBizResolver.resolve`，其余组合只做枚举合法性校验。日期范围用 `ge`/`le` 而非 `between`，以支持单边开区间。

**Tech Stack:** Java 17、Spring Boot 3、MyBatis-Plus（`LambdaQueryWrapper`）、Sa-Token、springdoc + therapi-runtime-javadoc、JUnit 5 + Mockito + AssertJ；前端 Vue 3 + TypeScript。

**Spec:** `docs/superpowers/specs/2026-08-06-gis-attachment-list-query-design.md`

## Global Constraints

- 全部新增/修改的 Java 类、字段、方法必须带中文 JavaDoc，句末使用中文句号，`@author Liu Hao`。这是 `ruoyi-gis` 模块既有约定。
- 枚举可选值说明写在字段 JavaDoc 中，**不得引入 `@Schema` 注解**——`ruoyi-gis` 模块全部 BO 均未使用 swagger 注解，文档由 therapi-runtime-javadoc 采集。
- 日期字段必须用 `@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")`，**不得用 `@JsonFormat`**。`/list` 是 GET 接口，查询参数走 `WebDataBinder` 而非 Jackson，`@JsonFormat` 不生效。
- 不修改 `gis_attachment` 表结构、初始化 SQL、增量 SQL。
- 不修改权限标识 `gis:attachment:list`。
- 不修改 `upload`、`download`、`remove` 三个接口及其 Service 方法签名。
- 不修改 `GisAttachmentBo`、`GisAttachment`、`GisAttachmentVo`、`GisAttachmentMapper`、`GisAttachmentBizResolver`。
- 不为 `/list` 引入分页。
- 排序维持 `sortOrder ASC, attachmentId ASC` 不变。
- 测试命令必须同时带 `-Plocal` 和 `-Dmaven.test.skip=false`：
  `mvn -pl ruoyi-modules/ruoyi-gis -Plocal -Dmaven.test.skip=false -Dtest=<类名> -Dsurefire.failIfNoSpecifiedTests=false test`

  **两个参数缺一不可，否则会拿到"假绿"。** 根 `pom.xml:79` 设了 `<maven.test.skip>true</maven.test.skip>`（打包默认跳过测试），不覆盖它 Maven 会输出 `Not compiling test sources` / `Tests are skipped` 然后照样报 `BUILD SUCCESS`。而 surefire 配的是 `<groups>${profiles.active}</groups>`（`pom.xml:575`），本模块测试打的是 `@Tag("local")`，不带 `-Plocal` 则匹配不到任何测试。看到 `BUILD SUCCESS` 时务必确认输出里有 `Tests run: N`，N 不为 0。

- 若 `-pl` 单独执行报 `Could not find artifact org.dromara:ruoyi-common-*:jar:6.0.0`，说明本地仓库缺少当前 `revision` 版本的依赖，先执行一次
  `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests install` 装好依赖，之后 `-pl` 即可独立跑测试。不要改用 `-am` 跑 test phase（会在 common 子模块侧报 `groups/excludedGroups require TestNG, JUnit48+ or JUnit 5`）。

- 主代码编译验证使用：`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`
- Maven 命令需在沙箱外、已批准的 JDK 环境执行（MapStruct Plus 会写 `~/.msp/incrementMark`）。
- 每个任务结束前执行 `git diff --check`，必须无输出。
- 工作分支：`gis-v1.0.0`。不要切换或创建分支。

## File Structure

| 文件 | 动作 | 职责 |
| --- | --- | --- |
| `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentQueryBo.java` | 新建 | 附件列表查询入参，五个查询字段 + 枚举 JavaDoc |
| `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java` | 修改 | `queryList` 签名收敛为单参数 |
| `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java` | 修改 | 条件校验 + 条件查询实现 |
| `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java` | 修改 | `list` 方法改为单对象绑定，去掉 `@NotBlank`/`@RequestParam` |
| `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java` | 修改 | 两处反射签名断言 |
| `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java` | 修改 | 改造既有用例 + 新增 5 个用例 |
| `../nanda-gis-web/src/api/gis/attachment/model.d.ts` | 修改 | 拆分 Query 与 UploadParams 类型 |

任务顺序按依赖关系排列：Task 1 产出 BO（后续全部依赖），Task 2 改服务契约与实现，Task 3 改 Controller 与策略测试，Task 4 改前端类型。

---

### Task 1: 新建 `GisAttachmentQueryBo` 查询对象

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentQueryBo.java`

**Interfaces:**
- Consumes: 无（本任务是起点）
- Produces: `org.dromara.gis.domain.bo.GisAttachmentQueryBo`，Lombok `@Data` 生成以下 getter，供 Task 2/3 使用：
  - `String getBizType()` / `void setBizType(String)`
  - `String getBizId()` / `void setBizId(String)`
  - `String getAttachmentType()` / `void setAttachmentType(String)`
  - `LocalDateTime getBeginCreateTime()` / `void setBeginCreateTime(LocalDateTime)`
  - `LocalDateTime getEndCreateTime()` / `void setEndCreateTime(LocalDateTime)`

本任务只创建一个纯数据类，没有行为可测。它的正确性由 Task 2、Task 3 的测试间接覆盖（编译期即验证字段名与类型）。因此本任务不写独立单测，直接编译验证。

- [ ] **Step 1: 创建查询对象类**

创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentQueryBo.java`，完整内容如下：

```java
package org.dromara.gis.domain.bo;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS通用附件列表查询对象 gis_attachment。
 *
 * @author Liu Hao
 */
@Data
public class GisAttachmentQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联业务类型。
     * 可选值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=水利设施，PIPELINE=管网，PIPELINE_NODE=管网节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点，OPERATION_RECORD=运维记录。
     * 不传表示不限制业务类型。
     */
    private String bizType;

    /**
     * 关联业务标识，优先使用业务编码。
     * 需与bizType同时传入才会执行业务归属与数据权限校验。
     * 不传表示不限制业务对象。
     */
    private String bizId;

    /**
     * 附件业务类型。
     * 可选值：MARKER_IMAGE=标注图片，ENTERPRISE_ATTACHMENT=企业附件，
     * DESIGN_DRAWING=设计图纸，ACCEPTANCE_REPORT=验收报告，SITE_IMAGE=现场图片，
     * INTERNAL_MATERIAL=内部资料，EXTERNAL_FILE=对外文件，OTHER=其他附件。
     * 不传表示不限制附件类型。
     */
    private String attachmentType;

    /**
     * 创建时间范围-开始，闭区间。
     * 格式yyyy-MM-dd HH:mm:ss，不传表示不限制开始时间。
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginCreateTime;

    /**
     * 创建时间范围-结束，闭区间。
     * 格式yyyy-MM-dd HH:mm:ss，不传表示不限制结束时间。
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endCreateTime;
}
```

注意三点：
- 不加 `@AutoMapper`——这是查询对象，不映射到 `GisAttachment` 实体。
- 不加 `@ExcelProperty`——不参与导出。
- `@DateTimeFormat` 来自 `org.springframework.format.annotation`，不是 `com.fasterxml.jackson`。

- [ ] **Step 2: 编译验证**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`
Expected: BUILD SUCCESS

- [ ] **Step 3: 检查空白字符**

Run: `git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentQueryBo.java && git diff --cached --check`
Expected: 无输出

- [ ] **Step 4: 提交**

```bash
git commit -m "feat(gis): 新增附件列表查询对象

Co-Authored-By: Claude Opus 4.8 <noreply@anthropic.com>"
```

---

### Task 2: 服务层契约与查询实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java:17-25`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java:68-89`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java`

**Interfaces:**
- Consumes: `GisAttachmentQueryBo`（Task 1），使用其全部五个 getter。
- Produces: `List<GisAttachmentVo> IGisAttachmentService.queryList(GisAttachmentQueryBo bo)`，供 Task 3 的 Controller 调用。

本任务改的是破坏性签名变更：改完接口后 `GisAttachmentController:57` 会编译失败，`GisAttachmentPolicyTest:107` 会断言失败。这两处分别在 Task 3 修复。**因此本任务的编译与测试验证只针对 `GisAttachmentServiceImplTest`，允许 Controller 与 PolicyTest 暂时红。** 为避免中间状态无法编译，本任务 Step 5 会顺带把 Controller 改为可编译的形式，Task 3 再补齐其 JavaDoc 与策略测试。

- [ ] **Step 1: 改造既有测试用例为 BO 调用**

打开 `GisAttachmentServiceImplTest.java`，把 `queryListChecksBusinessAndReturnsAttachments`（约第 186 行）整体替换为：

```java
    /**
     * 校验同时传入业务类型和业务标识时仍执行业务权限校验。
     */
    @Test
    void queryListChecksBusinessWhenBizTypeAndBizIdBothPresent() {
        when(bizResolver.resolve("ENTERPRISE", "ENT-001")).thenReturn(enterpriseContext());
        GisAttachmentVo attachment = attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L);
        when(attachmentMapper.selectVoList(any())).thenReturn(List.of(attachment));

        List<GisAttachmentVo> result = service.queryList(
            queryBo("ENTERPRISE", "ENT-001", "INTERNAL_MATERIAL"));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getAttachmentId()).isEqualTo(10L);
        verify(bizResolver).resolve("ENTERPRISE", "ENT-001");
    }
```

在文件底部的私有辅助方法区（`enterpriseContext()` 方法之前）新增构造方法：

```java
    /**
     * 构造附件查询对象。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @return 附件查询对象
     */
    private GisAttachmentQueryBo queryBo(String bizType, String bizId, String attachmentType) {
        GisAttachmentQueryBo bo = new GisAttachmentQueryBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        bo.setAttachmentType(attachmentType);
        return bo;
    }
```

在 import 区新增（保持既有 import 的字母序位置）：

```java
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
```

- [ ] **Step 2: 新增覆盖新行为的测试用例**

**先决条件——必须先加 `@BeforeAll` 初始化表信息。** 下面的用例 5、6 要断言 `LambdaQueryWrapper.getSqlSegment()`，这会触发 MyBatis-Plus 的 lambda 列名解析。该解析依赖 `TableInfoHelper` 中的表信息缓存，而 `GisAttachmentServiceImplTest` 现有用例全部用 `any()` 打桩，从未触发过解析，因此类中没有初始化代码。不加这段会导致列名解析失败或拿不到 `create_time`。

在 `resetMock()` 方法之前插入：

```java
    /**
     * 初始化附件实体表信息缓存。
     */
    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisAttachment.class);
    }
```

对应 import：

```java
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.junit.jupiter.api.BeforeAll;
```

（`org.dromara.gis.domain.GisAttachment` 该文件已有 import。）

这与 `GisTopologyEdgePolicyTest:52-55`、`GisMapFeatureCodeResolverTest:70-78` 的既有做法一致。`GisTestMyBatisPlusUtils.initTableInfo` 内部做了幂等判断，重复调用安全。

然后在刚改造的 `queryListChecksBusinessWhenBizTypeAndBizIdBothPresent` 方法之后，插入以下六个测试方法：

```java
    /**
     * 校验只传业务类型时不执行业务权限校验。
     */
    @Test
    void queryListSkipsBusinessCheckWhenBizIdAbsent() {
        when(attachmentMapper.selectVoList(any())).thenReturn(List.of(
            attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L)));

        List<GisAttachmentVo> result = service.queryList(queryBo("ENTERPRISE", null, null));

        assertThat(result).hasSize(1);
        verify(bizResolver, never()).resolve(any(), any());
    }

    /**
     * 校验入参全为空时不执行业务权限校验并返回全量列表。
     */
    @Test
    void queryListSkipsBusinessCheckWhenAllConditionsAbsent() {
        when(attachmentMapper.selectVoList(any())).thenReturn(List.of(
            attachmentVo(10L, "ENTERPRISE", "ENT-001", 99L),
            attachmentVo(11L, "MARKER", "MARKER-001", 100L)));

        List<GisAttachmentVo> result = service.queryList(new GisAttachmentQueryBo());

        assertThat(result).hasSize(2);
        verify(bizResolver, never()).resolve(any(), any());
    }

    /**
     * 校验只传非法业务类型时抛出业务类型错误。
     */
    @Test
    void queryListRejectsInvalidBizTypeWhenBizIdAbsent() {
        assertThatThrownBy(() -> service.queryList(queryBo("UNKNOWN", null, null)))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件业务类型不正确");

        verify(bizResolver, never()).resolve(any(), any());
    }

    /**
     * 校验非法附件类型被拒绝。
     */
    @Test
    void queryListRejectsInvalidAttachmentType() {
        assertThatThrownBy(() -> service.queryList(queryBo(null, null, "UNKNOWN")))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件类型不正确");
    }

    /**
     * 校验创建时间范围条件进入查询。
     */
    @Test
    void queryListAppliesCreateTimeRangeCondition() {
        LocalDateTime begin = LocalDateTime.of(2026, 8, 1, 0, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 8, 6, 23, 59, 59);
        GisAttachmentQueryBo bo = new GisAttachmentQueryBo();
        bo.setBeginCreateTime(begin);
        bo.setEndCreateTime(end);
        ArgumentCaptor<LambdaQueryWrapper<GisAttachment>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        when(attachmentMapper.selectVoList(captor.capture())).thenReturn(List.of());

        service.queryList(bo);

        LambdaQueryWrapper<GisAttachment> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSegment()).contains("create_time", ">=", "<=");
        assertThat(wrapper.getParamNameValuePairs()).containsValue(begin).containsValue(end);
    }

    /**
     * 校验只传开始时间时仍生成单边范围条件。
     */
    @Test
    void queryListAppliesCreateTimeLowerBoundOnly() {
        LocalDateTime begin = LocalDateTime.of(2026, 8, 1, 0, 0, 0);
        GisAttachmentQueryBo bo = new GisAttachmentQueryBo();
        bo.setBeginCreateTime(begin);
        ArgumentCaptor<LambdaQueryWrapper<GisAttachment>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        when(attachmentMapper.selectVoList(captor.capture())).thenReturn(List.of());

        service.queryList(bo);

        LambdaQueryWrapper<GisAttachment> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSegment()).contains("create_time", ">=");
        assertThat(wrapper.getSqlSegment()).doesNotContain("<=");
        assertThat(wrapper.getParamNameValuePairs()).containsValue(begin);
    }
```

在 import 区补充以下 import：

```java
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;
import static org.mockito.Mockito.never;
```

（`org.mockito.ArgumentCaptor`、`org.dromara.gis.domain.GisAttachment`、`org.dromara.common.core.exception.ServiceException`、`assertThatThrownBy` 该文件已有 import，无需重复添加。）

- [ ] **Step 2b: 运行测试确认失败**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Plocal -Dmaven.test.skip=false -Dtest=GisAttachmentServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
Expected: 编译失败，报 `queryList(GisAttachmentQueryBo)` 方法不存在 —— 服务接口尚未改造。

- [ ] **Step 3: 修改服务接口签名**

`IGisAttachmentService.java` 中，把 `queryList` 的声明与 JavaDoc（第 17-25 行）替换为：

```java
    /**
     * 查询业务对象附件列表。
     *
     * @param bo 附件查询条件，全部字段可为空
     * @return 附件列表
     */
    List<GisAttachmentVo> queryList(GisAttachmentQueryBo bo);
```

在 import 区新增：

```java
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
```

- [ ] **Step 4: 修改服务实现**

`GisAttachmentServiceImpl.java` 中，把 `queryList` 方法（第 68-89 行，含其上方 JavaDoc）整体替换为：

```java
    /**
     * 查询业务对象附件列表。
     * 仅当关联业务类型和关联业务标识同时非空时才执行业务归属与数据权限校验。
     *
     * @param bo 附件查询条件，全部字段可为空
     * @return 附件列表
     */
    @Override
    public List<GisAttachmentVo> queryList(GisAttachmentQueryBo bo) {
        boolean hasBizType = StringUtils.isNotBlank(bo.getBizType());
        boolean hasBizId = StringUtils.isNotBlank(bo.getBizId());
        if (hasBizType && hasBizId) {
            bizResolver.resolve(bo.getBizType(), bo.getBizId());
        } else if (hasBizType && GisAttachmentBizTypeEnum.fromCode(bo.getBizType()).isEmpty()) {
            throw new ServiceException("附件业务类型不正确");
        }
        if (StringUtils.isNotBlank(bo.getAttachmentType())
            && !GisAttachmentTypeEnum.isValid(bo.getAttachmentType())) {
            throw new ServiceException("附件类型不正确");
        }
        return attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisAttachment.class)
            .eq(hasBizType, GisAttachment::getBizType, bo.getBizType())
            .eq(hasBizId, GisAttachment::getBizId, bo.getBizId())
            .eq(StringUtils.isNotBlank(bo.getAttachmentType()),
                GisAttachment::getAttachmentType, bo.getAttachmentType())
            .ge(bo.getBeginCreateTime() != null, GisAttachment::getCreateTime, bo.getBeginCreateTime())
            .le(bo.getEndCreateTime() != null, GisAttachment::getCreateTime, bo.getEndCreateTime())
            .orderByAsc(GisAttachment::getSortOrder)
            .orderByAsc(GisAttachment::getAttachmentId));
    }
```

在 import 区新增两条：

```java
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
```

四点说明：
- 原实现有一个 `List<GisAttachmentVo> list = ...; return list;` 的中间变量，这里直接 return，去掉冗余局部变量。
- 用 `ge`/`le` 而非 `between`：`between` 要求两端同时非空才生效，单边传值会被整体跳过。
- `GisAttachment::getCreateTime` 继承自 `BaseEntity`，lambda 可正常解析。
- `bizResolver.resolve` 内部对非法 `bizType` 也抛 `"附件业务类型不正确"`，两条分支错误语义一致。

- [ ] **Step 5: 临时修复 Controller 编译**

`GisAttachmentController.java` 第 53-58 行的 `list` 方法此时会编译失败。改为：

```java
    @SaCheckPermission("gis:attachment:list")
    @GetMapping("/list")
    public R<List<GisAttachmentVo>> list(GisAttachmentQueryBo bo) {
        return R.ok(attachmentService.queryList(bo));
    }
```

在 import 区新增 `import org.dromara.gis.domain.bo.GisAttachmentQueryBo;`。

JavaDoc 与多余 import 的清理在 Task 3 完成，本步只求可编译。

- [ ] **Step 6: 运行测试确认通过**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Plocal -Dmaven.test.skip=false -Dtest=GisAttachmentServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
Expected: PASS，`GisAttachmentServiceImplTest` 全部用例通过（原 9 个，其中 1 个被改造重命名，另新增 6 个，共 15 个）

若 `queryListAppliesCreateTimeRangeCondition` 因 `getSqlSegment()` 中比较符渲染形式不同而失败，先打印实际 `getSqlSegment()` 内容，再据实调整断言的字符串片段；`create_time` 与 `getParamNameValuePairs()` 的值断言必须保留。

- [ ] **Step 7: 检查空白字符并提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisAttachmentService.java \
        ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisAttachmentServiceImpl.java \
        ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java \
        ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisAttachmentServiceImplTest.java
git diff --cached --check
git commit -m "feat(gis): 附件列表查询支持可选条件和创建时间范围

Co-Authored-By: Claude Opus 4.8 <noreply@anthropic.com>"
```

---

### Task 3: Controller 收尾与策略测试对齐

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java:43-58`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java:78`, `:106-107`

**Interfaces:**
- Consumes: `GisAttachmentQueryBo`（Task 1）、`IGisAttachmentService.queryList(GisAttachmentQueryBo)`（Task 2）
- Produces: 无下游 Java 依赖。

- [ ] **Step 1: 修改策略测试的反射签名断言**

`GisAttachmentPolicyTest.java` 第 78 行替换为：

```java
        Method list = GisAttachmentController.class.getDeclaredMethod("list", GisAttachmentQueryBo.class);
```

第 106-107 行替换为：

```java
        assertThat(IGisAttachmentService.class.getDeclaredMethod(
            "queryList", GisAttachmentQueryBo.class).getReturnType()).isEqualTo(List.class);
```

在 import 区新增：

```java
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
```

- [ ] **Step 2: 新增查询对象契约断言**

在 `attachmentServiceAndMapperExposeGeneralContracts` 方法体末尾（`download` 断言之后、方法右花括号之前）追加：

```java
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("bizType").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("bizId").getType()).isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("attachmentType").getType())
            .isEqualTo(String.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("beginCreateTime").getType())
            .isEqualTo(LocalDateTime.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("endCreateTime").getType())
            .isEqualTo(LocalDateTime.class);
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("beginCreateTime")
            .getAnnotation(DateTimeFormat.class).pattern()).isEqualTo("yyyy-MM-dd HH:mm:ss");
        assertThat(GisAttachmentQueryBo.class.getDeclaredField("endCreateTime")
            .getAnnotation(DateTimeFormat.class).pattern()).isEqualTo("yyyy-MM-dd HH:mm:ss");
```

在 import 区新增：

```java
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
```

这组断言锁定 `@DateTimeFormat` 不被误改回 `@JsonFormat`——那是本次最容易悄悄回归的点（改错后编译通过，但日期参数静默绑定失败）。

- [ ] **Step 3: 运行策略测试确认通过**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Plocal -Dmaven.test.skip=false -Dtest=GisAttachmentPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`
Expected: PASS。

本步与常规 TDD 的"先红后绿"不同：Task 2 已经改完生产代码，本步是把**滞后的测试断言**追上生产契约，因此断言从一开始就应当是绿的。若 FAIL，按报错定位是 Task 2 的实现遗漏，还是本任务 Step 1/2 的 import 缺失，修正后重跑。

- [ ] **Step 4: 补齐 Controller 的 list 方法 JavaDoc**

`GisAttachmentController.java` 中，把 `list` 方法及其 JavaDoc（第 43-58 行区域）替换为：

```java
    /**
     * 查询业务对象附件列表。
     *
     * @param bo 附件查询条件，支持按关联业务类型、关联业务标识、附件业务类型和创建时间范围过滤
     * @return 附件列表
     */
    @SaCheckPermission("gis:attachment:list")
    @GetMapping("/list")
    public R<List<GisAttachmentVo>> list(GisAttachmentQueryBo bo) {
        return R.ok(attachmentService.queryList(bo));
    }
```

检查 `jakarta.validation.constraints.NotBlank` 是否仍被使用：`upload` 方法的三个 `@NotBlank` 仍在，**因此该 import 必须保留**。`@RequestParam` 也仍被 `upload` 使用，同样保留。不要误删。

- [ ] **Step 5: 运行附件相关全部测试**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Plocal -Dmaven.test.skip=false -Dtest='GisAttachment*Test' -Dsurefire.failIfNoSpecifiedTests=false test`
Expected: PASS，`GisAttachmentPolicyTest`、`GisAttachmentTypePolicyTest`、`GisAttachmentServiceImplTest` 全部通过

- [ ] **Step 6: 编译验证主代码**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`
Expected: BUILD SUCCESS

- [ ] **Step 7: 检查空白字符并提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisAttachmentController.java \
        ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java
git diff --cached --check
git commit -m "refactor(gis): 附件列表接口收敛为查询对象入参

Co-Authored-By: Claude Opus 4.8 <noreply@anthropic.com>"
```

---

### Task 4: 前端附件查询类型定义

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/attachment/model.d.ts:26-33`

**Interfaces:**
- Consumes: Task 3 定稿的接口契约（`bizType`/`bizId`/`attachmentType` 可选，新增两个日期字段）
- Produces: `GisAttachmentQuery`、`GisAttachmentUploadParams` 两个互相独立的 TS 接口。

**重要：本任务在 `nanda-gis-web` 仓库操作，是与后端不同的 git 仓库。** 先 `cd` 到 `../nanda-gis-web`，提交也在该仓库进行。

- [ ] **Step 1: 拆分查询与上传参数类型**

`model.d.ts` 中，把现有的这两个接口定义：

```ts
export interface GisAttachmentQuery {
  attachmentType?: GisAttachmentType;
  bizId: string;
  bizType: GisAttachmentBizType;
}

export interface GisAttachmentUploadParams extends GisAttachmentQuery {
  attachmentType: GisAttachmentType;
  remark?: string;
}
```

替换为：

```ts
export interface GisAttachmentQuery {
  attachmentType?: GisAttachmentType;
  /** 创建时间范围-开始，闭区间，格式 yyyy-MM-dd HH:mm:ss */
  beginCreateTime?: string;
  bizId?: string;
  bizType?: GisAttachmentBizType;
  /** 创建时间范围-结束，闭区间，格式 yyyy-MM-dd HH:mm:ss */
  endCreateTime?: string;
}

export interface GisAttachmentUploadParams {
  attachmentType: GisAttachmentType;
  bizId: string;
  bizType: GisAttachmentBizType;
  remark?: string;
}
```

关键点：**必须解除 `extends GisAttachmentQuery` 继承。** 上传接口后端仍是 `@NotBlank` 必传，若继续继承已放宽为可选的 `GisAttachmentQuery`，`bizId`/`bizType` 的必传约束会连带丢失，编译期就漏掉真实错误。

字段顺序按字母序排列——该文件现有定义遵循此约定（`perfectionist` 排序规则）。

**两个接口的声明位置保持原样**：`GisAttachmentQuery` 仍紧跟在 `GisAttachmentType` 之后，`GisAttachmentUploadParams` 仍在其后。原因见 Step 3。

- [ ] **Step 2: 类型检查**

```bash
cd ../nanda-gis-web && pnpm typecheck
```
Expected: 无错误。

`attachmentList` 函数签名不变，唯一调用点 `src/views/gisControl/_shared/attachment-panel.vue:90` 仍传 `bizType` + `bizId`，放宽为可选不会破坏它。`attachmentUpload` 的调用点因 `GisAttachmentUploadParams` 三个必填字段未变，同样不受影响。

- [ ] **Step 3: 确认无其他调用点受影响**

```bash
cd ../nanda-gis-web && grep -rn "GisAttachmentQuery\|GisAttachmentUploadParams" src/
```

Expected: 恰好出现在以下三个文件：
- `src/api/gis/attachment/model.d.ts` — 声明处
- `src/api/gis/attachment/index.ts` — `attachmentList` / `attachmentUpload` 的参数类型
- `src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts` — **注意这一个**

第三个文件是文本解析型测试：它读取 `model.d.ts` 源码，用 `indexOf('export interface GisAttachmentQuery')` 作为**切片终止边界**，截取 `export type GisAttachmentType =` 到该行之间的文本，再断言其中包含 `'DESIGN_DRAWING'`、`'ACCEPTANCE_REPORT'`、`'SITE_IMAGE'` 且不含 `'OPERATION_RECORD'`、`'NODE_IMAGE'`。

本任务的改动落在 `GisAttachmentQuery` 声明**内部**及其之后，两个类型别名 `GisAttachmentBizType`、`GisAttachmentType` 及其与 `GisAttachmentQuery` 之间的文本均未变动，因此切片内容不变，该测试仍应通过。

**由此产生一条硬约束：不得调整 `model.d.ts` 中的声明顺序。** `GisAttachmentBizType` → `GisAttachmentType` → `GisAttachmentQuery` 三者的相对位置必须保持原样。若把 `GisAttachmentUploadParams` 挪到 `GisAttachmentQuery` 之前，或在两个类型别名之间插入内容，都会让切片边界失效、测试误报。

- [ ] **Step 4: 运行前端单元测试**

```bash
cd ../nanda-gis-web && pnpm test:unit pipeline-attachment-config
```
Expected: PASS，2 个用例通过。

若失败且报 `attachmentTypeBlock` 相关断言，说明声明顺序被改动，回到 Step 1 恢复原有顺序。

- [ ] **Step 5: 检查空白字符并提交**

```bash
cd ../nanda-gis-web
git add src/api/gis/attachment/model.d.ts
git diff --cached --check
git commit -m "feat(gis): 附件查询类型支持可选条件和创建时间范围

Co-Authored-By: Claude Opus 4.8 <noreply@anthropic.com>"
```

---

## 验收清单

全部任务完成后逐项确认（对应 spec 第 12 节）：

- [ ] 不传任何参数调用 `/gis/attachment/list` 返回 200，不再报"业务类型不能为空"
- [ ] 仅传 `bizType=ENTERPRISE` 返回该业务类型下全部附件
- [ ] 传 `beginCreateTime` 与 `endCreateTime` 时仅返回区间内附件；单边传值按单边界过滤
- [ ] 同时传 `bizType` 与 `bizId` 时数据权限校验无回归，越权访问仍被拒绝
- [ ] 非法 `bizType`、`attachmentType` 仍返回对应错误提示
- [ ] Swagger 文档中 `bizType`、`attachmentType` 展示完整可选值说明
- [ ] 附件上传、下载、删除接口无回归
- [ ] 前端附件面板加载无回归，`pnpm typecheck` 通过
- [ ] `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 通过
- [ ] `git diff --check` 两个仓库均无输出

## 遗留风险

**不带 `bizType` + `bizId` 组合的查询会跨部门返回全量附件。** `gis_attachment` 无 `dept_id`，无法挂 `@DataPermission`。该取舍已在 spec 第 5 节记录并经确认，前提是 `gis:attachment:list` 权限只授予管理与统计角色。若后续要向非管理角色开放无 biz 条件查询，必须另行设计附件侧数据权限方案（为 `gis_attachment` 冗余 `dept_id`，或按可访问业务对象 ID 集合做 `in` 过滤）。上线前应确认该权限的实际授权范围。

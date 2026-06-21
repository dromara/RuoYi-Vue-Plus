# GIS 二期移动标注点后端基础 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增用户标注点主表、基础 CRUD、处理状态更新，并把标注点纳入 GIS 地图图层数据、检索和详情后端接口。

**Architecture:** 按 `ruoyi-gis` 现有标准 CRUD 分层新增 `GisMarker`、BO、VO、Mapper、Service 和 Controller；标注点业务校验集中在 `GisMarkerServiceImpl`。地图集成继续由 `GisMapServiceImpl` 聚合各业务 Mapper，新增 `GisMarkerMapper` 依赖后复用现有地图摘要、分组和详情返回结构。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi-Plus `R<T>` / `PageResult<T>` / `PageQuery`、MapStruct Plus、JUnit 5、Mockito、AssertJ。

## Global Constraints

- 默认中文文档、中文提交信息。
- GIS 后端只改 `ruoyi-modules/ruoyi-gis`、`script/sql/gis.sql`、`docs/superpowers` 和 `.codex/skills/gis` 相关文档。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗或移动端页面代码。
- 新增 Java 类必须包含 `@author Liu Hao`，字段和方法必须有 JavaDoc。
- 遵守 TDD：先写失败测试并确认失败，再补生产代码。
- 新增表前缀必须为 `gis_`，表注释和字段注释必须为中文。
- 日期时间类型使用 `java.time.LocalDateTime`。
- 标注图片、处理记录、移动端页面和完整可见范围组合策略不纳入本计划。

---

## Files

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarker.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerProcessStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerVisibilityScopeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`
- Modify: `script/sql/gis.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

### Task 1: 标注点接口契约、SQL 和枚举

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarker.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerProcessStatusEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerVisibilityScopeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java`
- Modify: `script/sql/gis.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java`

**Interfaces:**
- Produces: `GisMarkerController` route prefix `/gis/marker`
- Produces: `IGisMarkerService` methods `queryById`, `queryPageList`, `queryList`, `insertByBo`, `updateByBo`, `updateStatus`, `deleteWithValidByIds`
- Produces: `GisMarkerMapper extends GisDeptDataPermissionMapper<GisMarker, GisMarkerVo>`
- Produces: `GisMapBizTypeEnum.MARKER("MARKER", "marker", "用户标注点")`

- [ ] **Step 1: Write the failing policy test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java`:

```java
package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMarkerController;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMarkerProcessStatusEnum;
import org.dromara.gis.enums.GisMarkerTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibilityScopeEnum;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.service.IGisMarkerService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS用户标注点接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMarkerPolicyTest {

    @Test
    void markerControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisMarkerController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/marker");

        Method list = GisMarkerController.class.getDeclaredMethod(
            "list",
            GisMarkerBo.class,
            org.dromara.common.mybatis.core.page.PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:list");
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

        Method getInfo = GisMarkerController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:query");
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{markerId}");

        Method add = GisMarkerController.class.getDeclaredMethod("add", GisMarkerBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:add");
        assertThat(add.getAnnotation(PostMapping.class).value()).isEmpty();

        Method edit = GisMarkerController.class.getDeclaredMethod("edit", GisMarkerBo.class);
        assertThat(edit.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:edit");
        assertThat(edit.getAnnotation(PutMapping.class).value()).isEmpty();

        Method status = GisMarkerController.class.getDeclaredMethod("status", GisMarkerBo.class);
        assertThat(status.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:status");
        assertThat(status.getAnnotation(PutMapping.class).value()).containsExactly("/status");

        Method remove = GisMarkerController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:marker:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{markerIds}");
    }

    @Test
    void markerModelsExposeRequiredFields() throws Exception {
        assertThat(GisMarker.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarker.class.getDeclaredField("markerCode").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerName").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerType").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("longitude").getType()).isEqualTo(Double.class);
        assertThat(GisMarker.class.getDeclaredField("latitude").getType()).isEqualTo(Double.class);
        assertThat(GisMarker.class.getDeclaredField("visibilityScope").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("processStatus").getType()).isEqualTo(String.class);
        assertThat(GisMarker.class.getDeclaredField("markerTime").getType()).isEqualTo(LocalDateTime.class);
        assertThat(GisMarkerBo.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
        assertThat(GisMarkerVo.class.getDeclaredField("markerId").getType()).isEqualTo(Long.class);
    }

    @Test
    void markerEnumsExposeRequiredCodes() {
        assertThat(GisMarkerTypeEnum.PROBLEM.getCode()).isEqualTo("PROBLEM");
        assertThat(GisMarkerProcessStatusEnum.PENDING.getCode()).isEqualTo("PENDING");
        assertThat(GisMarkerVisibilityScopeEnum.PRIVATE.getCode()).isEqualTo("PRIVATE");
        assertThat(GisMapBizTypeEnum.MARKER.getCode()).isEqualTo("MARKER");
        assertThat(GisMapBizTypeEnum.MARKER.getLayerCode()).isEqualTo("marker");
    }

    @Test
    void markerServiceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisMarkerMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("GisDeptDataPermissionMapper");
        assertThat(IGisMarkerService.class.getDeclaredMethod("queryById", Long.class).getReturnType())
            .isEqualTo(GisMarkerVo.class);
        assertThat(IGisMarkerService.class.getDeclaredMethod("updateStatus", Long.class, String.class).getReturnType())
            .isEqualTo(Boolean.class);
    }

    @Test
    void markerSqlDeclaresTableLayerMenuAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_marker");
        assertThat(sql).contains("comment = 'GIS用户标注点表'");
        assertThat(sql).contains("comment '标注编号'");
        assertThat(sql).contains("'marker', '用户标注点', 'POINT', 'MARKER'");
        assertThat(sql).contains("gis:marker:list");
        assertThat(sql).contains("gis:marker:status");
        assertThat(sql).contains("gis_marker_type");
        assertThat(sql).contains("gis_marker_process_status");
        assertThat(sql).contains("gis_marker_visibility_scope");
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

- [ ] **Step 2: Run the policy test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerPolicyTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL during test compilation because `GisMarkerController`, `GisMarker`, `GisMarkerBo`, `GisMarkerVo`, marker enums, mapper, and service do not exist yet.

- [ ] **Step 3: Add minimal marker model, enums, mapper, service interface, controller, SQL, and map biz type**

Create the production files with the contract required by the test.

`GisMarkerMapper` must extend `GisDeptDataPermissionMapper<GisMarker, GisMarkerVo>` and override `updateById` with:

```java
@Override
@DataPermission({
    @DataColumn(key = "deptName", value = "dept_id")
})
int updateById(@Param(Constants.ENTITY) GisMarker entity);
```

`IGisMarkerService` must declare:

```java
GisMarkerVo queryById(Long markerId);

PageResult<GisMarkerVo> queryPageList(GisMarkerBo bo, PageQuery pageQuery);

List<GisMarkerVo> queryList(GisMarkerBo bo);

Boolean insertByBo(GisMarkerBo bo);

Boolean updateByBo(GisMarkerBo bo);

Boolean updateStatus(Long markerId, String processStatus);

Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
```

`GisMarkerController` must expose the six planned routes and delegate to `IGisMarkerService`. `status(GisMarkerBo bo)` must call `markerService.updateStatus(bo.getMarkerId(), bo.getProcessStatus())`.

Append `GisMapBizTypeEnum` with:

```java
/**
 * 用户标注点。
 */
MARKER("MARKER", "marker", "用户标注点");
```

When adding this enum constant, ensure the previous enum constant ends with a comma, and `MARKER` is the last constant before the semicolon.

Append SQL to `script/sql/gis.sql`:

```sql
-- ----------------------------
-- GIS 用户标注点表
-- ----------------------------
drop table if exists gis_marker;
create table gis_marker
(
    marker_id         bigint        not null comment '标注点ID',
    dept_id           bigint        null comment '部门ID',
    marker_code       varchar(64)   not null comment '标注编号',
    marker_name       varchar(128)  not null comment '标注名称',
    marker_type       varchar(32)   not null comment '标注类型',
    description       varchar(1000) null comment '详细描述',
    region_name       varchar(128)  null comment '所属区域名称',
    enterprise_id     bigint        null comment '所属企业ID',
    longitude         double        null comment '经度',
    latitude          double        null comment '纬度',
    coordinate_system varchar(32)   null comment '坐标系',
    visibility_scope  varchar(32)   not null comment '可见范围',
    process_status    varchar(32)   not null comment '处理状态',
    create_user_id    bigint        null comment '创建人ID',
    marker_time       datetime      null comment '标注时间',
    status            char(1)       not null default '0' comment '状态，0启用，1禁用',
    remark            varchar(500)  null comment '备注',
    create_dept       bigint        null comment '创建部门',
    create_by         bigint        null comment '创建者',
    create_time       datetime      null comment '创建时间',
    update_by         bigint        null comment '更新者',
    update_time       datetime      null comment '更新时间',
    del_flag          char(1)       not null default '0' comment '删除标志，0存在，1删除',
    primary key (marker_id),
    unique key uk_gis_marker_code (marker_code),
    key idx_gis_marker_dept_id (dept_id),
    key idx_gis_marker_enterprise_id (enterprise_id),
    key idx_gis_marker_create_user (create_user_id),
    key idx_gis_marker_type_status (marker_type, process_status),
    key idx_gis_marker_location (longitude, latitude)
) comment = 'GIS用户标注点表';
```

Also add one `gis_map_layer_config` row for `marker`, one marker menu with button permissions, and three marker dict types plus dict data values matching the design.

- [ ] **Step 4: Run the policy test to verify GREEN**

Run the same Maven command from Step 2.

Expected: `GisMarkerPolicyTest` passes.

- [ ] **Step 5: Commit Task 1**

```bash
git add script/sql/gis.sql \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarker.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerTypeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerProcessStatusEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerVisibilityScopeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMarkerPolicyTest.java
git commit -m "新增GIS标注点接口契约"
```

### Task 2: 标注点服务基础闭环

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java`

**Interfaces:**
- Consumes: Task 1 model, mapper, service interface, controller contract.
- Produces: working CRUD service behavior and validation rules.

- [ ] **Step 1: Write failing service tests**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java` with tests:

```java
package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS用户标注点服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerServiceImplTest.TestConfig.class)
class GisMarkerServiceImplTest {

    @jakarta.annotation.Resource
    private GisMarkerMapper markerMapper;

    @jakarta.annotation.Resource
    private GisMarkerServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(markerMapper);
    }

    @Test
    void insertByBoFillsDefaultsAndPersistsMarker() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerCode(null);
        bo.setProcessStatus(null);
        bo.setMarkerTime(null);
        bo.setCreateUserId(null);
        bo.setStatus(null);
        when(markerMapper.insert(any(GisMarker.class))).thenAnswer(invocation -> {
            GisMarker marker = invocation.getArgument(0);
            marker.setMarkerId(1L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).insert(captor.capture());
        assertThat(captor.getValue().getMarkerCode()).startsWith("MK");
        assertThat(captor.getValue().getProcessStatus()).isEqualTo("PENDING");
        assertThat(captor.getValue().getMarkerTime()).isNotNull();
        assertThat(captor.getValue().getCreateUserId()).isEqualTo(0L);
        assertThat(captor.getValue().getStatus()).isEqualTo("0");
    }

    @Test
    void insertByBoRejectsDuplicateMarkerCode() {
        GisMarkerBo bo = buildBo();
        when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注编号已存在");

        verify(markerMapper, never()).insert(any(GisMarker.class));
    }

    @Test
    void insertByBoRejectsInvalidMarkerType() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerType("BAD");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注类型不正确");
    }

    @Test
    void insertByBoRejectsInvalidVisibilityScope() {
        GisMarkerBo bo = buildBo();
        bo.setVisibilityScope("BAD");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("可见范围不正确");
    }

    @Test
    void insertByBoRejectsInvalidCoordinate() {
        GisMarkerBo bo = buildBo();
        bo.setLongitude(200D);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注坐标不正确");
    }

    @Test
    void updateByBoKeepsExistingProcessStatusOutOfNormalEdit() {
        GisMarkerBo bo = buildBo();
        bo.setMarkerId(1L);
        bo.setProcessStatus("CLOSED");
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(captor.getValue().getProcessStatus()).isNull();
    }

    @Test
    void updateStatusUsesUpdateByIdWithProcessStatus() {
        when(markerMapper.updateById(any(GisMarker.class))).thenReturn(1);

        Boolean result = service.updateStatus(1L, "PROCESSING");

        assertThat(result).isTrue();
        ArgumentCaptor<GisMarker> captor = ArgumentCaptor.forClass(GisMarker.class);
        verify(markerMapper).updateById(captor.capture());
        assertThat(captor.getValue().getMarkerId()).isEqualTo(1L);
        assertThat(captor.getValue().getProcessStatus()).isEqualTo("PROCESSING");
    }

    private GisMarkerBo buildBo() {
        GisMarkerBo bo = new GisMarkerBo();
        bo.setDeptId(10L);
        bo.setMarkerCode("MK-001");
        bo.setMarkerName("现场问题点");
        bo.setMarkerType("PROBLEM");
        bo.setDescription("排口附近有异味");
        bo.setRegionName("江北新区");
        bo.setEnterpriseId(20L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setVisibilityScope("PARK");
        bo.setProcessStatus("PENDING");
        bo.setCreateUserId(100L);
        bo.setMarkerTime(LocalDateTime.of(2026, 6, 22, 10, 0));
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerMapper markerMapper() {
            return mock(GisMarkerMapper.class);
        }

        @Bean
        GisMarkerServiceImpl gisMarkerService(GisMarkerMapper markerMapper) {
            return new GisMarkerServiceImpl(markerMapper);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
```

- [ ] **Step 2: Run service tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerServiceImplTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisMarkerServiceImpl` does not exist or does not implement the tested behavior.

- [ ] **Step 3: Implement service behavior**

Create `GisMarkerServiceImpl` following `GisMapLayerConfigServiceImpl` and `GisEnterpriseServiceImpl` structure.

Required implementation decisions:

- `buildQueryWrapper(GisMarkerBo bo)` must tolerate null BO by creating an empty query object.
- `insertByBo` must fill defaults before validation.
- `updateByBo` must set `processStatus` to null before validation and update, so normal edit cannot change processing state.
- `updateStatus` must validate `markerId` and process status, then call `markerMapper.updateById(update)`.
- `deleteWithValidByIds` can directly call `markerMapper.deleteByIds(ids)` in this step.

Required helper signatures:

```java
private LambdaQueryWrapper<GisMarker> buildQueryWrapper(GisMarkerBo bo)

private void fillDefaultsBeforeInsert(GisMarker entity)

private void validEntityBeforeSave(GisMarker entity)

private void validMarkerType(String markerType)

private void validProcessStatus(String processStatus)

private void validVisibilityScope(String visibilityScope)

private void validMarkerCoordinate(Double longitude, Double latitude)

private String generateMarkerCode()
```

`generateMarkerCode()` must return a deterministic `MK` prefix string using current time and a random suffix:

```java
return "MK" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
    .format(LocalDateTime.now()) + cn.hutool.core.util.IdUtil.fastSimpleUUID().substring(0, 6).toUpperCase();
```

Validation messages must match the design and tests exactly.

- [ ] **Step 4: Run policy and service tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: both test classes pass.

- [ ] **Step 5: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerController.java
git commit -m "实现GIS标注点基础服务"
```

### Task 3: 地图图层、检索和详情集成

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMarkerMapper`, `GisMarkerVo`, `GisMapBizTypeEnum.MARKER`.
- Produces: marker layer data, marker search group, marker feature detail.

- [ ] **Step 1: Add failing map service tests**

Append these tests to `GisMapServiceImplTest`:

```java
@Test
void queryLayerDataReturnsMarkerFeaturesInsideViewport() {
    when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("marker", "1")));
    GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
    when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));
    GisMapLayerDataBo bo = new GisMapLayerDataBo();
    bo.setLayerCodes(List.of("marker"));
    bo.setMinLongitude(118D);
    bo.setMinLatitude(32D);
    bo.setMaxLongitude(119D);
    bo.setMaxLatitude(33D);

    List<GisMapLayerDataVo> data = service.queryLayerData(bo);

    assertThat(data).hasSize(1);
    assertThat(data.getFirst().getLayerCode()).isEqualTo("marker");
    assertThat(data.getFirst().getFeatures()).hasSize(1);
    assertThat(data.getFirst().getFeatures().getFirst().getFeatureId()).isEqualTo("MARKER:1");
    assertThat(data.getFirst().getFeatures().getFirst().getName()).isEqualTo("现场问题点");
}

@Test
void searchGroupsMarkerResultsAndMarksLocated() {
    GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
    when(outfallMapper.selectVoList(any())).thenReturn(List.of());
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
    when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("问题");

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups()).hasSize(1);
    assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("MARKER");
    assertThat(result.getGroups().getFirst().getItems().getFirst().getFeatureId()).isEqualTo("MARKER:1");
}

@Test
void queryFeatureDetailReturnsMarkerDetail() {
    GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
    when(markerMapper.selectVoById(1L)).thenReturn(marker);
    GisMapFeatureDetailBo bo = new GisMapFeatureDetailBo();
    bo.setBizType("MARKER");
    bo.setBizId(1L);

    GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

    assertThat(detail.getBizType()).isEqualTo("MARKER");
    assertThat(detail.getBizId()).isEqualTo(1L);
    assertThat(detail.getName()).isEqualTo("现场问题点");
    assertThat(detail.getLocated()).isTrue();
    assertThat(detail.getDetail()).isSameAs(marker);
}

private GisMarkerVo markerVo(Long markerId, String markerCode, String markerName, Double longitude, Double latitude) {
    GisMarkerVo marker = new GisMarkerVo();
    marker.setMarkerId(markerId);
    marker.setMarkerCode(markerCode);
    marker.setMarkerName(markerName);
    marker.setMarkerType("PROBLEM");
    marker.setProcessStatus("PENDING");
    marker.setVisibilityScope("PARK");
    marker.setRegionName("江北新区");
    marker.setDescription("排口附近有异味");
    marker.setLongitude(longitude);
    marker.setLatitude(latitude);
    marker.setStatus("0");
    return marker;
}
```

Also update `TestConfig` to provide `GisMarkerMapper markerMapper()` and `GisMapServiceImpl` constructor arguments including marker mapper.

- [ ] **Step 2: Run map service tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMapServiceImplTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisMapServiceImpl` does not query marker data yet and constructor/test config does not include marker mapper until production code is updated.

- [ ] **Step 3: Implement marker integration in map service**

Modify `GisMapServiceImpl`:

- Add import `org.dromara.gis.domain.GisMarker`.
- Add import `org.dromara.gis.domain.vo.GisMarkerVo`.
- Add import `org.dromara.gis.mapper.GisMarkerMapper`.
- Add field `private final GisMarkerMapper markerMapper;`.
- In `search`, add:

```java
addIfSupported(items, GisMapBizTypeEnum.MARKER, bizTypes, () -> searchMarkers(keyword, includeDisabled));
```

- In `queryFeatureDetail`, add switch case:

```java
case MARKER -> markerDetail(bizId);
```

- In `queryLayerFeatures`, add branch for `GisMapBizTypeEnum.MARKER` returning marker features through `GisMapFeatureAssembler.fromMarkerOrNull`.

Add `GisMapFeatureAssembler.fromMarkerOrNull(GisMarkerVo marker, String layerCode)` beside the existing `fromEnterpriseOrNull` and `fromMonitorDeviceOrNull` helpers:

```java
/**
 * 将用户标注点转换为地图要素。
 *
 * @param marker    用户标注点
 * @param layerCode 图层编码
 * @return 地图要素，缺坐标时返回 null
 */
public static GisMapFeatureVo fromMarkerOrNull(GisMarkerVo marker, String layerCode) {
    if (marker == null || marker.getLongitude() == null || marker.getLatitude() == null) {
        return null;
    }
    Map<String, Object> summary = summary(
        "标注名称", marker.getMarkerName(),
        "标注类型", marker.getMarkerType(),
        "处理状态", marker.getProcessStatus(),
        "可见范围", marker.getVisibilityScope(),
        "所属区域", marker.getRegionName()
    );
    return point(
        GisMapBizTypeEnum.MARKER,
        marker.getMarkerId(),
        layerCode,
        marker.getMarkerName(),
        marker.getMarkerCode(),
        marker.getStatus(),
        marker.getLongitude(),
        marker.getLatitude(),
        summary
    );
}
```

Add these helper methods in `GisMapServiceImpl`:

```java
private List<GisMapSearchItemVo> searchMarkers(String keyword, boolean includeDisabled) {
    return markerMapper.selectVoList(Wrappers.lambdaQuery(GisMarker.class)
            .eq(!includeDisabled, GisMarker::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
        .stream()
        .filter(item -> matches(keyword, item.getMarkerName(), item.getMarkerCode(), item.getDescription(), item.getRegionName()))
        .map(this::markerSearchItem)
        .toList();
}

private GisMapSearchItemVo markerSearchItem(GisMarkerVo marker) {
    return toSearchItem(
        GisMapFeatureAssembler.fromMarkerOrNull(marker, GisMapBizTypeEnum.MARKER.getLayerCode()),
        GisMapBizTypeEnum.MARKER,
        marker.getMarkerId(),
        GisMapBizTypeEnum.MARKER.getLayerCode(),
        marker.getMarkerName(),
        marker.getMarkerCode(),
        marker.getStatus(),
        marker.getLongitude(),
        marker.getLatitude(),
        GisMapGeometryTypeEnum.POINT.getCode(),
        null,
        markerSummary(marker)
    );
}

private GisMapFeatureDetailVo markerDetail(Long markerId) {
    GisMarkerVo marker = markerMapper.selectVoById(markerId);
    if (marker == null) {
        throw new ServiceException("地图要素不存在或无权访问");
    }
    return toFeatureDetail(
        GisMapBizTypeEnum.MARKER,
        marker.getMarkerId(),
        GisMapFeatureAssembler.fromMarkerOrNull(marker, GisMapBizTypeEnum.MARKER.getLayerCode()),
        marker.getMarkerName(),
        marker.getMarkerCode(),
        marker.getStatus(),
        marker.getLongitude(),
        marker.getLatitude(),
        GisMapGeometryTypeEnum.POINT.getCode(),
        null,
        markerSummary(marker),
        marker
    );
}

private Map<String, Object> markerSummary(GisMarkerVo marker) {
    Map<String, Object> summary = new LinkedHashMap<>();
    summary.put("markerType", marker.getMarkerType());
    summary.put("processStatus", marker.getProcessStatus());
    summary.put("visibilityScope", marker.getVisibilityScope());
    summary.put("regionName", marker.getRegionName());
    summary.put("description", marker.getDescription());
    return summary;
}
```

Keep the existing private `summary` varargs helper in `GisMapFeatureAssembler` and use it inside `fromMarkerOrNull`, matching the existing enterprise, 排口 and device assemblers.

- [ ] **Step 4: Run marker and map tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: all three test classes pass.

- [ ] **Step 5: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "接入GIS标注点地图能力"
```

### Task 4: 文档、复盘和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Task 1-3 implementation commits and test results.
- Produces: final documentation state with stable commit hashes and validation evidence.

- [ ] **Step 1: Run final verification**

Run:

```bash
git diff --check
```

Expected: no output.

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: all specified tests pass.

- [ ] **Step 2: Update GIS design and phase documents**

Update `docs/superpowers/GIS-DESIGN-CHANGES.md` row `GIS-CHANGE-0029`:

- Replace status `🔄 处理中` with `✅ 已处理`.
- Add implementation commit hashes from Task 1-3.
- Add final verification command result, including exact test class count and test count from Maven output.

Update `docs/superpowers/gis-phase2/README.md`:

- Add implementation plan link to the document index:

```md
| 计划 | [移动标注点后端基础实施计划](../plans/2026-06-22-gis-phase2-marker-basic.md) | 二期第 7 步实施拆解：标注主表、CRUD、状态管理、地图接口集成和最终验收 |
```

- Update the 第 7 步 task row:
  - `设计 88e36aa1d；计划 <plan-commit>；实现 <task1-commit>、<task2-commit>、<task3-commit>`
  - Validation record from Step 1.
  - Status `✅ 已完成`.

- Add one acceptance record row for the final Maven command.

- [ ] **Step 3: Update GIS skill progress and pitfalls**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-22：GIS 二期第 7 步移动标注点后端基础接口完成；新增 `gis_marker` 表、标注类型/处理状态/可见范围枚举字典、`/gis/marker` 基础 CRUD 与状态接口，并将标注点纳入地图图层数据、全要素检索和要素详情后端接口；图片上传、处理记录和移动端页面拆到后续步骤。
```

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` only if implementation encountered an issue. Use this format:

```md
## YYYY-MM-DD 标题

**现象**：描述本次实现中观察到的具体失败、异常或验收偏差。

**根因**：说明导致该现象的代码、配置、测试或流程原因。

**解决方案**：说明已采用的修复方式和后续避免同类问题的约束。

**相关文件**：列出涉及的真实文件路径。
```

If no issue occurred, append a short non-issue note is not required.

- [ ] **Step 4: Run documentation checks**

Run:

```bash
rg -n "待提交|本次提交|待实施|进行中" docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
```

Expected: no matches for completed 第 7 步 rows. Existing unrelated pending items such as external token confirmation may remain.

Run:

```bash
git diff --check
```

Expected: no output.

- [ ] **Step 5: Commit Task 4**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase2/README.md \
  .codex/skills/gis/SKILL.md \
  .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS移动标注点后端文档"
```

## Final Verification Command

After all tasks complete, run:

```bash
git status --short
git diff --check
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected:

- `git status --short` shows no unrelated working tree changes after the final commit.
- `git diff --check` prints no output.
- Maven exits with code 0 and reports all specified tests passing.

## Self-Review

- Spec coverage: Task 1 covers SQL, enums, marker CRUD contract, menu permissions, dicts, and `MARKER` business type. Task 2 covers marker CRUD behavior, defaults, validation, status update, and data-permission-friendly update path. Task 3 covers marker map layer data, search, and feature detail. Task 4 covers documentation, phase ledger, skill progress, and final verification.
- Scope control: marker attachment table, marker process record table, image upload, watermark, mobile pages, offline sync, and full visibility-scope authorization remain outside this plan, matching the approved design.
- Type consistency: `markerId`, `markerCode`, `markerName`, `markerType`, `visibilityScope`, `processStatus`, `markerTime`, and `MARKER` are used consistently across model, service, controller, SQL, and map integration.

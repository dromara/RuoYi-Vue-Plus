# GIS 用户自定义标注后端闭环 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `ruoyi-gis` 中完成用户自定义标注后端闭环，使标注可维护、可同步地图空间要素、可进入全局检索和弹窗详情。

**Architecture:** 采用三张业务表拆分标注主数据、附件关系和处理记录；主标注服务负责空间要素同步，附件和处理记录服务只维护各自边界。弹窗聚合继续由 `GisMapDisplayServiceImpl` 负责，新增 `user_annotation` 分支和懒加载 tab。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、Mapstruct Plus、RuoYi Plus `BaseMapperPlus`、`QueryBuilder`、JUnit 5、Mockito。

---

## File Structure

### Create

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisUserMarker.java`：用户标注主实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarkerAttachment.java`：标注附件关系实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMarkerHandle.java`：标注处理记录实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisUserMarkerBo.java`：标注请求/查询 BO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerAttachmentBo.java`：附件请求/查询 BO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMarkerHandleBo.java`：处理记录请求/查询 BO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisUserMarkerVo.java`：标注响应/导出 VO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerAttachmentVo.java`：附件响应 VO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMarkerHandleVo.java`：处理记录响应 VO。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisUserMarkerMapper.java`：标注 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerAttachmentMapper.java`：附件 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMarkerHandleMapper.java`：处理记录 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisUserMarkerService.java`：标注服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerAttachmentService.java`：附件服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerHandleService.java`：处理记录服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisUserMarkerServiceImpl.java`：标注服务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImpl.java`：附件服务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerHandleServiceImpl.java`：处理记录服务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisUserMarkerController.java`：标注维护接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerAttachmentController.java`：附件维护接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMarkerHandleController.java`：处理记录维护接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerTypeEnum.java`：标注类型枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerStatusEnum.java`：标注处理状态枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerVisibleScopeEnum.java`：标注可见范围枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMarkerAttachmentTypeEnum.java`：标注附件类型枚举。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisUserMarkerServiceImplTest.java`：标注服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java`：附件服务测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerHandleServiceImplTest.java`：处理记录服务测试。

### Modify

- `script/sql/gis.sql`：新增三张表、菜单权限、`user_annotation` 图层接入状态和弹窗配置初始化。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`：新增用户标注弹窗分支。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`：补用户标注弹窗测试，并在最小 Spring 上下文注册新 Mapstruct mapper。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`：确保新增枚举策略仍通过。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDecimalTypePolicyTest.java`：确保新增 SQL/Java 非金额小数字段仍使用 `double` / `Double`。
- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：完成后追加复盘。
- `.codex/skills/gis/SKILL.md`：完成后更新当前进度和已知问题。

---

### Task 1: Add SQL, Enums, Domain, BO, VO, Mapper Skeletons

**Files:**
- Modify: `script/sql/gis.sql`
- Create: all domain/bo/vo/mapper/enums listed above
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDecimalTypePolicyTest.java`

- [ ] **Step 1: Write enum and decimal policy expectations**

No test code should need behavioral changes if current policy tests scan the GIS package and SQL globally. After adding new files, these tests must fail if:

```text
新增枚举性质字段没有对应 Enum 类
新增非金额小数字段使用 BigDecimal 或 decimal
```

- [ ] **Step 2: Run policy tests before implementation**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnumTypePolicyTest,GisDecimalTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS before edits, then still PASS after SQL/domain/enums are added.

- [ ] **Step 3: Add SQL tables and initial config**

Add tables to `script/sql/gis.sql`:

```sql
create table gis_user_marker (
    marker_id         bigint(20)    not null                   comment '标注ID',
    dept_id           bigint(20)    not null                   comment '所属组织/园区ID',
    enterprise_id     bigint(20)    default null               comment '所属企业ID',
    marker_code       varchar(64)   not null                   comment '标注编号',
    marker_name       varchar(100)  not null                   comment '标注名称',
    marker_type       varchar(30)   not null                   comment '标注类型',
    description       varchar(1000) default null               comment '详细描述',
    location_desc     varchar(255)  default null               comment '位置描述',
    longitude         double        not null                   comment '经度',
    latitude          double        not null                   comment '纬度',
    coordinate_system varchar(20)   default 'WGS84'            comment '坐标系',
    visible_scope     varchar(30)   default 'self'             comment '可见范围',
    marker_time       datetime      default null               comment '标注时间',
    status            varchar(30)   default 'pending'          comment '处理状态',
    create_dept       bigint(20)    default null               comment '创建部门',
    create_by         bigint(20)    default null               comment '创建者',
    create_time       datetime                                 comment '创建时间',
    update_by         bigint(20)    default null               comment '更新者',
    update_time       datetime                                 comment '更新时间',
    del_flag          char(1)       default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark            varchar(500)  default null               comment '备注',
    primary key (marker_id),
    unique key uk_gis_marker_code (marker_code),
    key idx_gis_marker_dept_id (dept_id),
    key idx_gis_marker_enterprise_id (enterprise_id),
    key idx_gis_marker_type_status (marker_type, status)
) engine=innodb comment = 'GIS用户标注表';

create table gis_marker_attachment (
    attachment_id   bigint(20)   not null                   comment '附件ID',
    marker_id       bigint(20)   not null                   comment '标注ID',
    oss_id          bigint(20)   not null                   comment 'OSS文件ID',
    attachment_type varchar(30)  not null                   comment '附件类型',
    file_name       varchar(200) default null               comment '文件名称',
    sort_order      int          default 0                  comment '排序',
    status          char(1)      default '0'                comment '状态（0启用 1禁用）',
    create_dept     bigint(20)   default null               comment '创建部门',
    create_by       bigint(20)   default null               comment '创建者',
    create_time     datetime                                comment '创建时间',
    update_by       bigint(20)   default null               comment '更新者',
    update_time     datetime                                comment '更新时间',
    del_flag        char(1)      default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark          varchar(500) default null               comment '备注',
    primary key (attachment_id),
    key idx_gis_marker_attachment_marker_id (marker_id),
    key idx_gis_marker_attachment_oss_id (oss_id)
) engine=innodb comment = 'GIS标注附件表';

create table gis_marker_handle (
    handle_id      bigint(20)    not null                   comment '处理记录ID',
    marker_id      bigint(20)    not null                   comment '标注ID',
    handle_status  varchar(30)   not null                   comment '处理后状态',
    handle_content varchar(1000) not null                   comment '处理内容',
    handle_result  varchar(1000) default null               comment '处理结果',
    handle_time    datetime      default null               comment '处理时间',
    handler_id     bigint(20)    default null               comment '处理人ID',
    handler_name   varchar(100)  default null               comment '处理人名称',
    status         char(1)       default '0'                comment '状态（0启用 1禁用）',
    create_dept    bigint(20)    default null               comment '创建部门',
    create_by      bigint(20)    default null               comment '创建者',
    create_time    datetime                                 comment '创建时间',
    update_by      bigint(20)    default null               comment '更新者',
    update_time    datetime                                 comment '更新时间',
    del_flag       char(1)       default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark         varchar(500)  default null               comment '备注',
    primary key (handle_id),
    key idx_gis_marker_handle_marker_id (marker_id),
    key idx_gis_marker_handle_status (handle_status)
) engine=innodb comment = 'GIS标注处理记录表';
```

Also update existing `user_annotation` layer row:

```sql
-- user_annotation layer should use business_table='gis_user_marker', implemented_flag='1'
```

Add menu entries under `gis平台` for `用户标注`, with query/add/edit/remove/export permissions using `gis:marker:*`.

- [ ] **Step 4: Add enum classes**

Use this shape for each enum:

```java
package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS标注处理状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerStatusEnum {

    /**
     * 待处理。
     */
    PENDING("pending", "待处理"),

    /**
     * 处理中。
     */
    PROCESSING("processing", "处理中"),

    /**
     * 已处理。
     */
    HANDLED("handled", "已处理"),

    /**
     * 已关闭。
     */
    CLOSED("closed", "已关闭");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;
}
```

Create the other three enum classes with the same style:

```text
GisMarkerTypeEnum: PROBLEM("problem","问题点"), INSPECTION("inspection","巡查点"), OTHER("other","其他")
GisMarkerVisibleScopeEnum: SELF("self","本人"), ENTERPRISE("enterprise","同企业"), PLATFORM("platform","全平台")
GisMarkerAttachmentTypeEnum: IMAGE("image","图片"), VIDEO("video","视频")
```

- [ ] **Step 5: Add domain/BO/VO/mapper skeletons**

Follow existing `GisEmergencyPool` and `GisEmergencyPoolBo` structure. Each entity:

```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_user_marker")
public class GisUserMarker extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "marker_id")
    private Long markerId;
    private Long deptId;
    private Long enterpriseId;
    private String markerCode;
    private String markerName;
    private String markerType;
    private String description;
    private String locationDesc;
    private Double longitude;
    private Double latitude;
    private String coordinateSystem;
    private String visibleScope;
    private LocalDateTime markerTime;
    private String status;
    @TableLogic
    private String delFlag;
    private String remark;
}
```

Each mapper extends `BaseMapperPlus<Entity, Vo>`. Add these default helpers:

```java
default boolean existsByMarkerCode(String markerCode, Long markerId) {
    return this.lambda()
        .eq(GisUserMarker::getMarkerCode, markerCode)
        .ne(markerId != null, GisUserMarker::getMarkerId, markerId)
        .exists();
}

default long countByMarkerId(Long markerId) {
    return this.lambda()
        .eq(GisMarkerAttachment::getMarkerId, markerId)
        .count();
}
```

For `GisMarkerAttachmentMapper` and `GisMarkerHandleMapper`, add `countByMarkerId(Long markerId)` and `deleteByMarkerIds(Collection<Long> markerIds)` with this exact pattern:

```java
default long countByMarkerId(Long markerId) {
    return this.lambda()
        .eq(GisMarkerAttachment::getMarkerId, markerId)
        .count();
}

default int deleteByMarkerIds(Collection<Long> markerIds) {
    return this.delete(QueryBuilder.lambda(GisMarkerAttachment.class)
        .inIfNotEmpty(GisMarkerAttachment::getMarkerId, markerIds)
        .build());
}
```

Use `GisMarkerHandle` in the handle mapper equivalent.

- [ ] **Step 6: Run policy tests**

Run the command from Step 2.

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis
git commit -m "feat: 新增GIS用户标注基础模型"
```

---

### Task 2: Implement User Marker Service With Spatial Sync

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisUserMarkerServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisUserMarkerService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisUserMarkerServiceImpl.java`
- Modify: register `GisUserMarkerBoToGisUserMarkerMapperImpl` and `GisUserMarkerVoToGisUserMarkerMapperImpl` in this test configuration.

- [ ] **Step 1: Write failing service tests**

Create tests covering:

```java
@Test
public void insertByBoRejectsDuplicateMarkerCode() {
    GisUserMarkerBo bo = buildBo();
    when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(true);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("标注编号已存在");

    verify(markerMapper, never()).insert(any(GisUserMarker.class));
    verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
}

@Test
public void insertByBoRejectsInvalidLongitude() {
    GisUserMarkerBo bo = buildBo();
    bo.setLongitude(181D);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("经度范围必须在-180到180之间");
}

@Test
public void insertByBoWritesSpatialFeature() {
    GisUserMarkerBo bo = buildBo();
    when(markerMapper.existsByMarkerCode("MK-001", null)).thenReturn(false);
    when(markerMapper.insert(any(GisUserMarker.class))).thenAnswer(invocation -> {
        GisUserMarker marker = invocation.getArgument(0);
        marker.setMarkerId(30L);
        return 1;
    });

    Boolean result = service.insertByBo(bo);

    assertThat(result).isTrue();
    ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
    verify(spatialFeatureService).upsertByBusiness(captor.capture());
    assertThat(captor.getValue().getFeatureType()).isEqualTo("user_annotation");
    assertThat(captor.getValue().getBusinessId()).isEqualTo(30L);
    assertThat(captor.getValue().getFeatureCode()).isEqualTo("MK-001");
}
```

Also test `deleteWithValidByIds` calls attachment and handle cleanup services/mappers before deleting marker rows.

- [ ] **Step 2: Run marker test and verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisUserMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because service does not exist or methods are not implemented.

- [ ] **Step 3: Implement service interface**

`IGisUserMarkerService` should mirror existing CRUD service interfaces:

```java
GisUserMarkerVo queryById(Long markerId);
PageResult<GisUserMarkerVo> queryPageList(GisUserMarkerBo bo, PageQuery pageQuery);
List<GisUserMarkerVo> queryList(GisUserMarkerBo bo);
Boolean insertByBo(GisUserMarkerBo bo);
Boolean updateByBo(GisUserMarkerBo bo);
Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
```

- [ ] **Step 4: Implement service**

Use the same structure as `GisEmergencyPoolServiceImpl`. Core methods:

```java
private void validEntityBeforeSave(GisUserMarker marker) {
    if (markerMapper.existsByMarkerCode(marker.getMarkerCode(), marker.getMarkerId())) {
        throw new ServiceException("标注编号已存在");
    }
    validateCoordinate(marker.getLongitude(), marker.getLatitude());
    requireEnum(GisMarkerTypeEnum.values(), marker.getMarkerType(), "标注类型不合法");
    requireEnum(GisMarkerStatusEnum.values(), marker.getStatus(), "标注状态不合法");
    requireEnum(GisMarkerVisibleScopeEnum.values(), marker.getVisibleScope(), "可见范围不合法");
}

private void validateCoordinate(Double longitude, Double latitude) {
    if (longitude == null || longitude < -180D || longitude > 180D) {
        throw new ServiceException("经度范围必须在-180到180之间");
    }
    if (latitude == null || latitude < -90D || latitude > 90D) {
        throw new ServiceException("纬度范围必须在-90到90之间");
    }
}

private void syncSpatialFeature(GisUserMarker marker) {
    GisSpatialFeatureBo featureBo = new GisSpatialFeatureBo();
    featureBo.setDeptId(marker.getDeptId());
    featureBo.setEnterpriseId(marker.getEnterpriseId());
    featureBo.setFeatureType(GisFeatureTypeEnum.USER_ANNOTATION.getCode());
    featureBo.setBusinessId(marker.getMarkerId());
    featureBo.setFeatureCode(marker.getMarkerCode());
    featureBo.setFeatureName(marker.getMarkerName());
    featureBo.setAddress(marker.getLocationDesc());
    featureBo.setLongitude(marker.getLongitude());
    featureBo.setLatitude(marker.getLatitude());
    featureBo.setCoordinateSystem(marker.getCoordinateSystem());
    featureBo.setStatus(marker.getStatus());
    featureBo.setRemark(marker.getRemark());
    spatialFeatureService.upsertByBusiness(featureBo);
}
```

For enum validation, implement a private helper using `Arrays.stream(values).anyMatch(value -> value.getCode().equals(code))`, or add `containsCode` methods to the new enums if that matches local style.

- [ ] **Step 5: Run marker service test**

Run the command from Step 2.

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisUserMarkerServiceImplTest.java
git commit -m "feat: 实现GIS用户标注维护服务"
```

---

### Task 3: Implement Marker Attachment Service

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerAttachmentService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImpl.java`

- [ ] **Step 1: Write failing attachment tests**

Test cases:

```java
@Test
public void insertByBoRejectsMissingMarker() {
    GisMarkerAttachmentBo bo = buildBo();
    when(markerMapper.selectById(30L)).thenReturn(null);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("标注不存在");

    verify(attachmentMapper, never()).insert(any(GisMarkerAttachment.class));
}

@Test
public void insertByBoRejectsInvalidAttachmentType() {
    GisMarkerAttachmentBo bo = buildBo();
    bo.setAttachmentType("doc");
    when(markerMapper.selectById(30L)).thenReturn(new GisUserMarker());

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("附件类型不合法");
}
```

- [ ] **Step 2: Run attachment test and verify failure**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because service does not exist or behavior is missing.

- [ ] **Step 3: Implement attachment service**

Interface:

```java
GisMarkerAttachmentVo queryById(Long attachmentId);
List<GisMarkerAttachmentVo> queryList(GisMarkerAttachmentBo bo);
Boolean insertByBo(GisMarkerAttachmentBo bo);
Boolean updateByBo(GisMarkerAttachmentBo bo);
Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
Boolean deleteByMarkerIds(Collection<Long> markerIds);
```

Core validation:

```java
private void validEntityBeforeSave(GisMarkerAttachment attachment) {
    if (markerMapper.selectById(attachment.getMarkerId()) == null) {
        throw new ServiceException("标注不存在");
    }
    if (attachment.getOssId() == null) {
        throw new ServiceException("OSS文件ID不能为空");
    }
    if (!containsAttachmentType(attachment.getAttachmentType())) {
        throw new ServiceException("附件类型不合法");
    }
}
```

- [ ] **Step 4: Run attachment tests**

Run the command from Step 2.

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerAttachmentServiceImplTest.java
git commit -m "feat: 实现GIS标注附件维护服务"
```

---

### Task 4: Implement Marker Handle Service

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerHandleServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMarkerHandleService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMarkerHandleServiceImpl.java`

- [ ] **Step 1: Write failing handle tests**

Test cases:

```java
@Test
public void insertByBoRejectsMissingMarker() {
    GisMarkerHandleBo bo = buildBo();
    when(markerMapper.selectById(30L)).thenReturn(null);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("标注不存在");
}

@Test
public void insertByBoUpdatesMarkerStatus() {
    GisMarkerHandleBo bo = buildBo();
    when(markerMapper.selectById(30L)).thenReturn(new GisUserMarker());
    when(handleMapper.insert(any(GisMarkerHandle.class))).thenReturn(1);
    when(markerMapper.updateById(any(GisUserMarker.class))).thenReturn(1);

    Boolean result = service.insertByBo(bo);

    assertThat(result).isTrue();
    ArgumentCaptor<GisUserMarker> captor = ArgumentCaptor.forClass(GisUserMarker.class);
    verify(markerMapper).updateById(captor.capture());
    assertThat(captor.getValue().getMarkerId()).isEqualTo(30L);
    assertThat(captor.getValue().getStatus()).isEqualTo("handled");
}
```

- [ ] **Step 2: Run handle test and verify failure**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerHandleServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because service does not exist or behavior is missing.

- [ ] **Step 3: Implement handle service**

Interface:

```java
GisMarkerHandleVo queryById(Long handleId);
List<GisMarkerHandleVo> queryList(GisMarkerHandleBo bo);
Boolean insertByBo(GisMarkerHandleBo bo);
Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
Boolean deleteByMarkerIds(Collection<Long> markerIds);
```

Core write path:

```java
@Override
@Transactional(rollbackFor = Exception.class)
public Boolean insertByBo(GisMarkerHandleBo bo) {
    GisMarkerHandle handle = MapstructUtils.convert(bo, GisMarkerHandle.class);
    validEntityBeforeSave(handle);
    boolean flag = handleMapper.insert(handle) > 0;
    if (flag) {
        GisUserMarker marker = new GisUserMarker();
        marker.setMarkerId(handle.getMarkerId());
        marker.setStatus(handle.getHandleStatus());
        markerMapper.updateById(marker);
    }
    return flag;
}
```

- [ ] **Step 4: Run handle tests**

Run the command from Step 2.

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMarkerHandleServiceImplTest.java
git commit -m "feat: 实现GIS标注处理记录服务"
```

---

### Task 5: Add Controllers and Menu Permissions

**Files:**
- Create: `GisUserMarkerController.java`
- Create: `GisMarkerAttachmentController.java`
- Create: `GisMarkerHandleController.java`
- Modify: `script/sql/gis.sql`

- [ ] **Step 1: Add user marker controller**

Use this route and permission shape:

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/marker")
public class GisUserMarkerController extends BaseController {

    private final IGisUserMarkerService markerService;

    @SaCheckPermission("gis:marker:list")
    @GetMapping("/list")
    public R<PageResult<GisUserMarkerVo>> list(GisUserMarkerBo bo, PageQuery pageQuery) {
        return R.ok(markerService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("gis:marker:export")
    @Log(title = "GIS用户标注", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisUserMarkerBo bo, HttpServletResponse response) {
        List<GisUserMarkerVo> list = markerService.queryList(bo);
        ExcelBuilder.of(list, GisUserMarkerVo.class).sheetName("GIS用户标注").toResponse(response);
    }
}
```

Complete detail/add/edit/delete using the same pattern as `GisEmergencyPoolController`.

- [ ] **Step 2: Add attachment and handle controllers**

Use list/detail/add/edit/delete for attachment, and list/detail/add/delete for handle. Permissions:

```text
gis:markerAttachment:list/query/add/edit/remove
gis:markerHandle:list/query/add/remove
```

- [ ] **Step 3: Update SQL menu permissions**

Add menu buttons for:

```text
用户标注 查询/新增/修改/删除/导出
标注附件 查询/新增/修改/删除
处理记录 查询/新增/删除
```

- [ ] **Step 4: Compile controller layer**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: SUCCESS.

- [ ] **Step 5: Commit**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller
git commit -m "feat: 新增GIS用户标注维护接口"
```

---

### Task 6: Integrate Popup Detail for User Annotation

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`
- Modify: `script/sql/gis.sql`

- [ ] **Step 1: Write failing popup test**

Add a test:

```java
@Test
public void queryPopupDetailReturnsUserAnnotationTabs() {
    GisUserMarkerVo marker = new GisUserMarkerVo();
    marker.setMarkerId(30L);
    marker.setMarkerCode("MK-001");
    marker.setMarkerName("巡查问题点");
    marker.setMarkerType("problem");
    marker.setStatus("pending");
    marker.setLocationDesc("一号门东侧");
    marker.setLongitude(118.796877D);
    marker.setLatitude(32.060255D);
    when(markerMapper.selectVoById(30L)).thenReturn(marker);

    GisPopupDetailVo detail = service.queryPopupDetail("user_annotation", 30L);

    assertThat(detail.getTitle()).isEqualTo("巡查问题点");
    assertThat(detail.getTabs())
        .extracting(GisPopupTabVo::getTabKey)
        .containsExactly("basic", "attachments", "handles", "related");
    assertThat(detail.getTabs())
        .extracting(GisPopupTabVo::getLazyUrl)
        .contains("/gis/marker-attachment/list?markerId=30", "/gis/marker-handle/list?markerId=30");
}
```

- [ ] **Step 2: Run popup test and verify failure**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapDisplayServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `user_annotation` is unsupported.

- [ ] **Step 3: Implement popup branch**

Inject `GisUserMarkerMapper` and add:

```java
if (GisFeatureTypeEnum.USER_ANNOTATION.getCode().equals(featureType)) {
    return buildUserMarkerPopup(businessId);
}
```

Build method:

```java
private GisPopupDetailVo buildUserMarkerPopup(Long markerId) {
    GisUserMarkerVo marker = markerMapper.selectVoById(markerId);
    if (marker == null) {
        throw new ServiceException("GIS用户标注不存在");
    }
    GisPopupDetailVo detail = baseDetail(GisFeatureTypeEnum.USER_ANNOTATION.getCode(), markerId,
        marker.getMarkerName(), marker.getMarkerCode(), marker.getStatus(), marker.getLocationDesc(),
        marker.getLongitude(), marker.getLatitude());
    detail.setBasicInfo(linkedMap(
        "标注类型", marker.getMarkerType(),
        "标注时间", marker.getMarkerTime(),
        "位置描述", marker.getLocationDesc(),
        "详细描述", marker.getDescription()
    ));
    detail.setSummaryItems(List.of(
        summary("标注类型", marker.getMarkerType(), null, null),
        summary("处理状态", marker.getStatus(), null, marker.getStatus()),
        summary("可见范围", marker.getVisibleScope(), null, null)
    ));
    detail.setTabs(List.of(
        tab("basic", "基础信息", null),
        tab("attachments", "现场图片", "/gis/marker-attachment/list?markerId=" + markerId),
        tab("handles", "处理记录", "/gis/marker-handle/list?markerId=" + markerId),
        tab("related", "关联信息", null)
    ));
    return detail;
}
```

- [ ] **Step 4: Add popup config SQL**

Add `gis_popup_config` rows for `user_annotation` root, `basic`, `attachments`, `handles`, `related`.

- [ ] **Step 5: Run popup test**

Run the command from Step 2.

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java
git commit -m "feat: 接入GIS用户标注弹窗详情"
```

---

### Task 7: Run Combined Verification and Fix Context Registrations

**Files:**
- Modify test configs in `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/**` that initialize `MapstructUtils`, registering the six new generated mapper beans for marker, marker attachment and marker handle BO/VO conversions.

- [ ] **Step 1: Run marker-related tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisUserMarkerServiceImplTest,GisMarkerAttachmentServiceImplTest,GisMarkerHandleServiceImplTest,GisMapDisplayServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. If `MapstructUtils` cannot find a converter, add the new generated mapper beans to every GIS minimal test context that initializes conversion.

- [ ] **Step 2: Run policy tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisEnumTypePolicyTest,GisDecimalTypePolicyTest,GisVoDateTimeTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 3: Compile module**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: SUCCESS.

- [ ] **Step 4: Commit verification fixes**

Only commit if Step 1-3 required test context or compile fixes:

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java
git commit -m "test: 补齐GIS用户标注测试上下文"
```

---

### Task 8: Update GIS Skill Retrospective

**Files:**
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [ ] **Step 1: Append retrospective**

Append a four-part entry:

```markdown
## 2026-06-15 GIS用户标注后端闭环

**现象**：用户标注专题最初只有图层和图例配置，地图检索和弹窗无法加载真实标注业务数据。

**根因**：用户标注需要主数据、附件关系、处理记录和统一空间要素同步协同落地，不能只依赖专题图层占位。

**解决方案**：新增 `gis_user_marker`、`gis_marker_attachment`、`gis_marker_handle` 三张表及后端维护服务，标注写入后同步 `feature_type=user_annotation` 空间要素，并接入弹窗详情。

**相关文件**：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/**`、`script/sql/gis.sql`。
```

- [ ] **Step 2: Update skill progress**

In `.codex/skills/gis/SKILL.md` add current progress:

```markdown
- 2026-06-15：GIS 用户自定义标注后端闭环已完成。新增标注主数据、附件关系、处理记录三套维护能力，标注同步 `feature_type=user_annotation` 的统一空间要素，并接入弹窗详情；目标测试和 `ruoyi-gis` 编译通过。
```

- [ ] **Step 3: Final verification**

Run:

```bash
git status --short
```

Expected: only the retrospective files are modified before final commit.

- [ ] **Step 4: Commit**

```bash
git add .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs: 更新GIS用户标注开发复盘"
```

---

## Final Verification

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisUserMarkerServiceImplTest,GisMarkerAttachmentServiceImplTest,GisMarkerHandleServiceImplTest,GisMapDisplayServiceImplTest,GisEnumTypePolicyTest,GisDecimalTypePolicyTest,GisVoDateTimeTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected:

```text
BUILD SUCCESS
```

If Maven fails because Mapstruct Plus writes `/Users/ahao/.msp/incrementMark` or Mockito inline cannot attach the JVM agent, rerun the exact same command outside the sandbox using the approved Maven escalation flow.

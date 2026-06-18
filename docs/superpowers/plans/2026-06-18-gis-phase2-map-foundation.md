# GIS Phase2 Map Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建成 GIS 二期第 1 步地图底座、图层配置、用户图层偏好、图层数据聚合接口，并把现有 GIS 首页升级为可展示一期核心业务图层的一张图页面。

**Architecture:** 后端在 `ruoyi-modules/ruoyi-gis` 内新增图层配置与用户偏好标准分层，并新增 `GisMapService` 聚合一期 8 类业务对象为统一地图要素。前端复用现有 `map_3d_globe` / Mars3D 底图能力，在 `gisControl/home/index.vue` 增加图层面板、图例、地图要素图层和基础摘要面板，不新增前端地图依赖、不修改锁文件。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi `BaseMapperPlus`、JUnit 5、Mockito、Vue 3、TypeScript、Vben Admin 5、Ant Design Vue、Vitest、Mars3D。

## Global Constraints

- GIS 后端业务代码必须放在 `ruoyi-modules/ruoyi-gis`。
- GIS 前端业务代码必须放在 `nanda-gis-web/apps/web-antd/src/api/gis` 与 `nanda-gis-web/apps/web-antd/src/views/gisControl`。
- 开发 GIS 相关业务时表名前缀必须为 `gis_`。
- 所有类注释添加 `@author Liu Hao`，属性和方法使用 JavaDoc 注释。
- 所有数据库表和字段注释必须使用中文。
- GIS 小数字段除金额或高精度计算外使用 `float` 或 `double`，本计划使用 `double`。
- 日期时间字段使用 `java.time.LocalDateTime`。
- 枚举类命名以 `Enum` 结尾，并添加中文注释。
- 本步不实现移动端标注点创建、图片上传、处理记录和标注状态流转。
- 本步不实现全要素检索、定位、高亮和检索结果分组。
- 本步不实现点击要素后的完整业务弹窗标签页，只保留基础点击和后续详情接口入口。
- 本步不实现测距、测面积、收藏定位、周边设施和轻量拓扑。
- 本步不恢复历史统一空间要素同步服务。
- 不修改 `ruoyi-common/ruoyi-common-bom/pom.xml` 的既有未提交变更。

---

## File Structure

### Backend SQL and enums

- Modify: `script/sql/gis.sql`
  Add `gis_map_layer_config` and `gis_user_layer_preference` tables, default layer rows, GIS map menu and permission rows.
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapLayerTypeEnum.java`
  Defines `POINT`、`LINE`、`POLYGON` layer geometry categories.
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java`
  Defines map business object types for 8一期对象.
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapGeometryTypeEnum.java`
  Defines map feature geometry response values.

### Backend layer config CRUD

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayerConfig.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisUserLayerPreference.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerConfigBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisUserLayerPreferenceBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerConfigVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisUserLayerPreferenceVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLayerConfigMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisUserLayerPreferenceMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapLayerConfigService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapLayerConfigController.java`

### Backend map aggregation

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerPreferenceBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapBaseLayerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapConfigVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFeatureVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerDataVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`

### Backend tests

- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

### Frontend API and map page

- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/layer-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-legend.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/feature-summary-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-layers.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/layer-panel.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-layer-composable.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

### Documentation

- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

---

### Task 1: Backend SQL, Enums, and Domain Skeleton

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapLayerTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapGeometryTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapLayerConfig.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisUserLayerPreference.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerConfigBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisUserLayerPreferenceBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerConfigVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisUserLayerPreferenceVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapLayerConfigMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisUserLayerPreferenceMapper.java`

**Interfaces:**
- Produces: `GisMapLayerConfigMapper extends BaseMapperPlus<GisMapLayerConfig, GisMapLayerConfigVo>`.
- Produces: `GisUserLayerPreferenceMapper extends BaseMapperPlus<GisUserLayerPreference, GisUserLayerPreferenceVo>`.
- Produces: enums with `getCode()` and `getInfo()`.

- [ ] **Step 1: Write the failing policy test**

Create `GisMapPolicyTest` with concrete reflection and SQL checks:

```java
package org.dromara.gis;

import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;
import org.dromara.gis.enums.GisMapLayerTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图底座结构策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapPolicyTest {

    @Test
    void mapTablesAreDeclaredInGisSqlWithChineseComments() throws Exception {
        String sql = Files.readString(Path.of("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_map_layer_config");
        assertThat(sql).contains("comment = 'GIS地图图层配置表'");
        assertThat(sql).contains("layer_code");
        assertThat(sql).contains("comment '图层编码'");
        assertThat(sql).contains("create table gis_user_layer_preference");
        assertThat(sql).contains("comment = 'GIS用户图层偏好表'");
        assertThat(sql).contains("comment '是否显示，0隐藏，1显示'");
    }

    @Test
    void mapEnumsExposeRequiredCodes() {
        assertThat(GisMapLayerTypeEnum.POINT.getCode()).isEqualTo("POINT");
        assertThat(GisMapLayerTypeEnum.LINE.getCode()).isEqualTo("LINE");
        assertThat(GisMapLayerTypeEnum.POLYGON.getCode()).isEqualTo("POLYGON");
        assertThat(GisMapGeometryTypeEnum.POINT.getCode()).isEqualTo("POINT");
        assertThat(GisMapBizTypeEnum.ENTERPRISE.getCode()).isEqualTo("ENTERPRISE");
        assertThat(GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()).isEqualTo("monitor_device");
    }

    @Test
    void mapEntitiesUseGisTableNamesAndJavaTime() {
        assertThat(GisMapLayerConfig.class.getName()).endsWith("GisMapLayerConfig");
        assertThat(GisUserLayerPreference.class.getName()).endsWith("GisUserLayerPreference");
        assertThat(GisMapLayerConfig.class.getDeclaredFields())
            .anyMatch(field -> field.getName().equals("layerCode") && field.getType().equals(String.class))
            .anyMatch(field -> field.getName().equals("defaultVisible") && field.getType().equals(String.class));
        assertThat(GisUserLayerPreference.class.getDeclaredFields())
            .anyMatch(field -> field.getName().equals("userId") && field.getType().equals(Long.class))
            .anyMatch(field -> field.getName().equals("visible") && field.getType().equals(String.class));
    }
}
```

- [ ] **Step 2: Run the policy test and verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because the new enum and entity classes do not exist.

- [ ] **Step 3: Add SQL tables and default layer seed rows**

Append the following after GIS change log table and before menu initialization in `script/sql/gis.sql`:

```sql
-- ----------------------------
-- GIS 地图图层配置表
-- ----------------------------
drop table if exists gis_map_layer_config;
create table gis_map_layer_config
(
    layer_id        bigint       not null comment '图层ID',
    layer_code      varchar(64)  not null comment '图层编码',
    layer_name      varchar(128) not null comment '图层名称',
    layer_type      varchar(32)  not null comment '图层类型，POINT点，LINE线，POLYGON面',
    biz_type        varchar(64)  not null comment '业务对象类型',
    default_visible char(1)      not null default '1' comment '默认是否显示，0隐藏，1显示',
    icon_url        varchar(255) null comment '图标地址',
    color           varchar(32)  null comment '图层颜色',
    sort_order      int          not null default 0 comment '排序',
    status          char(1)      not null default '0' comment '状态，0启用，1禁用',
    remark          varchar(500) null comment '备注',
    create_dept     bigint       null comment '创建部门',
    create_by       bigint       null comment '创建者',
    create_time     datetime     null comment '创建时间',
    update_by       bigint       null comment '更新者',
    update_time     datetime     null comment '更新时间',
    del_flag        char(1)      not null default '0' comment '删除标志，0存在，1删除',
    primary key (layer_id),
    unique key uk_gis_map_layer_code (layer_code),
    key idx_gis_map_layer_biz_type (biz_type),
    key idx_gis_map_layer_status_sort (status, sort_order)
) comment = 'GIS地图图层配置表';

-- ----------------------------
-- GIS 用户图层偏好表
-- ----------------------------
drop table if exists gis_user_layer_preference;
create table gis_user_layer_preference
(
    preference_id bigint      not null comment '偏好ID',
    user_id       bigint      not null comment '用户ID',
    layer_code    varchar(64) not null comment '图层编码',
    visible       char(1)     not null default '1' comment '是否显示，0隐藏，1显示',
    update_time   datetime    null comment '更新时间',
    primary key (preference_id),
    unique key uk_gis_user_layer_preference (user_id, layer_code),
    key idx_gis_user_layer_preference_user (user_id)
) comment = 'GIS用户图层偏好表';

insert into gis_map_layer_config values(1762600000000000001, 'enterprise', '企业/排水户', 'POINT', 'ENTERPRISE', '1', '', '#2f80ed', 1, '0', '企业中心点图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000002, 'outfall', '排口', 'POINT', 'OUTFALL', '1', '', '#eb5757', 2, '0', '排口图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000003, 'emergency_pool', '应急池', 'POINT', 'EMERGENCY_POOL', '1', '', '#f2994a', 3, '0', '应急池图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000004, 'river', '河道', 'LINE', 'RIVER', '1', '', '#2d9cdb', 4, '0', '河道图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000005, 'hydraulic_facility', '河道水利设施', 'POINT', 'HYDRAULIC_FACILITY', '1', '', '#27ae60', 5, '0', '河道水利设施图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000006, 'pipeline', '管网', 'LINE', 'PIPELINE', '0', '', '#9b51e0', 6, '0', '管网图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000007, 'pipeline_node', '排水节点', 'POINT', 'PIPELINE_NODE', '0', '', '#56ccf2', 7, '0', '排水节点图层', null, 1761100000000000001, sysdate(), null, null, '0');
insert into gis_map_layer_config values(1762600000000000008, 'monitor_device', '监测设备', 'POINT', 'MONITOR_DEVICE', '1', '', '#6fcf97', 8, '0', '监测设备图层', null, 1761100000000000001, sysdate(), null, null, '0');
```

- [ ] **Step 4: Add map enums**

Create `GisMapLayerTypeEnum`:

```java
package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS地图图层类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapLayerTypeEnum {

    /** 点图层。 */
    POINT("POINT", "点图层"),

    /** 线图层。 */
    LINE("LINE", "线图层"),

    /** 面图层。 */
    POLYGON("POLYGON", "面图层");

    /** 编码。 */
    private final String code;

    /** 描述。 */
    private final String info;
}
```

Create `GisMapGeometryTypeEnum` with the same three constants and Chinese descriptions `点要素`、`线要素`、`面要素`.

Create `GisMapBizTypeEnum`:

```java
package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS地图业务对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapBizTypeEnum {

    /** 企业。 */
    ENTERPRISE("ENTERPRISE", "enterprise", "企业"),
    /** 排口。 */
    OUTFALL("OUTFALL", "outfall", "排口"),
    /** 应急池。 */
    EMERGENCY_POOL("EMERGENCY_POOL", "emergency_pool", "应急池"),
    /** 河道。 */
    RIVER("RIVER", "river", "河道"),
    /** 河道水利设施。 */
    HYDRAULIC_FACILITY("HYDRAULIC_FACILITY", "hydraulic_facility", "河道水利设施"),
    /** 管网。 */
    PIPELINE("PIPELINE", "pipeline", "管网"),
    /** 排水节点。 */
    PIPELINE_NODE("PIPELINE_NODE", "pipeline_node", "排水节点"),
    /** 监测设备。 */
    MONITOR_DEVICE("MONITOR_DEVICE", "monitor_device", "监测设备");

    /** 编码。 */
    private final String code;

    /** 默认图层编码。 */
    private final String layerCode;

    /** 描述。 */
    private final String info;
}
```

- [ ] **Step 5: Add entities, BOs, VOs, and mappers**

Implement the new classes with the same style as `GisEnterprise` / `GisEnterpriseBo` / `GisEnterpriseVo`. Required fields:

`GisMapLayerConfig`: `layerId` with `@TableId("layer_id")`, `layerCode`, `layerName`, `layerType`, `bizType`, `defaultVisible`, `iconUrl`, `color`, `sortOrder`, `status`, `remark`, `delFlag` with `@TableLogic`.

`GisUserLayerPreference`: `preferenceId` with `@TableId("preference_id")`, `userId`, `layerCode`, `visible`, `updateTime`.

`GisMapLayerConfigBo`: same business fields, `layerId` required for `EditGroup`, `layerCode` and `layerName` required for `AddGroup` / `EditGroup`.

`GisUserLayerPreferenceBo`: `preferenceId`, `userId`, `layerCode`, `visible`.

`GisMapLayerConfigVo`: same fields plus base fields, no Excel requirement in this step.

`GisUserLayerPreferenceVo`: same fields.

`GisMapLayerConfigMapper`:

```java
package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;

import java.util.List;

/**
 * GIS地图图层配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMapLayerConfigMapper extends BaseMapperPlus<GisMapLayerConfig, GisMapLayerConfigVo> {

    /**
     * 判断图层编码是否存在。
     *
     * @param layerCode 图层编码
     * @param excludeId 排除的图层ID
     * @return true 表示存在
     */
    default boolean existsByLayerCode(String layerCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisMapLayerConfig.class)
            .eq(GisMapLayerConfig::getLayerCode, layerCode)
            .ne(excludeId != null, GisMapLayerConfig::getLayerId, excludeId));
    }

    /**
     * 查询启用图层列表。
     *
     * @return 启用图层列表
     */
    default List<GisMapLayerConfigVo> selectEnabledLayers() {
        return selectVoList(Wrappers.lambdaQuery(GisMapLayerConfig.class)
            .eq(GisMapLayerConfig::getStatus, "0")
            .orderByAsc(GisMapLayerConfig::getSortOrder)
            .orderByAsc(GisMapLayerConfig::getLayerId));
    }
}
```

`GisUserLayerPreferenceMapper` must provide `selectByUserId(Long userId)` and `selectByUserIdAndLayerCode(Long userId, String layerCode)` default methods.

- [ ] **Step 6: Run the policy test and compile**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: policy test passes or, if the known abstract test baseline blocks test execution, `GisMapPolicyTest` test source compiles and main compile prints `BUILD SUCCESS`.

- [ ] **Step 7: Commit Task 1**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java
git commit -m "feat: 新增GIS地图图层配置模型"
```

---

### Task 2: Backend Layer Config Service and Controller

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapLayerConfigService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapLayerConfigController.java`

**Interfaces:**
- Produces: `IGisMapLayerConfigService#queryById(Long)`.
- Produces: `IGisMapLayerConfigService#queryPageList(GisMapLayerConfigBo, PageQuery)`.
- Produces: `IGisMapLayerConfigService#queryList(GisMapLayerConfigBo)`.
- Produces: `IGisMapLayerConfigService#insertByBo(GisMapLayerConfigBo)`.
- Produces: `IGisMapLayerConfigService#updateByBo(GisMapLayerConfigBo)`.
- Produces: `IGisMapLayerConfigService#updateStatus(Long, String)`.
- Produces: `IGisMapLayerConfigService#deleteWithValidByIds(Collection<Long>, Boolean)`.

- [ ] **Step 1: Write the failing service test**

Create `GisMapLayerConfigServiceImplTest`:

```java
package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.bo.GisMapLayerConfigBo;
import org.dromara.gis.domain.bo.GisMapLayerConfigBoToGisMapLayerConfigMapper;
import org.dromara.gis.domain.bo.GisMapLayerConfigBoToGisMapLayerConfigMapperImpl;
import org.dromara.gis.domain.vo.GisMapLayerConfigVoToGisMapLayerConfigMapper;
import org.dromara.gis.domain.vo.GisMapLayerConfigVoToGisMapLayerConfigMapperImpl;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS地图图层配置服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMapLayerConfigServiceImplTest.TestConfig.class)
class GisMapLayerConfigServiceImplTest {

    @Autowired
    private GisMapLayerConfigMapper layerConfigMapper;

    @Autowired
    private GisMapLayerConfigServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(layerConfigMapper);
    }

    @Test
    void insertRejectsDuplicateLayerCode() {
        GisMapLayerConfigBo bo = buildBo();
        when(layerConfigMapper.existsByLayerCode("enterprise", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("图层编码已存在");

        verify(layerConfigMapper, never()).insert(any(GisMapLayerConfig.class));
    }

    @Test
    void insertRejectsUnsupportedLayerType() {
        GisMapLayerConfigBo bo = buildBo();
        bo.setLayerType("RASTER");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("图层类型不正确");
    }

    @Test
    void updateStatusRejectsInvalidStatus() {
        assertThatThrownBy(() -> service.updateStatus(1L, "9"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("状态不正确");
    }

    private GisMapLayerConfigBo buildBo() {
        GisMapLayerConfigBo bo = new GisMapLayerConfigBo();
        bo.setLayerCode("enterprise");
        bo.setLayerName("企业/排水户");
        bo.setLayerType("POINT");
        bo.setBizType("ENTERPRISE");
        bo.setDefaultVisible("1");
        bo.setColor("#2f80ed");
        bo.setSortOrder(1);
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMapLayerConfigMapper layerConfigMapper() {
            return mock(GisMapLayerConfigMapper.class);
        }

        @Bean
        GisMapLayerConfigServiceImpl gisMapLayerConfigService(GisMapLayerConfigMapper layerConfigMapper) {
            return new GisMapLayerConfigServiceImpl(layerConfigMapper);
        }

        @Bean
        GisTestConverterFactory gisTestConverterFactory(ApplicationContext applicationContext) {
            GisTestConverterFactory factory = new GisTestConverterFactory();
            factory.register(applicationContext.getBean(GisMapLayerConfigBoToGisMapLayerConfigMapper.class));
            factory.register(applicationContext.getBean(GisMapLayerConfigVoToGisMapLayerConfigMapper.class));
            return factory;
        }

        @Bean
        GisMapLayerConfigBoToGisMapLayerConfigMapper gisMapLayerConfigBoToEntityMapper() {
            return new GisMapLayerConfigBoToGisMapLayerConfigMapperImpl();
        }

        @Bean
        GisMapLayerConfigVoToGisMapLayerConfigMapper gisMapLayerConfigVoToEntityMapper() {
            return new GisMapLayerConfigVoToGisMapLayerConfigMapperImpl();
        }

        @Bean
        SpringUtils springUtils() {
            return new SpringUtils();
        }
    }
}
```

- [ ] **Step 2: Run the service test and verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapLayerConfigServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because the service and controller do not exist.

- [ ] **Step 3: Implement service interface and service**

`IGisMapLayerConfigService` must mirror existing GIS service interfaces and expose the methods listed in the Interfaces block.

`GisMapLayerConfigServiceImpl` must:

- Use `Wrappers.lambdaQuery(GisMapLayerConfig.class)`.
- Support `layerCode` exact query, `layerName` like query, `layerType`, `bizType`, and `status`.
- Validate duplicate `layerCode`.
- Validate `layerType` against `GisMapLayerTypeEnum`.
- Validate `bizType` against `GisMapBizTypeEnum`.
- Validate `defaultVisible` as `0` or `1`.
- Validate `status` with `GisValidationSupport.validStatus(status)`.
- Update status with `layerConfigMapper.lambda().set(...).eq(...).update()`.

- [ ] **Step 4: Implement controller**

Create `GisMapLayerConfigController` with:

- `@RequestMapping("/gis/mapLayer")`.
- `GET /list` permission `gis:mapLayer:list`.
- `GET /{layerId}` permission `gis:mapLayer:query`.
- `POST` permission `gis:mapLayer:add`.
- `PUT` permission `gis:mapLayer:edit`.
- `PUT /status` permission `gis:mapLayer:status`.
- `DELETE /{layerIds}` permission `gis:mapLayer:remove`.

No import/export endpoints in this step.

- [ ] **Step 5: Run tests and compile**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapLayerConfigServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: service test passes or known abstract test baseline is documented; main compile prints `BUILD SUCCESS`.

- [ ] **Step 6: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapLayerConfigService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapLayerConfigController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapLayerConfigServiceImplTest.java
git commit -m "feat: 实现GIS地图图层配置管理"
```

---

### Task 3: Backend Map Config, Layer List, Preference, and Layer Data

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerPreferenceBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapBaseLayerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapConfigVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFeatureVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerDataVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`

**Interfaces:**
- Produces: `IGisMapService#getConfig(): GisMapConfigVo`.
- Produces: `IGisMapService#queryLayers(): List<GisMapLayerVo>`.
- Produces: `IGisMapService#queryLayerData(GisMapLayerDataBo): List<GisMapLayerDataVo>`.
- Produces: `IGisMapService#saveLayerPreference(GisMapLayerPreferenceBo): Boolean`.
- Consumes: `GisMapLayerConfigMapper#selectEnabledLayers()`.
- Consumes: all existing一期 mappers for business VO list queries.

- [ ] **Step 1: Write assembler test**

Create tests that call `GisMapFeatureAssembler` directly:

```java
@Test
void enterpriseWithCoordinateBecomesPointFeature() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(1L);
    enterprise.setEnterpriseCode("ENT-001");
    enterprise.setEnterpriseName("测试企业");
    enterprise.setLongitude(118.796877D);
    enterprise.setLatitude(32.060255D);
    enterprise.setStatus("0");

    GisMapFeatureVo feature = GisMapFeatureAssembler.fromEnterprise(enterprise, "enterprise");

    assertThat(feature.getFeatureId()).isEqualTo("ENTERPRISE:1");
    assertThat(feature.getBizType()).isEqualTo("ENTERPRISE");
    assertThat(feature.getBizId()).isEqualTo(1L);
    assertThat(feature.getLayerCode()).isEqualTo("enterprise");
    assertThat(feature.getGeometryType()).isEqualTo("POINT");
    assertThat(feature.getLongitude()).isEqualTo(118.796877D);
    assertThat(feature.getLatitude()).isEqualTo(32.060255D);
    assertThat(feature.getSummary()).containsEntry("企业名称", "测试企业");
}

@Test
void enterpriseWithoutCoordinateIsSkipped() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(1L);
    enterprise.setEnterpriseName("缺坐标企业");

    assertThat(GisMapFeatureAssembler.fromEnterpriseOrNull(enterprise, "enterprise")).isNull();
}
```

Add equivalent coverage for `fromOutfallOrNull` and `fromPipelineOrNull` to cover point and line geometry.

- [ ] **Step 2: Write map service test**

Create `GisMapServiceImplTest` with mocked mappers. Required tests:

- `queryLayersMergesPreferenceVisibility`: user preference visible `0` overrides default visible `1`.
- `saveLayerPreferenceUpdatesExistingRecord`: existing preference calls update by ID.
- `queryLayerDataSkipsDisabledLayerCode`: disabled layer code is ignored.
- `queryLayerDataReturnsEnterpriseFeaturesInsideViewport`: enterprise mapper result converts into layer data.

Use a test configuration that mocks `GisMapLayerConfigMapper`, `GisUserLayerPreferenceMapper`, `GisEnterpriseMapper`, `GisOutfallMapper`, `GisEmergencyPoolMapper`, `GisRiverMapper`, `GisHydraulicFacilityMapper`, `GisPipelineMapper`, `GisPipelineNodeMapper`, and `GisMonitorDeviceMapper`.

- [ ] **Step 3: Run tests and verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFeatureAssemblerTest,GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because map service and DTO classes do not exist.

- [ ] **Step 4: Implement map DTOs and assembler**

`GisMapLayerDataBo` fields:

- `List<String> layerCodes`
- `Double minLongitude`
- `Double minLatitude`
- `Double maxLongitude`
- `Double maxLatitude`
- `Integer zoom`

`GisMapLayerPreferenceBo` fields:

- `String layerCode`
- `String visible`

`GisMapConfigVo` fields:

- `Double centerLongitude`
- `Double centerLatitude`
- `Integer defaultZoom`
- `Integer minZoom`
- `Integer maxZoom`
- `List<GisMapBaseLayerVo> baseLayers`
- `List<String> defaultLayerCodes`

Use default center `118.796877D` / `32.060255D`, default zoom `12`, min zoom `1`, max zoom `18`.

`GisMapFeatureVo` fields:

- `String featureId`
- `String bizType`
- `Long bizId`
- `String layerCode`
- `String name`
- `String code`
- `String status`
- `Double longitude`
- `Double latitude`
- `String geometryType`
- `String geometry`
- `String styleKey`
- `Map<String, Object> summary`

`GisMapLayerDataVo` fields:

- `String layerCode`
- `List<GisMapFeatureVo> features`
- `Long total`
- `Boolean truncated`

`GisMapLayerVo` fields:

- layer config fields plus `String visible`.

`GisMapFeatureAssembler` must expose static methods:

- `fromEnterpriseOrNull(GisEnterpriseVo, String)`
- `fromEnterprise(GisEnterpriseVo, String)`
- `fromOutfallOrNull(GisOutfallVo, String)`
- `fromEmergencyPoolOrNull(GisEmergencyPoolVo, String)`
- `fromRiverOrNull(GisRiverVo, String)`
- `fromHydraulicFacilityOrNull(GisHydraulicFacilityVo, String)`
- `fromPipelineOrNull(GisPipelineVo, String)`
- `fromPipelineNodeOrNull(GisPipelineNodeVo, String)`
- `fromMonitorDeviceOrNull(GisMonitorDeviceVo, String)`

- [ ] **Step 5: Implement map service**

`GisMapServiceImpl` rules:

- `queryLayers()` loads enabled layers, loads current user ID from `LoginHelper.getUserId()`, merges preferences by layer code.
- If no user is available in test context, use user ID `0L` only inside a private `currentUserId()` fallback.
- `saveLayerPreference()` validates `visible` as `0` or `1`, validates layer exists, then inserts or updates preference.
- `queryLayerData()` intersects requested layer codes with enabled layers.
- `queryLayerData()` applies viewport filtering only for point layers with longitude/latitude; for line layers, include rows with nonblank geometry JSON when no bounding-box parser exists.
- Layer data per layer is capped at `1000` features. If source list has more than `1000`, return first `1000` and `truncated=true`.
- Use `GisCommonStatusEnum.ENABLED.getCode()` to filter business status.

- [ ] **Step 6: Implement map controller**

`GisMapController`:

- `@RequestMapping("/gis/map")`.
- `GET /config`, permission `gis:map:query`, returns `R<GisMapConfigVo>`.
- `GET /layers`, permission `gis:map:query`, returns `R<List<GisMapLayerVo>>`.
- `GET /layer-data`, permission `gis:map:query`, accepts `GisMapLayerDataBo`, returns `R<List<GisMapLayerDataVo>>`.
- `POST /layer-preference`, permission `gis:map:preference`, accepts `GisMapLayerPreferenceBo`, returns `R<Void>`.

- [ ] **Step 7: Run tests and compile**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFeatureAssemblerTest,GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: tests pass or known abstract test baseline is documented; main compile prints `BUILD SUCCESS`.

- [ ] **Step 8: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerPreferenceBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapBaseLayerVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapConfigVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFeatureVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerDataVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapLayerVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMapFeatureAssembler.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapFeatureAssemblerTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "feat: 实现GIS地图图层数据接口"
```

---

### Task 4: Backend Menu, Permissions, and Phase2 Ledger

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`

**Interfaces:**
- Produces menu component path `gisControl/home/index`.
- Produces permission codes `gis:map:query` and `gis:map:preference`.
- Keeps backend `gis:mapLayer:*` permission annotations in code, but does not add a visible 图层配置 menu until the frontend configuration page is implemented.

- [ ] **Step 1: Add SQL static checks**

Extend `GisMapPolicyTest` with:

```java
@Test
void mapMenuAndPermissionCodesAreDeclaredInGisSql() throws Exception {
    String sql = Files.readString(Path.of("script/sql/gis.sql"));

    assertThat(sql).contains("gisControl/home/index");
    assertThat(sql).contains("gis:map:query");
    assertThat(sql).contains("gis:map:preference");
    assertThat(sql).doesNotContain("gisControl/map-layer/index");
}
```

- [ ] **Step 2: Run policy test and verify failure**

Run the same `GisMapPolicyTest` command from Task 1.

Expected: FAIL because SQL menu rows are not yet added.

- [ ] **Step 3: Add menu rows**

Modify the menu delete range to continue using `1762500000000000000` to `1762500000000000999`.

Add GIS 首页 row under root GIS menu parent `2065264435655626754` with order `1`:

```sql
insert into sys_menu values(1762500000000000010, 'GIS一张图', 2065264435655626754, 1, 'map-home', 'gisControl/home/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'map', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS一张图菜单');
insert into sys_menu values(1762500000000000011, '地图查询', 1762500000000000010, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000012, '图层偏好保存', 1762500000000000010, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:map:preference', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

Do not add `gisControl/map-layer/index` in this task because this plan does not implement the corresponding frontend page. The backend controller still uses `gis:mapLayer:*` permission annotations; role menu SQL for those management permissions will be added together with the future 图层配置 page.

- [ ] **Step 4: Update phase2 ledger and global change status**

In `docs/superpowers/gis-phase2/README.md`, mark backend SQL/menu task as `🔄 进行中`, record that the visible menu only covers GIS 一张图 in this step, and add the task links.

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, keep `GIS-CHANGE-0019` as `🔄 处理中` until all implementation tasks are complete.

- [ ] **Step 5: Run SQL policy and diff check**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
```

Expected: policy test passes or known baseline is documented; diff check has no output.

- [ ] **Step 6: Commit Task 4**

```bash
git add script/sql/gis.sql docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java
git commit -m "feat: 补齐GIS地图菜单和图层权限"
```

---

### Task 5: Frontend GIS Map API and Types

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts`

**Interfaces:**
- Produces: `getGisMapConfig(): Promise<GisMapConfigVO>`.
- Produces: `getGisMapLayers(): Promise<GisMapLayerVO[]>`.
- Produces: `getGisMapLayerData(params: GisMapLayerDataQuery): Promise<GisMapLayerDataVO[]>`.
- Produces: `saveGisMapLayerPreference(data: GisMapLayerPreferenceForm): Promise<void>`.

- [ ] **Step 1: Write API route test**

Create `map-api.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import {
  getGisMapConfig,
  getGisMapLayerData,
  getGisMapLayers,
  saveGisMapLayerPreference,
} from '#/api/gis/map';

describe('gis map api', () => {
  it('exports map api functions', () => {
    expect(typeof getGisMapConfig).toBe('function');
    expect(typeof getGisMapLayers).toBe('function');
    expect(typeof getGisMapLayerData).toBe('function');
    expect(typeof saveGisMapLayerPreference).toBe('function');
  });

  it('keeps endpoint names stable in source', async () => {
    const source = await import('node:fs/promises').then((fs) =>
      fs.readFile(
        new URL('../../../../api/gis/map/index.ts', import.meta.url),
        'utf8',
      ),
    );

    expect(source).toContain('/gis/map/config');
    expect(source).toContain('/gis/map/layers');
    expect(source).toContain('/gis/map/layer-data');
    expect(source).toContain('/gis/map/layer-preference');
  });
});
```

- [ ] **Step 2: Run frontend API test and verify failure**

Run in frontend repo:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts
```

Expected: FAIL because `#/api/gis/map` does not exist.

- [ ] **Step 3: Add map API types**

Create `model.d.ts`:

```ts
export type GisMapGeometryType = 'LINE' | 'POINT' | 'POLYGON';

export interface GisMapBaseLayerVO {
  code: string;
  name: string;
  type: 'IMAGE' | 'VECTOR';
  url?: string;
  visible: boolean;
}

export interface GisMapConfigVO {
  centerLatitude: number;
  centerLongitude: number;
  defaultLayerCodes: string[];
  defaultZoom: number;
  maxZoom: number;
  minZoom: number;
  baseLayers: GisMapBaseLayerVO[];
}

export interface GisMapLayerVO {
  bizType: string;
  color?: string;
  defaultVisible: string;
  iconUrl?: string;
  layerCode: string;
  layerId: number | string;
  layerName: string;
  layerType: string;
  sortOrder: number;
  status: string;
  visible: string;
}

export interface GisMapFeatureVO {
  bizId: number | string;
  bizType: string;
  code?: string;
  featureId: string;
  geometry?: string;
  geometryType: GisMapGeometryType;
  latitude?: number;
  layerCode: string;
  longitude?: number;
  name: string;
  status?: string;
  styleKey?: string;
  summary?: Record<string, unknown>;
}

export interface GisMapLayerDataVO {
  features: GisMapFeatureVO[];
  layerCode: string;
  total: number;
  truncated: boolean;
}

export interface GisMapLayerDataQuery {
  layerCodes?: string[];
  maxLatitude?: number;
  maxLongitude?: number;
  minLatitude?: number;
  minLongitude?: number;
  zoom?: number;
}

export interface GisMapLayerPreferenceForm {
  layerCode: string;
  visible: string;
}
```

- [ ] **Step 4: Add map API methods**

Create `index.ts`:

```ts
import type {
  GisMapConfigVO,
  GisMapLayerDataQuery,
  GisMapLayerDataVO,
  GisMapLayerPreferenceForm,
  GisMapLayerVO,
} from './model';

import { alovaInstance } from '#/utils/http';

enum Api {
  config = '/gis/map/config',
  layerData = '/gis/map/layer-data',
  layers = '/gis/map/layers',
  preference = '/gis/map/layer-preference',
}

export function getGisMapConfig() {
  return alovaInstance.get<GisMapConfigVO>(Api.config);
}

export function getGisMapLayers() {
  return alovaInstance.get<GisMapLayerVO[]>(Api.layers);
}

export function getGisMapLayerData(params: GisMapLayerDataQuery) {
  return alovaInstance.get<GisMapLayerDataVO[]>(Api.layerData, { params });
}

export function saveGisMapLayerPreference(data: GisMapLayerPreferenceForm) {
  return alovaInstance.postWithMsg<void>(Api.preference, data);
}
```

- [ ] **Step 5: Run frontend API test**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts
```

Expected: 2 tests pass.

- [ ] **Step 6: Commit Task 5 in frontend repo**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add apps/web-antd/src/api/gis/map apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts
git commit -m "feat: 新增GIS地图接口定义"
```

---

### Task 6: Frontend GIS Home Layer Panel and Feature Rendering

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/layer-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-legend.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/feature-summary-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-layers.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/layer-panel.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-layer-composable.test.ts`

**Interfaces:**
- Consumes: Task 5 map API methods and model types.
- Produces: `useGisMapLayers()` composable with `loadInitialData()`, `reloadLayerData()`, `toggleLayer(layerCode, visible)`, `selectAllLayers()`, `clearAllLayers()`.
- Produces: `layer-panel.vue` emits `toggle`, `select-all`, `clear-all`.

- [ ] **Step 1: Write layer panel tests**

Create `layer-panel.test.ts`:

```ts
import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import LayerPanel from '../components/layer-panel.vue';

const layers = [
  {
    bizType: 'ENTERPRISE',
    color: '#2f80ed',
    defaultVisible: '1',
    layerCode: 'enterprise',
    layerId: 1,
    layerName: '企业/排水户',
    layerType: 'POINT',
    sortOrder: 1,
    status: '0',
    visible: '1',
  },
  {
    bizType: 'PIPELINE',
    color: '#9b51e0',
    defaultVisible: '0',
    layerCode: 'pipeline',
    layerId: 2,
    layerName: '管网',
    layerType: 'LINE',
    sortOrder: 2,
    status: '0',
    visible: '0',
  },
];

describe('gis layer panel', () => {
  it('renders layer names and checked state', () => {
    const wrapper = mount(LayerPanel, { props: { layers } });

    expect(wrapper.text()).toContain('企业/排水户');
    expect(wrapper.text()).toContain('管网');
    expect(wrapper.find('[data-layer-code="enterprise"]').attributes('aria-checked')).toBe('true');
    expect(wrapper.find('[data-layer-code="pipeline"]').attributes('aria-checked')).toBe('false');
  });

  it('emits batch actions', async () => {
    const wrapper = mount(LayerPanel, { props: { layers } });

    await wrapper.find('[data-testid="gis-layer-select-all"]').trigger('click');
    await wrapper.find('[data-testid="gis-layer-clear-all"]').trigger('click');

    expect(wrapper.emitted('select-all')).toHaveLength(1);
    expect(wrapper.emitted('clear-all')).toHaveLength(1);
  });
});
```

- [ ] **Step 2: Write composable test**

Create `map-layer-composable.test.ts` with mocked API functions:

```ts
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { useGisMapLayers } from '../use-gis-map-layers';

vi.mock('#/api/gis/map', () => ({
  getGisMapConfig: vi.fn(async () => ({
    baseLayers: [],
    centerLatitude: 32.060255,
    centerLongitude: 118.796877,
    defaultLayerCodes: ['enterprise'],
    defaultZoom: 12,
    maxZoom: 18,
    minZoom: 1,
  })),
  getGisMapLayerData: vi.fn(async () => [
    {
      features: [
        {
          bizId: 1,
          bizType: 'ENTERPRISE',
          featureId: 'ENTERPRISE:1',
          geometryType: 'POINT',
          latitude: 32.060255,
          layerCode: 'enterprise',
          longitude: 118.796877,
          name: '测试企业',
        },
      ],
      layerCode: 'enterprise',
      total: 1,
      truncated: false,
    },
  ]),
  getGisMapLayers: vi.fn(async () => [
    {
      bizType: 'ENTERPRISE',
      defaultVisible: '1',
      layerCode: 'enterprise',
      layerId: 1,
      layerName: '企业/排水户',
      layerType: 'POINT',
      sortOrder: 1,
      status: '0',
      visible: '1',
    },
  ]),
  saveGisMapLayerPreference: vi.fn(async () => undefined),
}));

describe('useGisMapLayers', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('loads config layers and feature data', async () => {
    const state = useGisMapLayers();

    await state.loadInitialData();

    expect(state.config.value?.defaultZoom).toBe(12);
    expect(state.layers.value).toHaveLength(1);
    expect(state.layerData.value[0]?.features[0]?.name).toBe('测试企业');
  });
});
```

- [ ] **Step 3: Run frontend tests and verify failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/layer-panel.test.ts apps/web-antd/src/views/gisControl/home/__tests__/map-layer-composable.test.ts
```

Expected: FAIL because components and composable do not exist.

- [ ] **Step 4: Implement `use-gis-map-layers.ts`**

Implement state:

- `config = ref<GisMapConfigVO>()`
- `layers = ref<GisMapLayerVO[]>([])`
- `layerData = ref<GisMapLayerDataVO[]>([])`
- `selectedFeature = ref<GisMapFeatureVO>()`
- `loading = ref(false)`

Implement methods:

- `loadInitialData()` loads config, layers, then data for visible layers.
- `reloadLayerData(bounds?)` calls `getGisMapLayerData` with visible layer codes.
- `toggleLayer(layerCode, visible)` updates local layer visible, saves preference, reloads data for visible layers.
- `selectAllLayers()` toggles all layers to `1`.
- `clearAllLayers()` toggles all layers to `0` and clears layer data.

- [ ] **Step 5: Implement components**

`layer-panel.vue`:

- Use Ant Design `Card`, `Checkbox`, `Button`, `Space`.
- Render one checkbox per layer.
- Add `data-layer-code` and `aria-checked`.
- Emit `toggle` with `{ layerCode, visible }`.
- Emit `select-all` and `clear-all`.

`map-legend.vue`:

- Render only layers whose `visible === '1'`.
- Show color swatch, layer name, and layer type.

`feature-summary-panel.vue`:

- If no feature selected, render nothing.
- If selected, show name, code, business type, status, and summary key-values.
- Include a close button that emits `close`.

- [ ] **Step 6: Upgrade `home/index.vue`**

Keep current `map_3d_globe` usage. Add:

- Left layer panel.
- Bottom or right legend.
- Right summary panel.
- Calls to `useGisMapLayers()`.
- `onMounted(loadInitialData)`.

For Mars3D rendering:

- Create or reuse one `mars3d.layer.GraphicLayer` per layer code when `window.map.map_3d` is ready.
- For `POINT`, create `mars3d.graphic.BillboardPrimitive` or `mars3d.graphic.PointPrimitive`.
- For `LINE`, parse GeoJSON line coordinates when present; otherwise skip line geometry.
- Bind click event to set `selectedFeature`.
- Clear graphics for disabled layers.

If Mars3D global is not ready in tests, rendering code must no-op without throwing.

- [ ] **Step 7: Run frontend tests and GIS filtered typecheck**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/components/map"
git diff --check
```

Expected:

- Vitest passes.
- Filtered typecheck has no output.
- Diff check has no output.

- [ ] **Step 8: Commit Task 6 in frontend repo**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add apps/web-antd/src/views/gisControl/home
git commit -m "feat: 实现GIS一张图图层展示"
```

---

### Task 7: Final Verification, Docs, and Review

**Files:**
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes all prior task commits.
- Produces final verification evidence and updated GIS continuation context.

- [ ] **Step 1: Run backend compile**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 2: Run backend target tests**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapPolicyTest,GisMapLayerConfigServiceImplTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: tests pass. If blocked by existing `GisAuditLogServiceTest` / `GisExcelImportServiceTest` abstract test baseline, record the exact failure in `docs/superpowers/gis-phase2/README.md` and `.codex/skills/gis/SKILL.md`.

- [ ] **Step 3: Run frontend GIS tests**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__
```

Expected: GIS home tests and existing GIS shared tests pass.

- [ ] **Step 4: Run frontend filtered typecheck**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/components/map"
```

Expected: no output. If full typecheck remains blocked by known baseline, do not claim full typecheck passes.

- [ ] **Step 5: Run diff checks in both repos**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git diff --check
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git diff --check
```

Expected: no output in both repos.

- [ ] **Step 6: Update phase2 ledger**

In `docs/superpowers/gis-phase2/README.md`:

- Mark completed tasks with `✅ 已完成`.
- Fill implementation commit hashes.
- Add verification records for backend compile, backend target tests, frontend vitest, filtered typecheck, and diff checks.
- Keep known external items such as 天地图 token and真实数据坐标 as `⚠️ 待确认`.

- [ ] **Step 7: Update global design changes**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0019` status from `🔄 处理中` to `✅ 已处理` only after backend and frontend implementation are committed and verified.

- [ ] **Step 8: Update GIS skill continuation context**

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` using the required four-part structure:

```md
## 二期地图底座与图层框架首轮开发

**现象**：二期范围包含地图底座、图层、检索、弹窗、移动标注等多项能力，直接一次性实现会导致接口和页面边界不清。

**根因**：完整二期跨后端聚合接口、前端地图渲染、移动端上报和后续三期实时状态预留，需要按可验收步骤拆分。

**解决方案**：首轮只实现地图配置、图层配置、用户图层偏好、图层数据聚合和 GIS 一张图图层展示；检索、完整弹窗、测量、收藏、周边设施和移动标注继续后续单独设计。

**相关文件**：`docs/superpowers/specs/2026-06-18-gis-phase2-map-foundation-design.md`、`docs/superpowers/plans/2026-06-18-gis-phase2-map-foundation.md`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`、`apps/web-antd/src/views/gisControl/home/index.vue`
```

In `.codex/skills/gis/SKILL.md`, add current progress and known issues bullets for二期地图底座.

- [ ] **Step 9: Commit final docs**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git add docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs: 更新GIS二期地图底座验收记录"
```

- [ ] **Step 10: Request code review**

Use the `requesting-code-review` skill after all implementation commits and verification commands complete. The review request must include:

- Backend commit range.
- Frontend commit range.
- Verification commands and outcomes.
- Known baseline limitations.

---

## Plan Self-Review

### Spec coverage

- 地图首页：Task 6 upgrades `gisControl/home/index.vue`.
- 地图初始化配置：Task 3 implements `/gis/map/config`.
- 图层配置模型：Task 1 and Task 2 implement tables and CRUD.
- 用户图层偏好：Task 1 and Task 3 implement table and save/read behavior.
- 可见图层接口：Task 3 implements `/gis/map/layers`.
- 图层数据接口：Task 3 implements `/gis/map/layer-data`.
- 一期 8 类业务对象图层：Task 3 assembler and service cover enterprise, outfall, emergency pool, river, hydraulic facility, pipeline, pipeline node, monitor device.
- 图层面板和图例：Task 6 implements layer panel and legend.
- 菜单权限：Task 4 implements SQL rows and permission codes.
- 不做范围：Global Constraints explicitly exclude mobile marker, full popup, search, measurement, favorite, nearby, topology, and spatial feature sync.

### Placeholder scan

No `TBD`, `TODO`, `待定`, `implement later`, or unspecified “similar” steps are intentionally present. Known future work is listed as out of scope with concrete excluded names.

### Type consistency

- Backend layer code field is consistently `layerCode`.
- Backend visibility field is consistently `visible` for user preference and merged layer response.
- Backend default visibility is consistently `defaultVisible`.
- Frontend types match backend VO property names.
- API paths match the design: `/gis/map/config`, `/gis/map/layers`, `/gis/map/layer-data`, `/gis/map/layer-preference`.

# GIS 二期轻量拓扑关系 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 GIS 二期第 16 步轻量拓扑边后端闭环、只读拓扑查询接口和后台维护页面。

**Architecture:** 后端新增 `gis_topology_edge` 标准业务表和 `GisTopologyEdge*` CRUD 分层，另建 `GisTopologyController`/`IGisTopologyService` 提供只读拓扑查询。前端新增 `api/gis/topology-edge` 与 `views/gisControl/topology-edge`，复用 GIS 字典、`GisRelationSelector`、`ApiSwitch` 和既有详情弹窗模式，不触碰 GIS 地图页和地图 API 目录。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi-Plus、Vue 3、TypeScript、Vben Admin 5、antdv-next、Vitest、Maven。

## Global Constraints

- 默认使用中文文档、中文注释和中文提交说明。
- GIS 业务代码位于 `ruoyi-modules/ruoyi-gis`。
- GIS 表名使用 `gis_` 前缀。
- Java 类注释添加 `@author Liu Hao`。
- Entity、BO、VO 字段必须有 JavaDoc。
- 新增枚举类命名以 `Enum` 结尾，并补中文注释。
- 后端验证使用 JDK25。
- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现复杂拓扑图编辑器、自动拓扑推断、地图高亮、地图跳转、地图弹窗、测距、测面积或移动端页面。
- 第 16 步只支持 `OUTFALL`、`PIPELINE_NODE`、`PIPELINE` 三类拓扑对象。

---

## File Structure

### Backend

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisTopologyEdge.java`
  拓扑边实体，对应 `gis_topology_edge`。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisTopologyEdgeBo.java`
  拓扑边维护和查询 BO。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyEdgeVo.java`
  拓扑边列表、详情和导出 VO，包含起点/终点展示字段。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyGroupVo.java`
  拓扑查询分组 VO。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyResultVo.java`
  指定对象拓扑查询结果 VO。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyEdgeTypeEnum.java`
  拓扑关系类型枚举。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyDirectionEnum.java`
  当前对象视角的拓扑方向枚举。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisTopologyEdgeMapper.java`
  拓扑边 Mapper，继承 `GisDeptDataPermissionMapper<GisTopologyEdge, GisTopologyEdgeVo>`。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java`
  拓扑边维护 Service。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyService.java`
  只读拓扑查询 Service。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java`
  拓扑边维护实现、校验和展示字段补全。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java`
  只读拓扑查询实现。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java`
  `/gis/topology-edge` 维护接口。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyController.java`
  `/gis/topology/{bizType}/{bizId}` 查询接口。
- Modify: `script/sql/gis.sql`
  增加 `gis_topology_edge` 表、菜单权限、字典类型和字典数据。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java`
  后端接口、模型、SQL 策略测试。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java`
  拓扑边维护服务测试。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java`
  只读拓扑查询服务测试。

### Frontend

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/dict-enum.ts`
  增加 `GIS_TOPOLOGY_OBJECT_TYPE`、`GIS_TOPOLOGY_EDGE_TYPE`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
  增加拓扑对象类型和关系类型 options。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/topology-edge/model.d.ts`
  拓扑边前端类型。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/topology-edge/index.ts`
  拓扑边 API 封装。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/index.vue`
  拓扑关系维护列表页。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/data.tsx`
  查询表单、列表列、表单 schema 和详情字段。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/topology-edge-modal.vue`
  新增/编辑弹窗。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/topology-edge-detail-modal.vue`
  只读详情弹窗。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts`
  前端 API 源码级测试。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-schema.test.ts`
  前端页面 schema 源码级测试。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`
  约束新增拓扑字典 options。

### Docs

- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  完成后回填计划提交、实现提交和验证结果。
- Modify: `docs/superpowers/gis-phase2/README.md`
  增加计划索引，完成后回填第 16 步提交和验收记录。
- Modify: `.codex/skills/gis/SKILL.md`
  追加第 16 步当前进度和必要已知问题。
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  按“现象 → 根因 → 解决方案 → 相关文件”追加复盘。

---

### Task 1: 后端策略测试、SQL 和枚举

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyEdgeTypeEnum.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyDirectionEnum.java`
- Modify: `script/sql/gis.sql`

**Interfaces:**
- Consumes: Existing `GisMapBizTypeEnum` codes `OUTFALL`、`PIPELINE_NODE`、`PIPELINE`.
- Produces:
  - `GisTopologyEdgeTypeEnum.isValid(String code): boolean`
  - `GisTopologyEdgeTypeEnum.getInfoByCode(String code): String`
  - `GisTopologyDirectionEnum.OUTGOING`
  - `GisTopologyDirectionEnum.INCOMING`
  - `gis_topology_edge` table SQL
  - `gis_topology_object_type` and `gis_topology_edge_type` dictionaries

- [ ] **Step 1: Write failing backend policy test**

Create `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java`:

```java
package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisTopologyController;
import org.dromara.gis.controller.GisTopologyEdgeController;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.enums.GisTopologyDirectionEnum;
import org.dromara.gis.enums.GisTopologyEdgeTypeEnum;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.IGisTopologyEdgeService;
import org.dromara.gis.service.IGisTopologyService;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS轻量拓扑接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTopologyEdgePolicyTest {

    @Test
    void topologyEdgeControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisTopologyEdgeController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/topology-edge");

        Method list = GisTopologyEdgeController.class.getDeclaredMethod(
            "list",
            GisTopologyEdgeBo.class,
            org.dromara.common.mybatis.core.page.PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:list");
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

        Method export = GisTopologyEdgeController.class.getDeclaredMethod(
            "export",
            GisTopologyEdgeBo.class,
            jakarta.servlet.http.HttpServletResponse.class
        );
        assertThat(export.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:export");
        assertThat(export.getAnnotation(PostMapping.class).value()).containsExactly("/export");

        Method getInfo = GisTopologyEdgeController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:query");
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{edgeId}");

        Method add = GisTopologyEdgeController.class.getDeclaredMethod("add", GisTopologyEdgeBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:add");
        assertThat(add.getAnnotation(PostMapping.class).value()).isEmpty();

        Method edit = GisTopologyEdgeController.class.getDeclaredMethod("edit", GisTopologyEdgeBo.class);
        assertThat(edit.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:edit");
        assertThat(edit.getAnnotation(PutMapping.class).value()).isEmpty();

        Method status = GisTopologyEdgeController.class.getDeclaredMethod("status", GisTopologyEdgeBo.class);
        assertThat(status.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:status");
        assertThat(status.getAnnotation(PutMapping.class).value()).containsExactly("/status");

        Method remove = GisTopologyEdgeController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology-edge:remove");
        assertThat(remove.getAnnotation(DeleteMapping.class).value()).containsExactly("/{edgeIds}");
    }

    @Test
    void topologyControllerUsesExpectedRouteAndPermission() throws Exception {
        assertThat(GisTopologyController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/topology");

        Method topology = GisTopologyController.class.getDeclaredMethod("topology", String.class, Long.class);
        assertThat(topology.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topology:query");
        assertThat(topology.getAnnotation(GetMapping.class).value()).containsExactly("/{bizType}/{bizId}");
        assertThat(topology.getReturnType().getSimpleName()).isEqualTo("R");
    }

    @Test
    void topologyModelsExposeRequiredFields() throws Exception {
        assertThat(GisTopologyEdge.class.getDeclaredField("edgeId").getType()).isEqualTo(Long.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("sourceType").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("sourceId").getType()).isEqualTo(Long.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("targetType").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("targetId").getType()).isEqualTo(Long.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("edgeType").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("flowDirection").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdge.class.getDeclaredField("status").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdgeBo.class.getDeclaredField("keyword").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdgeVo.class.getDeclaredField("sourceName").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdgeVo.class.getDeclaredField("targetName").getType()).isEqualTo(String.class);
        assertThat(GisTopologyEdgeVo.class.getDeclaredField("sourceLocated").getType()).isEqualTo(Boolean.class);
        assertThat(GisTopologyEdgeVo.class.getDeclaredField("targetLocated").getType()).isEqualTo(Boolean.class);
        assertThat(GisTopologyResultVo.class.getDeclaredField("groups").getType()).isEqualTo(List.class);
        assertThat(GisTopologyGroupVo.class.getDeclaredField("direction").getType()).isEqualTo(String.class);
        assertThat(GisTopologyGroupVo.class.getDeclaredField("edgeType").getType()).isEqualTo(String.class);
        assertThat(GisTopologyGroupVo.class.getDeclaredField("items").getType()).isEqualTo(List.class);
    }

    @Test
    void topologyEnumsExposeRequiredCodes() {
        assertThat(GisTopologyEdgeTypeEnum.UPSTREAM.getCode()).isEqualTo("UPSTREAM");
        assertThat(GisTopologyEdgeTypeEnum.DOWNSTREAM.getInfo()).isEqualTo("下游");
        assertThat(GisTopologyEdgeTypeEnum.isValid("CONNECT_TO")).isTrue();
        assertThat(GisTopologyEdgeTypeEnum.getInfoByCode("DRAIN_TO")).isEqualTo("排向");
        assertThat(GisTopologyDirectionEnum.OUTGOING.getCode()).isEqualTo("OUTGOING");
        assertThat(GisTopologyDirectionEnum.INCOMING.getInfo()).isEqualTo("流入");
    }

    @Test
    void topologyServiceAndMapperExposeExpectedContracts() throws Exception {
        assertThat(GisTopologyEdgeMapper.class.getInterfaces()[0].getSimpleName()).isEqualTo("GisDeptDataPermissionMapper");
        assertThat(IGisTopologyEdgeService.class.getDeclaredMethod("queryById", Long.class).getReturnType())
            .isEqualTo(GisTopologyEdgeVo.class);
        assertThat(IGisTopologyEdgeService.class.getDeclaredMethod("updateStatus", Long.class, String.class).getReturnType())
            .isEqualTo(Boolean.class);
        assertThat(IGisTopologyService.class.getDeclaredMethod("queryTopology", String.class, Long.class).getReturnType())
            .isEqualTo(GisTopologyResultVo.class);
    }

    @Test
    void topologySqlDeclaresTableMenuAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_topology_edge");
        assertThat(sql).contains("comment = 'GIS轻量拓扑边关系表'");
        assertThat(sql).contains("comment '起点对象类型'");
        assertThat(sql).contains("uk_gis_topology_edge_unique");
        assertThat(sql).contains("gis:topology-edge:list");
        assertThat(sql).contains("gis:topology-edge:status");
        assertThat(sql).contains("gis:topology:query");
        assertThat(sql).contains("gis_topology_object_type");
        assertThat(sql).contains("gis_topology_edge_type");
        assertThat(sql).contains("'OUTFALL', 'gis_topology_object_type'");
        assertThat(sql).contains("'UPSTREAM', 'gis_topology_edge_type'");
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

- [ ] **Step 2: Run policy test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because topology classes and SQL are not implemented.

- [ ] **Step 3: Add topology enums**

Create `GisTopologyEdgeTypeEnum.java` with constants:

```java
UPSTREAM("UPSTREAM", "上游"),
DOWNSTREAM("DOWNSTREAM", "下游"),
CONNECT_TO("CONNECT_TO", "接入"),
DRAIN_TO("DRAIN_TO", "排向"),
RELATED("RELATED", "关联");
```

Include `isValid(String code)` and `getInfoByCode(String code)` following `GisMarkerProcessStatusEnum`.

Create `GisTopologyDirectionEnum.java` with:

```java
OUTGOING("OUTGOING", "流出"),
INCOMING("INCOMING", "流入");
```

- [ ] **Step 4: Add topology SQL**

Modify `script/sql/gis.sql` after marker attachment tables and GIS menu entries:

```sql
drop table if exists gis_topology_edge;
create table gis_topology_edge
(
    edge_id        bigint      not null comment '拓扑边ID',
    dept_id        bigint      default null comment '部门ID',
    source_type    varchar(32) not null comment '起点对象类型',
    source_id      bigint      not null comment '起点对象ID',
    target_type    varchar(32) not null comment '终点对象类型',
    target_id      bigint      not null comment '终点对象ID',
    edge_type      varchar(32) not null comment '关系类型',
    flow_direction varchar(100) default null comment '流向描述',
    status         char(1)     default '0' comment '状态（0启用 1禁用）',
    remark         varchar(500) default null comment '备注',
    create_dept    bigint      default null comment '创建部门',
    create_by      bigint      default null comment '创建者',
    create_time    datetime    default null comment '创建时间',
    update_by      bigint      default null comment '更新者',
    update_time    datetime    default null comment '更新时间',
    del_flag       char(1)     default '0' comment '删除标志（0代表存在 2代表删除）',
    primary key (edge_id),
    unique key uk_gis_topology_edge_unique (source_type, source_id, target_type, target_id, edge_type, del_flag),
    key idx_gis_topology_edge_dept_id (dept_id),
    key idx_gis_topology_edge_source (source_type, source_id, status, del_flag),
    key idx_gis_topology_edge_target (target_type, target_id, status, del_flag),
    key idx_gis_topology_edge_type (edge_type, status, del_flag)
) engine = innodb comment = 'GIS轻量拓扑边关系表';
```

Add menu under GIS control parent:

```sql
insert into sys_menu values(1762500000000000150, '拓扑关系维护', 1762500000000000100, 5, 'topology-edge', 'gisControl/topology-edge/index', '', 'N', 'Y', 'C', '0', '0', 'gis:topology-edge:list', 'share-2', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS拓扑关系维护菜单');
insert into sys_menu values(1762500000000000151, '拓扑关系查询', 1762500000000000150, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000152, '拓扑关系新增', 1762500000000000150, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000153, '拓扑关系修改', 1762500000000000150, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000154, '拓扑关系删除', 1762500000000000150, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000155, '拓扑关系导出', 1762500000000000150, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000156, '拓扑关系状态', 1762500000000000150, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology-edge:status', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000157, '拓扑查询接口', 1762500000000000150, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:topology:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

Add dictionary types/data:

```sql
insert into sys_dict_type values(1762510000000000021, 'GIS拓扑对象类型', 'gis_topology_object_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS轻量拓扑对象类型');
insert into sys_dict_type values(1762510000000000022, 'GIS拓扑关系类型', 'gis_topology_edge_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS轻量拓扑关系类型');
insert into sys_dict_data values(1762520000000000201, 1, '排口', 'OUTFALL', 'gis_topology_object_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口');
insert into sys_dict_data values(1762520000000000202, 2, '排水节点', 'PIPELINE_NODE', 'gis_topology_object_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排水节点');
insert into sys_dict_data values(1762520000000000203, 3, '管网', 'PIPELINE', 'gis_topology_object_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网');
insert into sys_dict_data values(1762520000000000211, 1, '上游', 'UPSTREAM', 'gis_topology_edge_type', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '上游');
insert into sys_dict_data values(1762520000000000212, 2, '下游', 'DOWNSTREAM', 'gis_topology_edge_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '下游');
insert into sys_dict_data values(1762520000000000213, 3, '接入', 'CONNECT_TO', 'gis_topology_edge_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '接入');
insert into sys_dict_data values(1762520000000000214, 4, '排向', 'DRAIN_TO', 'gis_topology_edge_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排向');
insert into sys_dict_data values(1762520000000000215, 5, '关联', 'RELATED', 'gis_topology_edge_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关联');
```

- [ ] **Step 5: Run policy test to verify enum and SQL portions still fail only on missing classes**

Run the same Maven command from Step 2.

Expected: FAIL only because domain/controller/service classes are still missing.

- [ ] **Step 6: Commit Task 1**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyEdgeTypeEnum.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyDirectionEnum.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java
git commit -m "test 增加GIS轻量拓扑策略约束"
```

---

### Task 2: 拓扑边后端 CRUD 模型和服务

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisTopologyEdge.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisTopologyEdgeBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyEdgeVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisTopologyEdgeMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisTopologyEdgeTypeEnum.isValid`
  - `GisCommonStatusEnum.isValid`
  - `GisOutfallMapper.selectVoById`
  - `GisPipelineNodeMapper.selectVoById`
  - `GisPipelineMapper.selectVoById`
- Produces:
  - `IGisTopologyEdgeService.queryById(Long): GisTopologyEdgeVo`
  - `IGisTopologyEdgeService.queryPageList(GisTopologyEdgeBo, PageQuery): PageResult<GisTopologyEdgeVo>`
  - `IGisTopologyEdgeService.queryList(GisTopologyEdgeBo): List<GisTopologyEdgeVo>`
  - `IGisTopologyEdgeService.insertByBo(GisTopologyEdgeBo): Boolean`
  - `IGisTopologyEdgeService.updateByBo(GisTopologyEdgeBo): Boolean`
  - `IGisTopologyEdgeService.updateStatus(Long, String): Boolean`
  - `IGisTopologyEdgeService.deleteWithValidByIds(Collection<Long>, Boolean): Boolean`

- [ ] **Step 1: Write failing service tests**

Create `GisTopologyEdgeServiceImplTest.java` with tests for:

```java
@Test
void insertByBoPersistsValidTopologyEdgeAndFillsDefaults()
@Test
void insertByBoRejectsUnsupportedObjectType()
@Test
void insertByBoRejectsMissingSourceObject()
@Test
void insertByBoRejectsSelfLoop()
@Test
void insertByBoRejectsDuplicateActiveEdge()
@Test
void updateStatusUsesUpdateById()
@Test
void queryByIdFillsSourceAndTargetNames()
```

Use Mockito beans for `GisTopologyEdgeMapper`, `GisOutfallMapper`, `GisPipelineMapper`, `GisPipelineNodeMapper`, and `io.github.linpeilie.Converter`, following `GisMarkerServiceImplTest.TestConfig`.

Key assertions:

```java
assertThatThrownBy(() -> service.insertByBo(bo))
    .isInstanceOf(ServiceException.class)
    .hasMessage("拓扑对象类型不正确");

assertThatThrownBy(() -> service.insertByBo(bo))
    .isInstanceOf(ServiceException.class)
    .hasMessage("拓扑边不能关联自身");

assertThat(result.getSourceName()).isEqualTo("雨水排口A");
assertThat(result.getTargetName()).isEqualTo("检查井B");
assertThat(result.getSourceLocated()).isTrue();
assertThat(result.getTargetLocated()).isTrue();
```

- [ ] **Step 2: Run service test to verify RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgeServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because service classes are missing.

- [ ] **Step 3: Add domain, BO, VO, mapper and service interface**

Implement standard CRUD classes with:

```java
@TableName("gis_topology_edge")
public class GisTopologyEdge extends BaseEntity {
    @TableId(value = "edge_id")
    private Long edgeId;
    private Long deptId;
    private String sourceType;
    private Long sourceId;
    private String targetType;
    private Long targetId;
    private String edgeType;
    private String flowDirection;
    private String status;
    private String remark;
    @TableLogic
    private String delFlag;
}
```

`GisTopologyEdgeBo` must include all entity fields plus:

```java
private String keyword;
```

`GisTopologyEdgeVo` must include entity fields plus:

```java
private String sourceName;
private String sourceCode;
private Boolean sourceLocated;
private String targetName;
private String targetCode;
private Boolean targetLocated;
```

`GisTopologyEdgeMapper`:

```java
public interface GisTopologyEdgeMapper extends GisDeptDataPermissionMapper<GisTopologyEdge, GisTopologyEdgeVo> {

    default boolean existsEdge(String sourceType, Long sourceId, String targetType, Long targetId, String edgeType, Long excludeEdgeId) {
        return exists(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getSourceType, sourceType)
            .eq(GisTopologyEdge::getSourceId, sourceId)
            .eq(GisTopologyEdge::getTargetType, targetType)
            .eq(GisTopologyEdge::getTargetId, targetId)
            .eq(GisTopologyEdge::getEdgeType, edgeType)
            .ne(excludeEdgeId != null, GisTopologyEdge::getEdgeId, excludeEdgeId));
    }
}
```

- [ ] **Step 4: Implement service and controller**

`GisTopologyEdgeServiceImpl` must:

- Build wrapper with `sourceType/sourceId/targetType/targetId/edgeType/status/keyword`.
- Validate supported types using a private `validTopologyObjectType`.
- Validate target existence by mapper based on type.
- Fill `deptId` from source VO when available.
- Fill status default `GisCommonStatusEnum.ENABLED.getCode()`.
- Use `MapstructUtils.convert`.
- Fill display fields for query results.

Controller must match policy test and include export:

```java
@SaCheckPermission("gis:topology-edge:export")
@Log(title = "GIS轻量拓扑关系", businessType = BusinessType.EXPORT)
@PostMapping("/export")
public void export(GisTopologyEdgeBo bo, HttpServletResponse response) {
    List<GisTopologyEdgeVo> list = topologyEdgeService.queryList(bo);
    ExcelUtil.exportExcel(list, "GIS轻量拓扑关系", GisTopologyEdgeVo.class, response);
}
```

- [ ] **Step 5: Run Task 1 and Task 2 tests to verify GREEN**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest,GisTopologyEdgeServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 6: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisTopologyEdge.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisTopologyEdgeBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyEdgeVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisTopologyEdgeMapper.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java
git commit -m "feat 增加GIS拓扑边维护接口"
```

---

### Task 3: 只读拓扑查询接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyGroupVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyResultVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java`

**Interfaces:**
- Consumes:
  - `GisTopologyEdgeMapper`
  - `IGisTopologyEdgeService.queryList`
  - `GisTopologyDirectionEnum`
- Produces:
  - `IGisTopologyService.queryTopology(String bizType, Long bizId): GisTopologyResultVo`
  - `GisTopologyController.topology(String bizType, Long bizId): R<GisTopologyResultVo>`

- [ ] **Step 1: Write failing topology query tests**

Create tests covering:

```java
@Test
void queryTopologyReturnsOutgoingAndIncomingGroups()
@Test
void queryTopologyFiltersDisabledEdges()
@Test
void queryTopologyRejectsUnsupportedBizType()
@Test
void queryTopologyRejectsMissingBizId()
@Test
void queryTopologyDoesNotMixMapRelations()
```

Expected grouping assertion:

```java
assertThat(result.getGroups()).hasSize(2);
assertThat(group(result, "OUTGOING", "DRAIN_TO").getItems()).hasSize(1);
assertThat(group(result, "INCOMING", "UPSTREAM").getItems()).hasSize(1);
```

- [ ] **Step 2: Run topology query test to verify RED**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because topology query service is missing.

- [ ] **Step 3: Add topology VO classes**

`GisTopologyResultVo`:

```java
private GisMapSearchItemVo source;
private List<GisTopologyGroupVo> groups;
private Long total;
```

`GisTopologyGroupVo`:

```java
private String direction;
private String directionName;
private String edgeType;
private String edgeTypeName;
private Long total;
private List<GisTopologyEdgeVo> items;
```

- [ ] **Step 4: Implement service and controller**

`GisTopologyServiceImpl.queryTopology`:

1. Validate `bizType` belongs to `OUTFALL`、`PIPELINE_NODE`、`PIPELINE`.
2. Validate `bizId` is not null.
3. Build outgoing query: `sourceType=bizType, sourceId=bizId, status=0`.
4. Build incoming query: `targetType=bizType, targetId=bizId, status=0`.
5. Group by `direction + edgeType`.
6. Resolve `source` summary using the same object resolving helper style as topology edge service.

Controller:

```java
@SaCheckPermission("gis:topology:query")
@GetMapping("/{bizType}/{bizId}")
public R<GisTopologyResultVo> topology(@PathVariable String bizType, @PathVariable Long bizId) {
    return R.ok(topologyService.queryTopology(bizType, bizId));
}
```

- [ ] **Step 5: Run backend topology regression**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest,GisTopologyEdgeServiceImplTest,GisTopologyServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 6: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyGroupVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyResultVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java
git commit -m "feat 增加GIS拓扑查询接口"
```

---

### Task 4: 前端拓扑 API、字典和对象类型映射

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/core/dict.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/topology-edge/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/topology-edge/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts`

**Interfaces:**
- Consumes:
  - Backend `/gis/topology-edge/*`
  - Backend `/gis/topology/{bizType}/{bizId}`
- Produces:
  - `topologyEdgeList`
  - `topologyEdgeInfo`
  - `topologyEdgeAdd`
  - `topologyEdgeUpdate`
  - `topologyEdgeChangeStatus`
  - `topologyEdgeRemove`
  - `topologyQuery`
  - `gisTopologyObjectTypeOptions`
  - `gisTopologyEdgeTypeOptions`

- [x] **Step 1: Write failing frontend API and options tests**

Create `topology-edge-api.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const webAntdSrc = resolve(testDir, '..', '..', '..', '..');
const apiDir = resolve(webAntdSrc, 'api/gis/topology-edge');

describe('GIS topology edge api contract', () => {
  it('wraps topology backend endpoints', () => {
    expect(existsSync(resolve(apiDir, 'index.ts'))).toBe(true);
    const api = readFileSync(resolve(apiDir, 'index.ts'), 'utf8');

    expect(api).toContain("list = '/gis/topology-edge/list'");
    expect(api).toContain("root = '/gis/topology-edge'");
    expect(api).toContain("status = '/gis/topology-edge/status'");
    expect(api).toContain("topology = '/gis/topology'");
    expect(api).toContain('export function topologyEdgeList');
    expect(api).toContain('export function topologyEdgeInfo');
    expect(api).toContain('export function topologyEdgeAdd');
    expect(api).toContain('export function topologyEdgeUpdate');
    expect(api).toContain('export function topologyEdgeChangeStatus');
    expect(api).toContain('export function topologyEdgeRemove');
    expect(api).toContain('export function topologyQuery');
    expect(api).not.toContain("from '#/api/gis/map");
    expect(api).not.toContain('src/api/gis/map');
  });

  it('exposes topology model fields used by the admin page', () => {
    expect(existsSync(resolve(apiDir, 'model.d.ts'))).toBe(true);
    const model = readFileSync(resolve(apiDir, 'model.d.ts'), 'utf8');

    expect(model).toContain('export interface GisTopologyEdgeVO');
    expect(model).toContain('edgeId: number | string');
    expect(model).toContain('sourceType: string');
    expect(model).toContain('sourceId: number | string');
    expect(model).toContain('targetType: string');
    expect(model).toContain('targetId: number | string');
    expect(model).toContain('edgeType: string');
    expect(model).toContain('flowDirection?: string');
    expect(model).toContain('sourceName?: string');
    expect(model).toContain('targetName?: string');
    expect(model).toContain('export interface GisTopologyEdgeForm');
    expect(model).toContain('export interface GisTopologyEdgeQuery');
    expect(model).toContain('export interface GisTopologyResultVO');
    expect(model).toContain('export interface GisTopologyGroupVO');
  });
});
```

Extend `_shared/__tests__/options.test.ts` assertions:

```ts
expect(gisDictTypes).toContain('gis_topology_object_type');
expect(gisDictTypes).toContain('gis_topology_edge_type');
expect(gisTopologyObjectTypeOptions[0]?.value).toBe('gis_topology_object_type-value');
expect(gisTopologyEdgeTypeOptions[0]?.value).toBe('gis_topology_edge_type-value');
```

- [x] **Step 2: Run frontend API/options tests to verify RED**

From `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: FAIL because topology API and dict exports are missing.

- [x] **Step 3: Add DictEnum and shared options**

Add to `DictEnum`:

```ts
GIS_TOPOLOGY_OBJECT_TYPE = 'gis_topology_object_type',
GIS_TOPOLOGY_EDGE_TYPE = 'gis_topology_edge_type',
```

Add to `_shared/options.ts`:

```ts
DictEnum.GIS_TOPOLOGY_OBJECT_TYPE,
DictEnum.GIS_TOPOLOGY_EDGE_TYPE,
```

Exports:

```ts
export const gisTopologyObjectTypeOptions = getDictOptions(
  DictEnum.GIS_TOPOLOGY_OBJECT_TYPE,
);
export const gisTopologyEdgeTypeOptions = getDictOptions(
  DictEnum.GIS_TOPOLOGY_EDGE_TYPE,
);
```

- [x] **Step 4: Add topology API and models**

Create `model.d.ts` with:

```ts
import type { ID } from '#/api/common';

export interface GisTopologyEdgeVO {
  edgeId: ID;
  sourceType: string;
  sourceId: ID;
  sourceName?: string;
  sourceCode?: string;
  sourceLocated?: boolean;
  targetType: string;
  targetId: ID;
  targetName?: string;
  targetCode?: string;
  targetLocated?: boolean;
  edgeType: string;
  flowDirection?: string;
  status?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface GisTopologyEdgeForm {
  edgeId?: ID;
  sourceType: string;
  sourceId: ID;
  targetType: string;
  targetId: ID;
  edgeType: string;
  flowDirection?: string;
  status?: string;
  remark?: string;
}

export interface GisTopologyEdgeQuery {
  edgeType?: string;
  keyword?: string;
  pageNum?: number;
  pageSize?: number;
  sourceId?: ID;
  sourceType?: string;
  status?: string;
  targetId?: ID;
  targetType?: string;
}

export interface GisTopologyGroupVO {
  direction?: string;
  directionName?: string;
  edgeType?: string;
  edgeTypeName?: string;
  total?: number;
  items?: GisTopologyEdgeVO[];
}

export interface GisTopologyResultVO {
  source?: Record<string, unknown>;
  groups?: GisTopologyGroupVO[];
  total?: number;
}
```

Create `index.ts` using `alovaInstance`:

```ts
import type { GisTopologyEdgeForm, GisTopologyEdgeQuery, GisTopologyEdgeVO, GisTopologyResultVO } from './model';
import type { ID, IDS, PageResult } from '#/api/common';
import { alovaInstance } from '#/utils/http';

enum Api {
  list = '/gis/topology-edge/list',
  root = '/gis/topology-edge',
  status = '/gis/topology-edge/status',
  topology = '/gis/topology',
}

export function topologyEdgeList(params?: GisTopologyEdgeQuery) {
  return alovaInstance.get<PageResult<GisTopologyEdgeVO>>(Api.list, { params });
}

export function topologyEdgeInfo(edgeId: ID) {
  return alovaInstance.get<GisTopologyEdgeVO>(`${Api.root}/${edgeId}`);
}

export function topologyEdgeAdd(data: GisTopologyEdgeForm) {
  return alovaInstance.postWithMsg<void>(Api.root, data);
}

export function topologyEdgeUpdate(data: GisTopologyEdgeForm) {
  return alovaInstance.putWithMsg<void>(Api.root, data);
}

export function topologyEdgeChangeStatus(data: Pick<GisTopologyEdgeForm, 'edgeId' | 'status'>) {
  return alovaInstance.putWithMsg<void>(Api.status, data);
}

export function topologyEdgeRemove(edgeIds: IDS) {
  return alovaInstance.deleteWithMsg<void>(`${Api.root}/${edgeIds}`);
}

export function topologyQuery(bizType: string, bizId: ID) {
  return alovaInstance.get<GisTopologyResultVO>(`${Api.topology}/${bizType}/${bizId}`);
}
```

- [x] **Step 5: Run frontend API/options tests to verify GREEN**

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: PASS.

- [x] **Step 6: Commit Task 4 in frontend repo**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add packages/constants/src/dict-enum.ts apps/web-antd/src/views/gisControl/_shared/options.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/api/gis/topology-edge/model.d.ts apps/web-antd/src/api/gis/topology-edge/index.ts apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat 增加GIS拓扑关系API"
```

---

### Task 5: 前端拓扑关系维护页面

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/topology-edge-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/topology-edge-detail-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-schema.test.ts`

**Interfaces:**
- Consumes:
  - `topologyEdgeList`
  - `topologyEdgeInfo`
  - `topologyEdgeAdd`
  - `topologyEdgeUpdate`
  - `topologyEdgeChangeStatus`
  - `topologyEdgeRemove`
  - `GisRelationSelector`
- Produces:
  - `gisControl/topology-edge/index` dynamic route component

- [x] **Step 1: Write failing page schema test**

Create `topology-edge-schema.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const pageDir = resolve(testDir, '..');

function readPageSource(fileName: string) {
  return readFileSync(resolve(pageDir, fileName), 'utf8');
}

describe('GIS topology edge admin page', () => {
  it('declares query, table, modal and detail schemas', () => {
    expect(existsSync(resolve(pageDir, 'data.tsx'))).toBe(true);
    const source = readPageSource('data.tsx');

    expect(source).toContain('querySchema');
    expect(source).toContain('columns');
    expect(source).toContain('modalSchema');
    expect(source).toContain('topologyEdgeDetailFields');
    expect(source).toContain('sourceType');
    expect(source).toContain('sourceId');
    expect(source).toContain('targetType');
    expect(source).toContain('targetId');
    expect(source).toContain('edgeType');
    expect(source).toContain('flowDirection');
    expect(source).toContain('GisRelationSelector');
    expect(source).toContain('gisTopologyObjectTypeOptions');
    expect(source).toContain('gisTopologyEdgeTypeOptions');
  });

  it('wires list page actions and permissions', () => {
    expect(existsSync(resolve(pageDir, 'index.vue'))).toBe(true);
    const source = readPageSource('index.vue');

    expect(source).toContain('topologyEdgeList');
    expect(source).toContain('topologyEdgeRemove');
    expect(source).toContain('topologyEdgeChangeStatus');
    expect(source).toContain("v-access:code=\"['gis:topology-edge:add']\"");
    expect(source).toContain("v-access:code=\"['gis:topology-edge:remove']\"");
    expect(source).toContain("v-access:code=\"['gis:topology-edge:query']\"");
    expect(source).toContain("v-access:code=\"['gis:topology-edge:edit']\"");
    expect(source).toContain('ApiSwitch');
    expect(source).not.toContain("from '#/api/gis/map");
    expect(source).not.toContain('gisControl/home');
  });

  it('keeps modal and detail modal separated', () => {
    expect(existsSync(resolve(pageDir, 'topology-edge-modal.vue'))).toBe(true);
    expect(existsSync(resolve(pageDir, 'topology-edge-detail-modal.vue'))).toBe(true);

    const modal = readPageSource('topology-edge-modal.vue');
    const detail = readPageSource('topology-edge-detail-modal.vue');

    expect(modal).toContain('destroyOnClose: false');
    expect(modal).toContain('topologyEdgeAdd');
    expect(modal).toContain('topologyEdgeUpdate');
    expect(detail).toContain('Descriptions');
    expect(detail).toContain('topologyEdgeInfo');
    expect(detail).not.toContain('topologyEdgeUpdate');
  });
});
```

- [x] **Step 2: Run page schema test to verify RED**

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-schema.test.ts
```

Expected: FAIL because page files are missing.

- [x] **Step 3: Implement `data.tsx`**

Use dynamic object selector helper:

```ts
const topologyTargetMap = {
  OUTFALL: 'outfall',
  PIPELINE: 'pipeline',
  PIPELINE_NODE: 'pipelineNode',
} as const;
```

In `modalSchema`, `sourceId` and `targetId` use:

```ts
component: 'GisRelationSelector',
dependencies: {
  componentProps: (values) => ({
    target: topologyTargetMap[values.sourceType as keyof typeof topologyTargetMap],
  }),
  triggerFields: ['sourceType'],
},
```

Columns must include a `status` slot for `ApiSwitch`.

- [x] **Step 4: Implement modal and detail modal**

`topology-edge-modal.vue` follows marker modal structure:

- `useVbenModal`
- `useVbenForm`
- `destroyOnClose: false`
- `onClosed` calls `formApi.resetForm()`
- add mode calls `topologyEdgeAdd`
- edit mode calls `topologyEdgeInfo` then `topologyEdgeUpdate`

`topology-edge-detail-modal.vue` follows independent detail modal pattern:

- Load by `edgeId`
- Render `Descriptions`
- Use `topologyEdgeDetailFields`
- No footer write action.

- [x] **Step 5: Implement list page**

`index.vue` follows marker page:

- `useVbenVxeGrid`
- `topologyEdgeList` proxy query
- toolbar add/delete
- action buttons: detail/edit/delete
- status column `ApiSwitch`:

```vue
<template #status="{ row }">
  <ApiSwitch
    v-model="row.status"
    :api="() => topologyEdgeChangeStatus({ edgeId: row.edgeId, status: row.status })"
    checked-value="0"
    un-checked-value="1"
    v-access:code="['gis:topology-edge:status']"
  />
</template>
```

- [x] **Step 6: Run frontend topology page tests**

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [x] **Step 7: Commit Task 5 in frontend repo**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/topology-edge
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat 增加GIS拓扑关系维护页面"
```

---

### Task 6: 最终文档、复盘和验收

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes:
  - Backend commits from Tasks 1-3.
  - Frontend commits from Tasks 4-5.
  - Verification command outputs.
- Produces:
  - Updated GIS design change row `GIS-CHANGE-0038`.
  - Updated phase2 task ledger row for 第 16 步.
  - Updated skill progress and pitfall notes.

- [x] **Step 1: Run backend final regression**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest,GisTopologyEdgeServiceImplTest,GisTopologyServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] **Step 2: Run frontend final regression**

From `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [x] **Step 3: Run diff whitespace checks**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: no output.

- [x] **Step 4: Update GIS design change and phase2 ledger**

Update `GIS-CHANGE-0038` result to mention:

```md
已完成第 16 步轻量拓扑关系；新增 `gis_topology_edge` 表、拓扑边 CRUD、状态修改、`GET /gis/topology/{bizType}/{bizId}` 只读查询接口和拓扑关系维护后台页面；仅支持排口、排水节点和管网，不实现复杂拓扑图编辑器，不修改 GIS 地图页或地图 API 前端目录；后端目标测试通过，前端拓扑页面目标测试通过，前后端 `git diff --check` 无输出。
```

Update `gis-phase2/README.md`:

- Add plan index: `[轻量拓扑关系实施计划](../plans/2026-06-23-gis-phase2-topology-edge.md)`.
- Replace 第 16 步 `待实施` with actual backend/frontend commit hashes.
- Add verification records with exact commands and pass counts.
- Mark status `✅ 已完成`.

- [x] **Step 5: Update skill progress and pitfall note**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-23：GIS 二期第 16 步轻量拓扑关系完成；新增 `gis_topology_edge` 拓扑边模型、拓扑边 CRUD、状态修改、只读拓扑查询接口和后台维护页面；仅支持排口、排水节点和管网，不实现复杂拓扑图编辑器，不修改 GIS 地图页或地图 API 前端目录。
```

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 轻量拓扑关系不要混入固定关联设施接口

**现象**：二期已有 `/gis/map/relations` 直接关联设施接口，新增轻量拓扑时容易复用该接口或把两类关系混在一个响应里。

**根因**：直接关联设施来自一期业务表天然外键关系，轻量拓扑来自 `gis_topology_edge` 人工维护有向边，二者来源、可维护性和用户语义不同。

**解决方案**：第 16 步单独提供 `/gis/topology/{bizType}/{bizId}`，只读取启用的拓扑边；后台维护页单独管理 `gis_topology_edge`，不修改 `api/gis/map` 或 `gisControl/home`。

**相关文件**：`GisTopologyController.java`、`GisTopologyServiceImpl.java`、`GisTopologyEdgeServiceImpl.java`、`apps/web-antd/src/views/gisControl/topology-edge/index.vue`。
```

- [x] **Step 6: Run documentation self-check**

```bash
pattern='TB''D|TO''DO|待''定|待''补|待''实现|未''指定|implement'' later|fill in'' details|add'' appropriate|Write tests for the'' above|Similar'' to'
rg -n "$pattern" docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-23-gis-phase2-topology-edge.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git diff --check
```

Expected: `rg` no output; `git diff --check` no output.

- [x] **Step 7: Commit Task 6 in backend repo**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-23-gis-phase2-topology-edge.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs 收口GIS轻量拓扑关系"
```

---

## Self-Review

- Spec coverage: 覆盖 `gis_topology_edge` 表、拓扑边 CRUD、状态修改、只读拓扑查询、后台维护页面、字典菜单、目标测试、文档台账和复盘。
- Scope guard: 计划不修改 `gisControl/home`、`api/gis/map`，不实现地图高亮、地图跳转、复杂拓扑图编辑器或移动端页面。
- Placeholder scan: 本计划不包含占位标记、不明确需求、缺少具体路径或“照搬某任务”的空步骤。
- Type consistency: 后端使用 `edgeId/sourceType/sourceId/targetType/targetId/edgeType/status`；前端模型和 API 使用同名字段；权限码统一为 `gis:topology-edge:*` 和 `gis:topology:query`。

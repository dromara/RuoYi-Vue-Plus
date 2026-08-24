package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.gis.controller.GisTopologyController;
import org.dromara.gis.controller.GisTopologyEdgeController;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisTopologyDirectionEnum;
import org.dromara.gis.enums.GisTopologyEdgeTypeEnum;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.IGisTopologyEdgeService;
import org.dromara.gis.service.IGisTopologyService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/**
 * GIS轻量拓扑接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTopologyEdgePolicyTest {

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
    }

    @Test
    void topologyEdgeControllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisTopologyEdgeController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/topology-edge");

        Method list = GisTopologyEdgeController.class.getDeclaredMethod(
            "list",
            GisTopologyEdgeBo.class,
            org.dromara.common.mybatis.core.page.PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:list");
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");

        Method export = GisTopologyEdgeController.class.getDeclaredMethod(
            "export",
            GisTopologyEdgeBo.class,
            jakarta.servlet.http.HttpServletResponse.class
        );
        assertThat(export.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:export");
        assertThat(export.getAnnotation(PostMapping.class).value()).containsExactly("/export");

        Method getInfo = GisTopologyEdgeController.class.getDeclaredMethod("getInfo", Long.class);
        assertThat(getInfo.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:query");
        assertThat(getInfo.getAnnotation(GetMapping.class).value()).containsExactly("/{edgeId}");

        Method add = GisTopologyEdgeController.class.getDeclaredMethod("add", GisTopologyEdgeBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:add");
        assertThat(add.getAnnotation(PostMapping.class).value()).isEmpty();

        Method edit = GisTopologyEdgeController.class.getDeclaredMethod("edit", GisTopologyEdgeBo.class);
        assertThat(edit.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:edit");
        assertThat(edit.getAnnotation(PutMapping.class).value()).isEmpty();

        Method status = GisTopologyEdgeController.class.getDeclaredMethod("status", GisTopologyEdgeBo.class);
        assertThat(status.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:status");
        assertThat(status.getAnnotation(PutMapping.class).value()).containsExactly("/status");

        Method remove = GisTopologyEdgeController.class.getDeclaredMethod("remove", Long[].class);
        assertThat(remove.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:topologyEdge:remove");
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
    void topologyQueryShouldNotReadTopologyEdgeTableAsDisplaySource() throws Exception {
        String source = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java"));

        assertThat(source).doesNotContain("GisTopologyEdgeMapper");
        assertThat(source).doesNotContain("topologyEdgeMapper");
        assertThat(source).doesNotContain("selectVoList(Wrappers.lambdaQuery(GisTopologyEdge.class)");
    }

    @Test
    void businessDerivedTopologyQueriesOnlyEnabledOutfallsWithStableOrder() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        ArgumentCaptor<LambdaQueryWrapper<GisOutfall>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        doReturn(List.of()).when(mapper).selectVoList(captor.capture());

        mapper.selectEnabledByTarget("RIVER", 20L);

        LambdaQueryWrapper<GisOutfall> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        assertThat(sqlSegment).contains("target_type", "target_id", "status", "ORDER BY", "outfall_code", "outfall_id");
        assertThat(wrapper.getParamNameValuePairs()).containsValue("RIVER")
            .containsValue(20L)
            .containsValue(GisCommonStatusEnum.ENABLED.getCode());
    }

    @Test
    void businessDerivedTopologyQueriesPipelinesWithStableOrder() {
        GisPipelineMapper mapper = mock(GisPipelineMapper.class, CALLS_REAL_METHODS);
        ArgumentCaptor<LambdaQueryWrapper<GisPipeline>> startCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        ArgumentCaptor<LambdaQueryWrapper<GisPipeline>> endCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        doReturn(List.of()).when(mapper).selectVoList(startCaptor.capture());
        mapper.selectByStartNodeCode("PN-001");
        doReturn(List.of()).when(mapper).selectVoList(endCaptor.capture());
        mapper.selectByEndNodeCode("PN-002");

        assertPipelineTopologyWrapper(startCaptor.getValue(), "start_node_id", "PN-001");
        assertPipelineTopologyWrapper(endCaptor.getValue(), "end_node_id", "PN-002");
    }

    @Test
    void topologySqlDeclaresTableMenuAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("create table gis_topology_edge");
        assertThat(sql).contains("comment = 'GIS轻量拓扑边关系表'");
        assertThat(sql).contains("comment '起点对象类型'");
        assertThat(sql).contains("uk_gis_topology_edge_unique");
        assertThat(sql).contains("gis:topologyEdge:list");
        assertThat(sql).contains("gis:topologyEdge:status");
        assertThat(sql).contains("gis:topology:query");
        assertThat(sql).contains("gis_topology_object_type");
        assertThat(sql).contains("gis_topology_edge_type");
        assertThat(sql).contains("'OUTFALL', 'gis_topology_object_type'");
        assertThat(sql).contains("'UPSTREAM', 'gis_topology_edge_type'");
    }

    private void assertPipelineTopologyWrapper(LambdaQueryWrapper<GisPipeline> wrapper, String nodeColumn, String nodeCode) {
        String sqlSegment = wrapper.getSqlSegment();
        assertThat(sqlSegment).contains(nodeColumn, "status", "ORDER BY", "pipeline_code", "pipeline_id");
        assertThat(wrapper.getParamNameValuePairs()).containsValue(nodeCode)
            .containsValue(GisCommonStatusEnum.ENABLED.getCode());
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

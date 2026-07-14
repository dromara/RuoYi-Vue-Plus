package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS轻量拓扑查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisTopologyServiceImplTest.TestConfig.class)
class GisTopologyServiceImplTest {

    @jakarta.annotation.Resource
    private GisOutfallMapper outfallMapper;

    @jakarta.annotation.Resource
    private GisEnterpriseMapper enterpriseMapper;

    @jakarta.annotation.Resource
    private GisRiverMapper riverMapper;

    @jakarta.annotation.Resource
    private GisPipelineMapper pipelineMapper;

    @jakarta.annotation.Resource
    private GisPipelineNodeMapper pipelineNodeMapper;

    @jakarta.annotation.Resource
    private GisTopologyServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(outfallMapper, enterpriseMapper, riverMapper, pipelineMapper, pipelineNodeMapper);
    }

    @Test
    void queryTopologyDerivesNodeInletAndOutletPipelinesFromEndpointCodes() {
        GisPipelineNodeVo node = pipelineNode(200L, "PN-001", "检查井B");
        GisPipelineVo inlet = pipeline(300L, "PL-IN", "上游管网", "PN-000", "PN-001");
        GisPipelineVo outlet = pipeline(301L, "PL-OUT", "下游管网", "PN-001", "PN-002");
        GisPipelineNodeVo upstreamNode = pipelineNode(199L, "PN-000", "上游节点");
        GisPipelineNodeVo downstreamNode = pipelineNode(201L, "PN-002", "下游节点");

        when(pipelineNodeMapper.selectVoById(200L)).thenReturn(node);
        when(pipelineNodeMapper.selectVoByNodeCode("PN-000")).thenReturn(upstreamNode);
        when(pipelineNodeMapper.selectVoByNodeCode("PN-002")).thenReturn(downstreamNode);
        when(pipelineMapper.selectByEndNodeCode("PN-001")).thenReturn(List.of(inlet));
        when(pipelineMapper.selectByStartNodeCode("PN-001")).thenReturn(List.of(outlet));
        when(pipelineMapper.selectByEndNodeCode("PN-000")).thenReturn(List.of());
        when(pipelineMapper.selectByStartNodeCode("PN-002")).thenReturn(List.of());

        GisTopologyResultVo result = service.queryTopology("PIPELINE_NODE", 200L);

        assertThat(result.getSource().getName()).isEqualTo("检查井B");
        assertThat(result.getGroups()).extracting(GisTopologyGroupVo::getEdgeType)
            .contains("PIPELINE_INLET", "PIPELINE_OUTLET");
        GisTopologyGroupVo inletGroup = group(result, "UPSTREAM", "PIPELINE_INLET");
        assertThat(inletGroup.getItems()).hasSize(1);
        assertThat(inletGroup.getItems().getFirst().getSourceName()).isEqualTo("上游管网");
        assertThat(inletGroup.getItems().getFirst().getTargetName()).isEqualTo("检查井B");
        GisTopologyGroupVo outletGroup = group(result, "DOWNSTREAM", "PIPELINE_OUTLET");
        assertThat(outletGroup.getItems()).hasSize(1);
        assertThat(outletGroup.getItems().getFirst().getSourceName()).isEqualTo("检查井B");
        assertThat(outletGroup.getItems().getFirst().getTargetName()).isEqualTo("下游管网");
    }

    @Test
    void queryTopologyDerivesPipelineUpstreamAndDownstreamWithCycleGuard() {
        GisPipelineVo current = pipeline(300L, "PL-001", "当前管网", "PN-001", "PN-002");
        GisPipelineVo upstream = pipeline(299L, "PL-000", "上游管网", "PN-000", "PN-001");
        GisPipelineVo downstream = pipeline(301L, "PL-002", "下游管网", "PN-002", "PN-003");
        GisPipelineVo cycle = pipeline(302L, "PL-CYCLE", "回环管网", "PN-003", "PN-001");

        when(pipelineMapper.selectVoById(300L)).thenReturn(current);
        when(pipelineNodeMapper.selectVoByNodeCode("PN-001")).thenReturn(pipelineNode(201L, "PN-001", "起点节点"));
        when(pipelineNodeMapper.selectVoByNodeCode("PN-002")).thenReturn(pipelineNode(202L, "PN-002", "终点节点"));
        when(pipelineMapper.selectByEndNodeCode("PN-001")).thenReturn(List.of(upstream, cycle));
        when(pipelineMapper.selectByEndNodeCode("PN-000")).thenReturn(List.of());
        when(pipelineMapper.selectByStartNodeCode("PN-002")).thenReturn(List.of(downstream));
        when(pipelineMapper.selectByStartNodeCode("PN-003")).thenReturn(List.of(cycle));

        GisTopologyResultVo result = service.queryTopology("PIPELINE", 300L);

        assertThat(group(result, "RELATED", "PIPELINE_ENDPOINT").getItems()).hasSize(2);
        assertThat(group(result, "UPSTREAM", "PIPELINE_UPSTREAM").getItems())
            .extracting(GisTopologyEdgeVo::getSourceCode)
            .contains("PL-000", "PL-CYCLE");
        assertThat(group(result, "DOWNSTREAM", "PIPELINE_DOWNSTREAM").getItems())
            .extracting(GisTopologyEdgeVo::getTargetCode)
            .contains("PL-002", "PL-CYCLE");
    }

    @Test
    void queryTopologyDerivesOutfallEnterpriseRiverAndSiblingOutfalls() {
        GisOutfallVo outfall = outfall(100L);
        outfall.setEnterpriseId(10L);
        outfall.setRiverId(20L);
        GisOutfallVo sibling = outfall(101L);
        sibling.setOutfallName("同河道排口");
        sibling.setOutfallCode("OF-002");
        sibling.setRiverId(20L);

        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(10L);
        enterprise.setEnterpriseName("排水户A");
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setStatus("0");

        GisRiverVo river = new GisRiverVo();
        river.setRiverId(20L);
        river.setRiverName("河道A");
        river.setRiverCode("RV-001");
        river.setStatus("0");

        when(outfallMapper.selectVoById(100L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(10L)).thenReturn(enterprise);
        when(riverMapper.selectVoById(20L)).thenReturn(river);
        when(outfallMapper.selectByRiverId(20L)).thenReturn(List.of(outfall, sibling));

        GisTopologyResultVo result = service.queryTopology("OUTFALL", 100L);

        assertThat(group(result, "UPSTREAM", "OUTFALL_ENTERPRISE").getItems().getFirst().getSourceName()).isEqualTo("排水户A");
        assertThat(group(result, "DOWNSTREAM", "OUTFALL_RIVER").getItems().getFirst().getTargetName()).isEqualTo("河道A");
        assertThat(group(result, "RELATED", "SAME_RIVER_OUTFALL").getItems())
            .extracting(GisTopologyEdgeVo::getTargetName)
            .containsExactly("同河道排口");
    }

    @Test
    void queryTopologyDerivesRiverInletOutfalls() {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(20L);
        river.setRiverName("河道A");
        river.setRiverCode("RV-001");
        river.setStatus("0");
        when(riverMapper.selectVoById(20L)).thenReturn(river);
        when(outfallMapper.selectByRiverId(20L)).thenReturn(List.of(outfall(100L), outfall(101L)));

        GisTopologyResultVo result = service.queryTopology("RIVER", 20L);

        assertThat(group(result, "UPSTREAM", "RIVER_INLET_OUTFALL").getItems()).hasSize(2);
    }

    @Test
    void queryTopologyRejectsUnsupportedBizType() {
        assertThatThrownBy(() -> service.queryTopology("ENTERPRISE", 1L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("拓扑对象类型不正确");

        verify(outfallMapper, never()).selectVoById(1L);
    }

    @Test
    void queryTopologyRejectsMissingBizId() {
        assertThatThrownBy(() -> service.queryTopology("OUTFALL", null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象ID不能为空");

        verify(outfallMapper, never()).selectVoById(null);
    }

    @Test
    void queryTopologyDoesNotMixMapRelations() {
        when(pipelineMapper.selectVoById(300L)).thenReturn(pipeline(300L, "PL-001", "雨水管线C", "PN-001", "PN-002"));
        when(pipelineNodeMapper.selectVoByNodeCode("PN-001")).thenReturn(null);
        when(pipelineNodeMapper.selectVoByNodeCode("PN-002")).thenReturn(null);
        when(pipelineMapper.selectByEndNodeCode("PN-001")).thenReturn(List.of());
        when(pipelineMapper.selectByStartNodeCode("PN-002")).thenReturn(List.of());

        GisTopologyResultVo result = service.queryTopology("PIPELINE", 300L);

        assertThat(result.getSource().getFeatureId()).isEqualTo("PIPELINE:300");
        assertThat(result.getGroups()).isEmpty();
    }

    private GisTopologyGroupVo group(GisTopologyResultVo result, String direction, String edgeType) {
        return result.getGroups().stream()
            .filter(item -> direction.equals(item.getDirection()) && edgeType.equals(item.getEdgeType()))
            .findFirst()
            .orElseThrow();
    }

    private GisOutfallVo outfall(Long outfallId) {
        GisOutfallVo vo = new GisOutfallVo();
        vo.setOutfallId(outfallId);
        vo.setOutfallCode("OF-001");
        vo.setOutfallName("雨水排口A");
        vo.setStatus("0");
        vo.setLongitude(118.796877D);
        vo.setLatitude(32.060255D);
        return vo;
    }

    private GisPipelineNodeVo pipelineNode(Long nodeId, String nodeCode, String nodeName) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeId(nodeId);
        vo.setNodeCode(nodeCode);
        vo.setPipelineNodeName(nodeName);
        vo.setStatus("0");
        vo.setLongitude(118.797D);
        vo.setLatitude(32.061D);
        return vo;
    }

    private GisPipelineVo pipeline(Long pipelineId) {
        return pipeline(pipelineId, "PL-001", "雨水管线C", "PN-001", "PN-002");
    }

    private GisPipelineVo pipeline(Long pipelineId, String pipelineCode, String pipelineName, String startNodeId, String endNodeId) {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(pipelineId);
        vo.setPipelineCode(pipelineCode);
        vo.setPipelineName(pipelineName);
        vo.setStartNodeId(startNodeId);
        vo.setEndNodeId(endNodeId);
        vo.setStatus("0");
        vo.setLineJson("{\"type\":\"LineString\",\"coordinates\":[[118.7,32.0],[118.8,32.1]]}");
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        GisTopologyServiceImpl gisTopologyService(GisOutfallMapper outfallMapper,
                                                  GisEnterpriseMapper enterpriseMapper,
                                                  GisRiverMapper riverMapper,
                                                  GisPipelineMapper pipelineMapper,
                                                  GisPipelineNodeMapper pipelineNodeMapper) {
            return new GisTopologyServiceImpl(outfallMapper, enterpriseMapper, riverMapper, pipelineMapper, pipelineNodeMapper);
        }
    }
}

package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
    private GisTopologyEdgeMapper topologyEdgeMapper;

    @jakarta.annotation.Resource
    private GisOutfallMapper outfallMapper;

    @jakarta.annotation.Resource
    private GisPipelineMapper pipelineMapper;

    @jakarta.annotation.Resource
    private GisPipelineNodeMapper pipelineNodeMapper;

    @jakarta.annotation.Resource
    private GisTopologyServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(topologyEdgeMapper, outfallMapper, pipelineMapper, pipelineNodeMapper);
    }

    @Test
    void queryTopologyReturnsOutgoingAndIncomingGroups() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L));
        when(pipelineNodeMapper.selectVoById(200L)).thenReturn(pipelineNode(200L));
        when(pipelineMapper.selectVoById(300L)).thenReturn(pipeline(300L));
        when(topologyEdgeMapper.selectVoList(any(Wrapper.class)))
            .thenReturn(List.of(edge(1L, "OUTFALL", 100L, "PIPELINE_NODE", 200L, "DRAIN_TO", "0")))
            .thenReturn(List.of(edge(2L, "PIPELINE", 300L, "OUTFALL", 100L, "UPSTREAM", "0")));

        GisTopologyResultVo result = service.queryTopology("OUTFALL", 100L);

        assertThat(result.getSource().getFeatureId()).isEqualTo("OUTFALL:100");
        assertThat(result.getSource().getName()).isEqualTo("雨水排口A");
        assertThat(result.getTotal()).isEqualTo(2L);
        assertThat(result.getGroups()).hasSize(2);
        GisTopologyGroupVo outgoing = group(result, "OUTGOING", "DRAIN_TO");
        assertThat(outgoing.getDirectionName()).isEqualTo("流出");
        assertThat(outgoing.getEdgeTypeName()).isEqualTo("排向");
        assertThat(outgoing.getTotal()).isEqualTo(1L);
        assertThat(outgoing.getItems().getFirst().getTargetName()).isEqualTo("检查井B");
        GisTopologyGroupVo incoming = group(result, "INCOMING", "UPSTREAM");
        assertThat(incoming.getDirectionName()).isEqualTo("流入");
        assertThat(incoming.getItems().getFirst().getSourceName()).isEqualTo("雨水管线C");
    }

    @Test
    void queryTopologyFiltersDisabledEdges() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L));
        when(topologyEdgeMapper.selectVoList(any(Wrapper.class)))
            .thenReturn(List.of(edge(1L, "OUTFALL", 100L, "PIPELINE_NODE", 200L, "DRAIN_TO", "1")))
            .thenReturn(List.of());

        GisTopologyResultVo result = service.queryTopology("OUTFALL", 100L);

        assertThat(result.getTotal()).isZero();
        assertThat(result.getGroups()).isEmpty();
    }

    @Test
    void queryTopologyRejectsUnsupportedBizType() {
        assertThatThrownBy(() -> service.queryTopology("ENTERPRISE", 1L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("拓扑对象类型不正确");

        verify(topologyEdgeMapper, never()).selectVoList(any(Wrapper.class));
    }

    @Test
    void queryTopologyRejectsMissingBizId() {
        assertThatThrownBy(() -> service.queryTopology("OUTFALL", null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象ID不能为空");

        verify(topologyEdgeMapper, never()).selectVoList(any(Wrapper.class));
    }

    @Test
    void queryTopologyDoesNotMixMapRelations() {
        when(pipelineMapper.selectVoById(300L)).thenReturn(pipeline(300L));
        when(topologyEdgeMapper.selectVoList(any(Wrapper.class)))
            .thenReturn(List.of())
            .thenReturn(List.of());

        GisTopologyResultVo result = service.queryTopology("PIPELINE", 300L);

        assertThat(result.getSource().getFeatureId()).isEqualTo("PIPELINE:300");
        assertThat(result.getGroups()).isEmpty();
        verify(pipelineNodeMapper, never()).selectByPipelineId(300L);
    }

    private GisTopologyGroupVo group(GisTopologyResultVo result, String direction, String edgeType) {
        return result.getGroups().stream()
            .filter(item -> direction.equals(item.getDirection()) && edgeType.equals(item.getEdgeType()))
            .findFirst()
            .orElseThrow();
    }

    private GisTopologyEdgeVo edge(Long edgeId, String sourceType, Long sourceId, String targetType, Long targetId, String edgeType, String status) {
        GisTopologyEdgeVo vo = new GisTopologyEdgeVo();
        vo.setEdgeId(edgeId);
        vo.setSourceType(sourceType);
        vo.setSourceId(sourceId);
        vo.setTargetType(targetType);
        vo.setTargetId(targetId);
        vo.setEdgeType(edgeType);
        vo.setStatus(status);
        return vo;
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

    private GisPipelineNodeVo pipelineNode(Long nodeId) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeId(nodeId);
        vo.setNodeCode("PN-001");
        vo.setPipelineNodeName("检查井B");
        vo.setStatus("0");
        vo.setLongitude(118.797D);
        vo.setLatitude(32.061D);
        return vo;
    }

    private GisPipelineVo pipeline(Long pipelineId) {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(pipelineId);
        vo.setPipelineCode("PL-001");
        vo.setPipelineName("雨水管线C");
        vo.setStatus("0");
        vo.setLineJson("{\"type\":\"LineString\",\"coordinates\":[[118.7,32.0],[118.8,32.1]]}");
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisTopologyEdgeMapper topologyEdgeMapper() {
            return mock(GisTopologyEdgeMapper.class);
        }

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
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
        GisTopologyServiceImpl gisTopologyService(GisTopologyEdgeMapper topologyEdgeMapper,
                                                  GisOutfallMapper outfallMapper,
                                                  GisPipelineMapper pipelineMapper,
                                                  GisPipelineNodeMapper pipelineNodeMapper) {
            return new GisTopologyServiceImpl(topologyEdgeMapper, outfallMapper, pipelineMapper, pipelineNodeMapper);
        }
    }
}

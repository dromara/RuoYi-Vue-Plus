package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS轻量拓扑边服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisTopologyEdgeServiceImplTest.TestConfig.class)
class GisTopologyEdgeServiceImplTest {

    @jakarta.annotation.Resource
    private GisTopologyEdgeMapper topologyEdgeMapper;

    @jakarta.annotation.Resource
    private GisOutfallMapper outfallMapper;

    @jakarta.annotation.Resource
    private GisPipelineMapper pipelineMapper;

    @jakarta.annotation.Resource
    private GisPipelineNodeMapper pipelineNodeMapper;

    @jakarta.annotation.Resource
    private GisTopologyEdgeServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(topologyEdgeMapper, outfallMapper, pipelineMapper, pipelineNodeMapper);
    }

    @Test
    void insertByBoPersistsValidTopologyEdgeAndFillsDefaults() {
        GisTopologyEdgeBo bo = buildBo();
        bo.setStatus(null);
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L));
        when(pipelineNodeMapper.selectVoById(200L)).thenReturn(pipelineNode(200L));
        when(topologyEdgeMapper.existsEdge("OUTFALL", 100L, "PIPELINE_NODE", 200L, "DRAIN_TO", null)).thenReturn(false);
        when(topologyEdgeMapper.insert(any(GisTopologyEdge.class))).thenAnswer(invocation -> {
            GisTopologyEdge edge = invocation.getArgument(0);
            edge.setEdgeId(1L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getEdgeId()).isEqualTo(1L);
        ArgumentCaptor<GisTopologyEdge> captor = ArgumentCaptor.forClass(GisTopologyEdge.class);
        verify(topologyEdgeMapper).insert(captor.capture());
        assertThat(captor.getValue().getDeptId()).isEqualTo(10L);
        assertThat(captor.getValue().getStatus()).isEqualTo("0");
    }

    @Test
    void insertByBoRejectsUnsupportedObjectType() {
        GisTopologyEdgeBo bo = buildBo();
        bo.setSourceType("MARKER");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("拓扑对象类型不正确");

        verify(topologyEdgeMapper, never()).insert(any(GisTopologyEdge.class));
    }

    @Test
    void insertByBoRejectsMissingSourceObject() {
        GisTopologyEdgeBo bo = buildBo();
        when(outfallMapper.selectVoById(100L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("起点对象不存在");

        verify(topologyEdgeMapper, never()).insert(any(GisTopologyEdge.class));
    }

    @Test
    void insertByBoRejectsSelfLoop() {
        GisTopologyEdgeBo bo = buildBo();
        bo.setTargetType("OUTFALL");
        bo.setTargetId(100L);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("拓扑边不能关联自身");

        verify(topologyEdgeMapper, never()).insert(any(GisTopologyEdge.class));
    }

    @Test
    void insertByBoRejectsDuplicateActiveEdge() {
        GisTopologyEdgeBo bo = buildBo();
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L));
        when(pipelineNodeMapper.selectVoById(200L)).thenReturn(pipelineNode(200L));
        when(topologyEdgeMapper.existsEdge("OUTFALL", 100L, "PIPELINE_NODE", 200L, "DRAIN_TO", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("拓扑边已存在");

        verify(topologyEdgeMapper, never()).insert(any(GisTopologyEdge.class));
    }

    @Test
    void updateStatusUsesUpdateById() {
        when(topologyEdgeMapper.selectVoById(1L)).thenReturn(edgeVo());
        when(topologyEdgeMapper.updateById(any(GisTopologyEdge.class))).thenReturn(1);

        Boolean result = service.updateStatus(1L, "1");

        assertThat(result).isTrue();
        ArgumentCaptor<GisTopologyEdge> captor = ArgumentCaptor.forClass(GisTopologyEdge.class);
        verify(topologyEdgeMapper).updateById(captor.capture());
        assertThat(captor.getValue().getEdgeId()).isEqualTo(1L);
        assertThat(captor.getValue().getStatus()).isEqualTo("1");
    }

    @Test
    void queryByIdFillsSourceAndTargetNames() {
        when(topologyEdgeMapper.selectVoById(1L)).thenReturn(edgeVo());
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L));
        when(pipelineNodeMapper.selectVoById(200L)).thenReturn(pipelineNode(200L));

        GisTopologyEdgeVo result = service.queryById(1L);

        assertThat(result.getSourceName()).isEqualTo("雨水排口A");
        assertThat(result.getSourceCode()).isEqualTo("OF-001");
        assertThat(result.getTargetName()).isEqualTo("检查井B");
        assertThat(result.getTargetCode()).isEqualTo("PN-001");
        assertThat(result.getSourceLocated()).isTrue();
        assertThat(result.getTargetLocated()).isTrue();
    }

    private GisTopologyEdgeBo buildBo() {
        GisTopologyEdgeBo bo = new GisTopologyEdgeBo();
        bo.setSourceType("OUTFALL");
        bo.setSourceId(100L);
        bo.setTargetType("PIPELINE_NODE");
        bo.setTargetId(200L);
        bo.setEdgeType("DRAIN_TO");
        bo.setFlowDirection("由北向南");
        bo.setRemark("排口排向检查井");
        return bo;
    }

    private GisTopologyEdgeVo edgeVo() {
        GisTopologyEdgeVo vo = new GisTopologyEdgeVo();
        vo.setEdgeId(1L);
        vo.setSourceType("OUTFALL");
        vo.setSourceId(100L);
        vo.setTargetType("PIPELINE_NODE");
        vo.setTargetId(200L);
        vo.setEdgeType("DRAIN_TO");
        vo.setStatus("0");
        return vo;
    }

    private GisOutfallVo outfall(Long outfallId) {
        GisOutfallVo vo = new GisOutfallVo();
        vo.setOutfallId(outfallId);
        vo.setDeptId(10L);
        vo.setOutfallCode("OF-001");
        vo.setOutfallName("雨水排口A");
        vo.setLongitude(118.796877D);
        vo.setLatitude(32.060255D);
        return vo;
    }

    private GisPipelineNodeVo pipelineNode(Long nodeId) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeId(nodeId);
        vo.setDeptId(20L);
        vo.setNodeCode("PN-001");
        vo.setPipelineNodeName("检查井B");
        vo.setLongitude(118.797D);
        vo.setLatitude(32.061D);
        return vo;
    }

    @SuppressWarnings("unused")
    private GisPipelineVo pipeline(Long pipelineId) {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(pipelineId);
        vo.setDeptId(30L);
        vo.setPipelineCode("PL-001");
        vo.setPipelineName("雨水管线C");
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
        GisTopologyEdgeServiceImpl gisTopologyEdgeService(GisTopologyEdgeMapper topologyEdgeMapper,
                                                          GisOutfallMapper outfallMapper,
                                                          GisPipelineMapper pipelineMapper,
                                                          GisPipelineNodeMapper pipelineNodeMapper) {
            return new GisTopologyEdgeServiceImpl(topologyEdgeMapper, outfallMapper, pipelineMapper, pipelineNodeMapper,
                mock(GisEnterpriseMapper.class), mock(GisRiverMapper.class), mock(GisMonitorDeviceMapper.class));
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

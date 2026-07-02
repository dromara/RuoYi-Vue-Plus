//package org.dromara.gis.service.impl;
//
//import org.dromara.common.core.exception.ServiceException;
//import org.dromara.common.core.utils.SpringUtils;
//import org.dromara.gis.GisTestConverterFactory;
//import org.dromara.gis.domain.GisPipeline;
//import org.dromara.gis.domain.bo.GisPipelineBo;
//import org.dromara.gis.domain.vo.GisPipelineNodeVo;
//import org.dromara.gis.domain.vo.GisPipelineVo;
//import org.dromara.gis.mapper.GisPipelineMapper;
//import org.dromara.gis.mapper.GisPipelineNodeMapper;
//import org.dromara.system.api.BusinessCodeService;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Tag;
//import org.junit.jupiter.api.Test;
//import org.mockito.ArgumentCaptor;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.ApplicationContext;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
//
//import java.util.List;
//import java.util.Map;
//
//import static org.assertj.core.api.Assertions.assertThatThrownBy;
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.mock;
//import static org.mockito.Mockito.never;
//import static org.mockito.Mockito.reset;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
///**
// * GIS管网服务测试。
// *
// * @author Liu Hao
// */
//@Tag("local")
//@Tag("dev")
//@SpringJUnitConfig(GisPipelineServiceImplTest.TestConfig.class)
//class GisPipelineServiceImplTest {
//
//    @Autowired
//    private GisPipelineMapper pipelineMapper;
//
//    @Autowired
//    private GisPipelineNodeMapper pipelineNodeMapper;
//
//    @Autowired
//    private GisPipelineServiceImpl service;
//
//    @BeforeEach
//    void resetMock() {
//        reset(pipelineMapper, pipelineNodeMapper);
//    }
//
//    @Test
//    void deleteWithValidByIdsRejectsNodeAssociatedPipeline() {
//        GisPipeline pipeline = new GisPipeline();
//        pipeline.setPipelineId(3L);
//        when(pipelineMapper.selectByIds(List.of(3L))).thenReturn(List.of(pipeline));
//        when(pipelineNodeMapper.countByPipelineId(3L)).thenReturn(1L);
//
//        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(3L), true))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("管网存在关联数据，不允许删除");
//
//        verify(pipelineMapper, never()).deleteByIds(any());
//    }
//
//    @Test
//    void insertByBoRejectsMissingStartNode() {
//        GisPipelineBo bo = buildBo();
//        bo.setStartNodeId(null);
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("起点节点不能为空");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoRejectsMissingEndNode() {
//        GisPipelineBo bo = buildBo();
//        bo.setEndNodeId(null);
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("终点节点不能为空");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoRejectsSameEndpointNode() {
//        GisPipelineBo bo = buildBo();
//        bo.setEndNodeId(101L);
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("起点节点和终点节点不能相同");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoRejectsMissingEndpointRecord() {
//        GisPipelineBo bo = buildBo();
//        when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
//        when(pipelineNodeMapper.selectVoById(101L)).thenReturn(null);
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("起点节点不存在");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoRejectsEndpointFromOtherPark() {
//        GisPipelineBo bo = buildBo();
//        when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
//        when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 11L, null));
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("起点节点所属园区与管网不一致");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoRejectsEndpointBoundToOtherPipeline() {
//        GisPipelineBo bo = buildBo();
//        when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
//        when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 10L, 99L));
//
//        assertThatThrownBy(() -> service.insertByBo(bo))
//            .isInstanceOf(ServiceException.class)
//            .hasMessage("起点节点已绑定其他管网");
//
//        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void insertByBoAcceptsValidEndpointNodes() {
//        GisPipelineBo bo = buildBo();
//        when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
//        when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 10L, 3L));
//        when(pipelineNodeMapper.selectVoById(102L)).thenReturn(endpoint(102L, 10L, null));
//        when(pipelineMapper.insert(any(GisPipeline.class))).thenAnswer(invocation -> {
//            GisPipeline pipeline = invocation.getArgument(0);
//            pipeline.setPipelineId(3L);
//            return 1;
//        });
//
//        Boolean result = service.insertByBo(bo);
//
//        assertThat(result).isTrue();
//        verify(pipelineMapper).insert(any(GisPipeline.class));
//    }
//
//    @Test
//    void queryListEnrichesStartAndEndNodes() {
//        GisPipelineVo pipeline = new GisPipelineVo();
//        pipeline.setPipelineId(3L);
////        pipeline.setStartNodeId(101L);
////        pipeline.setEndNodeId(102L);
////        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
////        when(pipelineNodeMapper.selectVoMapByIds(List.of(101L, 102L))).thenReturn(Map.of(
////            101L, endpoint(101L, 10L, 3L),
////            102L, endpoint(102L, 10L, 3L)
////        ));
//
//        List<GisPipelineVo> result = service.queryList(new GisPipelineBo());
//
//        assertThat(result.getFirst().getStartNode().getPipelineNodeName()).isEqualTo("节点101");
//        assertThat(result.getFirst().getEndNode().getPipelineNodeName()).isEqualTo("节点102");
//        assertThat(result.getFirst().getStartNodeName()).isEqualTo("节点101");
//        assertThat(result.getFirst().getEndNodeName()).isEqualTo("节点102");
//    }
//
//    @Test
//    void queryListKeepsEndpointNodesEmptyWhenEndpointIdsAreMissing() {
//        GisPipelineVo pipeline = new GisPipelineVo();
//        pipeline.setPipelineId(3L);
//        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
//
//        List<GisPipelineVo> result = service.queryList(new GisPipelineBo());
//
//        assertThat(result.getFirst().getStartNode()).isNull();
//        assertThat(result.getFirst().getStartNodeName()).isNull();
//        assertThat(result.getFirst().getEndNode()).isNull();
//        assertThat(result.getFirst().getEndNodeName()).isNull();
//        verify(pipelineNodeMapper, never()).selectVoMapByIds(any());
//    }
//
//    @Test
//    void queryListOnlyLoadsExistingEndpointIds() {
//        GisPipelineVo pipeline = new GisPipelineVo();
//        pipeline.setPipelineId(3L);
////        pipeline.setStartNodeId(101L);
//        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
//        when(pipelineNodeMapper.selectVoMapByIds(List.of(101L))).thenReturn(Map.of(
//            101L, endpoint(101L, 10L, 3L)
//        ));
//
//        List<GisPipelineVo> result = service.queryList(new GisPipelineBo());
//
//        ArgumentCaptor<List<Long>> nodeIdsCaptor = ArgumentCaptor.forClass(List.class);
////        verify(pipelineNodeMapper).selectVoMapByIds(nodeIdsCaptor.capture());
//        assertThat(nodeIdsCaptor.getValue()).containsExactly(101L);
//        assertThat(result.getFirst().getStartNodeName()).isEqualTo("节点101");
//        assertThat(result.getFirst().getEndNode()).isNull();
//        assertThat(result.getFirst().getEndNodeName()).isNull();
//    }
//
//    @Test
//    void queryByIdEnrichesStartAndEndNodes() {
//        GisPipelineVo pipeline = new GisPipelineVo();
//        pipeline.setPipelineId(3L);
////        pipeline.setStartNodeId(101L);
////        pipeline.setEndNodeId(102L);
//        when(pipelineMapper.selectVoById(3L)).thenReturn(pipeline);
//        when(pipelineNodeMapper.selectVoMapByIds(List.of(101L, 102L))).thenReturn(Map.of(
//            101L, endpoint(101L, 10L, 3L),
//            102L, endpoint(102L, 10L, 3L)
//        ));
//
//        GisPipelineVo result = service.queryById(3L);
//
//        assertThat(result.getStartNodeName()).isEqualTo("节点101");
//        assertThat(result.getEndNodeName()).isEqualTo("节点102");
//    }
//
//    private GisPipelineBo buildBo() {
//        GisPipelineBo bo = new GisPipelineBo();
//        bo.setPipelineId(3L);
//        bo.setDeptId(10L);
//        bo.setPipelineCode("GW-001");
//        bo.setPipelineName("一号管网");
//        bo.setPipelineType("RAIN");
//        bo.setStartNodeId(101L);
//        bo.setEndNodeId(102L);
//        bo.setStatus("0");
//        return bo;
//    }
//
//    private GisPipelineNodeVo endpoint(Long nodeId, Long deptId, Long pipelineId) {
//        GisPipelineNodeVo vo = new GisPipelineNodeVo();
//        vo.setNodeId(nodeId);
//        vo.setDeptId(deptId);
//        vo.setPipelineId(pipelineId);
//        vo.setNodeCode("NODE-" + nodeId);
//        vo.setPipelineNodeName("节点" + nodeId);
//        return vo;
//    }
//
//    @Configuration
//    static class TestConfig {
//
//        @Bean
//        GisPipelineMapper pipelineMapper() {
//            return mock(GisPipelineMapper.class);
//        }
//
//        @Bean
//        GisPipelineNodeMapper pipelineNodeMapper() {
//            return mock(GisPipelineNodeMapper.class);
//        }
//
//        @Bean
//        GisPipelineServiceImpl gisPipelineService(
//            GisPipelineMapper pipelineMapper,
//            GisPipelineNodeMapper pipelineNodeMapper,
//            BusinessCodeService businessCodeService
//        ) {
//            return new GisPipelineServiceImpl(pipelineMapper, pipelineNodeMapper, businessCodeService);
//        }
//
//        @Bean
//        BusinessCodeService businessCodeService() {
//            return mock(BusinessCodeService.class);
//        }
//
//        @Bean
//        static SpringUtils springUtils() {
//            return new SpringUtils();
//        }
//
//        @Bean
//        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
//            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
//        }
//    }
//}

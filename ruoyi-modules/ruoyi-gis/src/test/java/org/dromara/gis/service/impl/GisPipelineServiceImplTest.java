package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.PipelineExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.api.model.LoginUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS管网服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineServiceImplTest.TestConfig.class)
class GisPipelineServiceImplTest {

    @Autowired
    private GisPipelineMapper pipelineMapper;

    @Autowired
    private GisPipelineNodeMapper pipelineNodeMapper;

    @Autowired
    private GisPipelineServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(pipelineMapper, pipelineNodeMapper);
    }

    @Test
    void queryListEnrichesStartAndEndNodesByNodeCode() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(3L);
        pipeline.setStartNodeId("PN-START");
        pipeline.setEndNodeId("PN-END");
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of("PN-START", "PN-END"))).thenReturn(Map.of(
            "PN-START", endpoint(101L, "PN-START", "起点节点"),
            "PN-END", endpoint(102L, "PN-END", "终点节点")
        ));

        List<GisPipelineVo> result = service.queryList(new GisPipelineBo());

        assertThat(result.getFirst().getStartNode().getNodeCode()).isEqualTo("PN-START");
        assertThat(result.getFirst().getEndNode().getNodeCode()).isEqualTo("PN-END");
        assertThat(result.getFirst().getStartNodeName()).isEqualTo("起点节点");
        assertThat(result.getFirst().getEndNodeName()).isEqualTo("终点节点");
        verify(pipelineNodeMapper).selectVoMapByNodeCodes(List.of("PN-START", "PN-END"));
    }

    @Test
    void queryListKeepsEndpointNodesEmptyWhenEndpointCodesAreMissing() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(3L);
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));

        List<GisPipelineVo> result = service.queryList(new GisPipelineBo());

        assertThat(result.getFirst().getStartNode()).isNull();
        assertThat(result.getFirst().getStartNodeName()).isNull();
        assertThat(result.getFirst().getEndNode()).isNull();
        assertThat(result.getFirst().getEndNodeName()).isNull();
        verify(pipelineNodeMapper, never()).selectVoMapByNodeCodes(any());
    }

    @Test
    void queryListSupportsEndpointNodeCodeFilters() {
        GisPipelineBo bo = new GisPipelineBo();
        bo.setStartNodeId("PN-START");
        bo.setEndNodeId("PN-END");

        service.queryList(bo);

        ArgumentCaptor<LambdaQueryWrapper<GisPipeline>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(pipelineMapper).selectVoList(captor.capture());
        assertThat(captor.getValue().getParamNameValuePairs())
            .containsValue("PN-START")
            .containsValue("PN-END");
    }

    @Test
    void getInfoSupportsEndpointNodeCodeFilters() {
        GisPipelineBo bo = new GisPipelineBo();
        bo.setStartNodeId("PN-START");
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setStartNodeId("PN-START");
        when(pipelineMapper.selectVoOne(any())).thenReturn(pipeline);
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of("PN-START")))
            .thenReturn(Map.of("PN-START", endpoint(101L, "PN-START", "起点节点")));

        GisPipelineVo result = service.getInfo(bo);

        assertThat(result.getStartNodeName()).isEqualTo("起点节点");
        ArgumentCaptor<LambdaQueryWrapper<GisPipeline>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(pipelineMapper).selectVoOne(captor.capture());
        assertThat(captor.getValue().getParamNameValuePairs()).containsValue("PN-START");
    }

    @Test
    void getInfoRejectsEmptyQueryCondition() {
        assertThatThrownBy(() -> service.getInfo(new GisPipelineBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("查询条件不能为空");
    }

    @Test
    void importExcelRowUpdatesExistingPipelineByPipelineCode() {
        LocalDateTime createTime = LocalDateTime.of(2026, 7, 1, 10, 0);
        GisPipeline existing = new GisPipeline();
        existing.setPipelineId(99L);
        existing.setCreateBy(11L);
        existing.setCreateDept(22L);
        existing.setCreateTime(createTime);
        when(pipelineMapper.selectOne(any())).thenReturn(existing);
        when(pipelineMapper.updateById(any(GisPipeline.class))).thenReturn(1);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getLoginUser).thenReturn(loginUser());

            Boolean result = service.importExcelRow(pipelineExcelBo());

            assertThat(result).isTrue();
        }

        ArgumentCaptor<GisPipeline> captor = ArgumentCaptor.forClass(GisPipeline.class);
        verify(pipelineMapper).updateById(captor.capture());
        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
        GisPipeline updated = captor.getValue();
        assertThat(updated.getPipelineId()).isEqualTo(99L);
        assertThat(updated.getPipelineCode()).isEqualTo("PN-START_PN-END");
        assertThat(updated.getPipelineName()).isEqualTo("雨水管");
        assertThat(updated.getCreateBy()).isEqualTo(11L);
        assertThat(updated.getCreateDept()).isEqualTo(22L);
        assertThat(updated.getCreateTime()).isEqualTo(createTime);
        assertThat(updated.getUpdateBy()).isEqualTo(1001L);
    }

    @Test
    void importExcelRowInsertsNewPipelineWhenPipelineCodeDoesNotExist() {
        when(pipelineMapper.selectOne(any())).thenReturn(null);
        when(pipelineMapper.insert(any(GisPipeline.class))).thenReturn(1);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getLoginUser).thenReturn(loginUser());

            Boolean result = service.importExcelRow(pipelineExcelBo());

            assertThat(result).isTrue();
        }

        ArgumentCaptor<GisPipeline> captor = ArgumentCaptor.forClass(GisPipeline.class);
        verify(pipelineMapper).insert(captor.capture());
        verify(pipelineMapper, never()).updateById(any(GisPipeline.class));
        GisPipeline inserted = captor.getValue();
        assertThat(inserted.getPipelineId()).isNotNull();
        assertThat(inserted.getPipelineCode()).isEqualTo("PN-START_PN-END");
        assertThat(inserted.getCreateBy()).isEqualTo(1001L);
        assertThat(inserted.getCreateDept()).isEqualTo(2001L);
    }

    private GisPipelineNodeVo endpoint(Long nodeId, String nodeCode, String name) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeId(nodeId);
        vo.setNodeCode(nodeCode);
        vo.setPipelineNodeName(name);
        return vo;
    }

    private LoginUser loginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1001L);
        loginUser.setDeptId(2001L);
        return loginUser;
    }

    private PipelineExcelBo pipelineExcelBo() {
        PipelineExcelBo bo = new PipelineExcelBo();
        bo.setStartPointNo("PN-START");
        bo.setEndPointNo("PN-END");
        bo.setPipeType("雨水管");
        bo.setType("RAIN");
        bo.setRoad("测试道路");
        bo.setLength(16.5D);
        bo.setPipeDiameter(600D);
        bo.setMaterial("HDPE");
        bo.setStartBurialDepth(2.0D);
        bo.setEndBurialDepth(4.0D);
        bo.setFlowDirection("逆向");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        GisPipelineServiceImpl gisPipelineService(
            GisPipelineMapper pipelineMapper,
            GisPipelineNodeMapper pipelineNodeMapper,
            BusinessCodeService businessCodeService
        ) {
            return new GisPipelineServiceImpl(pipelineMapper, pipelineNodeMapper, businessCodeService);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }
    }
}

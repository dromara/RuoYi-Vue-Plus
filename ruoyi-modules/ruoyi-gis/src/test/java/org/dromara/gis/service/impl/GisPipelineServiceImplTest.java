package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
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
    private DeptService deptService;

    @Autowired
    private GisPipelineServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
    }

    @BeforeEach
    void resetMock() {
        reset(pipelineMapper, pipelineNodeMapper, deptService);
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
        assertWrapperContainsValues(captor.getValue(), "PN-START", "PN-END");
    }

    private void assertWrapperContainsValues(LambdaQueryWrapper<GisPipeline> wrapper, String... values) {
        wrapper.getSqlSegment();
        for (String value : values) {
            assertThat(wrapper.getParamNameValuePairs()).containsValue(value);
        }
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
        assertWrapperContainsValues(captor.getValue(), "PN-START");
    }

    @Test
    void getInfoRejectsEmptyQueryCondition() {
        assertThatThrownBy(() -> service.getInfo(new GisPipelineBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("查询条件不能为空");
    }

    @Test
    void importExcelRowsSplitsExistingAndNewPipelinesByPipelineCode() {
        GisPipeline existing = new GisPipeline();
        existing.setPipelineId(99L);
        existing.setPipelineCode("PN-START_PN-END");
        when(pipelineMapper.selectList(any())).thenReturn(List.of(existing));
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(pipelineMapper.updateBatchById(anyCollection(), anyInt())).thenReturn(true);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(List.of(
                pipelineExcelBo("PN-START", "PN-END"),
                pipelineExcelBo("PN-NEW-START", "PN-NEW-END")
            ));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipeline>> updateCaptor = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).updateBatchById(updateCaptor.capture(), eq(500));
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        verify(pipelineMapper, never()).updateById(any(GisPipeline.class));
        verify(pipelineMapper, never()).insert(any(GisPipeline.class));
        GisPipeline updated = updateCaptor.getValue().iterator().next();
        assertThat(updated.getPipelineId()).isEqualTo(99L);
        assertThat(updated.getPipelineCode()).isEqualTo("PN-START_PN-END");
        assertThat(updated.getPipelineName()).isEqualTo("雨水管");
        assertThat(updated.getDeptId()).isEqualTo(2001L);
        assertThat(updated.getStatus()).isEqualTo("0");
        assertThat(updated.getCreateBy()).isNull();
        assertThat(updated.getCreateDept()).isNull();
        assertThat(updated.getCreateTime()).isNull();
        assertThat(updated.getUpdateBy()).isNull();
        assertThat(updated.getUpdateTime()).isNull();
        assertThat(updated.getDelFlag()).isNull();
        GisPipeline inserted = insertCaptor.getValue().iterator().next();
        assertThat(inserted.getPipelineCode()).isEqualTo("PN-NEW-START_PN-NEW-END");
        assertThat(inserted.getDeptId()).isEqualTo(2001L);
        assertThat(inserted.getStatus()).isEqualTo("0");
        assertThat(inserted.getCreateBy()).isNull();
        assertThat(inserted.getCreateDept()).isNull();
        assertThat(inserted.getCreateTime()).isNull();
        assertThat(inserted.getUpdateBy()).isNull();
        assertThat(inserted.getUpdateTime()).isNull();
        assertThat(inserted.getDelFlag()).isNull();
    }

    @Test
    void importExcelRowsProcessesLargeRowsInPartitions() {
        List<GisPipelineExcelBo> rows = new java.util.ArrayList<>();
        for (int i = 0; i < 501; i++) {
            rows.add(pipelineExcelBo("PN-START-" + i, "PN-END-" + i));
        }
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(rows);

            assertThat(result).isTrue();
        }

        verify(pipelineMapper, times(2)).selectList(any());
        verify(pipelineMapper, times(2)).insertBatch(anyCollection(), eq(500));
        verify(pipelineMapper, never()).updateBatchById(anyCollection(), anyInt());
    }

    @Test
    void importExcelRowsUsesNearestRegionAncestorAsParkDeptId() {
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(deptService.selectDeptDtoById(3003L)).thenReturn(dept(3003L, 2001L, "enterprise"));
        when(deptService.selectDeptDtoById(2001L)).thenReturn(dept(2001L, 1000L, "region"));

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(3003L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("enterprise");

            Boolean result = service.importExcelRows(List.of(pipelineExcelBo("PN-A", "PN-B")));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        assertThat(insertCaptor.getValue().iterator().next().getDeptId()).isEqualTo(2001L);
    }

    @Test
    void importExcelRowsKeepsExcelLengthWhenLengthPresent() {
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of("PN-START", "PN-END"))).thenReturn(Map.of(
            "PN-START", endpoint(101L, "PN-START", "起点节点", 118.0D, 32.0D),
            "PN-END", endpoint(102L, "PN-END", "终点节点", 118.01D, 32.0D)
        ));

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(List.of(pipelineExcelBo("PN-START", "PN-END")));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        assertThat(insertCaptor.getValue().iterator().next().getTotalLength()).isEqualTo(16.5D);
    }

    @Test
    void importExcelRowsCalculatesLengthFromEndpointCoordinatesWhenExcelLengthMissing() {
        GisPipelineExcelBo row = pipelineExcelBo("PN-START", "PN-END");
        row.setLength(null);
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of("PN-START", "PN-END"))).thenReturn(Map.of(
            "PN-START", endpoint(101L, "PN-START", "起点节点", 118.0D, 32.0D),
            "PN-END", endpoint(102L, "PN-END", "终点节点", 118.001D, 32.0D)
        ));

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(List.of(row));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        assertThat(insertCaptor.getValue().iterator().next().getTotalLength()).isBetween(94D, 95D);
    }

    @Test
    void importExcelRowsSkipsLengthCalculationWhenEndpointCoordinateIsInvalid() {
        GisPipelineExcelBo invalidLongitudeRow = pipelineExcelBo("PN-START-LON", "PN-END-LON");
        invalidLongitudeRow.setLength(null);
        GisPipelineExcelBo invalidLatitudeRow = pipelineExcelBo("PN-START-LAT", "PN-END-LAT");
        invalidLatitudeRow.setLength(null);
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of(
            "PN-START-LON", "PN-END-LON", "PN-START-LAT", "PN-END-LAT"
        ))).thenReturn(Map.of(
            "PN-START-LON", endpoint(101L, "PN-START-LON", "非法经度节点", 181.0D, 32.0D),
            "PN-END-LON", endpoint(102L, "PN-END-LON", "终点节点", 118.001D, 32.0D),
            "PN-START-LAT", endpoint(103L, "PN-START-LAT", "起点节点", 118.0D, 32.0D),
            "PN-END-LAT", endpoint(104L, "PN-END-LAT", "非法纬度节点", 118.001D, 91.0D)
        ));

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(List.of(invalidLongitudeRow, invalidLatitudeRow));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        assertThat(insertCaptor.getValue())
            .extracting(GisPipeline::getTotalLength)
            .containsExactly(null, null);
    }

    private GisPipelineNodeVo endpoint(Long nodeId, String nodeCode, String name) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeId(nodeId);
        vo.setNodeCode(nodeCode);
        vo.setPipelineNodeName(name);
        return vo;
    }

    private GisPipelineNodeVo endpoint(Long nodeId, String nodeCode, String name, Double longitude, Double latitude) {
        GisPipelineNodeVo vo = endpoint(nodeId, nodeCode, name);
        vo.setLongitude(longitude);
        vo.setLatitude(latitude);
        return vo;
    }

    private GisPipelineExcelBo pipelineExcelBo() {
        return pipelineExcelBo("PN-START", "PN-END");
    }

    private GisPipelineExcelBo pipelineExcelBo(String startPointNo, String endPointNo) {
        GisPipelineExcelBo bo = new GisPipelineExcelBo();
        bo.setStartPointNo(startPointNo);
        bo.setEndPointNo(endPointNo);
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

    private DeptDTO dept(Long deptId, Long parentId, String deptCategory) {
        DeptDTO vo = new DeptDTO();
        vo.setDeptId(deptId);
        vo.setParentId(parentId);
        vo.setDeptCategory(deptCategory);
        return vo;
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
            BusinessCodeService businessCodeService,
            GisParkDeptResolver parkDeptResolver,
            IGisInspectionRecordService inspectionRecordService
        ) {
            return new GisPipelineServiceImpl(pipelineMapper, pipelineNodeMapper, businessCodeService,
                parkDeptResolver, inspectionRecordService);
        }

        @Bean
        IGisInspectionRecordService inspectionRecordService() {
            return mock(IGisInspectionRecordService.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        DeptService deptService() {
            return mock(DeptService.class);
        }

        @Bean
        GisParkDeptResolver gisParkDeptResolver(DeptService deptService) {
            return new GisParkDeptResolver(deptService);
        }
    }
}

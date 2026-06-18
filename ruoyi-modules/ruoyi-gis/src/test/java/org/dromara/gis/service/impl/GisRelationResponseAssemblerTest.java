package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS关联对象响应补全组件测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisRelationResponseAssemblerTest {

    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);
    private final GisPipelineMapper pipelineMapper = mock(GisPipelineMapper.class);
    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisOutfallMapper outfallMapper = mock(GisOutfallMapper.class);
    private final GisEmergencyPoolMapper emergencyPoolMapper = mock(GisEmergencyPoolMapper.class);
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper = mock(GisHydraulicFacilityMapper.class);
    private final GisPipelineNodeMapper pipelineNodeMapper = mock(GisPipelineNodeMapper.class);
    private GisRelationResponseAssembler assembler;

    @BeforeEach
    void setUp() {
        reset(enterpriseMapper, riverMapper, pipelineMapper, monitorDeviceMapper, outfallMapper,
            emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper);
        assembler = new GisRelationResponseAssembler(enterpriseMapper, riverMapper, pipelineMapper,
            monitorDeviceMapper, outfallMapper, emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper);
    }

    @Test
    void enrichOutfallsLoadsEnterpriseAndRiverByBatchIds() {
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setEnterpriseId(1L);
        outfall.setRiverId(2L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("企业A");
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(2L);
        river.setRiverName("河道A");
        when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(riverMapper.selectVoByIds(List.of(2L))).thenReturn(List.of(river));

        assembler.enrichOutfalls(List.of(outfall));

        assertThat(outfall.getEnterprise()).isSameAs(enterprise);
        assertThat(outfall.getRiver()).isSameAs(river);
    }

    @Test
    void enrichEmergencyPoolsLeavesEnterpriseNullWhenIdIsEmpty() {
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();

        assembler.enrichEmergencyPools(List.of(pool));

        assertThat(pool.getEnterprise()).isNull();
        verify(enterpriseMapper, never()).selectVoByIds(anyCollection());
    }

    @Test
    void enrichHydraulicFacilitiesLoadsRiver() {
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setRiverId(3L);
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(3L);
        when(riverMapper.selectVoByIds(List.of(3L))).thenReturn(List.of(river));

        assembler.enrichHydraulicFacilities(List.of(facility));

        assertThat(facility.getRiver()).isSameAs(river);
    }

    @Test
    void enrichPipelineNodesLoadsPipeline() {
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setPipelineId(4L);
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(4L);
        when(pipelineMapper.selectVoByIds(List.of(4L))).thenReturn(List.of(pipeline));

        assembler.enrichPipelineNodes(List.of(node));

        assertThat(node.getPipeline()).isSameAs(pipeline);
    }

    @Test
    void enrichDeviceBindsLoadsDeviceAndDynamicOutfallTargetWithoutRecursiveRelations() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setDeviceId(5L);
        bind.setTargetType("OUTFALL");
        bind.setTargetId(6L);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(5L);
        GisOutfallVo target = new GisOutfallVo();
        target.setOutfallId(6L);
        target.setEnterpriseId(1L);
        target.setRiverId(2L);
        when(monitorDeviceMapper.selectVoByIds(List.of(5L))).thenReturn(List.of(device));
        when(outfallMapper.selectVoByIds(List.of(6L))).thenReturn(List.of(target));

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getDevice()).isSameAs(device);
        assertThat(bind.getTarget()).isSameAs(target);
        assertThat(target.getEnterprise()).isNull();
        assertThat(target.getRiver()).isNull();
    }

    @Test
    void enrichDeviceBindsLeavesUnsupportedMeasurePointTargetNull() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType("MEASURE_POINT");
        bind.setTargetId(99L);

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getTarget()).isNull();
    }
}

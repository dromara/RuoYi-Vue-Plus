package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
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
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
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
    private final DeptService deptService = mock(DeptService.class);
    private GisRelationResponseAssembler assembler;

    @BeforeEach
    void setUp() {
        reset(enterpriseMapper, riverMapper, pipelineMapper, monitorDeviceMapper, outfallMapper,
            emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper, deptService);
        assembler = new GisRelationResponseAssembler(enterpriseMapper, riverMapper, pipelineMapper,
            monitorDeviceMapper, outfallMapper, emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper, deptService);
    }

    @Test
    void enrichOutfallsLoadsTargetByTypeAndBatchIds() {
        GisOutfallVo enterpriseOutfall = new GisOutfallVo();
        enterpriseOutfall.setTargetType("ENTERPRISE");
        enterpriseOutfall.setTargetId(1L);
        GisOutfallVo riverOutfall = new GisOutfallVo();
        riverOutfall.setTargetType("RIVER");
        riverOutfall.setTargetId(2L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("企业A");
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(2L);
        river.setRiverName("河道A");
        when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(riverMapper.selectVoByIds(List.of(2L))).thenReturn(List.of(river));

        assembler.enrichOutfalls(List.of(enterpriseOutfall, riverOutfall));

        assertThat(enterpriseOutfall.getTarget()).isSameAs(enterprise);
        assertThat(enterpriseOutfall.getTargetName()).isEqualTo("企业A");
        assertThat(riverOutfall.getTarget()).isSameAs(river);
        assertThat(riverOutfall.getTargetName()).isEqualTo("河道A");
    }

    @Test
    void enrichOutfallsLoadsDeptNameByBatchDeptIds() {
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setDeptId(1761000000000000101L);
        DeptDTO dept = new DeptDTO();
        dept.setDeptId(1761000000000000101L);
        dept.setDeptName("江北园区");
        when(deptService.selectDeptDtoByIds(List.of(1761000000000000101L))).thenReturn(List.of(dept));

        assembler.enrichOutfalls(List.of(outfall));

        assertThat(outfall.getDeptName()).isEqualTo("江北园区");
    }

    @Test
    void enrichEmergencyPoolsLeavesEnterpriseNullWhenIdIsEmpty() {
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();

        assembler.enrichEmergencyPools(List.of(pool));

        assertThat(pool.getEnterprise()).isNull();
        assertThat(pool.getEnterpriseName()).isNull();
        verify(enterpriseMapper, never()).selectVoByIds(anyCollection());
    }

    @Test
    void enrichMarkersLoadsEnterpriseByBatchIds() {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setEnterpriseId(1L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("南京测试企业");
        when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));

        assembler.enrichMarkers(List.of(marker));

        assertThat(marker.getEnterprise()).isSameAs(enterprise);
        assertThat(marker.getEnterpriseName()).isEqualTo("南京测试企业");
    }

    @Test
    void enrichHydraulicFacilitiesLoadsRiver() {
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setRiverId(3L);
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(3L);
        when(riverMapper.selectVoByIds(List.of(3L))).thenReturn(List.of(river));
        river.setRiverName("河道B");

        assembler.enrichHydraulicFacilities(List.of(facility));

        assertThat(facility.getRiver()).isSameAs(river);
        assertThat(facility.getRiverName()).isEqualTo("河道B");
    }

    @Test
    void enrichPipelineNodesLoadsDeptName() {
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setDeptId(1761000000000000101L);
        DeptDTO dept = new DeptDTO();
        dept.setDeptId(1761000000000000101L);
        dept.setDeptName("江北园区");
        when(deptService.selectDeptDtoByIds(List.of(1761000000000000101L))).thenReturn(List.of(dept));

        assembler.enrichPipelineNodes(List.of(node));

        assertThat(node.getDeptName()).isEqualTo("江北园区");
        verify(pipelineMapper, never()).selectVoByIds(anyCollection());
    }

    @Test
    void enrichDeviceBindsLoadsDeviceAndDynamicOutfallTargetWithoutRecursiveRelations() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setDeviceId(5L);
        bind.setTargetType("OUTFALL");
        bind.setTargetId(6L);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(5L);
        device.setDeviceName("设备A");
        GisOutfallVo target = new GisOutfallVo();
        target.setOutfallId(6L);
        target.setOutfallName("排口A");
        target.setOutfallCode("OUT-001");
        when(monitorDeviceMapper.selectVoByIds(List.of(5L))).thenReturn(List.of(device));
        when(outfallMapper.selectVoByIds(List.of(6L))).thenReturn(List.of(target));

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getDevice()).isSameAs(device);
        assertThat(bind.getDeviceName()).isEqualTo("设备A");
        assertThat(bind.getTarget()).isSameAs(target);
        assertThat(bind.getTargetName()).isEqualTo("排口A");
        assertThat(bind.getTargetCode()).isEqualTo("OUT-001");
        assertThat(target.getTarget()).isNull();
        assertThat(target.getTargetName()).isNull();
    }

    @Test
    void enrichDeviceBindsLeavesUnsupportedMeasurePointTargetNull() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType("MEASURE_POINT");
        bind.setTargetId(99L);

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getTarget()).isNull();
        assertThat(bind.getTargetName()).isEqualTo("99");
    }

    @Test
    void enrichDeviceBindsSupportsAllImplementedTargetVoTypes() {
        GisDeviceBindVo enterpriseBind = bind("ENTERPRISE", 1L);
        GisDeviceBindVo riverBind = bind("RIVER", 2L);
        GisDeviceBindVo pipelineBind = bind("PIPELINE", 3L);
        GisDeviceBindVo outfallBind = bind("OUTFALL", 4L);
        GisDeviceBindVo poolBind = bind("EMERGENCY_POOL", 5L);
        GisDeviceBindVo facilityBind = bind("HYDRAULIC_FACILITY", 6L);
        GisDeviceBindVo nodeBind = bind("PIPELINE_NODE", 7L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(2L);
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(3L);
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(4L);
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
        pool.setPoolId(5L);
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setFacilityId(6L);
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setNodeId(7L);
        when(enterpriseMapper.selectVoByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(riverMapper.selectVoByIds(List.of(2L))).thenReturn(List.of(river));
        when(pipelineMapper.selectVoByIds(List.of(3L))).thenReturn(List.of(pipeline));
        when(outfallMapper.selectVoByIds(List.of(4L))).thenReturn(List.of(outfall));
        when(emergencyPoolMapper.selectVoByIds(List.of(5L))).thenReturn(List.of(pool));
        when(hydraulicFacilityMapper.selectVoByIds(List.of(6L))).thenReturn(List.of(facility));
        when(pipelineNodeMapper.selectVoByIds(List.of(7L))).thenReturn(List.of(node));

        assembler.enrichDeviceBinds(List.of(enterpriseBind, riverBind, pipelineBind, outfallBind,
            poolBind, facilityBind, nodeBind));

        assertThat(enterpriseBind.getTarget()).isSameAs(enterprise);
        assertThat(riverBind.getTarget()).isSameAs(river);
        assertThat(pipelineBind.getTarget()).isSameAs(pipeline);
        assertThat(outfallBind.getTarget()).isSameAs(outfall);
        assertThat(poolBind.getTarget()).isSameAs(pool);
        assertThat(facilityBind.getTarget()).isSameAs(facility);
        assertThat(nodeBind.getTarget()).isSameAs(node);
    }

    @Test
    void enrichDeviceBindsLeavesTargetNullWhenRelatedRecordIsMissing() {
        GisDeviceBindVo bind = bind("ENTERPRISE", 404L);
        when(enterpriseMapper.selectVoByIds(List.of(404L))).thenReturn(List.of());

        assembler.enrichDeviceBinds(List.of(bind));

        assertThat(bind.getTarget()).isNull();
        assertThat(bind.getTargetName()).isEqualTo("404");
    }

    private static GisDeviceBindVo bind(String targetType, Long targetId) {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType(targetType);
        bind.setTargetId(targetId);
        return bind;
    }
}

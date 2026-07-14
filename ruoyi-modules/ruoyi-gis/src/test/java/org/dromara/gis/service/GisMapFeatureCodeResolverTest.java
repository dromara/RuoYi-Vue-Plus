package org.dromara.gis.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS地图要素业务编码解析器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapFeatureCodeResolverTest {

    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisOutfallMapper outfallMapper = mock(GisOutfallMapper.class);
    private final GisEmergencyPoolMapper emergencyPoolMapper = mock(GisEmergencyPoolMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper = mock(GisHydraulicFacilityMapper.class);
    private final GisPipelineMapper pipelineMapper = mock(GisPipelineMapper.class);
    private final GisPipelineNodeMapper pipelineNodeMapper = mock(GisPipelineNodeMapper.class);
    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisMarkerMapper markerMapper = mock(GisMarkerMapper.class);

    private GisMapFeatureCodeResolver resolver;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisEnterprise.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisEmergencyPool.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisRiver.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisHydraulicFacility.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipelineNode.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDevice.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMarker.class);
    }

    @BeforeEach
    void setUp() {
        resolver = new GisMapFeatureCodeResolver(
            enterpriseMapper,
            outfallMapper,
            emergencyPoolMapper,
            riverMapper,
            hydraulicFacilityMapper,
            pipelineMapper,
            pipelineNodeMapper,
            monitorDeviceMapper,
            markerMapper
        );
    }

    @Test
    void resolveBizIdSupportsAllBusinessCodeFields() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(2L);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(outfall));
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
        pool.setPoolId(3L);
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of(pool));
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(4L);
        when(riverMapper.selectVoList(any())).thenReturn(List.of(river));
        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setFacilityId(5L);
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of(facility));
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(6L);
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setNodeId(7L);
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of(node));
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(8L);
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(device));
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(9L);
        when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));

        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.ENTERPRISE, "ENT-001")).isEqualTo(1L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.OUTFALL, "OF-001")).isEqualTo(2L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.EMERGENCY_POOL, "POOL-001")).isEqualTo(3L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.RIVER, "RIVER-001")).isEqualTo(4L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.HYDRAULIC_FACILITY, "HF-001")).isEqualTo(5L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.PIPELINE, "PIPE-001")).isEqualTo(6L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.PIPELINE_NODE, "NODE-001")).isEqualTo(7L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.MONITOR_DEVICE, "DEV-001")).isEqualTo(8L);
        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.MARKER, "MK-001")).isEqualTo(9L);

        ArgumentCaptor<Wrapper<GisEnterprise>> enterpriseQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisOutfall>> outfallQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisEmergencyPool>> poolQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisRiver>> riverQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisHydraulicFacility>> facilityQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisPipeline>> pipelineQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisPipelineNode>> nodeQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisMonitorDevice>> deviceQuery = wrapperCaptor();
        ArgumentCaptor<Wrapper<GisMarker>> markerQuery = wrapperCaptor();
        verify(enterpriseMapper).selectVoList(enterpriseQuery.capture());
        verify(outfallMapper).selectVoList(outfallQuery.capture());
        verify(emergencyPoolMapper).selectVoList(poolQuery.capture());
        verify(riverMapper).selectVoList(riverQuery.capture());
        verify(hydraulicFacilityMapper).selectVoList(facilityQuery.capture());
        verify(pipelineMapper).selectVoList(pipelineQuery.capture());
        verify(pipelineNodeMapper).selectVoList(nodeQuery.capture());
        verify(monitorDeviceMapper).selectVoList(deviceQuery.capture());
        verify(markerMapper).selectVoList(markerQuery.capture());
        assertThat(enterpriseQuery.getValue().getSqlSegment()).contains("enterprise_code");
        assertThat(outfallQuery.getValue().getSqlSegment()).contains("outfall_code");
        assertThat(poolQuery.getValue().getSqlSegment()).contains("pool_code");
        assertThat(riverQuery.getValue().getSqlSegment()).contains("river_code");
        assertThat(facilityQuery.getValue().getSqlSegment()).contains("facility_code");
        assertThat(pipelineQuery.getValue().getSqlSegment()).contains("pipeline_code");
        assertThat(nodeQuery.getValue().getSqlSegment()).contains("node_code");
        assertThat(deviceQuery.getValue().getSqlSegment()).contains("device_code");
        assertThat(markerQuery.getValue().getSqlSegment()).contains("marker_code");
    }

    @Test
    void resolveBizIdReturnsNullWhenCodeIsNotVisible() {
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());

        assertThat(resolver.resolveBizId(GisMapBizTypeEnum.ENTERPRISE, "ENT-404")).isNull();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static <T> ArgumentCaptor<Wrapper<T>> wrapperCaptor() {
        return (ArgumentCaptor) ArgumentCaptor.forClass(Wrapper.class);
    }
}

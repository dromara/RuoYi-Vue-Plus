package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMapFavorite;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapFavoriteBo;
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapNearbyGroupVo;
import org.dromara.gis.domain.vo.GisMapNearbyItemVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapRelationGroupVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMapFavoriteMapper;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisUserLayerPreferenceMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.GisMapFeatureCodeResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS地图服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMapServiceImplTest.TestConfig.class)
class GisMapServiceImplTest {

    @jakarta.annotation.Resource
    private GisMapLayerConfigMapper layerConfigMapper;

    @jakarta.annotation.Resource
    private GisUserLayerPreferenceMapper preferenceMapper;

    @jakarta.annotation.Resource
    private GisMapFavoriteMapper favoriteMapper;

    @jakarta.annotation.Resource
    private GisDeviceBindMapper deviceBindMapper;

    @jakarta.annotation.Resource
    private GisEnterpriseMapper enterpriseMapper;

    @jakarta.annotation.Resource
    private GisOutfallMapper outfallMapper;

    @jakarta.annotation.Resource
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @jakarta.annotation.Resource
    private GisRiverMapper riverMapper;

    @jakarta.annotation.Resource
    private GisHydraulicFacilityMapper hydraulicFacilityMapper;

    @jakarta.annotation.Resource
    private GisPipelineMapper pipelineMapper;

    @jakarta.annotation.Resource
    private GisPipelineNodeMapper pipelineNodeMapper;

    @jakarta.annotation.Resource
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @jakarta.annotation.Resource
    private GisMonitorDataLatestMapper monitorDataLatestMapper;

    @jakarta.annotation.Resource
    private GisMonitorDataHistoryMapper monitorDataHistoryMapper;

    @jakarta.annotation.Resource
    private GisWarningRecordMapper warningRecordMapper;

    @jakarta.annotation.Resource
    private GisMarkerMapper markerMapper;

    @jakarta.annotation.Resource
    private GisMapServiceImpl service;

    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisEnterprise.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisEmergencyPool.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisRiver.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisHydraulicFacility.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipelineNode.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDevice.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMarker.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataLatest.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataHistory.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisWarningRecord.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceBind.class);
        reset(
            layerConfigMapper,
            preferenceMapper,
            favoriteMapper,
            deviceBindMapper,
            enterpriseMapper,
            outfallMapper,
            emergencyPoolMapper,
            riverMapper,
            hydraulicFacilityMapper,
            pipelineMapper,
            pipelineNodeMapper,
            monitorDeviceMapper,
            monitorDataLatestMapper,
            monitorDataHistoryMapper,
            warningRecordMapper,
            markerMapper
        );
    }

    @Test
    void queryLayersMergesPreferenceVisibility() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
        GisUserLayerPreferenceVo preference = new GisUserLayerPreferenceVo();
        preference.setLayerCode("enterprise");
        preference.setVisible("0");
        when(preferenceMapper.selectByUserId(0L)).thenReturn(List.of(preference));

        List<GisMapLayerVo> layers = service.queryLayers();

        assertThat(layers).hasSize(1);
        assertThat(layers.getFirst().getLayerCode()).isEqualTo("enterprise");
        assertThat(layers.getFirst().getVisible()).isEqualTo("0");
    }

    @Test
    void saveLayerPreferenceUpdatesExistingRecord() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
        GisUserLayerPreferenceVo existing = new GisUserLayerPreferenceVo();
        existing.setPreferenceId(10L);
        existing.setLayerCode("enterprise");
        existing.setVisible("1");
        when(preferenceMapper.selectByUserIdAndLayerCode(0L, "enterprise")).thenReturn(existing);
        when(preferenceMapper.updateById(any(GisUserLayerPreference.class))).thenReturn(1);
        GisMapLayerPreferenceBo bo = new GisMapLayerPreferenceBo();
        bo.setLayerCode("enterprise");
        bo.setVisible("0");

        Boolean result = service.saveLayerPreference(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisUserLayerPreference> captor = ArgumentCaptor.forClass(GisUserLayerPreference.class);
        verify(preferenceMapper).updateById(captor.capture());
        assertThat(captor.getValue().getPreferenceId()).isEqualTo(10L);
        assertThat(captor.getValue().getVisible()).isEqualTo("0");
    }

    @Test
    void queryLayerDataSkipsDisabledLayerCode() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
        GisMapLayerDataBo bo = new GisMapLayerDataBo();
        bo.setLayerCodes(List.of("disabled"));

        List<GisMapLayerDataVo> data = service.queryLayerData(bo);

        assertThat(data).isEmpty();
        verify(enterpriseMapper, never()).selectVoList(any());
    }

    @Test
    void queryLayerDataReturnsEnterpriseFeaturesInsideViewport() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
        GisMapLayerDataBo bo = new GisMapLayerDataBo();
        bo.setLayerCodes(List.of("enterprise"));
        bo.setMinLongitude(118D);
        bo.setMinLatitude(32D);
        bo.setMaxLongitude(119D);
        bo.setMaxLatitude(33D);

        List<GisMapLayerDataVo> data = service.queryLayerData(bo);

        assertThat(data).hasSize(1);
        assertThat(data.getFirst().getLayerCode()).isEqualTo("enterprise");
        assertThat(data.getFirst().getFeatures()).hasSize(1);
        assertThat(data.getFirst().getFeatures().getFirst().getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(data.getFirst().getTotal()).isEqualTo(1L);
        assertThat(data.getFirst().getTruncated()).isFalse();
    }

    @Test
    void queryLayerDataFiltersEnterpriseFeaturesByStatuses() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
        GisEnterpriseVo enabled = enterprise(1L, "ENT-001", "启用企业");
        enabled.setLongitude(118.796877D);
        enabled.setLatitude(32.060255D);
        enabled.setStatus("0");
        GisEnterpriseVo disabled = enterprise(2L, "ENT-002", "禁用企业");
        disabled.setLongitude(118.796878D);
        disabled.setLatitude(32.060256D);
        disabled.setStatus("1");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enabled, disabled));
        GisMapLayerDataBo bo = viewportBo("enterprise");
        bo.setStatuses(List.of("1"));

        List<GisMapLayerDataVo> data = service.queryLayerData(bo);

        assertThat(data).hasSize(1);
        assertThat(data.getFirst().getFeatures()).extracting("featureId")
            .containsExactly("ENTERPRISE:2");
    }

    @Test
    void queryLayerDataFiltersOutfallFeaturesByEnterpriseIds() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("outfall", "1")));
        GisOutfallVo matched = outfall(11L, "OF-011", "目标企业排口");
        matched.setEnterpriseId(1L);
        matched.setLongitude(118.796877D);
        matched.setLatitude(32.060255D);
        GisOutfallVo skipped = outfall(12L, "OF-012", "其他企业排口");
        skipped.setEnterpriseId(2L);
        skipped.setLongitude(118.796878D);
        skipped.setLatitude(32.060256D);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(matched, skipped));
        GisMapLayerDataBo bo = viewportBo("outfall");
        bo.setEnterpriseIds(List.of(1L));

        List<GisMapLayerDataVo> data = service.queryLayerData(bo);

        assertThat(data).hasSize(1);
        assertThat(data.getFirst().getFeatures()).extracting("featureId")
            .containsExactly("OUTFALL:11");
    }

    @Test
    void queryLayerDataReturnsMarkerFeaturesInsideViewport() {
        when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("marker", "1")));
        GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
        when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));
        GisMapLayerDataBo bo = new GisMapLayerDataBo();
        bo.setLayerCodes(List.of("marker"));
        bo.setMinLongitude(118D);
        bo.setMinLatitude(32D);
        bo.setMaxLongitude(119D);
        bo.setMaxLatitude(33D);

        List<GisMapLayerDataVo> data = service.queryLayerData(bo);

        assertThat(data).hasSize(1);
        assertThat(data.getFirst().getLayerCode()).isEqualTo("marker");
        assertThat(data.getFirst().getFeatures()).hasSize(1);
        assertThat(data.getFirst().getFeatures().getFirst().getFeatureId()).isEqualTo("MARKER:1");
        assertThat(data.getFirst().getFeatures().getFirst().getName()).isEqualTo("现场问题点");
    }

    @Test
    void searchGroupsEnabledEnterpriseResultsAndMarksLocated() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("测试");

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getKeyword()).isEqualTo("测试");
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups()).hasSize(1);
        assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("ENTERPRISE");
        assertThat(result.getGroups().getFirst().getItems()).hasSize(1);
        assertThat(result.getGroups().getFirst().getItems().getFirst().getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(result.getGroups().getFirst().getItems().getFirst().getLocated()).isTrue();
    }

    @Test
    void searchFiltersOutfallsByEnterpriseIds() {
        GisOutfallVo matched = outfall(11L, "OF-011", "目标企业排口");
        matched.setEnterpriseId(1L);
        GisOutfallVo skipped = outfall(12L, "OF-012", "其他企业排口");
        skipped.setEnterpriseId(2L);
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(matched));
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        when(markerMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("排口");
        bo.setBizTypes(List.of("OUTFALL"));
        bo.setEnterpriseIds(List.of(1L));

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups()).hasSize(1);
        assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
            .containsExactly("OUTFALL:11");
    }

    @Test
    void searchPushesOutfallKeywordStatusEnterpriseAndRiverFiltersToWrapper() {
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("排口");
        bo.setBizTypes(List.of("OUTFALL"));
        bo.setStatuses(List.of("0"));
        bo.setEnterpriseIds(List.of(1L));
        bo.setRiverIds(List.of(2L));

        service.search(bo);

        ArgumentCaptor<LambdaQueryWrapper<GisOutfall>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(outfallMapper).selectVoList(captor.capture());
        assertSearchWrapperContains(captor.getValue(), "outfall_name", "outfall_code", "status", "enterprise_id", "river_id");
    }

    @Test
    void searchGroupsMarkerResultsAndMarksLocated() {
        GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        when(markerMapper.selectVoList(any())).thenReturn(List.of(marker));
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("问题");

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups()).hasSize(1);
        assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("MARKER");
        assertThat(result.getGroups().getFirst().getItems().getFirst().getFeatureId()).isEqualTo("MARKER:1");
    }

    @Test
    void searchFiltersMonitorDevicesByHealthStatus() {
        GisMonitorDeviceVo online = device(20L, "DEV-020", "在线设备");
        online.setHealthStatus("ONLINE");
        GisMonitorDeviceVo offline = device(21L, "DEV-021", "离线设备");
        offline.setHealthStatus("OFFLINE");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(online));
        when(markerMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("设备");
        bo.setBizTypes(List.of("MONITOR_DEVICE"));
        bo.setDeviceHealthStatuses(List.of("ONLINE"));

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
            .containsExactly("MONITOR_DEVICE:20");
    }

    @Test
    void searchPushesMonitorDeviceKeywordStatusAndHealthFiltersToWrapper() {
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("设备");
        bo.setBizTypes(List.of("MONITOR_DEVICE"));
        bo.setStatuses(List.of("0"));
        bo.setDeviceHealthStatuses(List.of("ONLINE"));

        service.search(bo);

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDevice>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(monitorDeviceMapper).selectVoList(captor.capture());
        assertSearchWrapperContains(captor.getValue(), "device_name", "device_code", "status", "health_status");
    }

    @Test
    void searchFiltersMarkersByProcessStatus() {
        GisMarkerVo pending = markerVo(1L, "MK-001", "待处理问题", 118.796877D, 32.060255D);
        pending.setProcessStatus("PENDING");
        GisMarkerVo closed = markerVo(2L, "MK-002", "已关闭问题", 118.796878D, 32.060256D);
        closed.setProcessStatus("CLOSED");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        when(markerMapper.selectVoList(any())).thenReturn(List.of(pending));
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("问题");
        bo.setBizTypes(List.of("MARKER"));
        bo.setMarkerProcessStatuses(List.of("PENDING"));

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
            .containsExactly("MARKER:1");
    }

    @Test
    void searchPushesMarkerKeywordStatusEnterpriseAndProcessFiltersToWrapper() {
        when(markerMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("问题");
        bo.setBizTypes(List.of("MARKER"));
        bo.setStatuses(List.of("0"));
        bo.setEnterpriseIds(List.of(1L));
        bo.setMarkerProcessStatuses(List.of("PENDING"));

        service.search(bo);

        ArgumentCaptor<LambdaQueryWrapper<GisMarker>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(markerMapper).selectVoList(captor.capture());
        assertSearchWrapperContains(captor.getValue(), "marker_name", "marker_code", "description", "dept_id", "status", "enterprise_id", "process_status");
    }

    @Test
    void searchReturnsUnlocatedResultWhenCoordinateMissing() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(2L);
        enterprise.setEnterpriseCode("ENT-002");
        enterprise.setEnterpriseName("缺坐标企业");
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
        when(outfallMapper.selectVoList(any())).thenReturn(List.of());
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
        when(riverMapper.selectVoList(any())).thenReturn(List.of());
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword("缺坐标");

        GisMapSearchResultVo result = service.search(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getGroups().getFirst().getItems().getFirst().getLocated()).isFalse();
        assertThat(result.getGroups().getFirst().getItems().getFirst().getName()).isEqualTo("缺坐标企业");
    }

    private static <T> void assertSearchWrapperContains(LambdaQueryWrapper<T> wrapper, String... columns) {
        String sqlSegment = wrapper.getSqlSegment();
        assertThat(sqlSegment).contains(columns);
    }

    @Test
    void searchRejectsBlankKeyword() {
        GisMapSearchBo bo = new GisMapSearchBo();
        bo.setKeyword(" ");

        assertThatThrownBy(() -> service.search(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("检索关键词不能为空");
    }

    @Test
    void queryFeatureDetailReturnsLocatedEnterpriseDetail() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(outfallMapper.selectByEnterpriseId(1L)).thenReturn(List.of(
            outfall(11L, "OF-011", "一号排口"),
            outfall(12L, "OF-012", "二号排口")
        ));
        when(emergencyPoolMapper.selectByEnterpriseId(1L)).thenReturn(List.of(pool(21L, "POOL-021", "一号应急池")));
        GisMapFeatureDetailBo bo = new GisMapFeatureDetailBo();
        bo.setBizType("ENTERPRISE");
        bo.setBizId(1L);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

        assertThat(detail.getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(detail.getBizType()).isEqualTo("ENTERPRISE");
        assertThat(detail.getBizTypeName()).isEqualTo("企业");
        assertThat(detail.getBizId()).isEqualTo(1L);
        assertThat(detail.getLayerCode()).isEqualTo("enterprise");
        assertThat(detail.getName()).isEqualTo("测试企业");
        assertThat(detail.getCode()).isEqualTo("ENT-001");
        assertThat(detail.getLongitude()).isEqualTo(118.796877D);
        assertThat(detail.getLatitude()).isEqualTo(32.060255D);
        assertThat(detail.getLocated()).isTrue();
        assertThat(enterprise.getOutfallCount()).isEqualTo(2L);
        assertThat(enterprise.getEmergencyPoolCount()).isEqualTo(1L);
        assertThat(detail.getDetail()).isSameAs(enterprise);
        verify(enterpriseMapper, never()).selectVoList(any());
        verify(outfallMapper, never()).countByEnterpriseId(1L);
        verify(emergencyPoolMapper, never()).countByEnterpriseId(1L);
    }

    @Test
    void queryFeatureDetailResolvesBusinessCodeBeforeLoadingDetail() {
        GisEnterpriseVo codeMatch = enterprise(1L, "ENT-001", "编码命中企业");
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(codeMatch));
        when(enterpriseMapper.selectVoById(1L)).thenReturn(codeMatch);
        GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", 999L);
        bo.setBizCode("  ENT-001  ");

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

        assertThat(detail.getBizId()).isEqualTo(1L);
        assertThat(detail.getCode()).isEqualTo("ENT-001");
        verify(enterpriseMapper).selectVoById(1L);
        verify(enterpriseMapper, never()).selectVoById(999L);
    }

    @Test
    void queryFeatureDetailReturnsMarkerDetail() {
        GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
        when(markerMapper.selectVoById(1L)).thenReturn(marker);
        GisMapFeatureDetailBo bo = new GisMapFeatureDetailBo();
        bo.setBizType("MARKER");
        bo.setBizId(1L);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

        assertThat(detail.getBizType()).isEqualTo("MARKER");
        assertThat(detail.getBizId()).isEqualTo(1L);
        assertThat(detail.getName()).isEqualTo("现场问题点");
        assertThat(detail.getLocated()).isTrue();
        assertThat(detail.getDetail()).isSameAs(marker);
    }

    @Test
    void queryFeatureDetailFillsOutfallRelationDisplayNames() {
        GisOutfallVo outfall = outfall(1L, "OF-001", "一号排口");
        outfall.setEnterpriseId(10L);
        outfall.setRiverId(20L);
        GisEnterpriseVo enterprise = enterprise(10L, "ENT-010", "南大企业");
        GisRiverVo river = river(20L, "RV-020", "秦淮河");
        when(outfallMapper.selectVoById(1L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(10L)).thenReturn(enterprise);
        when(riverMapper.selectVoById(20L)).thenReturn(river);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("OUTFALL", 1L));

        GisOutfallVo detailOutfall = (GisOutfallVo) detail.getDetail();
        assertThat(detailOutfall.getEnterpriseName()).isEqualTo("南大企业");
        assertThat(detailOutfall.getEnterprise()).isSameAs(enterprise);
        assertThat(detailOutfall.getRiverName()).isEqualTo("秦淮河");
        assertThat(detailOutfall.getRiver()).isSameAs(river);
    }

    @Test
    void queryFeatureDetailAggregatesOutfallRealtimeHistoryAndWarningStatus() {
        GisOutfallVo outfall = outfall(1L, "OF-001", "一号排口");
        outfall.setEnterpriseId(10L);
        outfall.setRiverId(20L);
        when(outfallMapper.selectVoById(1L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(10L)).thenReturn(enterprise(10L, "ENT-010", "南大企业"));
        when(riverMapper.selectVoById(20L)).thenReturn(river(20L, "RV-020", "秦淮河"));
        GisMonitorDataLatestVo flow = latestMonitor(101L, 1L, "FLOW", "88.6", LocalDateTime.of(2026, 7, 17, 9, 0));
        flow.setMetricName("瞬时流量");
        flow.setMetricUnit("m3/h");
        flow.setDataStatus("NORMAL");
        GisMonitorDataLatestVo cod = latestMonitor(102L, 1L, "COD", "63", LocalDateTime.of(2026, 7, 17, 9, 1));
        cod.setMetricName("COD");
        cod.setMetricUnit("mg/L");
        cod.setDataStatus("EXCEEDED");
        when(monitorDataLatestMapper.selectVoList(any())).thenReturn(List.of(flow, cod));
        when(monitorDataHistoryMapper.selectVoList(any())).thenReturn(List.of(
            historyMonitor(201L, 1L, "FLOW", "10.5", "NORMAL"),
            historyMonitor(202L, 1L, "FLOW", "20.0", "EXCEEDED"),
            historyMonitor(203L, 1L, "COD", "70", "EXCEEDED")
        ));
        when(warningRecordMapper.selectVoList(any())).thenReturn(List.of(
            warningRecord(301L, "PENDING"),
            warningRecord(302L, "CLOSED")
        ));

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("OUTFALL", 1L));
        GisOutfallVo detailOutfall = (GisOutfallVo) detail.getDetail();

        assertThat(detail.getBizType()).isEqualTo("OUTFALL");
        assertThat(detailOutfall.getEnterpriseName()).isEqualTo("南大企业");
        assertThat(detailOutfall.getLatestReadings()).extracting("metricCode")
            .containsExactly("FLOW", "COD");
        assertThat(detailOutfall.getCurrentRealtimeFlow()).isEqualTo("88.6");
        assertThat(detailOutfall.getHistoricalDischargeTotal()).isEqualTo(30.5D);
        assertThat(detailOutfall.getExceedCount()).isEqualTo(2L);
        assertThat(detailOutfall.getWarningCount()).isEqualTo(2L);
        assertThat(detailOutfall.getOpenWarningCount()).isEqualTo(1L);
        assertThat(detailOutfall.getWarningStatus()).isEqualTo("WARNING");
    }

    @Test
    void queryFeatureDetailKeepsPipelineNodeIndependent() {
        GisPipelineNodeVo node = node(1L, "NODE-001", "一号检查井");
        when(pipelineNodeMapper.selectVoById(1L)).thenReturn(node);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("PIPELINE_NODE", 1L));

        GisPipelineNodeVo detailNode = (GisPipelineNodeVo) detail.getDetail();
        assertThat(detailNode.getNodeCode()).isEqualTo("NODE-001");
        verify(pipelineMapper, never()).selectVoById(10L);
    }

    @Test
    void queryFeatureDetailReturnsPipelineNodeEndpointPipelineSummary() {
        GisPipelineNodeVo node = node(1L, "NODE-001", "一号检查井");
        GisPipelineVo inletA = pipeline(10L, "PIPE-IN-A", "接入管A", "NODE-000", "NODE-001");
        GisPipelineVo inletB = pipeline(11L, "PIPE-IN-B", "接入管B", "NODE-002", "NODE-001");
        GisPipelineVo outlet = pipeline(20L, "PIPE-OUT", "接出管", "NODE-001", "NODE-003");
        when(pipelineNodeMapper.selectVoById(1L)).thenReturn(node);
        when(pipelineMapper.selectByEndNodeCode("NODE-001")).thenReturn(List.of(inletA, inletB));
        when(pipelineMapper.selectByStartNodeCode("NODE-001")).thenReturn(List.of(outlet));

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("PIPELINE_NODE", 1L));

        GisPipelineNodeVo detailNode = (GisPipelineNodeVo) detail.getDetail();
        assertThat(detailNode.getInletCount()).isEqualTo(2);
        assertThat(detailNode.getOutletCount()).isEqualTo(1);
        assertThat(detailNode.getNodeInletPipelines())
            .isEqualTo(List.of("接入管A（PIPE-IN-A）", "接入管B（PIPE-IN-B）"));
        assertThat(detailNode.getNodeOutletPipelines())
            .isEqualTo(List.of("接出管（PIPE-OUT）"));
    }

    @Test
    void queryFeatureDetailSetsDerivedFieldsIntoDetailVo() {
        GisEnterpriseVo enterprise = enterprise(1L, "ENT-001", "南大企业");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(outfallMapper.selectByEnterpriseId(1L)).thenReturn(List.of(outfall(11L, "OUT-001", "一号排口")));
        when(emergencyPoolMapper.selectByEnterpriseId(1L)).thenReturn(List.of(
            pool(21L, "POOL-001", "一号应急池"),
            pool(22L, "POOL-002", "二号应急池")
        ));

        GisMapFeatureDetailVo enterpriseDetail = service.queryFeatureDetail(featureDetailBo("ENTERPRISE", 1L));

        GisEnterpriseVo detailEnterprise = (GisEnterpriseVo) enterpriseDetail.getDetail();
        assertThat(detailEnterprise.getOutfallCount()).isEqualTo(1L);
        assertThat(detailEnterprise.getEmergencyPoolCount()).isEqualTo(2L);

        GisOutfallVo outfall = outfall(31L, "OUT-002", "二号排口");
        when(outfallMapper.selectVoById(31L)).thenReturn(outfall);
        GisMonitorDataLatestVo flow = latestMonitor(101L, 31L, "FLOW", "88.6", LocalDateTime.of(2026, 7, 17, 9, 0));
        when(monitorDataLatestMapper.selectVoList(any())).thenReturn(List.of(flow));
        when(monitorDataHistoryMapper.selectVoList(any())).thenReturn(List.of(
            historyMonitor(201L, 31L, "FLOW", "10.5", "NORMAL"),
            historyMonitor(202L, 31L, "FLOW", "20.0", "EXCEEDED")
        ));
        when(warningRecordMapper.selectVoList(any())).thenReturn(List.of(warningRecord(301L, "PENDING")));

        GisMapFeatureDetailVo outfallDetail = service.queryFeatureDetail(featureDetailBo("OUTFALL", 31L));

        GisOutfallVo detailOutfall = (GisOutfallVo) outfallDetail.getDetail();
        assertThat(detailOutfall.getLatestReadings()).containsExactly(flow);
        assertThat(detailOutfall.getCurrentRealtimeFlow()).isEqualTo("88.6");
        assertThat(detailOutfall.getHistoricalDischargeTotal()).isEqualTo(30.5D);
        assertThat(detailOutfall.getExceedCount()).isEqualTo(1L);
        assertThat(detailOutfall.getWarningCount()).isEqualTo(1L);
        assertThat(detailOutfall.getOpenWarningCount()).isEqualTo(1L);
        assertThat(detailOutfall.getWarningStatus()).isEqualTo("WARNING");
    }

    @Test
    void queryFeatureDetailKeepsLocatedFeatureAndDetailVoFieldsTogether() {
        GisEmergencyPoolVo pool = pool(41L, "POOL-041", "综合应急池");
        pool.setEnterpriseName("南大企业");
        pool.setTotalCapacity(3000D);
        when(emergencyPoolMapper.selectVoById(41L)).thenReturn(pool);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("EMERGENCY_POOL", 41L));

        assertThat(detail.getLocated()).isTrue();
        GisEmergencyPoolVo detailPool = (GisEmergencyPoolVo) detail.getDetail();
        assertThat(detailPool.getPoolName()).isEqualTo("综合应急池");
        assertThat(detailPool.getPoolCode()).isEqualTo("POOL-041");
        assertThat(detailPool.getEnterpriseName()).isEqualTo("南大企业");
        assertThat(detailPool.getTotalCapacity()).isEqualTo(3000D);
    }

    @Test
    void queryFeatureDetailFillsPipelineEndpointDisplayNames() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(1L);
        pipeline.setPipelineCode("PIPE-001");
        pipeline.setPipelineName("雨水管网");
        pipeline.setStartNodeId("NODE-010");
        pipeline.setEndNodeId("NODE-020");
        GisPipelineNodeVo startNode = node(10L, "NODE-010", "起点检查井");
        GisPipelineNodeVo endNode = node(20L, "NODE-020", "终点检查井");
        when(pipelineMapper.selectVoById(1L)).thenReturn(pipeline);
        when(pipelineNodeMapper.selectVoByNodeCode("NODE-010")).thenReturn(startNode);
        when(pipelineNodeMapper.selectVoByNodeCode("NODE-020")).thenReturn(endNode);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("PIPELINE", 1L));

        GisPipelineVo detailPipeline = (GisPipelineVo) detail.getDetail();
        assertThat(detailPipeline.getStartNodeName()).isEqualTo("起点检查井");
        assertThat(detailPipeline.getStartNode()).isSameAs(startNode);
        assertThat(detailPipeline.getEndNodeName()).isEqualTo("终点检查井");
        assertThat(detailPipeline.getEndNode()).isSameAs(endNode);
    }

    @Test
    void queryFeatureDetailFillsMarkerEnterpriseDisplayName() {
        GisMarkerVo marker = markerVo(1L, "MK-001", "现场问题点", 118.796877D, 32.060255D);
        marker.setEnterpriseId(10L);
        GisEnterpriseVo enterprise = enterprise(10L, "ENT-010", "南大企业");
        when(markerMapper.selectVoById(1L)).thenReturn(marker);
        when(enterpriseMapper.selectVoById(10L)).thenReturn(enterprise);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(featureDetailBo("MARKER", 1L));

        GisMarkerVo detailMarker = (GisMarkerVo) detail.getDetail();
        assertThat(detailMarker.getEnterpriseName()).isEqualTo("南大企业");
        assertThat(detailMarker.getEnterprise()).isSameAs(enterprise);
    }

    @Test
    void queryFeatureDetailReturnsUnlocatedEnterpriseDetailWhenCoordinateMissing() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(2L);
        enterprise.setEnterpriseCode("ENT-002");
        enterprise.setEnterpriseName("缺坐标企业");
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(2L)).thenReturn(enterprise);
        GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", 2L);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

        assertThat(detail.getFeatureId()).isEqualTo("ENTERPRISE:2");
        assertThat(detail.getName()).isEqualTo("缺坐标企业");
        assertThat(detail.getLocated()).isFalse();
        assertThat(detail.getDetail()).isSameAs(enterprise);
    }

    @Test
    void queryFeatureDetailReturnsPipelineLineDetail() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(5L);
        pipeline.setPipelineCode("PIPE-005");
        pipeline.setPipelineName("测试管网");
        pipeline.setLineJson("{\"type\":\"LineString\",\"coordinates\":[[118.7,32.0],[118.8,32.1]]}");
        pipeline.setStatus("0");
        when(pipelineMapper.selectVoById(5L)).thenReturn(pipeline);
        GisMapFeatureDetailBo bo = featureDetailBo("PIPELINE", 5L);

        GisMapFeatureDetailVo detail = service.queryFeatureDetail(bo);

        assertThat(detail.getFeatureId()).isEqualTo("PIPELINE:5");
        assertThat(detail.getBizTypeName()).isEqualTo("管网");
        assertThat(detail.getGeometryType()).isEqualTo("LINE");
        assertThat(detail.getGeometry()).isEqualTo(pipeline.getLineJson());
        assertThat(detail.getLocated()).isTrue();
        assertThat(detail.getDetail()).isSameAs(pipeline);
    }

    @Test
    void queryFeatureDetailRejectsMissingBusinessIdentifier() {
        GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", null);

        assertThatThrownBy(() -> service.queryFeatureDetail(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("业务对象编码或ID不能为空");
    }

    @Test
    void queryFeatureDetailRejectsMissingBusinessCode() {
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
        GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", null);
        bo.setBizCode("ENT-404");

        assertThatThrownBy(() -> service.queryFeatureDetail(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("地图要素不存在或无权访问");
    }

    @Test
    void queryFeatureDetailRejectsUnsupportedBizType() {
        GisMapFeatureDetailBo bo = featureDetailBo("UNKNOWN", 1L);

        assertThatThrownBy(() -> service.queryFeatureDetail(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("不支持的地图业务类型");
    }

    @Test
    void queryFeatureDetailRejectsMissingFeature() {
        GisMapFeatureDetailBo bo = featureDetailBo("ENTERPRISE", 404L);

        assertThatThrownBy(() -> service.queryFeatureDetail(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("地图要素不存在或无权访问");
    }

    @Test
    void addFavoriteUsesFeatureNameWhenFavoriteNameBlank() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(favoriteMapper.insert(any(GisMapFavorite.class))).thenReturn(1);
        GisMapFavoriteBo bo = favoriteBo("ENTERPRISE", 1L, " ");

        Boolean result = service.addFavorite(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisMapFavorite> captor = ArgumentCaptor.forClass(GisMapFavorite.class);
        verify(favoriteMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(0L);
        assertThat(captor.getValue().getBizType()).isEqualTo("ENTERPRISE");
        assertThat(captor.getValue().getBizId()).isEqualTo(1L);
        assertThat(captor.getValue().getFavoriteName()).isEqualTo("测试企业");
        assertThat(captor.getValue().getCreateTime()).isNotNull();
        assertThat(captor.getValue().getUpdateTime()).isNotNull();
    }

    @Test
    void addFavoriteRejectsDuplicateFavorite() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(favoriteMapper.selectByUserIdAndBiz(0L, "ENTERPRISE", 1L)).thenReturn(favoriteRecord(10L, "ENTERPRISE", 1L, "测试企业"));

        assertThatThrownBy(() -> service.addFavorite(favoriteBo("ENTERPRISE", 1L, "测试企业")))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("地图要素已收藏");
        verify(favoriteMapper, never()).insert(any(GisMapFavorite.class));
    }

    @Test
    void queryFavoritesEnrichesLocatedFeatureSummary() {
        GisMapFavoriteVo favorite = favoriteRecord(10L, "ENTERPRISE", 1L, "收藏企业");
        when(favoriteMapper.selectByUserId(0L)).thenReturn(List.of(favorite));
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("测试企业");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);

        List<GisMapFavoriteVo> favorites = service.queryFavorites();

        assertThat(favorites).hasSize(1);
        GisMapFavoriteVo result = favorites.getFirst();
        assertThat(result.getFavoriteId()).isEqualTo(10L);
        assertThat(result.getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(result.getBizTypeName()).isEqualTo("企业");
        assertThat(result.getLayerCode()).isEqualTo("enterprise");
        assertThat(result.getName()).isEqualTo("测试企业");
        assertThat(result.getCode()).isEqualTo("ENT-001");
        assertThat(result.getLongitude()).isEqualTo(118.796877D);
        assertThat(result.getLatitude()).isEqualTo(32.060255D);
        assertThat(result.getLocated()).isTrue();
        assertThat(itemDetail(result, GisEnterpriseVo.class).getEnterpriseName()).isEqualTo("测试企业");
    }

    @Test
    void queryFavoritesKeepsMissingFeatureAsUnlocated() {
        GisMapFavoriteVo favorite = favoriteRecord(11L, "ENTERPRISE", 404L, "历史企业");
        when(favoriteMapper.selectByUserId(0L)).thenReturn(List.of(favorite));

        List<GisMapFavoriteVo> favorites = service.queryFavorites();

        assertThat(favorites).hasSize(1);
        GisMapFavoriteVo result = favorites.getFirst();
        assertThat(result.getFavoriteId()).isEqualTo(11L);
        assertThat(result.getFeatureId()).isEqualTo("ENTERPRISE:404");
        assertThat(result.getBizTypeName()).isEqualTo("企业");
        assertThat(result.getName()).isEqualTo("历史企业");
        assertThat(result.getLocated()).isFalse();
    }

    @Test
    void deleteFavoritesScopesByCurrentUser() {
        when(favoriteMapper.deleteByUserIdAndIds(0L, List.of(10L, 11L))).thenReturn(2);

        Boolean result = service.deleteFavorites(new Long[]{10L, 11L});

        assertThat(result).isTrue();
        verify(favoriteMapper).deleteByUserIdAndIds(0L, List.of(10L, 11L));
    }

    @Test
    void queryRelationsReturnsEnterpriseOutfallsPoolsAndDevices() {
        GisEnterpriseVo enterprise = enterprise(1L, "ENT-001", "测试企业");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        GisOutfallVo outfall = outfall(11L, "OF-011", "企业排口");
        outfall.setOutfallType("RAIN");
        outfall.setDischargeDestination("秦淮河");
        outfall.setDesignDischarge(120.5D);
        GisOutfallVo secondOutfall = outfall(13L, "OF-013", "企业二号排口");
        secondOutfall.setOutfallType("SEWAGE");
        secondOutfall.setDischargeDestination("市政管网");
        secondOutfall.setDesignDischarge(66.0D);
        when(outfallMapper.selectByEnterpriseId(1L)).thenReturn(List.of(outfall, secondOutfall));
        GisEmergencyPoolVo pool = pool(12L, "POOL-012", "企业应急池");
        pool.setAddress("厂区东侧");
        pool.setTotalCapacity(500D);
        pool.setAvailableCapacity(320D);
        pool.setAvailableStatus("AVAILABLE");
        when(emergencyPoolMapper.selectByEnterpriseId(1L)).thenReturn(List.of(pool));
        GisDeviceBindVo bind = bind(101L, 20L, "ENTERPRISE", 1L);
        when(deviceBindMapper.selectEnabledByTarget("ENTERPRISE", 1L)).thenReturn(List.of(bind));
        when(monitorDeviceMapper.selectVoById(20L)).thenReturn(device(20L, "DEV-020", "企业设备"));
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of(
            bind(102L, 30L, "OUTFALL", 11L),
            bind(103L, 31L, "OUTFALL", 13L)
        ));
        GisMonitorDeviceVo outfallDevice = device(30L, "DEV-030", "排口设备");
        outfallDevice.setHealthStatus("ONLINE");
        GisMonitorDeviceVo secondOutfallDevice = device(31L, "DEV-031", "二号排口设备");
        secondOutfallDevice.setHealthStatus("OFFLINE");
        when(monitorDeviceMapper.selectVoByIds(List.of(30L, 31L))).thenReturn(List.of(outfallDevice, secondOutfallDevice));
        when(monitorDataLatestMapper.selectVoList(any())).thenReturn(List.of(
            latestMonitor(1003L, 11L, "COD", "7.1", LocalDateTime.of(2026, 7, 16, 10, 5)),
            latestMonitor(1002L, 11L, "FLOW", "88.6", LocalDateTime.of(2026, 7, 16, 10, 0)),
            latestMonitor(1001L, 13L, "FLOW", "45.2", LocalDateTime.of(2026, 7, 16, 9, 55))
        ));

        GisMapRelationResultVo result = service.queryRelations(relationBo("ENTERPRISE", 1L));

        assertThat(result.getSource().getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(result.getSource().getName()).isEqualTo("测试企业");
        GisMapRelationGroupVo outfalls = relationGroup(result, "OUTFALL");
        assertThat(outfalls.getRelationName()).isEqualTo("排口");
        assertThat(outfalls.getTotal()).isEqualTo(2L);
        assertThat(outfalls.getItems().getFirst().getFeatureId()).isEqualTo("OUTFALL:11");
        GisOutfallVo firstOutfallDetail = itemDetail(outfalls.getItems().getFirst(), GisOutfallVo.class);
        assertThat(firstOutfallDetail.getOutfallCode()).isEqualTo("OF-011");
        assertThat(firstOutfallDetail.getOutfallType()).isEqualTo("RAIN");
        assertThat(firstOutfallDetail.getDischargeDestination()).isEqualTo("秦淮河");
        assertThat(firstOutfallDetail.getDesignDischarge()).isEqualTo(120.5D);
        assertThat(firstOutfallDetail.getCurrentRealtimeFlow()).isEqualTo("88.6");
        assertThat(firstOutfallDetail.getOnlineStatus()).isEqualTo("ONLINE");
        GisOutfallVo secondOutfallDetail = itemDetail(outfalls.getItems().get(1), GisOutfallVo.class);
        assertThat(secondOutfallDetail.getOutfallCode()).isEqualTo("OF-013");
        assertThat(secondOutfallDetail.getCurrentRealtimeFlow()).isEqualTo("45.2");
        assertThat(secondOutfallDetail.getOnlineStatus()).isEqualTo("OFFLINE");
        GisMapRelationGroupVo pools = relationGroup(result, "EMERGENCY_POOL");
        assertThat(pools.getItems().getFirst().getName()).isEqualTo("企业应急池");
        GisEmergencyPoolVo poolDetail = itemDetail(pools.getItems().getFirst(), GisEmergencyPoolVo.class);
        assertThat(poolDetail.getPoolCode()).isEqualTo("POOL-012");
        assertThat(poolDetail.getAddress()).isEqualTo("厂区东侧");
        assertThat(poolDetail.getTotalCapacity()).isEqualTo(500D);
        assertThat(poolDetail.getAvailableCapacity()).isEqualTo(320D);
        assertThat(poolDetail.getAvailableStatus()).isEqualTo("AVAILABLE");
        GisMapRelationGroupVo devices = relationGroup(result, "MONITOR_DEVICE");
        assertThat(devices.getItems().getFirst().getFeatureId()).isEqualTo("MONITOR_DEVICE:20");
        verify(monitorDataLatestMapper, times(1)).selectVoList(any());
        verify(deviceBindMapper, times(1)).selectVoList(any());
        verify(monitorDeviceMapper, times(1)).selectVoByIds(List.of(30L, 31L));
        verify(deviceBindMapper, never()).selectEnabledByTarget("OUTFALL", 11L);
        verify(deviceBindMapper, never()).selectEnabledByTarget("OUTFALL", 13L);
    }

    @Test
    void queryRelationsReturnsOutfallEnterpriseRiverPoolsAndDevices() {
        GisOutfallVo outfall = outfall(11L, "OF-011", "测试排口");
        outfall.setEnterpriseId(1L);
        outfall.setRiverId(2L);
        when(outfallMapper.selectVoById(11L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise(1L, "ENT-001", "所属企业"));
        when(riverMapper.selectVoById(2L)).thenReturn(river(2L, "RV-002", "接入河道"));
        when(emergencyPoolMapper.selectByEnterpriseId(1L)).thenReturn(List.of(pool(12L, "POOL-012", "同企业应急池")));
        when(deviceBindMapper.selectEnabledByTarget("OUTFALL", 11L)).thenReturn(List.of(bind(102L, 20L, "OUTFALL", 11L)));
        when(monitorDeviceMapper.selectVoById(20L)).thenReturn(device(20L, "DEV-020", "排口设备"));

        GisMapRelationResultVo result = service.queryRelations(relationBo("OUTFALL", 11L));

        assertThat(result.getSource().getFeatureId()).isEqualTo("OUTFALL:11");
        assertThat(relationGroup(result, "ENTERPRISE").getItems().getFirst().getName()).isEqualTo("所属企业");
        assertThat(relationGroup(result, "RIVER").getItems().getFirst().getName()).isEqualTo("接入河道");
        assertThat(relationGroup(result, "EMERGENCY_POOL").getItems().getFirst().getName()).isEqualTo("同企业应急池");
        assertThat(relationGroup(result, "MONITOR_DEVICE").getItems().getFirst().getName()).isEqualTo("排口设备");
    }

    @Test
    void queryRelationsReturnsPipelineNodes() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(5L);
        pipeline.setPipelineCode("PIPE-005");
        pipeline.setPipelineName("测试管网");
        pipeline.setStartNodeId("NODE-051");
        pipeline.setLineJson("{\"type\":\"LineString\",\"coordinates\":[[118.7,32.0],[118.8,32.1]]}");
        pipeline.setStatus("0");
        GisPipelineNodeVo endpoint = node(51L, "NODE-051", "检查井");
        endpoint.setNodeType("INSPECTION_WELL");
        endpoint.setLongitude(null);
        endpoint.setLatitude(null);
        when(pipelineMapper.selectVoById(5L)).thenReturn(pipeline);
        when(pipelineNodeMapper.selectVoMapByNodeCodes(List.of("NODE-051")))
            .thenReturn(Map.of("NODE-051", endpoint));

        GisMapRelationResultVo result = service.queryRelations(relationBo("PIPELINE", 5L));

        assertThat(result.getSource().getFeatureId()).isEqualTo("PIPELINE:5");
        GisMapRelationGroupVo nodes = relationGroup(result, "PIPELINE_NODE");
        assertThat(nodes.getTotal()).isEqualTo(1L);
        assertThat(nodes.getItems().getFirst().getFeatureId()).isEqualTo("PIPELINE_NODE:51");
        assertThat(nodes.getItems().getFirst().getLocated()).isFalse();
        GisPipelineNodeVo nodeDetail = itemDetail(nodes.getItems().getFirst(), GisPipelineNodeVo.class);
        assertThat(nodeDetail.getPipelineNodeName()).isEqualTo("检查井");
        assertThat(nodeDetail.getNodeCode()).isEqualTo("NODE-051");
        assertThat(nodeDetail.getNodeType()).isEqualTo("INSPECTION_WELL");
    }

    @Test
    void queryRelationsReturnsMonitorDeviceBoundTargetsAndSkipsMeasurePoint() {
        when(monitorDeviceMapper.selectVoById(20L)).thenReturn(device(20L, "DEV-020", "测试设备"));
        when(deviceBindMapper.selectEnabledByDeviceId(20L)).thenReturn(List.of(
            bind(103L, 20L, "ENTERPRISE", 1L),
            bind(104L, 20L, "MEASURE_POINT", 999L)
        ));
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise(1L, "ENT-001", "绑定企业"));

        GisMapRelationResultVo result = service.queryRelations(relationBo("MONITOR_DEVICE", 20L));

        assertThat(result.getSource().getFeatureId()).isEqualTo("MONITOR_DEVICE:20");
        assertThat(result.getGroups()).hasSize(1);
        GisMapRelationGroupVo enterprises = relationGroup(result, "ENTERPRISE");
        assertThat(enterprises.getTotal()).isEqualTo(1L);
        assertThat(enterprises.getItems().getFirst().getFeatureId()).isEqualTo("ENTERPRISE:1");
    }

    @Test
    void queryNearbyReturnsEnterpriseNearbyPointFeaturesAndExcludesSource() {
        GisEnterpriseVo enterprise = enterprise(1L, "ENT-001", "中心企业");
        GisOutfallVo outfall = outfall(11L, "OF-011", "附近排口");
        outfall.setLongitude(118.7969D);
        outfall.setLatitude(32.0603D);
        GisEmergencyPoolVo pool = pool(12L, "POOL-012", "附近应急池");
        pool.setLongitude(118.797D);
        pool.setLatitude(32.0604D);
        GisMonitorDeviceVo device = device(20L, "DEV-020", "附近设备");
        device.setLongitude(118.7971D);
        device.setLatitude(32.0605D);
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(outfall));
        when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of(pool));
        when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(device));

        GisMapNearbyResultVo result = service.queryNearby(nearbyBo("ENTERPRISE", 1L));

        assertThat(result.getSource().getFeatureId()).isEqualTo("ENTERPRISE:1");
        assertThat(result.getCenterLongitude()).isEqualTo(enterprise.getLongitude());
        assertThat(result.getCenterLatitude()).isEqualTo(enterprise.getLatitude());
        assertThat(result.getRadiusMeters()).isEqualTo(500);
        assertThat(result.getTotal()).isEqualTo(3L);
        assertThat(nearbyItems(result)).extracting(GisMapNearbyItemVo::getFeatureId)
            .containsExactly("OUTFALL:11", "EMERGENCY_POOL:12", "MONITOR_DEVICE:20");
    }

    @Test
    void queryNearbyUsesExplicitCoordinateSortsByDistanceAndFiltersBizTypes() {
        GisOutfallVo nearOutfall = outfall(11L, "OF-011", "近排口");
        nearOutfall.setLongitude(118.7969D);
        nearOutfall.setLatitude(32.0603D);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(
            nearOutfall,
            farOutfall(12L, "OF-012", "远排口")
        ));
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(device(20L, "DEV-020", "中间设备")));
        GisMapNearbyBo bo = new GisMapNearbyBo();
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setRadiusMeters(3000);
        bo.setBizTypes(List.of("OUTFALL", "MONITOR_DEVICE", "UNKNOWN"));
        bo.setLimit(2);

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getSource()).isNull();
        assertThat(result.getTotal()).isEqualTo(2L);
        assertThat(nearbyItems(result)).extracting(GisMapNearbyItemVo::getFeatureId)
            .containsExactly("OUTFALL:11", "MONITOR_DEVICE:20");
        assertThat(nearbyItems(result).getFirst().getDistanceMeters()).isLessThan(nearbyItems(result).get(1).getDistanceMeters());
        verify(enterpriseMapper, never()).selectVoList(any());
        verify(emergencyPoolMapper, never()).selectVoList(any());
    }

    @Test
    void queryNearbyUsesExplicitCenterWhenSourceHasNoPointCoordinate() {
        GisRiverVo river = river(101L, "RIV-101", "中心河道");
        GisOutfallVo outfall = outfall(11L, "OF-011", "附近排口");
        outfall.setLongitude(118.7969D);
        outfall.setLatitude(32.0603D);
        when(riverMapper.selectVoById(101L)).thenReturn(river);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(outfall));
        GisMapNearbyBo bo = nearbyBo("RIVER", 101L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setBizTypes(List.of("OUTFALL"));

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getSource().getFeatureId()).isEqualTo("RIVER:101");
        assertThat(result.getCenterLongitude()).isEqualTo(118.796877D);
        assertThat(result.getCenterLatitude()).isEqualTo(32.060255D);
        assertThat(nearbyItems(result)).extracting(GisMapNearbyItemVo::getFeatureId)
            .containsExactly("OUTFALL:11");
    }

    @Test
    void queryNearbyUsesPipelineEndpointCoordinates() {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(5L);
        pipeline.setPipelineCode("PIPE-005");
        pipeline.setPipelineName("测试管网");
        pipeline.setStartNodeId("NODE-START");
        pipeline.setEndNodeId("NODE-END");
        pipeline.setStatus("0");
        GisPipelineNodeVo startNode = node(10L, "NODE-START", "起点节点");
        startNode.setLongitude(118.796877D);
        startNode.setLatitude(32.060255D);
        GisPipelineNodeVo endNode = node(20L, "NODE-END", "终点节点");
        endNode.setLongitude(118.806877D);
        endNode.setLatitude(32.070255D);
        GisOutfallVo nearStartOutfall = outfall(11L, "OF-011", "起点附近排口");
        nearStartOutfall.setLongitude(118.7969D);
        nearStartOutfall.setLatitude(32.0603D);
        GisMonitorDeviceVo nearEndDevice = device(21L, "DEV-021", "终点附近设备");
        nearEndDevice.setLongitude(118.8069D);
        nearEndDevice.setLatitude(32.0703D);
        when(pipelineMapper.selectVoById(5L)).thenReturn(pipeline);
        when(pipelineNodeMapper.selectVoByNodeCode("NODE-START")).thenReturn(startNode);
        when(pipelineNodeMapper.selectVoByNodeCode("NODE-END")).thenReturn(endNode);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(nearStartOutfall));
        when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(nearEndDevice));
        GisMapNearbyBo bo = nearbyBo("PIPELINE", 5L);
        bo.setRadiusMeters(100);
        bo.setBizTypes(List.of("OUTFALL", "MONITOR_DEVICE"));

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getSource().getFeatureId()).isEqualTo("PIPELINE:5");
        assertThat(result.getCenterLongitude()).isEqualTo(startNode.getLongitude());
        assertThat(result.getCenterLatitude()).isEqualTo(startNode.getLatitude());
        assertThat(nearbyItems(result)).extracting(GisMapNearbyItemVo::getFeatureId)
            .containsExactlyInAnyOrder("OUTFALL:11", "MONITOR_DEVICE:21");
        assertThat(nearbyItems(result)).extracting(GisMapNearbyItemVo::getDistanceMeters)
            .allMatch(distance -> distance < 10D);
    }

    @Test
    void queryNearbyReturnsPipelinesByEndpointDistanceWhenRequested() {
        GisPipelineNodeVo farStart = node(101L, "PN-101", "远起点");
        farStart.setLongitude(118.900000D);
        farStart.setLatitude(32.100000D);
        GisPipelineNodeVo nearEnd = node(102L, "PN-102", "近终点");
        nearEnd.setLongitude(118.796877D);
        nearEnd.setLatitude(32.060255D);
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(10L);
        pipeline.setPipelineCode("PL-010");
        pipeline.setPipelineName("周边管网");
        pipeline.setStartNodeId("PN-101");
        pipeline.setEndNodeId("PN-102");
        pipeline.setStatus("0");
        when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
        when(pipelineNodeMapper.selectVoByNodeCode("PN-101")).thenReturn(farStart);
        when(pipelineNodeMapper.selectVoByNodeCode("PN-102")).thenReturn(nearEnd);

        GisMapNearbyBo bo = new GisMapNearbyBo();
        bo.setLongitude(118.796900D);
        bo.setLatitude(32.060260D);
        bo.setRadiusMeters(100);
        bo.setBizTypes(List.of("PIPELINE"));

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getGroups()).hasSize(1);
        assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("PIPELINE");
        assertThat(result.getGroups().getFirst().getItems())
            .extracting(GisMapNearbyItemVo::getCode)
            .containsExactly("PL-010");
        assertThat(result.getGroups().getFirst().getItems().getFirst().getDistanceMeters()).isLessThan(10D);
    }

    @Test
    void queryNearbyFiltersDisabledCandidatesByDefault() {
        GisOutfallVo disabled = outfall(11L, "OF-011", "禁用排口");
        disabled.setStatus("1");
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(disabled));
        GisMapNearbyBo bo = new GisMapNearbyBo();
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setBizTypes(List.of("OUTFALL"));

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getTotal()).isZero();
        assertThat(result.getGroups()).isEmpty();
    }

    @Test
    void queryNearbyIncludesDisabledCandidatesWhenRequested() {
        GisOutfallVo disabled = outfall(11L, "OF-011", "禁用排口");
        disabled.setStatus("1");
        disabled.setLongitude(118.7969D);
        disabled.setLatitude(32.0603D);
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(disabled));
        GisMapNearbyBo bo = new GisMapNearbyBo();
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setBizTypes(List.of("OUTFALL"));
        bo.setIncludeDisabled(true);

        GisMapNearbyResultVo result = service.queryNearby(bo);

        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(nearbyItems(result).getFirst().getStatus()).isEqualTo("1");
    }

    @Test
    void queryNearbyRejectsMissingCenter() {
        assertThatThrownBy(() -> service.queryNearby(new GisMapNearbyBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("周边查询中心点不能为空");
    }

    @Test
    void queryNearbyRejectsUnlocatedSource() {
        GisEnterpriseVo enterprise = enterprise(1L, "ENT-001", "缺坐标企业");
        enterprise.setLongitude(null);
        enterprise.setLatitude(null);
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);

        assertThatThrownBy(() -> service.queryNearby(nearbyBo("ENTERPRISE", 1L)))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("周边查询中心点不能为空");
    }

    @Test
    void queryNearbyRejectsUnsupportedSourceBizType() {
        assertThatThrownBy(() -> service.queryNearby(nearbyBo("UNKNOWN", 1L)))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("不支持的地图业务类型");
    }

    private GisMapFeatureDetailBo featureDetailBo(String bizType, Long bizId) {
        GisMapFeatureDetailBo bo = new GisMapFeatureDetailBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        return bo;
    }

    private GisMapFavoriteBo favoriteBo(String bizType, Long bizId, String favoriteName) {
        GisMapFavoriteBo bo = new GisMapFavoriteBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        bo.setFavoriteName(favoriteName);
        return bo;
    }

    private GisMapFavoriteVo favoriteRecord(Long favoriteId, String bizType, Long bizId, String favoriteName) {
        GisMapFavoriteVo favorite = new GisMapFavoriteVo();
        favorite.setFavoriteId(favoriteId);
        favorite.setUserId(0L);
        favorite.setBizType(bizType);
        favorite.setBizId(bizId);
        favorite.setFavoriteName(favoriteName);
        return favorite;
    }

    private GisMapRelationBo relationBo(String bizType, Long bizId) {
        GisMapRelationBo bo = new GisMapRelationBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        return bo;
    }

    private GisMapNearbyBo nearbyBo(String bizType, Long bizId) {
        GisMapNearbyBo bo = new GisMapNearbyBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        return bo;
    }

    private GisMapLayerDataBo viewportBo(String layerCode) {
        GisMapLayerDataBo bo = new GisMapLayerDataBo();
        bo.setLayerCodes(List.of(layerCode));
        bo.setMinLongitude(118D);
        bo.setMinLatitude(32D);
        bo.setMaxLongitude(119D);
        bo.setMaxLatitude(33D);
        return bo;
    }

    private List<GisMapNearbyItemVo> nearbyItems(GisMapNearbyResultVo result) {
        return result.getGroups().stream()
            .map(GisMapNearbyGroupVo::getItems)
            .flatMap(List::stream)
            .toList();
    }

    private GisMapRelationGroupVo relationGroup(GisMapRelationResultVo result, String relationType) {
        return result.getGroups().stream()
            .filter(group -> relationType.equals(group.getRelationType()))
            .findFirst()
            .orElseThrow();
    }

    private <T> T itemDetail(GisMapSearchItemVo item, Class<T> detailType) {
        assertThat(item.getDetail()).isInstanceOf(detailType);
        return detailType.cast(item.getDetail());
    }

    private GisEnterpriseVo enterprise(Long enterpriseId, String code, String name) {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(enterpriseId);
        enterprise.setEnterpriseCode(code);
        enterprise.setEnterpriseName(name);
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        return enterprise;
    }

    private GisOutfallVo outfall(Long outfallId, String code, String name) {
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(outfallId);
        outfall.setOutfallCode(code);
        outfall.setOutfallName(name);
        outfall.setLongitude(118.79D);
        outfall.setLatitude(32.06D);
        outfall.setStatus("0");
        return outfall;
    }

    private GisOutfallVo farOutfall(Long outfallId, String code, String name) {
        GisOutfallVo outfall = outfall(outfallId, code, name);
        outfall.setLongitude(118.83D);
        outfall.setLatitude(32.1D);
        return outfall;
    }

    private GisEmergencyPoolVo pool(Long poolId, String code, String name) {
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
        pool.setPoolId(poolId);
        pool.setPoolCode(code);
        pool.setPoolName(name);
        pool.setLongitude(118.8D);
        pool.setLatitude(32.07D);
        pool.setStatus("0");
        return pool;
    }

    private GisRiverVo river(Long riverId, String code, String name) {
        GisRiverVo river = new GisRiverVo();
        river.setRiverId(riverId);
        river.setRiverCode(code);
        river.setRiverName(name);
        river.setCenterlineJson("{\"type\":\"LineString\",\"coordinates\":[[118.7,32.0],[118.8,32.1]]}");
        river.setStatus("0");
        return river;
    }

    private GisPipelineNodeVo node(Long nodeId, String code, String name) {
        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setNodeId(nodeId);
        node.setNodeCode(code);
        node.setPipelineNodeName(name);
        node.setLongitude(118.81D);
        node.setLatitude(32.08D);
        node.setStatus("0");
        return node;
    }

    private GisPipelineVo pipeline(Long pipelineId, String code, String name, String startNodeId, String endNodeId) {
        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineId(pipelineId);
        pipeline.setPipelineCode(code);
        pipeline.setPipelineName(name);
        pipeline.setStartNodeId(startNodeId);
        pipeline.setEndNodeId(endNodeId);
        pipeline.setStatus("0");
        return pipeline;
    }

    private GisMonitorDeviceVo device(Long deviceId, String code, String name) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode(code);
        device.setDeviceName(name);
        device.setLongitude(118.7975D);
        device.setLatitude(32.061D);
        device.setStatus("0");
        return device;
    }

    private GisMonitorDataLatestVo latestMonitor(Long latestId, Long targetId, String metricCode, String metricValue, LocalDateTime collectTime) {
        GisMonitorDataLatestVo latest = new GisMonitorDataLatestVo();
        latest.setLatestId(latestId);
        latest.setTargetType("OUTFALL");
        latest.setTargetId(targetId);
        latest.setMetricCode(metricCode);
        latest.setMetricValue(metricValue);
        latest.setCollectTime(collectTime);
        return latest;
    }

    private GisMonitorDataHistoryVo historyMonitor(Long historyId, Long targetId, String metricCode,
                                                   String metricValue, String dataStatus) {
        GisMonitorDataHistoryVo history = new GisMonitorDataHistoryVo();
        history.setHistoryId(historyId);
        history.setTargetType("OUTFALL");
        history.setTargetId(targetId);
        history.setMetricCode(metricCode);
        history.setMetricValue(metricValue);
        history.setDataStatus(dataStatus);
        return history;
    }

    private GisWarningRecordVo warningRecord(Long warningId, String warningStatus) {
        GisWarningRecordVo record = new GisWarningRecordVo();
        record.setWarningId(warningId);
        record.setTargetType("OUTFALL");
        record.setTargetId(1L);
        record.setWarningStatus(warningStatus);
        return record;
    }

    private GisMarkerVo markerVo(Long markerId, String markerCode, String markerName, Double longitude, Double latitude) {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerId(markerId);
        marker.setMarkerCode(markerCode);
        marker.setMarkerName(markerName);
        marker.setMarkerType("PROBLEM");
        marker.setProcessStatus("PENDING");
        marker.setVisibilityScope("PARK");
        marker.setDeptId(1761000000000000101L);
        marker.setDeptName("江北园区");
        marker.setDescription("排口附近有异味");
        marker.setCreateUserId(0L);
        marker.setLongitude(longitude);
        marker.setLatitude(latitude);
        marker.setStatus("0");
        return marker;
    }

    private GisDeviceBindVo bind(Long bindId, Long deviceId, String targetType, Long targetId) {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setBindId(bindId);
        bind.setDeviceId(deviceId);
        bind.setTargetType(targetType);
        bind.setTargetId(targetId);
        bind.setBindStatus("0");
        return bind;
    }

    private GisMapLayerConfigVo layer(String layerCode, String defaultVisible) {
        GisMapLayerConfigVo layer = new GisMapLayerConfigVo();
        layer.setLayerId(1L);
        layer.setLayerCode(layerCode);
        layer.setLayerName("测试图层");
        layer.setLayerType("POINT");
        layer.setBizType(switch (layerCode) {
            case "marker" -> "MARKER";
            case "outfall" -> "OUTFALL";
            default -> "ENTERPRISE";
        });
        layer.setDefaultVisible(defaultVisible);
        layer.setColor("#2f80ed");
        layer.setSortOrder(1);
        layer.setStatus("0");
        return layer;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMapLayerConfigMapper layerConfigMapper() {
            return mock(GisMapLayerConfigMapper.class);
        }

        @Bean
        GisUserLayerPreferenceMapper preferenceMapper() {
            return mock(GisUserLayerPreferenceMapper.class);
        }

        @Bean
        GisMapFavoriteMapper favoriteMapper() {
            return mock(GisMapFavoriteMapper.class);
        }

        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        @Bean
        GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        @Bean
        GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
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
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        GisMonitorDataLatestMapper monitorDataLatestMapper() {
            return mock(GisMonitorDataLatestMapper.class);
        }

        @Bean
        GisMonitorDataHistoryMapper monitorDataHistoryMapper() {
            return mock(GisMonitorDataHistoryMapper.class);
        }

        @Bean
        GisWarningRecordMapper warningRecordMapper() {
            return mock(GisWarningRecordMapper.class);
        }

        @Bean
        GisMarkerMapper markerMapper() {
            return mock(GisMarkerMapper.class);
        }

        @Bean
        GisMapServiceImpl gisMapService(
            GisMapLayerConfigMapper layerConfigMapper,
            GisUserLayerPreferenceMapper preferenceMapper,
            GisMapFavoriteMapper favoriteMapper,
            GisDeviceBindMapper deviceBindMapper,
            GisEnterpriseMapper enterpriseMapper,
            GisOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisRiverMapper riverMapper,
            GisHydraulicFacilityMapper hydraulicFacilityMapper,
            GisPipelineMapper pipelineMapper,
            GisPipelineNodeMapper pipelineNodeMapper,
            GisMonitorDeviceMapper monitorDeviceMapper,
            GisMonitorDataLatestMapper monitorDataLatestMapper,
            GisMonitorDataHistoryMapper monitorDataHistoryMapper,
            GisWarningRecordMapper warningRecordMapper,
            GisMarkerMapper markerMapper,
            GisMapFeatureCodeResolver featureCodeResolver
        ) {
            return new GisMapServiceImpl(
                layerConfigMapper,
                preferenceMapper,
                favoriteMapper,
                deviceBindMapper,
                enterpriseMapper,
                outfallMapper,
                emergencyPoolMapper,
                riverMapper,
                hydraulicFacilityMapper,
                pipelineMapper,
                pipelineNodeMapper,
                monitorDeviceMapper,
                monitorDataLatestMapper,
                monitorDataHistoryMapper,
                warningRecordMapper,
                markerMapper,
                featureCodeResolver
            );
        }

        @Bean
        GisMapFeatureCodeResolver gisMapFeatureCodeResolver(
            GisEnterpriseMapper enterpriseMapper,
            GisOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisRiverMapper riverMapper,
            GisHydraulicFacilityMapper hydraulicFacilityMapper,
            GisPipelineMapper pipelineMapper,
            GisPipelineNodeMapper pipelineNodeMapper,
            GisMonitorDeviceMapper monitorDeviceMapper,
            GisMarkerMapper markerMapper
        ) {
            return new GisMapFeatureCodeResolver(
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
    }
}

package org.dromara.gis.service.impl;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.client.GeoServerRestClient;
import org.dromara.gis.config.GeoServerProperties;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisLayerMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisUserLayerPreferenceMapper;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisLayerCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS图层服务偏好测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisLayerServiceImplTest {

    private GisLayerMapper layerMapper;
    private GisUserLayerPreferenceMapper preferenceMapper;
    private GisLayerCacheService layerCacheService;
    private GisLayerServiceImpl service;

    @BeforeEach
    void setUp() {
        layerMapper = mock(GisLayerMapper.class);
        preferenceMapper = mock(GisUserLayerPreferenceMapper.class);
        layerCacheService = mock(GisLayerCacheService.class);
        service = new GisLayerServiceImpl(
            layerMapper,
            layerCacheService,
            mock(GeoServerRestClient.class),
            mock(GeoServerProperties.class),
            mock(GisPipelineMapper.class),
            mock(GisPipelineNodeMapper.class),
            mock(GisEnterpriseMapper.class),
            mock(GisOutfallMapper.class),
            mock(GisEmergencyPoolMapper.class),
            mock(GisHydraulicFacilityMapper.class),
            mock(GisMarkerMapper.class),
            preferenceMapper
        );
        reset(layerMapper, layerCacheService, preferenceMapper);
    }

    @Test
    void queryPublishedLayersMergesCurrentUserPreferenceState() {
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");
        GisUserLayerPreferenceVo preference = new GisUserLayerPreferenceVo();
        preference.setLayerCode("pipe_main");
        preference.setVisible("0");

        when(layerCacheService.selectPublishedBaseLayers()).thenReturn(GisCacheListValue.of(List.of(layer)));
        when(preferenceMapper.selectByUserId(1001L)).thenReturn(List.of(preference));

        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1001L);

            List<GisLayerVo> result = service.queryPublishedLayers();

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getPreferenceVisible()).isEqualTo("0");
            assertThat(layer.getPreferenceVisible()).isNull();
        }
    }

    @Test
    void saveLayerPreferenceUpsertsByCurrentUserAndLayerCode() {
        GisMapLayerPreferenceBo bo = new GisMapLayerPreferenceBo();
        bo.setLayerCode("pipe_main");
        bo.setVisible("0");
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");

        when(layerMapper.selectByLayerCode("pipe_main")).thenReturn(layer);
        when(preferenceMapper.selectByUserIdAndLayerCode(1001L, "pipe_main")).thenReturn(null);
        when(preferenceMapper.insert(any(GisUserLayerPreference.class))).thenReturn(1);

        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1001L);

            assertThat(service.saveLayerPreference(bo)).isTrue();
        }

        verify(preferenceMapper).insert(any(GisUserLayerPreference.class));
    }

    @Test
    void deleteLayerAlsoDeletesPreferences() {
        GisLayerVo layer = layer(10L, "pipe_main", "主干管网");

        when(layerMapper.selectVoByIds(List.of(10L))).thenReturn(List.of(layer));
        when(layerMapper.deleteByIds(List.of(10L))).thenReturn(1);

        assertThat(service.deleteWithValidByIds(List.of(10L), true)).isTrue();

        verify(preferenceMapper).deleteByLayerCodes(List.of("pipe_main"));
    }

    private static GisLayerVo layer(Long id, String layerCode, String layerName) {
        GisLayerVo layer = new GisLayerVo();
        layer.setId(id);
        layer.setLayerCode(layerCode);
        layer.setLayerName(layerName);
        layer.setVisible(true);
        layer.setPublished(true);
        return layer;
    }
}

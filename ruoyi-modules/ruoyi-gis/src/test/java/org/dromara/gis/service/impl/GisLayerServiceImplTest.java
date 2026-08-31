package org.dromara.gis.service.impl;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.client.GeoServerRestClient;
import org.dromara.gis.config.GeoServerProperties;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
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
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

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
@SpringJUnitConfig(GisLayerServiceImplTest.TestConfig.class)
class GisLayerServiceImplTest {

    @jakarta.annotation.Resource
    private GisLayerMapper layerMapper;

    @jakarta.annotation.Resource
    private GisUserLayerPreferenceMapper preferenceMapper;

    @jakarta.annotation.Resource
    private GisLayerServiceImpl service;

    @jakarta.annotation.Resource
    private GisLayerCacheService layerCacheService;

    @BeforeEach
    void setUp() {
        reset(layerMapper, preferenceMapper, layerCacheService);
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

    @Test
    void saveValidationAllowsDuplicateLayerCode() {
        // 图层编码允许重复，保存校验不做唯一性判断
        org.dromara.gis.domain.bo.GisLayerBo bo = new org.dromara.gis.domain.bo.GisLayerBo();
        bo.setLayerCode("pipe_main");
        bo.setLayerName("重复编码图层");
        bo.setWorkspace("nandaGIS");

        // 走 updateByBo 校验链路，即使存在同编码记录也不抛“图层编码已存在”
        when(layerMapper.updateById(any(org.dromara.gis.domain.GisLayer.class))).thenReturn(1);
        when(layerMapper.exists(any())).thenReturn(true);

        assertThat(service.updateByBo(bo)).isTrue();
        verify(layerMapper, org.mockito.Mockito.never()).exists(any());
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

    @Test
    void filterPointsByWellTypeUsesNodeTypeFirstAndFallsBackToAnnex() {
        // 类型显式填写（编码/中文）优先判断
        PipelineNodeExcelBo grateByCode = point("雨水篦01", null, "RAIN_GRATE");
        PipelineNodeExcelBo grateByLabel = point("雨水篦02", null, "雨水篦");
        PipelineNodeExcelBo wellByCode = point("雨水井01", null, "RAIN_WELL");
        PipelineNodeExcelBo wellByLabel = point("雨水井02", null, "雨水井");
        // 类型缺失回退按附属物含不含“篦”判断
        PipelineNodeExcelBo grateByAnnex = point("井01", "雨水篦", null);
        PipelineNodeExcelBo wellByAnnex = point("井02", null, null);
        // 类型与附属物冲突时以类型为准
        PipelineNodeExcelBo conflict = point("井03", "雨水篦", "RAIN_WELL");

        List<PipelineNodeExcelBo> points = List.of(
            grateByCode, grateByLabel, grateByAnnex, wellByCode, wellByLabel, wellByAnnex, conflict
        );

        assertThat(service.filterPointsByWellType(points, "1"))
            .extracting(PipelineNodeExcelBo::getPointNo)
            .containsExactly("雨水篦01", "雨水篦02", "井01");
        assertThat(service.filterPointsByWellType(points, "2"))
            .extracting(PipelineNodeExcelBo::getPointNo)
            .containsExactly("雨水井01", "雨水井02", "井02", "井03");
    }

    private PipelineNodeExcelBo point(String pointNo, String annex, String type) {
        PipelineNodeExcelBo point = new PipelineNodeExcelBo();
        point.setPointNo(pointNo);
        point.setAnnex(annex);
        point.setType(type);
        return point;
    }

    @org.springframework.context.annotation.Configuration
    static class TestConfig {

        @org.springframework.context.annotation.Bean
        GisLayerMapper layerMapper() {
            return mock(GisLayerMapper.class);
        }

        @org.springframework.context.annotation.Bean
        GisUserLayerPreferenceMapper preferenceMapper() {
            return mock(GisUserLayerPreferenceMapper.class);
        }

        @org.springframework.context.annotation.Bean
        GisLayerCacheService layerCacheService() {
            return mock(GisLayerCacheService.class);
        }

        @org.springframework.context.annotation.Bean
        GisLayerServiceImpl service(GisLayerMapper layerMapper,
                                    GisLayerCacheService layerCacheService,
                                    GisUserLayerPreferenceMapper preferenceMapper) {
            return new GisLayerServiceImpl(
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
        }

        @org.springframework.context.annotation.Bean
        static org.dromara.common.core.utils.SpringUtils springUtils() {
            return new org.dromara.common.core.utils.SpringUtils();
        }

        @org.springframework.context.annotation.Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new org.dromara.gis.GisTestConverterFactory());
        }
    }
}

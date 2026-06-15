package org.dromara.gis.service.impl;

import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.bo.GisPopupConfigBoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisEmergencyPoolVoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.vo.GisPopupConfigVoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.vo.GisSpatialFeatureVoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyEdgeVoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;


import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS统一空间要素服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisSpatialFeatureServiceImplTest.TestConfig.class)
public class GisSpatialFeatureServiceImplTest {

    @Autowired
    private GisSpatialFeatureMapper spatialFeatureMapper;

    @Autowired
    private GisSpatialFeatureServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(spatialFeatureMapper);
    }

    @Test
    public void upsertByBusinessReplacesExistingFeature() {
        GisSpatialFeature existing = new GisSpatialFeature();
        existing.setFeatureId(100L);
        when(spatialFeatureMapper.selectByBusiness("PIPE", 200L)).thenReturn(existing);
        when(spatialFeatureMapper.updateById(any(GisSpatialFeature.class))).thenReturn(1);

        Boolean result = service.upsertByBusiness(buildBo());

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeature> captor = ArgumentCaptor.forClass(GisSpatialFeature.class);
        verify(spatialFeatureMapper).updateById(captor.capture());
        verify(spatialFeatureMapper, never()).insert(any(GisSpatialFeature.class));
        GisSpatialFeature updated = captor.getValue();
        assertThat(updated.getFeatureId()).isEqualTo(100L);
        assertThat(updated.getFeatureType()).isEqualTo("PIPE");
        assertThat(updated.getBusinessId()).isEqualTo(200L);
        assertThat(updated.getFeatureName()).isEqualTo("雨水管线");
        assertThat(updated.getLongitude()).isEqualTo(118.796877D);
        assertThat(updated.getLatitude()).isEqualTo(32.060255D);
    }

    @Test
    public void upsertByBusinessInsertsMissingFeature() {
        when(spatialFeatureMapper.selectByBusiness("PIPE", 200L)).thenReturn(null);
        when(spatialFeatureMapper.insert(any(GisSpatialFeature.class))).thenReturn(1);

        Boolean result = service.upsertByBusiness(buildBo());

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeature> captor = ArgumentCaptor.forClass(GisSpatialFeature.class);
        verify(spatialFeatureMapper).insert(captor.capture());
        verify(spatialFeatureMapper, never()).updateById(any(GisSpatialFeature.class));
        GisSpatialFeature inserted = captor.getValue();
        assertThat(inserted.getFeatureId()).isNull();
        assertThat(inserted.getFeatureType()).isEqualTo("PIPE");
        assertThat(inserted.getBusinessId()).isEqualTo(200L);
        assertThat(inserted.getFeatureName()).isEqualTo("雨水管线");
        assertThat(inserted.getCoordinateSystem()).isEqualTo("GCJ02");
        assertThat(inserted.getGeometryJson()).contains("Point");
    }

    private GisSpatialFeatureBo buildBo() {
        GisSpatialFeatureBo bo = new GisSpatialFeatureBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(20L);
        bo.setFeatureType("PIPE");
        bo.setBusinessId(200L);
        bo.setFeatureCode("PIPE-001");
        bo.setFeatureName("雨水管线");
        bo.setAddress("南京市鼓楼区");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setGeometryJson("{\"type\":\"Point\",\"coordinates\":[118.796877,32.060255]}");
        bo.setStatus("0");
        bo.setRemark("测试空间要素");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisSpatialFeatureMapper spatialFeatureMapper() {
            return mock(GisSpatialFeatureMapper.class);
        }

        @Bean
        GisSpatialFeatureServiceImpl gisSpatialFeatureService(GisSpatialFeatureMapper spatialFeatureMapper) {
            return new GisSpatialFeatureServiceImpl(spatialFeatureMapper);
        }

        @Bean
        GisSpatialFeatureBoToGisSpatialFeatureMapperImpl gisSpatialFeatureBoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureBoToGisSpatialFeatureMapperImpl();
        }

        @Bean
        GisSpatialFeatureVoToGisSpatialFeatureMapperImpl gisSpatialFeatureVoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureVoToGisSpatialFeatureMapperImpl();
        }

        @Bean
        GisEnterpriseBoToGisEnterpriseMapperImpl gisEnterpriseBoToGisEnterpriseMapper() {
            return new GisEnterpriseBoToGisEnterpriseMapperImpl();
        }

        @Bean
        GisEnterpriseVoToGisEnterpriseMapperImpl gisEnterpriseVoToGisEnterpriseMapper() {
            return new GisEnterpriseVoToGisEnterpriseMapperImpl();
        }

        @Bean
        GisEnterpriseOutfallBoToGisEnterpriseOutfallMapperImpl gisEnterpriseOutfallBoToGisEnterpriseOutfallMapper() {
            return new GisEnterpriseOutfallBoToGisEnterpriseOutfallMapperImpl();
        }

        @Bean
        GisEnterpriseOutfallVoToGisEnterpriseOutfallMapperImpl gisEnterpriseOutfallVoToGisEnterpriseOutfallMapper() {
            return new GisEnterpriseOutfallVoToGisEnterpriseOutfallMapperImpl();
        }

        @Bean
        GisEmergencyPoolBoToGisEmergencyPoolMapperImpl gisEmergencyPoolBoToGisEmergencyPoolMapper() {
            return new GisEmergencyPoolBoToGisEmergencyPoolMapperImpl();
        }

        @Bean
        GisEmergencyPoolVoToGisEmergencyPoolMapperImpl gisEmergencyPoolVoToGisEmergencyPoolMapper() {
            return new GisEmergencyPoolVoToGisEmergencyPoolMapperImpl();
        }

        @Bean
        GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl gisEnterpriseArchiveBoToGisEnterpriseArchiveMapper() {
            return new GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl();
        }

        @Bean
        GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl gisEnterpriseArchiveVoToGisEnterpriseArchiveMapper() {
            return new GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl();
        }

        @Bean
        GisPopupConfigBoToGisPopupConfigMapperImpl gisPopupConfigBoToGisPopupConfigMapper() {
            return new GisPopupConfigBoToGisPopupConfigMapperImpl();
        }

        @Bean
        GisPopupConfigVoToGisPopupConfigMapperImpl gisPopupConfigVoToGisPopupConfigMapper() {
            return new GisPopupConfigVoToGisPopupConfigMapperImpl();
        }

        @Bean
        GisTopologyEdgeBoToGisTopologyEdgeMapperImpl gisTopologyEdgeBoToGisTopologyEdgeMapper() {
            return new GisTopologyEdgeBoToGisTopologyEdgeMapperImpl();
        }

        @Bean
        GisTopologyEdgeVoToGisTopologyEdgeMapperImpl gisTopologyEdgeVoToGisTopologyEdgeMapper() {
            return new GisTopologyEdgeVoToGisTopologyEdgeMapperImpl();
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(
                new io.github.linpeilie.mapstruct.SpringConverterFactory(applicationContext)
            );
        }
    }
}

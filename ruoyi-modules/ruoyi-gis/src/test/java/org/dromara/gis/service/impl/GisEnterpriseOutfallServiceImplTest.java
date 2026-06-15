package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEnterpriseOutfall;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBo;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.bo.GisPopupConfigBoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.bo.GisSpatialFeatureBoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisEmergencyPoolVoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.vo.GisPopupConfigVoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.vo.GisSpatialFeatureVoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyEdgeVoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisEnterpriseOutfallMapper;
import org.dromara.gis.service.IGisSpatialFeatureService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS企业排口服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEnterpriseOutfallServiceImplTest.TestConfig.class)
public class GisEnterpriseOutfallServiceImplTest {

    @Autowired
    private GisEnterpriseOutfallMapper outfallMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private IGisSpatialFeatureService spatialFeatureService;

    @Autowired
    private GisEnterpriseOutfallServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(outfallMapper, enterpriseMapper, spatialFeatureService);
    }

    @Test
    public void insertByBoRejectsDuplicateOutfallCode() {
        GisEnterpriseOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口编号已存在");

        verify(outfallMapper, never()).insert(any(GisEnterpriseOutfall.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoRejectsMissingEnterprise() {
        GisEnterpriseOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(enterpriseMapper.selectById(1L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("所属企业不存在");

        verify(outfallMapper, never()).insert(any(GisEnterpriseOutfall.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoWritesSpatialFeature() {
        GisEnterpriseOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(enterpriseMapper.selectById(1L)).thenReturn(new org.dromara.gis.domain.GisEnterprise());
        when(outfallMapper.insert(any(GisEnterpriseOutfall.class))).thenAnswer(invocation -> {
            GisEnterpriseOutfall outfall = invocation.getArgument(0);
            outfall.setOutfallId(10L);
            return 1;
        });
        when(spatialFeatureService.upsertByBusiness(any(GisSpatialFeatureBo.class))).thenReturn(true);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
        verify(spatialFeatureService).upsertByBusiness(captor.capture());
        GisSpatialFeatureBo featureBo = captor.getValue();
        assertThat(featureBo.getFeatureType()).isEqualTo("outfall");
        assertThat(featureBo.getBusinessId()).isEqualTo(10L);
        assertThat(featureBo.getEnterpriseId()).isEqualTo(1L);
        assertThat(featureBo.getFeatureCode()).isEqualTo("OF-001");
        assertThat(featureBo.getFeatureName()).isEqualTo("雨水总排口");
        assertThat(featureBo.getLongitude()).isEqualTo(118.796877D);
        assertThat(featureBo.getLatitude()).isEqualTo(32.060255D);
    }

    private GisEnterpriseOutfallBo buildBo() {
        GisEnterpriseOutfallBo bo = new GisEnterpriseOutfallBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(1L);
        bo.setOutfallCode("OF-001");
        bo.setOutfallName("雨水总排口");
        bo.setOutfallType("rain");
        bo.setDischargeType("雨水");
        bo.setDischargeDirection("长江");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setStatus("0");
        bo.setRemark("测试排口");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisEnterpriseOutfallMapper outfallMapper() {
            return mock(GisEnterpriseOutfallMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        IGisSpatialFeatureService spatialFeatureService() {
            return mock(IGisSpatialFeatureService.class);
        }

        @Bean
        GisEnterpriseOutfallServiceImpl gisEnterpriseOutfallService(
            GisEnterpriseOutfallMapper outfallMapper,
            GisEnterpriseMapper enterpriseMapper,
            IGisSpatialFeatureService spatialFeatureService
        ) {
            return new GisEnterpriseOutfallServiceImpl(outfallMapper, enterpriseMapper, spatialFeatureService);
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
        GisEnterpriseBoToGisEnterpriseMapperImpl gisEnterpriseBoToGisEnterpriseMapper() {
            return new GisEnterpriseBoToGisEnterpriseMapperImpl();
        }

        @Bean
        GisEnterpriseVoToGisEnterpriseMapperImpl gisEnterpriseVoToGisEnterpriseMapper() {
            return new GisEnterpriseVoToGisEnterpriseMapperImpl();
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
        GisSpatialFeatureBoToGisSpatialFeatureMapperImpl gisSpatialFeatureBoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureBoToGisSpatialFeatureMapperImpl();
        }

        @Bean
        GisSpatialFeatureVoToGisSpatialFeatureMapperImpl gisSpatialFeatureVoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureVoToGisSpatialFeatureMapperImpl();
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

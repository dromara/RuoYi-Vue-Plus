package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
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
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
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
 * GIS应急池服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEmergencyPoolServiceImplTest.TestConfig.class)
public class GisEmergencyPoolServiceImplTest {

    @Autowired
    private GisEmergencyPoolMapper poolMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private IGisSpatialFeatureService spatialFeatureService;

    @Autowired
    private GisEmergencyPoolServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(poolMapper, enterpriseMapper, spatialFeatureService);
    }

    @Test
    public void insertByBoRejectsDuplicatePoolCode() {
        GisEmergencyPoolBo bo = buildBo();
        when(poolMapper.existsByPoolCode("POOL-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("应急池编号已存在");

        verify(poolMapper, never()).insert(any(GisEmergencyPool.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoRejectsMissingEnterpriseWhenEnterpriseIdIsPresent() {
        GisEmergencyPoolBo bo = buildBo();
        when(poolMapper.existsByPoolCode("POOL-001", null)).thenReturn(false);
        when(enterpriseMapper.selectById(1L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("所属企业不存在");

        verify(poolMapper, never()).insert(any(GisEmergencyPool.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoAllowsPublicPoolWithoutEnterprise() {
        GisEmergencyPoolBo bo = buildBo();
        bo.setEnterpriseId(null);
        bo.setPoolType("public");
        when(poolMapper.existsByPoolCode("POOL-001", null)).thenReturn(false);
        when(poolMapper.insert(any(GisEmergencyPool.class))).thenAnswer(invocation -> {
            GisEmergencyPool pool = invocation.getArgument(0);
            pool.setPoolId(20L);
            return 1;
        });
        when(spatialFeatureService.upsertByBusiness(any(GisSpatialFeatureBo.class))).thenReturn(true);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(enterpriseMapper, never()).selectById(any());
        ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
        verify(spatialFeatureService).upsertByBusiness(captor.capture());
        assertThat(captor.getValue().getEnterpriseId()).isNull();
    }

    @Test
    public void insertByBoWritesSpatialFeature() {
        GisEmergencyPoolBo bo = buildBo();
        when(poolMapper.existsByPoolCode("POOL-001", null)).thenReturn(false);
        when(enterpriseMapper.selectById(1L)).thenReturn(new org.dromara.gis.domain.GisEnterprise());
        when(poolMapper.insert(any(GisEmergencyPool.class))).thenAnswer(invocation -> {
            GisEmergencyPool pool = invocation.getArgument(0);
            pool.setPoolId(20L);
            return 1;
        });
        when(spatialFeatureService.upsertByBusiness(any(GisSpatialFeatureBo.class))).thenReturn(true);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
        verify(spatialFeatureService).upsertByBusiness(captor.capture());
        GisSpatialFeatureBo featureBo = captor.getValue();
        assertThat(featureBo.getFeatureType()).isEqualTo("emergency_pool");
        assertThat(featureBo.getBusinessId()).isEqualTo(20L);
        assertThat(featureBo.getEnterpriseId()).isEqualTo(1L);
        assertThat(featureBo.getFeatureCode()).isEqualTo("POOL-001");
        assertThat(featureBo.getFeatureName()).isEqualTo("1号事故应急池");
        assertThat(featureBo.getLongitude()).isEqualTo(118.796877D);
        assertThat(featureBo.getLatitude()).isEqualTo(32.060255D);
    }

    private GisEmergencyPoolBo buildBo() {
        GisEmergencyPoolBo bo = new GisEmergencyPoolBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(1L);
        bo.setPoolCode("POOL-001");
        bo.setPoolName("1号事故应急池");
        bo.setPoolType("enterprise");
        bo.setTotalCapacity(300.50D);
        bo.setAvailableCapacity(180.25D);
        bo.setCurrentLevel(1.20D);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setOperationUnit("南京测试运维");
        bo.setContactPerson("张三");
        bo.setContactPhone("13800000000");
        bo.setStatus("0");
        bo.setRemark("测试应急池");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisEmergencyPoolMapper poolMapper() {
            return mock(GisEmergencyPoolMapper.class);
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
        GisEmergencyPoolServiceImpl gisEmergencyPoolService(
            GisEmergencyPoolMapper poolMapper,
            GisEnterpriseMapper enterpriseMapper,
            IGisSpatialFeatureService spatialFeatureService
        ) {
            return new GisEmergencyPoolServiceImpl(poolMapper, enterpriseMapper, spatialFeatureService);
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

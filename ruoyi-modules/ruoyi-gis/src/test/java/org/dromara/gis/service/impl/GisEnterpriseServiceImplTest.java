package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapper;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapper;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapperImpl;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS企业信息服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEnterpriseServiceImplTest.TestConfig.class)
public class GisEnterpriseServiceImplTest {

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisEnterpriseArchiveMapper archiveMapper;

    @Autowired
    private GisDeviceBindMapper deviceBindMapper;

    @Autowired
    private IGisSpatialFeatureService spatialFeatureService;

    @Autowired
    private GisEnterpriseServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(enterpriseMapper, outfallMapper, emergencyPoolMapper, archiveMapper, deviceBindMapper, spatialFeatureService);
    }

    @Test
    public void insertByBoRejectsDuplicateEnterpriseCode() {
        GisEnterpriseBo bo = buildBo();
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("企业编号已存在");

        verify(enterpriseMapper, never()).insert(any(GisEnterprise.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoRejectsLongitudeWithoutLatitude() {
        GisEnterpriseBo bo = buildBo();
        bo.setLatitude(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经纬度必须同时填写");

        verify(enterpriseMapper, never()).insert(any(GisEnterprise.class));
        verify(spatialFeatureService, never()).upsertByBusiness(any(GisSpatialFeatureBo.class));
    }

    @Test
    public void insertByBoWritesSpatialFeatureAfterInsert() {
        GisEnterpriseBo bo = buildBo();
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenAnswer(invocation -> {
            GisEnterprise enterprise = invocation.getArgument(0);
            enterprise.setEnterpriseId(1L);
            return 1;
        });
        when(spatialFeatureService.upsertByBusiness(any(GisSpatialFeatureBo.class))).thenReturn(true);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisSpatialFeatureBo> captor = ArgumentCaptor.forClass(GisSpatialFeatureBo.class);
        verify(spatialFeatureService).upsertByBusiness(captor.capture());
        GisSpatialFeatureBo featureBo = captor.getValue();
        assertThat(featureBo.getFeatureType()).isEqualTo("enterprise");
        assertThat(featureBo.getBusinessId()).isEqualTo(1L);
        assertThat(featureBo.getFeatureCode()).isEqualTo("ENT-001");
        assertThat(featureBo.getFeatureName()).isEqualTo("南京测试企业");
        assertThat(featureBo.getLongitude()).isEqualTo(118.796877D);
        assertThat(featureBo.getLatitude()).isEqualTo(32.060255D);
        assertThat(featureBo.getGeometryJson()).contains("Polygon");
    }

    @Test
    public void deleteWithValidByIdsRejectsAssociatedEnterprise() {
        when(outfallMapper.countByEnterpriseId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("企业存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsEmergencyPoolAssociatedEnterprise() {
        when(outfallMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("企业存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsArchiveAssociatedEnterprise() {
        when(outfallMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("企业存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsDeviceBindAssociatedEnterprise() {
        when(outfallMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(deviceBindMapper.countEnabledByTarget("ENTERPRISE", 1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("企业存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    private GisEnterpriseBo buildBo() {
        GisEnterpriseBo bo = new GisEnterpriseBo();
        bo.setDeptId(10L);
        bo.setEnterpriseCode("ENT-001");
        bo.setEnterpriseName("南京测试企业");
        bo.setCreditCode("91320100MA001");
        bo.setIndustry("化工");
        bo.setRegionName("江北新区");
        bo.setAddress("南京市江北新区测试路1号");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setBoundaryJson("{\"type\":\"Polygon\",\"coordinates\":[]}");
        bo.setStatus("0");
        bo.setRemark("测试企业");
        return bo;
    }

    @Configuration
    static class TestConfig {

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
        GisEnterpriseArchiveMapper archiveMapper() {
            return mock(GisEnterpriseArchiveMapper.class);
        }

        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        @Bean
        IGisSpatialFeatureService spatialFeatureService() {
            return mock(IGisSpatialFeatureService.class);
        }

        @Bean
        GisEnterpriseServiceImpl gisEnterpriseService(
            GisEnterpriseMapper enterpriseMapper,
            GisOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisEnterpriseArchiveMapper archiveMapper,
            GisDeviceBindMapper deviceBindMapper,
            IGisSpatialFeatureService spatialFeatureService
        ) {
            return new GisEnterpriseServiceImpl(
                enterpriseMapper,
                outfallMapper,
                emergencyPoolMapper,
                archiveMapper,
                deviceBindMapper,
                spatialFeatureService
            );
        }

        @Bean
        GisEnterpriseBoToGisEnterpriseMapper gisEnterpriseBoToGisEnterpriseMapper() {
            return new GisEnterpriseBoToGisEnterpriseMapperImpl();
        }

        @Bean
        GisEnterpriseVoToGisEnterpriseMapper gisEnterpriseVoToGisEnterpriseMapper() {
            return new GisEnterpriseVoToGisEnterpriseMapperImpl();
        }


        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}

package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisEnterpriseArchive;
import org.dromara.gis.domain.bo.GisEmergencyPoolBoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBo;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.bo.GisPopupConfigBoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.bo.GisSpatialFeatureBoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisEmergencyPoolVoToGisEmergencyPoolMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVoToGisEnterpriseArchiveMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVoToGisEnterpriseOutfallMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.vo.GisPopupConfigVoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.vo.GisSpatialFeatureVoToGisSpatialFeatureMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyEdgeVoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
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
 * GIS企业资料归档服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEnterpriseArchiveServiceImplTest.TestConfig.class)
public class GisEnterpriseArchiveServiceImplTest {

    @Autowired
    private GisEnterpriseArchiveMapper archiveMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisEnterpriseArchiveServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(archiveMapper, enterpriseMapper);
    }

    @Test
    public void insertByBoRejectsMissingEnterprise() {
        GisEnterpriseArchiveBo bo = buildBo();
        when(enterpriseMapper.selectById(1L)).thenReturn(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("所属企业不存在");

        verify(archiveMapper, never()).insert(any(GisEnterpriseArchive.class));
    }

    @Test
    public void insertByBoIncrementsVersionForSameEnterpriseTargetAndName() {
        GisEnterpriseArchiveBo bo = buildBo();
        when(enterpriseMapper.selectById(1L)).thenReturn(new GisEnterprise());
        when(archiveMapper.selectLatestVersion(1L, "enterprise", 1L, "排水许可证")).thenReturn(2);
        when(archiveMapper.insert(any(GisEnterpriseArchive.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisEnterpriseArchive> captor = ArgumentCaptor.forClass(GisEnterpriseArchive.class);
        verify(archiveMapper).insert(captor.capture());
        assertThat(captor.getValue().getVersionNo()).isEqualTo(3);
    }

    @Test
    public void deleteWithValidByIdsUsesLogicalDelete() {
        List<Long> ids = List.of(1L, 2L);
        when(archiveMapper.deleteByIds(ids)).thenReturn(2);

        Boolean result = service.deleteWithValidByIds(ids, true);

        assertThat(result).isTrue();
        verify(archiveMapper).deleteByIds(ids);
    }

    private GisEnterpriseArchiveBo buildBo() {
        GisEnterpriseArchiveBo bo = new GisEnterpriseArchiveBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(1L);
        bo.setTargetType("enterprise");
        bo.setTargetId(1L);
        bo.setArchiveCategory("license");
        bo.setArchiveName("排水许可证");
        bo.setOssId(100L);
        bo.setVisibleScope("enterprise");
        bo.setStatus("0");
        bo.setRemark("测试归档");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisEnterpriseArchiveMapper archiveMapper() {
            return mock(GisEnterpriseArchiveMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisEnterpriseArchiveServiceImpl gisEnterpriseArchiveService(
            GisEnterpriseArchiveMapper archiveMapper,
            GisEnterpriseMapper enterpriseMapper
        ) {
            return new GisEnterpriseArchiveServiceImpl(archiveMapper, enterpriseMapper);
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
        GisSpatialFeatureBoToGisSpatialFeatureMapperImpl gisSpatialFeatureBoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureBoToGisSpatialFeatureMapperImpl();
        }

        @Bean
        GisSpatialFeatureVoToGisSpatialFeatureMapperImpl gisSpatialFeatureVoToGisSpatialFeatureMapper() {
            return new GisSpatialFeatureVoToGisSpatialFeatureMapperImpl();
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

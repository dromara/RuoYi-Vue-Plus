package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import org.dromara.gis.domain.vo.GisSpatialFeatureVo;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS空间要素查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisSpatialFeatureQueryTest.TestConfig.class)
public class GisSpatialFeatureQueryTest {

    @Autowired
    private GisSpatialFeatureMapper spatialFeatureMapper;

    @Autowired
    private GisSpatialFeatureServiceImpl service;

    @BeforeEach
    public void resetMock() {
        TableInfoHelper.initTableInfo(
            new MapperBuilderAssistant(new MybatisConfiguration(), "gisSpatialFeatureMapper"),
            GisSpatialFeature.class
        );
        reset(spatialFeatureMapper);
    }

    @Test
    public void queryMapFeaturesFiltersByTypeAndStatus() {
        GisSpatialFeatureBo bo = new GisSpatialFeatureBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(20L);
        bo.setFeatureType("enterprise");
        bo.setStatus("0");
        GisSpatialFeatureVo vo = new GisSpatialFeatureVo();
        vo.setFeatureId(1L);
        vo.setFeatureType("enterprise");
        when(spatialFeatureMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(vo));

        List<GisSpatialFeatureVo> result = service.queryMapFeatures(bo);

        assertThat(result).containsExactly(vo);
        ArgumentCaptor<LambdaQueryWrapper<GisSpatialFeature>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(spatialFeatureMapper).selectVoList(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertThat(sqlSegment).contains("feature_type");
        assertThat(sqlSegment).contains("dept_id");
        assertThat(sqlSegment).contains("enterprise_id");
        assertThat(sqlSegment).contains("status");
    }

    @Test
    public void globalSearchRejectsBlankKeyword() {
        List<GisSpatialFeatureVo> result = service.globalSearch("  ");

        assertThat(result).isEmpty();
        verify(spatialFeatureMapper, never()).selectVoList(any(LambdaQueryWrapper.class));
    }

    @Test
    public void globalSearchUsesNameCodeAndAddress() {
        GisSpatialFeatureVo vo = new GisSpatialFeatureVo();
        vo.setFeatureId(1L);
        vo.setFeatureCode("ENT-001");
        when(spatialFeatureMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(vo));

        List<GisSpatialFeatureVo> result = service.globalSearch("ENT");

        assertThat(result).containsExactly(vo);
        ArgumentCaptor<LambdaQueryWrapper<GisSpatialFeature>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(spatialFeatureMapper).selectVoList(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertThat(sqlSegment).contains("feature_name");
        assertThat(sqlSegment).contains("feature_code");
        assertThat(sqlSegment).contains("address");
        assertThat(sqlSegment).contains("feature_type");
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

package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisPopupConfigBoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.bo.GisTopologyEdgeBoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyDetailVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyNodeVo;
import org.dromara.gis.domain.vo.GisPopupConfigVoToGisPopupConfigMapperImpl;
import org.dromara.gis.domain.vo.GisTopologyEdgeVoToGisTopologyEdgeMapperImpl;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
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
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS上下游拓扑服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisTopologyEdgeServiceImplTest.TestConfig.class)
class GisTopologyEdgeServiceImplTest {

    @Autowired
    private GisTopologyEdgeMapper topologyEdgeMapper;

    @Autowired
    private GisSpatialFeatureMapper spatialFeatureMapper;

    @Autowired
    private GisTopologyEdgeServiceImpl service;

    @BeforeEach
    void resetMock() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "gisTopologyEdgeMapper"), GisTopologyEdge.class);
        reset(topologyEdgeMapper, spatialFeatureMapper);
    }

    @Test
    void queryPopupTopologyReturnsCurrentUpstreamsAndDownstreams() {
        GisSpatialFeature current = feature("outfall", 1L, "OUT-001", "一号排口");
        GisSpatialFeature upstream = feature("enterprise", 2L, "ENT-001", "上游企业");
        GisSpatialFeature downstream = feature("emergency_pool", 3L, "POOL-001", "下游应急池");
        when(spatialFeatureMapper.selectByBusiness("outfall", 1L)).thenReturn(current);
        when(topologyEdgeMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
            edge(11L, "enterprise", 2L, "outfall", 1L, "drainage"),
            edge(12L, "outfall", 1L, "emergency_pool", 3L, "emergency_link")
        ));
        when(spatialFeatureMapper.selectByBusiness("enterprise", 2L)).thenReturn(upstream);
        when(spatialFeatureMapper.selectByBusiness("emergency_pool", 3L)).thenReturn(downstream);

        GisTopologyDetailVo detail = service.queryPopupTopology("outfall", 1L);

        assertThat(detail.getCurrent().getFeatureName()).isEqualTo("一号排口");
        assertThat(detail.getUpstreams())
            .extracting(GisTopologyNodeVo::getFeatureName)
            .containsExactly("上游企业");
        assertThat(detail.getDownstreams())
            .extracting(GisTopologyNodeVo::getFeatureName)
            .containsExactly("下游应急池");
    }

    @Test
    void insertRejectsSelfLoop() {
        GisTopologyEdgeBo bo = new GisTopologyEdgeBo();
        bo.setUpstreamFeatureType("outfall");
        bo.setUpstreamBusinessId(1L);
        bo.setDownstreamFeatureType("outfall");
        bo.setDownstreamBusinessId(1L);
        bo.setRelationType("drainage");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("上下游对象不能相同");
    }

    @Test
    void insertRejectsDuplicateRelation() {
        GisTopologyEdgeBo bo = validEdgeBo();
        when(topologyEdgeMapper.existsByRelation("enterprise", 2L, "outfall", 1L, "drainage", null))
            .thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("上下游拓扑关系已存在");
    }

    private GisTopologyEdgeBo validEdgeBo() {
        GisTopologyEdgeBo bo = new GisTopologyEdgeBo();
        bo.setUpstreamFeatureType("enterprise");
        bo.setUpstreamBusinessId(2L);
        bo.setDownstreamFeatureType("outfall");
        bo.setDownstreamBusinessId(1L);
        bo.setRelationType("drainage");
        return bo;
    }

    private GisSpatialFeature feature(String featureType, Long businessId, String featureCode, String featureName) {
        GisSpatialFeature feature = new GisSpatialFeature();
        feature.setFeatureType(featureType);
        feature.setBusinessId(businessId);
        feature.setFeatureCode(featureCode);
        feature.setFeatureName(featureName);
        feature.setLongitude(118.8D + businessId);
        feature.setLatitude(32.0D + businessId);
        return feature;
    }

    private GisTopologyEdgeVo edge(Long edgeId, String upstreamFeatureType, Long upstreamBusinessId,
                                   String downstreamFeatureType, Long downstreamBusinessId, String relationType) {
        GisTopologyEdgeVo edge = new GisTopologyEdgeVo();
        edge.setEdgeId(edgeId);
        edge.setUpstreamFeatureType(upstreamFeatureType);
        edge.setUpstreamBusinessId(upstreamBusinessId);
        edge.setDownstreamFeatureType(downstreamFeatureType);
        edge.setDownstreamBusinessId(downstreamBusinessId);
        edge.setRelationType(relationType);
        edge.setSortOrder(edgeId.intValue());
        return edge;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisTopologyEdgeMapper topologyEdgeMapper() {
            return mock(GisTopologyEdgeMapper.class);
        }

        @Bean
        GisSpatialFeatureMapper spatialFeatureMapper() {
            return mock(GisSpatialFeatureMapper.class);
        }

        @Bean
        GisTopologyEdgeServiceImpl gisTopologyEdgeService(GisTopologyEdgeMapper topologyEdgeMapper,
                                                          GisSpatialFeatureMapper spatialFeatureMapper) {
            return new GisTopologyEdgeServiceImpl(topologyEdgeMapper, spatialFeatureMapper);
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
        GisPopupConfigBoToGisPopupConfigMapperImpl gisPopupConfigBoToGisPopupConfigMapper() {
            return new GisPopupConfigBoToGisPopupConfigMapperImpl();
        }

        @Bean
        GisPopupConfigVoToGisPopupConfigMapperImpl gisPopupConfigVoToGisPopupConfigMapper() {
            return new GisPopupConfigVoToGisPopupConfigMapperImpl();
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

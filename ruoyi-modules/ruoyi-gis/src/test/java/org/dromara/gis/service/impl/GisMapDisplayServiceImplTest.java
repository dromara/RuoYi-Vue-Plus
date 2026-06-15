package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisMapLayer;
import org.dromara.gis.domain.GisMapLegend;
import org.dromara.gis.domain.vo.GisEmergencyFacilityVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapLegendVo;
import org.dromara.gis.domain.vo.GisPopupDetailVo;
import org.dromara.gis.domain.vo.GisPopupTabVo;
import org.dromara.gis.domain.vo.GisUserMarkerVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisEnterpriseOutfallMapper;
import org.dromara.gis.mapper.GisMapLayerMapper;
import org.dromara.gis.mapper.GisMapLegendMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS地图基础展示服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMapDisplayServiceImplTest.TestConfig.class)
class GisMapDisplayServiceImplTest {

    @Autowired
    private GisMapLayerMapper layerMapper;

    @Autowired
    private GisMapLegendMapper legendMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisEnterpriseOutfallMapper outfallMapper;

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisEnterpriseArchiveMapper archiveMapper;

    @Autowired
    private GisUserMarkerMapper markerMapper;

    @Autowired
    private GisMapDisplayServiceImpl service;

    @BeforeEach
    void resetMock() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "gisMapLayerMapper"), GisMapLayer.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "gisMapLegendMapper"), GisMapLegend.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "gisEmergencyPoolMapper"), GisEmergencyPool.class);
        reset(layerMapper, legendMapper, enterpriseMapper, outfallMapper, emergencyPoolMapper, archiveMapper, markerMapper);
    }

    @Test
    void queryLayersReturnsVisibleLayersOrderedForMapPanel() {
        GisMapLayerVo enterpriseLayer = new GisMapLayerVo();
        enterpriseLayer.setLayerCode("enterprise");
        enterpriseLayer.setLayerName("排水户");
        when(layerMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(enterpriseLayer));

        List<GisMapLayerVo> result = service.queryLayers();

        assertThat(result).containsExactly(enterpriseLayer);
        ArgumentCaptor<LambdaQueryWrapper<GisMapLayer>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(layerMapper).selectVoList(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertThat(sqlSegment).contains("visible_flag");
        assertThat(sqlSegment).contains("layer_category");
        assertThat(sqlSegment).contains("sort_order");
    }

    @Test
    void queryLayerTreeBuildsThematicLayerHierarchyAndKeepsImplementationState() {
        GisMapLayerVo school = buildLayer(104L, 100L, "drainage_school", "学校", 2, 2, "0");
        GisMapLayerVo drainageUser = buildLayer(100L, 0L, "drainage_user", "排水户专题", 1, 4, "0");
        GisMapLayerVo enterprise = buildLayer(106L, 100L, "enterprise", "企业", 2, 4, "1");
        GisMapLayerVo rainwater = buildLayer(10L, 0L, "rainwater_network", "雨水管网专题", 1, 1, "0");
        when(layerMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(school, drainageUser, enterprise, rainwater));

        List<GisMapLayerVo> tree = service.queryLayerTree();

        assertThat(tree)
            .extracting(GisMapLayerVo::getLayerCode)
            .containsExactly("rainwater_network", "drainage_user");
        GisMapLayerVo drainageUserNode = tree.get(1);
        assertThat(drainageUserNode.getChildren())
            .extracting(GisMapLayerVo::getLayerCode)
            .containsExactly("drainage_school", "enterprise");
        assertThat(drainageUserNode.getChildren().get(0).getImplementedFlag()).isEqualTo("0");
        assertThat(drainageUserNode.getChildren().get(1).getImplementedFlag()).isEqualTo("1");
    }

    @Test
    void queryLegendsFiltersVisibleLegendsByLayerCodes() {
        GisMapLegendVo outfallLegend = new GisMapLegendVo();
        outfallLegend.setLayerCode("outfall");
        outfallLegend.setLegendName("雨水排口");
        when(legendMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(outfallLegend));

        List<GisMapLegendVo> result = service.queryLegends(List.of("outfall"));

        assertThat(result).containsExactly(outfallLegend);
        ArgumentCaptor<LambdaQueryWrapper<GisMapLegend>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(legendMapper).selectVoList(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertThat(sqlSegment).contains("visible_flag");
        assertThat(sqlSegment).contains("layer_code");
        assertThat(sqlSegment).contains("sort_order");
    }

    @Test
    void queryPopupDetailAggregatesEnterpriseCountsAndTabs() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("南京测试企业");
        enterprise.setIndustry("化工");
        enterprise.setAddress("南京市江北新区测试路1号");
        enterprise.setLongitude(118.796877D);
        enterprise.setLatitude(32.060255D);
        enterprise.setStatus("0");
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);
        when(outfallMapper.countByEnterpriseId(1L)).thenReturn(2L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(1L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(3L);

        GisPopupDetailVo detail = service.queryPopupDetail("enterprise", 1L);

        assertThat(detail.getFeatureType()).isEqualTo("enterprise");
        assertThat(detail.getBusinessId()).isEqualTo(1L);
        assertThat(detail.getTitle()).isEqualTo("南京测试企业");
        assertThat(detail.getFeatureCode()).isEqualTo("ENT-001");
        assertThat(detail.getLongitude()).isEqualTo(118.796877D);
        assertThat(detail.getSummaryItems())
            .extracting("label")
            .contains("所属行业", "排口数", "应急池数", "资料数");
        assertThat(detail.getTabs())
            .extracting("tabKey")
            .contains("basic", "outfalls", "emergencyFacilities", "archives");
    }

    @Test
    void queryEmergencyFacilitiesSortsAvailablePoolsByDistance() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setLongitude(118.800000D);
        enterprise.setLatitude(32.060000D);
        when(enterpriseMapper.selectVoById(1L)).thenReturn(enterprise);

        GisEmergencyPoolVo farPool = buildPool(20L, "远端应急池", 118.900000D, 32.060000D, "available");
        GisEmergencyPoolVo nearPool = buildPool(10L, "近端应急池", 118.810000D, 32.060000D, "available");
        GisEmergencyPoolVo unavailablePool = buildPool(30L, "不可用应急池", 118.805000D, 32.060000D, "unavailable");
        when(emergencyPoolMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(farPool, nearPool, unavailablePool));

        List<GisEmergencyFacilityVo> result = service.queryEmergencyFacilities("enterprise", 1L);

        assertThat(result)
            .extracting(GisEmergencyFacilityVo::getFacilityName)
            .containsExactly("近端应急池", "远端应急池", "不可用应急池");
        assertThat(result.get(0).getDistanceMeters()).isLessThan(result.get(1).getDistanceMeters());
    }

    @Test
    void queryPopupDetailProvidesBusinessDataAndTopologyLazyUrls() {
        GisEnterpriseOutfallVo outfall = new GisEnterpriseOutfallVo();
        outfall.setOutfallId(9L);
        outfall.setOutfallCode("OUT-009");
        outfall.setOutfallName("九号排口");
        outfall.setOutfallType("rain");
        outfall.setLongitude(118.8D);
        outfall.setLatitude(32.0D);
        outfall.setStatus("0");
        when(outfallMapper.selectVoById(9L)).thenReturn(outfall);

        GisPopupDetailVo detail = service.queryPopupDetail("outfall", 9L);

        assertThat(detail.getTabs())
            .filteredOn(tab -> "businessData".equals(tab.getTabKey()))
            .singleElement()
            .extracting(GisPopupTabVo::getLazyUrl)
            .isEqualTo("/gis/popup/config-tree?featureType=outfall");
        assertThat(detail.getTabs())
            .filteredOn(tab -> "topology".equals(tab.getTabKey()))
            .singleElement()
            .extracting(GisPopupTabVo::getLazyUrl)
            .isEqualTo("/gis/popup/outfall/9/topology");
    }

    @Test
    void queryPopupDetailReturnsUserAnnotationTabs() {
        GisUserMarkerVo marker = new GisUserMarkerVo();
        marker.setMarkerId(30L);
        marker.setMarkerCode("MK-001");
        marker.setMarkerName("巡查问题点");
        marker.setMarkerType("problem");
        marker.setStatus("pending");
        marker.setVisibleScope("self");
        marker.setLocationDesc("一号门东侧");
        marker.setDescription("现场发现问题");
        marker.setLongitude(118.796877D);
        marker.setLatitude(32.060255D);
        when(markerMapper.selectVoById(30L)).thenReturn(marker);

        GisPopupDetailVo detail = service.queryPopupDetail("user_annotation", 30L);

        assertThat(detail.getTitle()).isEqualTo("巡查问题点");
        assertThat(detail.getTabs())
            .extracting(GisPopupTabVo::getTabKey)
            .containsExactly("basic", "attachments", "handles", "related");
        assertThat(detail.getTabs())
            .extracting(GisPopupTabVo::getLazyUrl)
            .contains("/gis/marker-attachment/list?markerId=30", "/gis/marker-handle/list?markerId=30");
    }

    private GisMapLayerVo buildLayer(Long layerId, Long parentId, String layerCode, String layerName,
                                     Integer layerLevel, Integer sortOrder, String implementedFlag) {
        GisMapLayerVo layer = new GisMapLayerVo();
        layer.setLayerId(layerId);
        layer.setParentId(parentId);
        layer.setLayerCode(layerCode);
        layer.setLayerName(layerName);
        layer.setLayerLevel(layerLevel);
        layer.setSortOrder(sortOrder);
        layer.setImplementedFlag(implementedFlag);
        return layer;
    }

    private GisEmergencyPoolVo buildPool(Long poolId, String name, Double longitude, Double latitude, String availableStatus) {
        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
        pool.setPoolId(poolId);
        pool.setPoolName(name);
        pool.setPoolCode("POOL-" + poolId);
        pool.setLongitude(longitude);
        pool.setLatitude(latitude);
        pool.setAvailableStatus(availableStatus);
        pool.setAvailableCapacity(100D);
        pool.setTotalCapacity(200D);
        pool.setStatus("0");
        return pool;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMapLayerMapper layerMapper() {
            return mock(GisMapLayerMapper.class);
        }

        @Bean
        GisMapLegendMapper legendMapper() {
            return mock(GisMapLegendMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisEnterpriseOutfallMapper outfallMapper() {
            return mock(GisEnterpriseOutfallMapper.class);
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
        GisUserMarkerMapper markerMapper() {
            return mock(GisUserMarkerMapper.class);
        }

        @Bean
        GisMapDisplayServiceImpl gisMapDisplayService(
            GisMapLayerMapper layerMapper,
            GisMapLegendMapper legendMapper,
            GisEnterpriseMapper enterpriseMapper,
            GisEnterpriseOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisEnterpriseArchiveMapper archiveMapper,
            GisUserMarkerMapper markerMapper
        ) {
            return new GisMapDisplayServiceImpl(layerMapper, legendMapper, enterpriseMapper, outfallMapper, emergencyPoolMapper, archiveMapper, markerMapper);
        }
    }
}

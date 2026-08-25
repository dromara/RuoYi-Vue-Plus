package org.dromara.gis.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.DictService;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS 所属对象名称解析服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTargetObjectNameResolverTest {

    private final DictService dictService = mock(DictService.class);
    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);
    private final GisPipelineMapper pipelineMapper = mock(GisPipelineMapper.class);
    private final GisOutfallMapper outfallMapper = mock(GisOutfallMapper.class);
    private final GisEmergencyPoolMapper emergencyPoolMapper = mock(GisEmergencyPoolMapper.class);
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper = mock(GisHydraulicFacilityMapper.class);
    private final GisPipelineNodeMapper pipelineNodeMapper = mock(GisPipelineNodeMapper.class);

    private GisTargetObjectNameResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new GisTargetObjectNameResolver(
            dictService, enterpriseMapper, riverMapper, pipelineMapper,
            outfallMapper, emergencyPoolMapper, hydraulicFacilityMapper, pipelineNodeMapper
        );
    }

    @Test
    void resolveEnterpriseNameToId() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(10L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "排水户", DictService.SEPARATOR))
            .thenReturn("ENTERPRISE");
        when(enterpriseMapper.selectByEnterpriseName("某某公司")).thenReturn(enterprise);

        Long id = resolver.resolveId("排水户", "某某公司");

        assertThat(id).isEqualTo(10L);
    }

    @Test
    void trimsTypeLabelAndNameBeforeLookup() {
        GisRiver river = new GisRiver();
        river.setRiverId(20L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "河道", DictService.SEPARATOR))
            .thenReturn("RIVER");
        when(riverMapper.selectByRiverName("某某河")).thenReturn(river);

        Long id = resolver.resolveId("  河道  ", "  某某河  ");

        assertThat(id).isEqualTo(20L);
        verify(riverMapper).selectByRiverName("某某河");
    }

    @Test
    void resolvesAllSupportedTargetTypes() {
        GisPipeline pipeline = new GisPipeline();
        pipeline.setPipelineId(30L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "管网", DictService.SEPARATOR))
            .thenReturn("PIPELINE");
        when(pipelineMapper.selectByPipelineName("某管网")).thenReturn(pipeline);
        assertThat(resolver.resolveId("管网", "某管网")).isEqualTo(30L);

        GisOutfall outfall = new GisOutfall();
        outfall.setOutfallId(40L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "排口", DictService.SEPARATOR))
            .thenReturn("OUTFALL");
        when(outfallMapper.selectByOutfallName("某排口")).thenReturn(outfall);
        assertThat(resolver.resolveId("排口", "某排口")).isEqualTo(40L);

        GisEmergencyPool pool = new GisEmergencyPool();
        pool.setPoolId(50L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "应急池", DictService.SEPARATOR))
            .thenReturn("EMERGENCY_POOL");
        when(emergencyPoolMapper.selectByPoolName("某应急池")).thenReturn(pool);
        assertThat(resolver.resolveId("应急池", "某应急池")).isEqualTo(50L);

        GisHydraulicFacility facility = new GisHydraulicFacility();
        facility.setFacilityId(60L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "水利设施", DictService.SEPARATOR))
            .thenReturn("HYDRAULIC_FACILITY");
        when(hydraulicFacilityMapper.selectByFacilityName("某水利设施")).thenReturn(facility);
        assertThat(resolver.resolveId("水利设施", "某水利设施")).isEqualTo(60L);

        GisPipelineNode node = new GisPipelineNode();
        node.setNodeId(70L);
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "管网节点", DictService.SEPARATOR))
            .thenReturn("PIPELINE_NODE");
        when(pipelineNodeMapper.selectByPipelineNodeName("某节点")).thenReturn(node);
        assertThat(resolver.resolveId("管网节点", "某节点")).isEqualTo(70L);
    }

    @Test
    void throwsWhenNameNotFound() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "排水户", DictService.SEPARATOR))
            .thenReturn("ENTERPRISE");
        when(enterpriseMapper.selectByEnterpriseName("不存在排水户")).thenReturn(null);

        assertThatThrownBy(() -> resolver.resolveId("排水户", "不存在排水户"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户不存在：不存在排水户");
    }

    @Test
    void throwsWhenTypeLabelInvalid() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "未知类型", DictService.SEPARATOR))
            .thenReturn(null);

        assertThatThrownBy(() -> resolver.resolveId("未知类型", "某对象"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("所属对象类型不合法");
        verify(enterpriseMapper, never()).selectByEnterpriseName(anyString());
    }

    @Test
    void throwsWhenTypeNotSupportedByNameImport() {
        when(dictService.getDictValue(GisTargetObjectNameResolver.TARGET_TYPE_DICT, "实测点", DictService.SEPARATOR))
            .thenReturn("MEASURE_POINT");

        assertThatThrownBy(() -> resolver.resolveId("实测点", "某实测点"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("暂不支持按名称导入所属对象类型：实测点");
    }

    @Test
    void returnsNullWhenNameOrTypeBlank() {
        assertThat(resolver.resolveId("排水户", "  ")).isNull();
        assertThat(resolver.resolveId("  ", "某排水户")).isNull();
        assertThat(resolver.resolveId(null, "某排水户")).isNull();
        verify(enterpriseMapper, never()).selectByEnterpriseName(anyString());
    }
}

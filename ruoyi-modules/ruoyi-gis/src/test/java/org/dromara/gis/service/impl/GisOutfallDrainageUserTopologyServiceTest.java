package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisOutfallTopologyResult;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.vo.GisEnterpriseBriefVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineFlowLineVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisOutfallTopologyResultMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS排口上游排水户拓扑分析服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisOutfallDrainageUserTopologyServiceTest.TestConfig.class)
class GisOutfallDrainageUserTopologyServiceTest {

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisPipelineMapper pipelineMapper;

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisPipelineNodeMapper pipelineNodeMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisOutfallTopologyResultMapper outfallTopologyResultMapper;

    @Autowired
    private GisOutfallServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisEnterprise.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfallTopologyResult.class);
    }

    @BeforeEach
    void resetMock() {
        reset(outfallMapper, pipelineMapper, enterpriseMapper, pipelineNodeMapper, relationResponseAssembler,
            outfallTopologyResultMapper);
        // 默认候选节点全部真实存在，保持既有BFS行为；防御用例单独覆盖不存在场景
        when(pipelineNodeMapper.selectExistingNodeCodes(anyCollection()))
            .thenAnswer(invocation -> Set.copyOf(invocation.getArgument(0)));
    }

    @Test
    void idTakesPrecedenceWhenBothInputsProvided() {
        GisOutfallVo source = outfall(100L, "OF-ID", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(outfallMapper.selectVoByOutfallCode("OF-CODE")).thenReturn(outfall(101L, "OF-CODE", "N-101"));
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-100"))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, "OF-CODE");

        assertThat(result.getOutfall().getOutfallId()).isEqualTo(100L);
        verify(outfallMapper, never()).selectVoByOutfallCode("OF-CODE");
        verify(relationResponseAssembler).enrichOutfalls(List.of(source));
    }

    @Test
    void codeIsUsedWhenIdIsAbsent() {
        GisOutfallVo source = outfall(101L, "OF-CODE", "N-101");
        when(outfallMapper.selectVoByOutfallCode("OF-CODE")).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-101"))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(null, "OF-CODE");

        assertThat(result.getOutfall().getOutfallId()).isEqualTo(101L);
        verify(outfallMapper, never()).selectVoById(any());
    }

    @Test
    void rejectsMissingIdAndCode() {
        assertThatThrownBy(() -> service.analyzeDrainageUsers(null, " "))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口ID或排口编号至少传入一个");

        assertThatThrownBy(() -> service.analyzeDrainageUsers(null, null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口ID或排口编号至少传入一个");
    }

    @Test
    void idLookupFailureDoesNotFallbackToCode() {
        when(outfallMapper.selectVoById(100L)).thenReturn(null);
        when(outfallMapper.selectVoByOutfallCode("OF-CODE")).thenReturn(outfall(101L, "OF-CODE", "N-101"));

        assertThatThrownBy(() -> service.analyzeDrainageUsers(100L, "OF-CODE"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口不存在");

        verify(outfallMapper, never()).selectVoByOutfallCode("OF-CODE");
    }

    @Test
    void codeLookupFailureReturnsOutfallNotFound() {
        when(outfallMapper.selectVoByOutfallCode("OF-CODE")).thenReturn(null);

        assertThatThrownBy(() -> service.analyzeDrainageUsers(null, "OF-CODE"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口不存在");
    }

    @Test
    void rejectsOutfallWithoutNodeCode() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", null));

        assertThatThrownBy(() -> service.analyzeDrainageUsers(100L, null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口未配置节点编号");
    }

    @Test
    void tracesMultiLevelUpstreamNodesWithForkAndCycle() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-ROOT");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-ROOT")))
            .thenReturn(List.of(pipeline(1L, "PL-01", "N-A", "N-ROOT"), pipeline(2L, "PL-02", "N-B", "N-ROOT")));
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-A", "N-B")))
            .thenReturn(List.of(pipeline(3L, "PL-03", "N-C", "N-A")));
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-C")))
            .thenReturn(List.of(pipeline(4L, "PL-04", "N-ROOT", "N-C")));
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoMapByNodeCodes(anyCollection())).thenReturn(Map.of(
            "N-ROOT", node("N-ROOT", 118.70D, 32.00D),
            "N-A", node("N-A", 118.71D, 32.01D),
            "N-B", node("N-B", 118.72D, 32.02D),
            "N-C", node("N-C", 118.73D, 32.03D)));

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-ROOT", "N-A", "N-B", "N-C");
        assertThat(result.getDrainageUsers()).isEmpty();
        assertThat(result.getTotal()).isZero();
        verify(pipelineMapper, times(3)).selectEnabledByEndNodeCodes(anyList());

        var nodeCodesCaptor = forClass(Collection.class);
        verify(outfallMapper).selectEnabledDrainageUsersByNodeCodes(nodeCodesCaptor.capture());
        assertThat(nodeCodesCaptor.getValue()).containsExactly("N-ROOT", "N-A", "N-B", "N-C");

        assertThat(result.getFlowLines()).extracting(GisPipelineFlowLineVo::getPipelineCode)
            .containsExactly("PL-01", "PL-02", "PL-03", "PL-04");
        GisPipelineFlowLineVo firstLine = result.getFlowLines().getFirst();
        assertThat(firstLine.getStartLongitude()).isEqualTo(118.71D);
        assertThat(firstLine.getStartLatitude()).isEqualTo(32.01D);
        assertThat(firstLine.getEndLongitude()).isEqualTo(118.70D);
        assertThat(firstLine.getEndLatitude()).isEqualTo(32.00D);
        assertThat(firstLine.getTotalLength()).isEqualTo(1200D);
        assertThat(firstLine.getPipeMaterial()).isEqualTo("HDPE");
        assertThat(firstLine.getStartBurialDepth()).isEqualTo(1.2D);
        assertThat(firstLine.getEndBurialDepth()).isEqualTo(2.4D);

        var lineNodeCodesCaptor = forClass(Collection.class);
        verify(pipelineNodeMapper).selectVoMapByNodeCodes(lineNodeCodesCaptor.capture());
        assertThat(lineNodeCodesCaptor.getValue()).containsExactlyInAnyOrder("N-ROOT", "N-A", "N-B", "N-C");
    }

    @Test
    void keepsRootNodeWhenNoUpstreamPipeline() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-100"))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        assertThat(result.getDrainageUsers()).isEmpty();
        assertThat(result.getFlowLines()).isEmpty();
        assertThat(result.getTotal()).isZero();
    }

    @Test
    void ignoresPipelineWithoutStartNode() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-100")))
            .thenReturn(List.of(pipeline(1L, "PL-01", " ", "N-100"), pipeline(2L, "PL-02", null, "N-100")));
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoMapByNodeCodes(anyCollection())).thenReturn(Map.of());

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        verify(pipelineMapper, times(1)).selectEnabledByEndNodeCodes(anyList());
        assertThat(result.getFlowLines()).isEmpty();
    }

    @Test
    void expandsOnlyFromEnabledPipelinesReturnedByMapper() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-ROOT");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        // 禁用管网已被 Mapper 状态条件过滤，模拟其不进入返回列表。
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-ROOT")))
            .thenReturn(List.of(pipeline(1L, "PL-01", "N-A", "N-ROOT")));
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-A"))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoMapByNodeCodes(anyCollection())).thenReturn(Map.of(
            "N-ROOT", node("N-ROOT", 118.70D, 32.00D),
            "N-A", node("N-A", 118.71D, 32.01D)));

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-ROOT", "N-A");
        assertThat(result.getFlowLines()).extracting(GisPipelineFlowLineVo::getPipelineCode)
            .containsExactly("PL-01");
    }

    @Test
    void flowLinesSkipSegmentsWithoutNodeCoordinates() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-ROOT");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-ROOT")))
            .thenReturn(List.of(pipeline(1L, "PL-01", "N-A", "N-ROOT"), pipeline(2L, "PL-02", "N-B", "N-ROOT")));
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-A", "N-B"))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
        // N-B 节点缺失坐标，PL-02 整条线段跳过。
        when(pipelineNodeMapper.selectVoMapByNodeCodes(anyCollection())).thenReturn(Map.of(
            "N-ROOT", node("N-ROOT", 118.70D, 32.00D),
            "N-A", node("N-A", 118.71D, 32.01D)));

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getFlowLines()).extracting(GisPipelineFlowLineVo::getPipelineCode)
            .containsExactly("PL-01");
    }

    @Test
    void collectsEnterpriseTypeOutfallsDeduplicatesAndSkipsMissingEnterprises() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("N-100"))).thenReturn(List.of());
        GisOutfallVo company = outfall(101L, "OF-101", "N-100");
        company.setTargetType(GisOutfallTargetTypeEnum.COMPANY.getCode());
        company.setTargetId(10L);
        GisOutfallVo publicOutfall = outfall(102L, "OF-102", "N-100");
        publicOutfall.setTargetType(GisOutfallTargetTypeEnum.PUBLIC.getCode());
        publicOutfall.setTargetId(11L);
        GisOutfallVo residential = outfall(103L, "OF-103", "N-100");
        residential.setTargetType(GisOutfallTargetTypeEnum.RESIDENTIAL.getCode());
        residential.setTargetId(12L);
        GisOutfallVo duplicate = outfall(104L, "OF-104", "N-100");
        duplicate.setTargetType(GisOutfallTargetTypeEnum.COMPANY.getCode());
        duplicate.setTargetId(10L);
        GisOutfallVo missing = outfall(105L, "OF-105", "N-100");
        missing.setTargetType(GisOutfallTargetTypeEnum.COMPANY.getCode());
        missing.setTargetId(999L);
        GisOutfallVo noTarget = outfall(106L, "OF-106", "N-100");
        noTarget.setTargetType(GisOutfallTargetTypeEnum.COMPANY.getCode());
        noTarget.setTargetId(null);

        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection()))
            .thenReturn(List.of(company, publicOutfall, residential, duplicate, missing, noTarget));
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of(
            enterprise(10L, "ENT-001", "排水户A"),
            enterprise(11L, "ENT-002", "排水户B"),
            enterprise(12L, "ENT-003", "排水户C")));

        GisOutfallDrainageUserAnalysisVo result = service.analyzeDrainageUsers(100L, null);

        assertThat(result.getDrainageUsers()).extracting(GisEnterpriseBriefVo::getEnterpriseId)
            .containsExactly(10L, 11L, 12L);
        assertThat(result.getTotal()).isEqualTo(3L);

        var idsCaptor = forClass(Collection.class);
        verify(enterpriseMapper).selectEnterpriseVoByIds(idsCaptor.capture());
        assertThat(idsCaptor.getValue()).containsExactlyInAnyOrder(10L, 11L, 12L, 999L);

        GisEnterpriseBriefVo first = result.getDrainageUsers().getFirst();
        assertThat(first.getEnterpriseCode()).isEqualTo("ENT-001");
        assertThat(first.getEnterpriseName()).isEqualTo("排水户A");
        assertThat(first.getEnterpriseType()).isEqualTo(GisOutfallTargetTypeEnum.COMPANY.getCode());
        assertThat(first.getDeptId()).isEqualTo(100L);
        assertThat(first.getCoordinateSystem()).isEqualTo("CGCS2000");
        assertThat(first.getBoundaryJson()).isEqualTo("{\"type\":\"Polygon\"}");
        assertThat(first.getLongitude()).isEqualTo(118.7D);
        assertThat(first.getLatitude()).isEqualTo(32.0D);
    }

    @Test
    void pipelineMapperBuildsEnabledEndNodeInCondition() {
        GisPipelineMapper mapper = mock(GisPipelineMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        List<GisPipelineVo> result = mapper.selectEnabledByEndNodeCodes(List.of("N-100", "N-101"));

        assertThat(result).isEmpty();
        var captor = forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertThat(sql).contains("end_node_id IN");
        assertThat(sql).contains("status =");
        assertThat(sql).contains("pipeline_code ASC");
    }

    @Test
    void pipelineMapperSkipsBlankNodeCodesWithoutQuery() {
        GisPipelineMapper mapper = mock(GisPipelineMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        assertThat(mapper.selectEnabledByEndNodeCodes(Arrays.asList(" ", null, ""))).isEmpty();
        assertThat(mapper.selectEnabledByEndNodeCodes(null)).isEmpty();

        verify(mapper, never()).selectVoList(any(Wrapper.class));
    }

    @Test
    void outfallMapperBuildsNodeStatusAndEnterpriseTargetTypeConditions() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        mapper.selectEnabledDrainageUsersByNodeCodes(List.of("N-100"));

        var captor = forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertThat(sql).contains("outfall_node_code IN");
        assertThat(sql).contains("status =");
        assertThat(sql).contains("target_type IN");
        assertThat(sql).contains("outfall_code ASC");
    }

    @Test
    void outfallMapperSkipsBlankNodeCodesWithoutQuery() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        assertThat(mapper.selectEnabledDrainageUsersByNodeCodes(List.of())).isEmpty();
        assertThat(mapper.selectEnabledDrainageUsersByNodeCodes(null)).isEmpty();

        verify(mapper, never()).selectVoList(any(Wrapper.class));
    }

    @Test
    void outfallMapperSelectVoByOutfallCodeTrimsAndReturnsFirstSortedVo() {
        GisOutfallMapper mapper = mock(GisOutfallMapper.class, CALLS_REAL_METHODS);
        GisOutfallVo first = outfall(100L, "OF-001", "N-100");
        GisOutfallVo second = outfall(101L, "OF-002", "N-101");
        doReturn(List.of(first, second)).when(mapper).selectVoList(any(Wrapper.class));

        assertThat(mapper.selectVoByOutfallCode(" OF-001 ")).isSameAs(first);
        assertThat(mapper.selectVoByOutfallCode(null)).isNull();
        assertThat(mapper.selectVoByOutfallCode(" ")).isNull();

        var captor = forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertThat(sql).contains("outfall_code =");
        assertThat(sql).contains("outfall_id ASC");
    }

    @Test
    void enterpriseMapperBuildsIdInConditionAndSorts() {
        GisEnterpriseMapper mapper = mock(GisEnterpriseMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        mapper.selectEnterpriseVoByIds(List.of(10L, 11L));

        var captor = forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertThat(sql).contains("enterprise_id IN");
        assertThat(sql).contains("enterprise_code ASC");
        assertThat(sql).contains("enterprise_name ASC");
        assertThat(sql).contains("enterprise_id ASC");
    }

    @Test
    void enterpriseMapperSkipsEmptyIdsWithoutQuery() {
        GisEnterpriseMapper mapper = mock(GisEnterpriseMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any(Wrapper.class));

        assertThat(mapper.selectEnterpriseVoByIds(List.of())).isEmpty();
        assertThat(mapper.selectEnterpriseVoByIds(null)).isEmpty();

        verify(mapper, never()).selectVoList(any(Wrapper.class));
    }

    private GisOutfallVo outfall(Long outfallId, String outfallCode, String nodeCode) {
        GisOutfallVo vo = new GisOutfallVo();
        vo.setOutfallId(outfallId);
        vo.setOutfallCode(outfallCode);
        vo.setOutfallName("雨水排口" + outfallId);
        vo.setOutfallNodeCode(nodeCode);
        vo.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        return vo;
    }

    private GisPipelineVo pipeline(Long pipelineId, String pipelineCode, String startNodeId, String endNodeId) {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(pipelineId);
        vo.setPipelineCode(pipelineCode);
        vo.setPipelineName("管网" + pipelineCode);
        vo.setStartNodeId(startNodeId);
        vo.setEndNodeId(endNodeId);
        vo.setTotalLength(1200D);
        vo.setPipeMaterial("HDPE");
        vo.setStartBurialDepth(1.2D);
        vo.setEndBurialDepth(2.4D);
        vo.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        return vo;
    }

    private GisPipelineNodeVo node(String nodeCode, Double longitude, Double latitude) {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        vo.setNodeCode(nodeCode);
        vo.setLongitude(longitude);
        vo.setLatitude(latitude);
        return vo;
    }

    private GisEnterpriseVo enterprise(Long enterpriseId, String enterpriseCode, String enterpriseName) {
        GisEnterpriseVo vo = new GisEnterpriseVo();
        vo.setEnterpriseId(enterpriseId);
        vo.setEnterpriseCode(enterpriseCode);
        vo.setEnterpriseName(enterpriseName);
        vo.setEnterpriseType(GisOutfallTargetTypeEnum.COMPANY.getCode());
        vo.setDeptId(100L);
        vo.setCoordinateSystem("CGCS2000");
        vo.setBoundaryJson("{\"type\":\"Polygon\"}");
        vo.setLongitude(118.7D);
        vo.setLatitude(32.0D);
        vo.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisOutfallTopologyResultMapper outfallTopologyResultMapper() {
            return mock(GisOutfallTopologyResultMapper.class);
        }

        @Bean
        GisOutfallTopologyAnalysisService topologyAnalysisService(GisOutfallMapper outfallMapper,
                                                                   GisPipelineMapper pipelineMapper,
                                                                   GisEnterpriseMapper enterpriseMapper,
                                                                   GisPipelineNodeMapper pipelineNodeMapper,
                                                                   GisRelationResponseAssembler relationResponseAssembler,
                                                                   GisOutfallTopologyResultMapper outfallTopologyResultMapper) {
            return new GisOutfallTopologyAnalysisService(outfallTopologyResultMapper, outfallMapper, pipelineMapper,
                enterpriseMapper, pipelineNodeMapper, relationResponseAssembler);
        }

        @Bean
        GisOutfallServiceImpl gisOutfallService(GisOutfallMapper outfallMapper,
                                                GisRelationResponseAssembler relationResponseAssembler,
                                                BusinessCodeService businessCodeService,
                                                GisOutfallTopologyAnalysisService topologyAnalysisService) {
            return new GisOutfallServiceImpl(outfallMapper, relationResponseAssembler, businessCodeService,
                topologyAnalysisService);
        }
    }
}

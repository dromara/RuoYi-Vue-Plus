package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisOutfallTopologyResult;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisOutfallTopologyResultBo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallTopologyResultVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisTopologyAnalyzeStatusEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisOutfallTopologyResultMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS排口拓扑分析结果固化服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisOutfallTopologyAnalysisServiceTest.TestConfig.class)
class GisOutfallTopologyAnalysisServiceTest {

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
    private GisOutfallTopologyResultMapper resultMapper;

    @Autowired
    private GisOutfallTopologyAnalysisService service;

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
            resultMapper);
        // 默认候选节点全部真实存在，保持既有BFS行为；防御用例单独覆盖不存在场景
        when(pipelineNodeMapper.selectExistingNodeCodes(anyCollection()))
            .thenAnswer(invocation -> Set.copyOf(invocation.getArgument(0)));
    }

    @Test
    void analyzeReturnsCachedResultWithoutRealtimeCompute() {
        GisOutfallDrainageUserAnalysisVo cached = new GisOutfallDrainageUserAnalysisVo();
        cached.setOutfall(outfall(100L, "OF-001", "N-100"));
        cached.setNodeCodes(List.of("N-100"));
        cached.setDrainageUsers(List.of());
        cached.setFlowLines(List.of());
        cached.setTotal(0L);
        LocalDateTime analyzeTime = LocalDateTime.of(2026, 9, 9, 10, 0);
        cached.setAnalyzeTime(analyzeTime);
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            JsonUtils.toJsonString(cached), analyzeTime));

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getOutfall().getOutfallId()).isEqualTo(100L);
        assertThat(result.getAnalyzeTime()).isEqualTo(analyzeTime);
        verify(pipelineMapper, never()).selectEnabledByEndNodeCodes(anyCollection());
        verify(resultMapper, never()).insert(any(GisOutfallTopologyResult.class));
        verify(resultMapper, never()).update(any(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void analyzeRejectsWhenRecomputing() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        GisOutfallTopologyResult analyzing = result(GisTopologyAnalyzeStatusEnum.ANALYZING, null,
            LocalDateTime.now());
        when(resultMapper.selectByOutfallId(100L)).thenReturn(analyzing);

        assertThatThrownBy(() -> service.analyze(100L, null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("该排口拓扑分析正在重新计算中，请稍后再试");
        verify(pipelineMapper, never()).selectEnabledByEndNodeCodes(anyCollection());
    }

    @Test
    void analyzeFallsBackWhenAnalyzingRecordStale() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        // 分析开始时间早于陈旧阈值，视为进程崩溃遗留
        GisOutfallTopologyResult stale = result(GisTopologyAnalyzeStatusEnum.ANALYZING, null,
            LocalDateTime.now().minusMinutes(31));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(stale);
        mockRealtimeCompute("N-100");

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        verify(resultMapper).update(any(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void analyzeFallsBackWhenAnalyzingRecordHasNoTime() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.ANALYZING,
            null, null));
        mockRealtimeCompute("N-100");

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
    }

    @Test
    void analyzeFallsBackWhenNoCachedResultAndSavesIt() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(resultMapper.selectByOutfallId(100L)).thenReturn(null);
        mockRealtimeCompute("N-100");

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        assertThat(result.getAnalyzeTime()).isNotNull();
        ArgumentCaptor<GisOutfallTopologyResult> captor = ArgumentCaptor.forClass(GisOutfallTopologyResult.class);
        verify(resultMapper).insert(captor.capture());
        GisOutfallTopologyResult saved = captor.getValue();
        assertThat(saved.getOutfallId()).isEqualTo(100L);
        assertThat(saved.getOutfallCode()).isEqualTo("OF-001");
        assertThat(saved.getAnalyzeStatus()).isEqualTo(GisTopologyAnalyzeStatusEnum.COMPLETED.getCode());
        assertThat(saved.getResultJson()).contains("N-100");
        assertThat(saved.getErrorMsg()).isNull();
    }

    @Test
    void analyzeFallsBackWhenCachedFailed() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.FAILED,
            null, null));
        mockRealtimeCompute("N-100");

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        verify(resultMapper).update(any(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void analyzeFallsBackWhenCompletedJsonBlank() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            " ", null));
        mockRealtimeCompute("N-100");

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        assertThat(result.getNodeCodes()).containsExactly("N-100");
        var wrapperCaptor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(resultMapper).update(any(), wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.COMPLETED.getCode());
    }

    @Test
    void recomputeSingleMarksAnalyzingThenCompleted() {
        GisOutfallVo source = outfall(100L, "OF-001", "N-100");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            "{}", null));
        mockRealtimeCompute("N-100");

        service.recomputeSingle(100L);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(resultMapper, times(2)).update(any(), wrapperCaptor.capture());
        List<LambdaUpdateWrapper> wrappers = wrapperCaptor.getAllValues().stream()
            .peek(wrapper -> wrapper.getSqlSegment())
            .toList();
        assertThat(wrappers.get(0).getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.ANALYZING.getCode());
        assertThat(wrappers.get(1).getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.COMPLETED.getCode());
    }

    @Test
    void recomputeSingleWritesFailedOnComputeError() {
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", null));
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            "{}", null));

        service.recomputeSingle(100L);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(resultMapper, times(2)).update(any(), wrapperCaptor.capture());
        List<LambdaUpdateWrapper> wrappers = wrapperCaptor.getAllValues().stream()
            .peek(wrapper -> wrapper.getSqlSegment())
            .toList();
        assertThat(wrappers.get(1).getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.FAILED.getCode(), "排口未配置节点编号");
    }

    @Test
    void recomputeAllSkipsCompletedOutfallsWhenNotForced() {
        GisOutfall first = new GisOutfall();
        first.setOutfallId(100L);
        first.setOutfallCode("OF-001");
        GisOutfall second = new GisOutfall();
        second.setOutfallId(101L);
        second.setOutfallCode("OF-002");
        when(outfallMapper.selectList(any())).thenReturn(List.of(first, second));
        when(outfallMapper.selectVoById(101L)).thenReturn(outfall(101L, "OF-002", "N-101"));
        when(resultMapper.selectByOutfallId(101L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.FAILED,
            null, null));
        mockRealtimeCompute("N-101");
        // 已分析成功的排口100被跳过
        GisOutfallTopologyResult completed = result(GisTopologyAnalyzeStatusEnum.COMPLETED, "{}", null);
        completed.setOutfallId(100L);
        when(resultMapper.selectList(any())).thenReturn(List.of(completed));

        service.recomputeAll(false);

        // 只重算排口101：1次遗留分析中重置 + 排口101两次状态写（分析中→已完成）
        verify(outfallMapper, never()).selectVoById(100L);
        verify(outfallMapper).selectVoById(101L);
        verify(resultMapper, times(3)).update(any(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void queryResultDetailReturnsCachedAnalysis() {
        GisOutfallDrainageUserAnalysisVo cached = new GisOutfallDrainageUserAnalysisVo();
        cached.setOutfall(outfall(100L, "OF-001", "N-100"));
        cached.setNodeCodes(List.of("N-100"));
        cached.setDrainageUsers(List.of());
        cached.setFlowLines(List.of());
        cached.setTotal(0L);
        LocalDateTime analyzeTime = LocalDateTime.of(2026, 9, 9, 10, 0);
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            JsonUtils.toJsonString(cached), analyzeTime));

        GisOutfallDrainageUserAnalysisVo detail = service.queryResultDetail(100L);

        assertThat(detail.getNodeCodes()).containsExactly("N-100");
        assertThat(detail.getAnalyzeTime()).isEqualTo(analyzeTime);
        verify(pipelineMapper, never()).selectEnabledByEndNodeCodes(anyCollection());
    }

    @Test
    void queryResultDetailRejectsWhenNotAnalyzed() {
        when(resultMapper.selectByOutfallId(100L)).thenReturn(null);

        assertThatThrownBy(() -> service.queryResultDetail(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("该排口尚未进行拓扑分析");
    }

    @Test
    void queryResultDetailRejectsWhenResultUnavailable() {
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.FAILED,
            null, null));

        assertThatThrownBy(() -> service.queryResultDetail(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("该排口拓扑分析结果不可用，请重新分析");
    }

    @Test
    void recomputeAllResetsStaleAnalyzingAndProcessesEnabledOutfalls() {
        GisOutfall first = new GisOutfall();
        first.setOutfallId(100L);
        first.setOutfallCode("OF-001");
        GisOutfall second = new GisOutfall();
        second.setOutfallId(101L);
        second.setOutfallCode("OF-002");
        when(outfallMapper.selectList(any())).thenReturn(List.of(first, second));
        when(outfallMapper.selectVoById(100L)).thenReturn(outfall(100L, "OF-001", "N-100"));
        when(outfallMapper.selectVoById(101L)).thenReturn(outfall(101L, "OF-002", "N-101"));
        when(resultMapper.selectByOutfallId(any())).thenReturn(result(GisTopologyAnalyzeStatusEnum.FAILED,
            null, null));
        mockRealtimeCompute("N-100");
        mockRealtimeCompute("N-101");

        service.recomputeAll(true);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        // 1次遗留分析中重置 + 2个排口各2次状态写（分析中→已完成）
        verify(resultMapper, times(5)).update(any(), wrapperCaptor.capture());
        List<LambdaUpdateWrapper> wrappers = wrapperCaptor.getAllValues().stream()
            .peek(wrapper -> wrapper.getSqlSegment())
            .toList();
        assertThat(wrappers.get(0).getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.ANALYZING.getCode(),
                GisTopologyAnalyzeStatusEnum.FAILED.getCode());
        verify(outfallMapper).selectVoById(100L);
        verify(outfallMapper).selectVoById(101L);
    }

    @Test
    void queryResultPageMergesOutfallAndResult() {
        GisOutfallVo analyzed = outfall(100L, "OF-001", "N-100");
        GisOutfallVo pending = outfall(101L, "OF-002", "N-101");
        Page<GisOutfallVo> page = new Page<>(1, 10);
        page.setRecords(List.of(analyzed, pending));
        page.setTotal(2);
        when(outfallMapper.selectVoPage(any(), any())).thenReturn(page);
        GisOutfallTopologyResult analyzedResult = result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            "{}", LocalDateTime.of(2026, 9, 9, 10, 0));
        when(resultMapper.selectList(any())).thenReturn(List.of(analyzedResult));

        PageQuery pageQuery = new PageQuery();
        pageQuery.setPageNum(1);
        pageQuery.setPageSize(10);
        PageResult<GisOutfallTopologyResultVo> result = service.queryResultPage(null, pageQuery);

        assertThat(result.getTotal()).isEqualTo(2);
        List<GisOutfallTopologyResultVo> rows = List.copyOf(result.getRows());
        assertThat(rows).hasSize(2);
        GisOutfallTopologyResultVo first = rows.get(0);
        assertThat(first.getOutfallCode()).isEqualTo("OF-001");
        assertThat(first.getAnalyzeStatus()).isEqualTo(GisTopologyAnalyzeStatusEnum.COMPLETED.getCode());
        assertThat(first.getAnalyzeTime()).isEqualTo(LocalDateTime.of(2026, 9, 9, 10, 0));
        GisOutfallTopologyResultVo second = rows.get(1);
        assertThat(second.getAnalyzeStatus()).isNull();
        assertThat(second.getAnalyzeTime()).isNull();
    }

    @Test
    void queryResultPageFiltersOutfallsWithoutResultWhenStatusNone() {
        GisOutfallTopologyResult analyzedResult = result(GisTopologyAnalyzeStatusEnum.COMPLETED,
            "{}", null);
        analyzedResult.setOutfallId(100L);
        when(resultMapper.selectList(any())).thenReturn(List.of(analyzedResult));
        when(outfallMapper.selectVoPage(any(), any())).thenReturn(new Page<>(1, 10));

        GisOutfallTopologyResultBo bo = new GisOutfallTopologyResultBo();
        bo.setAnalyzeStatus("NONE");
        PageQuery pageQuery = new PageQuery();
        pageQuery.setPageNum(1);
        pageQuery.setPageSize(10);
        service.queryResultPage(bo, pageQuery);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(outfallMapper).selectVoPage(any(), wrapperCaptor.capture());
        LambdaQueryWrapper<GisOutfall> wrapper = wrapperCaptor.getValue();
        wrapper.getSqlSegment();
        assertThat(wrapper.getParamNameValuePairs().values()).contains(100L);
        assertThat(wrapper.getSqlSegment()).containsIgnoringCase("not in");
    }

    @Test
    void queryResultPageFiltersByConcreteStatus() {
        GisOutfallTopologyResult analyzingResult = result(GisTopologyAnalyzeStatusEnum.ANALYZING,
            null, null);
        analyzingResult.setOutfallId(101L);
        when(resultMapper.selectList(any())).thenReturn(List.of(analyzingResult));
        when(outfallMapper.selectVoPage(any(), any())).thenReturn(new Page<>(1, 10));

        GisOutfallTopologyResultBo bo = new GisOutfallTopologyResultBo();
        bo.setAnalyzeStatus(GisTopologyAnalyzeStatusEnum.ANALYZING.getCode());
        PageQuery pageQuery = new PageQuery();
        pageQuery.setPageNum(1);
        pageQuery.setPageSize(10);
        service.queryResultPage(bo, pageQuery);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(outfallMapper).selectVoPage(any(), wrapperCaptor.capture());
        LambdaQueryWrapper<GisOutfall> wrapper = wrapperCaptor.getValue();
        wrapper.getSqlSegment();
        assertThat(wrapper.getParamNameValuePairs().values()).contains(101L);

        var resultWrapperCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(resultMapper).selectList(resultWrapperCaptor.capture());
        LambdaQueryWrapper<GisOutfallTopologyResult> resultWrapper = resultWrapperCaptor.getValue();
        resultWrapper.getSqlSegment();
        assertThat(resultWrapper.getParamNameValuePairs().values())
            .contains(GisTopologyAnalyzeStatusEnum.ANALYZING.getCode());
    }

    @Test
    void queryResultPageWithEmptyStatusMatchReturnsNoOutfall() {
        when(resultMapper.selectList(any())).thenReturn(List.of());
        when(outfallMapper.selectVoPage(any(), any())).thenReturn(new Page<>(1, 10));

        GisOutfallTopologyResultBo bo = new GisOutfallTopologyResultBo();
        bo.setAnalyzeStatus(GisTopologyAnalyzeStatusEnum.FAILED.getCode());
        PageQuery pageQuery = new PageQuery();
        pageQuery.setPageNum(1);
        pageQuery.setPageSize(10);
        service.queryResultPage(bo, pageQuery);

        var wrapperCaptor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(outfallMapper).selectVoPage(any(), wrapperCaptor.capture());
        LambdaQueryWrapper<GisOutfall> wrapper = wrapperCaptor.getValue();
        wrapper.getSqlSegment();
        assertThat(wrapper.getParamNameValuePairs().values()).contains(-1L);
    }

    @Test
    void triggerRecomputeAllRejectsWhenLockHeld() {
        try (MockedStatic<RedisUtils> redisUtils = mockStatic(RedisUtils.class)) {
            redisUtils.when(() -> RedisUtils.setObjectIfAbsent(anyString(), any(), any())).thenReturn(false);

            assertThatThrownBy(() -> service.triggerRecomputeAll(true))
                .isInstanceOf(ServiceException.class)
                .hasMessage("全量排口拓扑重算正在进行中，请勿重复触发");
        }
    }

    @Test
    void triggerRecomputeOneRejectsWhenOutfallMissing() {
        when(outfallMapper.selectById(100L)).thenReturn(null);

        assertThatThrownBy(() -> service.triggerRecomputeOne(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口不存在");
    }

    @Test
    void triggerRecomputeOneRejectsWhenGlobalRecomputeRunning() {
        GisOutfall outfall = new GisOutfall();
        outfall.setOutfallId(100L);
        when(outfallMapper.selectById(100L)).thenReturn(outfall);
        try (MockedStatic<RedisUtils> redisUtils = mockStatic(RedisUtils.class)) {
            redisUtils.when(() -> RedisUtils.isExistsObject(anyString())).thenReturn(true);

            assertThatThrownBy(() -> service.triggerRecomputeOne(100L))
                .isInstanceOf(ServiceException.class)
                .hasMessage("全量排口拓扑重算正在进行中，请稍后再试");
        }
    }

    @Test
    void triggerRecomputeOneRejectsWhenOutfallAnalyzing() {
        GisOutfall outfall = new GisOutfall();
        outfall.setOutfallId(100L);
        when(outfallMapper.selectById(100L)).thenReturn(outfall);
        when(resultMapper.selectByOutfallId(100L)).thenReturn(result(GisTopologyAnalyzeStatusEnum.ANALYZING,
            null, LocalDateTime.now()));
        try (MockedStatic<RedisUtils> redisUtils = mockStatic(RedisUtils.class)) {
            redisUtils.when(() -> RedisUtils.isExistsObject(anyString())).thenReturn(false);

            assertThatThrownBy(() -> service.triggerRecomputeOne(100L))
                .isInstanceOf(ServiceException.class)
                .hasMessage("该排口拓扑分析正在重新计算中，请稍后再试");
        }
    }

    /**
     * 模拟实时计算链路：起点节点无上游管网、无排水户、无流向线。
     *
     * @param rootNodeCode 起点节点编号
     */
    @Test
    void analyzeStopsAtPlaceholderNodeMissingFromNodeTable() {
        GisOutfallVo source = outfall(100L, "OF-001", "Y075107");
        when(outfallMapper.selectVoById(100L)).thenReturn(source);
        when(resultMapper.selectByOutfallId(100L)).thenReturn(null);
        // 第一层：唯一上游管线的起点是导入占位符“<空>”
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of("Y075107")))
            .thenReturn(List.of(pipeline(1L, "<空>_Y075107", "<空>", "Y075107")));
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
        when(pipelineNodeMapper.selectVoMapByNodeCodes(anyCollection())).thenReturn(Map.of());
        // 节点表中不存在“<空>”节点
        when(pipelineNodeMapper.selectExistingNodeCodes(anyCollection())).thenReturn(Set.of());

        GisOutfallDrainageUserAnalysisVo result = service.analyze(100L, null);

        // 幽灵编号被拦截：不进入节点集合，不触发下一层追溯（否则会拉进全库587条终点为“<空>”的无关管网）
        assertThat(result.getNodeCodes()).containsExactly("Y075107");
        verify(pipelineMapper, times(1)).selectEnabledByEndNodeCodes(anyCollection());
    }

    /**
     * 构造管网视图对象。
     *
     * @param pipelineId   管网ID
     * @param pipelineCode 管网编号
     * @param startNodeId  起点节点编号
     * @param endNodeId    终点节点编号
     * @return 管网视图对象
     */
    private GisPipelineVo pipeline(Long pipelineId, String pipelineCode, String startNodeId, String endNodeId) {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(pipelineId);
        vo.setPipelineCode(pipelineCode);
        vo.setStartNodeId(startNodeId);
        vo.setEndNodeId(endNodeId);
        return vo;
    }

    private void mockRealtimeCompute(String rootNodeCode) {
        when(pipelineMapper.selectEnabledByEndNodeCodes(List.of(rootNodeCode))).thenReturn(List.of());
        when(outfallMapper.selectEnabledDrainageUsersByNodeCodes(anyCollection())).thenReturn(List.of());
        when(enterpriseMapper.selectEnterpriseVoByIds(anyCollection())).thenReturn(List.of());
    }

    /**
     * 构造排口视图对象。
     *
     * @param outfallId       排口ID
     * @param outfallCode     排口编号
     * @param outfallNodeCode 排口节点编号
     * @return 排口视图对象
     */
    private GisOutfallVo outfall(Long outfallId, String outfallCode, String outfallNodeCode) {
        GisOutfallVo vo = new GisOutfallVo();
        vo.setOutfallId(outfallId);
        vo.setOutfallCode(outfallCode);
        vo.setOutfallNodeCode(outfallNodeCode);
        return vo;
    }

    /**
     * 构造结果固化记录。
     *
     * @param status      分析状态
     * @param resultJson  分析结果JSON
     * @param analyzeTime 分析完成时间
     * @return 结果固化记录
     */
    private GisOutfallTopologyResult result(GisTopologyAnalyzeStatusEnum status, String resultJson,
                                            LocalDateTime analyzeTime) {
        GisOutfallTopologyResult result = new GisOutfallTopologyResult();
        result.setOutfallId(100L);
        result.setOutfallCode("OF-001");
        result.setAnalyzeStatus(status.getCode());
        result.setResultJson(resultJson);
        result.setAnalyzeTime(analyzeTime);
        return result;
    }

    @Configuration
    static class TestConfig {

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        RedissonClient redissonClient() {
            return mock(RedissonClient.class);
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
    }
}

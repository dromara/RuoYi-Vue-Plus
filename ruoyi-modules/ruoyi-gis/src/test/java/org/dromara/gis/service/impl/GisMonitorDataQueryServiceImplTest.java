package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS监测数据查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMonitorDataQueryServiceImplTest {

    private GisMonitorDataHistoryMapper historyMapper;
    private GisMonitorDataLatestMapper latestMapper;
    private GisMonitorDataHistoryServiceImpl historyService;
    private GisMonitorDataLatestServiceImpl latestService;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataHistory.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataLatest.class);
        historyMapper = mock(GisMonitorDataHistoryMapper.class);
        latestMapper = mock(GisMonitorDataLatestMapper.class);
        historyService = new GisMonitorDataHistoryServiceImpl(historyMapper);
        latestService = new GisMonitorDataLatestServiceImpl(latestMapper);
        reset(historyMapper, latestMapper);
    }

    /**
     * 历史数据查询支持所属企业和采集时间范围。
     */
    @Test
    void historyQueryFiltersByEnterpriseAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 15, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 15, 10, 0);
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setEnterpriseId(200L);
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);
        when(historyMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        historyService.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataHistory>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(historyMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisMonitorDataHistory> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertThat(sqlSegment).contains("enterprise_id", "collect_time");
        assertThat(params).containsValue(200L).containsValue(beginTime).containsValue(endTime);
    }

    /**
     * 最新数据查询支持所属企业和采集时间范围。
     */
    @Test
    void latestQueryFiltersByEnterpriseAndCollectTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 15, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 15, 10, 0);
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setEnterpriseId(200L);
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);
        when(latestMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        latestService.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertThat(sqlSegment).contains("enterprise_id", "collect_time");
        assertThat(params).containsValue(200L).containsValue(beginTime).containsValue(endTime);
    }
}

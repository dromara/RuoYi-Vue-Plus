package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TDengine历史监测数据存储测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTdengineMonitorDataHistoryStoreTest {

    private GisMonitorDataHistoryTaosMapper historyMapper;
    private GisMonitorDataHistoryTaosService taosService;
    private GisTdengineMonitorDataHistoryStore store;

    /** 初始化测试对象。 */
    @BeforeEach
    void setUp() {
        historyMapper = mock(GisMonitorDataHistoryTaosMapper.class);
        taosService = mock(GisMonitorDataHistoryTaosService.class);
        store = new GisTdengineMonitorDataHistoryStore(historyMapper, taosService);
    }

    /** Taos实体批量写入应委托通用Taos服务。 */
    @Test
    void insertBatchDelegatesToCommonTaosService() {
        List<GisMonitorDataHistoryTaos> rows = List.of(
            GisMonitorDataHistoryTaos.from(history(), "DEV-001"));

        store.insertBatch(rows);

        verify(taosService).insertBatch(rows);
    }

    /** 启动初始化应只委托通用Taos服务一次。 */
    @Test
    void runInitializesCommonTaosServiceOnce() throws Exception {
        store.run(null);
        store.run(null);

        verify(taosService, times(1)).initialize();
    }

    /** Taos实体应保持现有超级表列、空值和转义契约。 */
    @Test
    void taosEntityPreservesHistoryStableSqlContract() {
        GisMonitorDataHistory history = history();
        history.setMetricName("流量'O");
        history.setMetricUnit(null);
        GisMonitorDataHistoryTaos row = GisMonitorDataHistoryTaos.from(history, "DEV-001");

        row.init(row);

        assertThat(row.getCreateValues())
            .startsWith("(collect_time timestamp, history_id bigint composite key")
            .contains("metric_value_raw varchar(128)")
            .contains("tags (device_code varchar(64), metric_code varchar(64))");
        assertThat(row.getInsertValue())
            .startsWith("(collect_time, history_id, device_id")
            .contains("values (1787198400000, 1001, 21, 12.5, '12.5', '流量''O', NULL")
            .doesNotContain("'null'");
        assertThat(row.getInsertTag())
            .isEqualTo("(device_code, metric_code) tags ('DEV-001', 'FLOW')");
    }

    /** 后台历史查询应原样返回Mapper结果并传递分页参数。 */
    @Test
    void queryHistoryDelegatesToTaosMapper() {
        GisMonitorDataHistoryBo query = new GisMonitorDataHistoryBo();
        List<GisMonitorDataHistoryVo> expected = List.of(historyVo());
        when(historyMapper.selectHistory(query, List.of("DEV-001"), 20, 10)).thenReturn(expected);
        when(historyMapper.countHistory(query, List.of("DEV-001"))).thenReturn(1L);

        assertThat(store.queryHistory(query, List.of("DEV-001"), 20, 10)).isSameAs(expected);
        assertThat(store.countHistory(query, List.of("DEV-001"))).isEqualTo(1L);
    }

    /** 后台历史查询应把params中的字符串时间归一化为LocalDateTime再交给Mapper。 */
    @Test
    void queryHistoryNormalizesStringTimeParams() {
        GisMonitorDataHistoryBo query = new GisMonitorDataHistoryBo();
        query.getParams().put("beginTime", "2025-08-01 00:00:00");
        query.getParams().put("endTime", "2027-08-01 00:00:00");
        List<GisMonitorDataHistoryVo> expected = List.of(historyVo());
        when(historyMapper.selectHistory(query, List.of("DEV-001"), 20, 10)).thenReturn(expected);
        when(historyMapper.countHistory(query, List.of("DEV-001"))).thenReturn(1L);

        assertThat(store.queryHistory(query, List.of("DEV-001"), 20, 10)).isSameAs(expected);
        assertThat(store.countHistory(query, List.of("DEV-001"))).isEqualTo(1L);

        assertThat(query.getParams().get("beginTime")).isEqualTo(LocalDateTime.of(2025, 8, 1, 0, 0, 0));
        assertThat(query.getParams().get("endTime")).isEqualTo(LocalDateTime.of(2027, 8, 1, 0, 0, 0));
    }

    /** 设备历史、聚合和计数应委托Mapper并保留结束时间边界参数。 */
    @Test
    void deviceQueriesDelegateToTaosMapper() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 8, 20, 0, 0);
        LocalDateTime endTime = beginTime.plusDays(1);
        List<GisMonitorDataHistoryVo> expected = List.of(historyVo());
        when(historyMapper.selectDeviceHistory("DEV-001", "FLOW", beginTime, endTime, 10, 20))
            .thenReturn(expected);
        when(historyMapper.selectDeviceAverage("DEV-001", "FLOW", "HOUR", beginTime, endTime))
            .thenReturn(expected);
        when(historyMapper.countDeviceHistory("DEV-001", "FLOW", beginTime, endTime)).thenReturn(3L);

        assertThat(store.queryDeviceHistory("DEV-001", "FLOW", "MINUTE", beginTime, endTime, 10, 20))
            .isSameAs(expected);
        assertThat(store.queryDeviceAverage("DEV-001", "FLOW", "HOUR", beginTime, endTime))
            .isSameAs(expected);
        assertThat(store.countDeviceHistory("DEV-001", "FLOW", beginTime, endTime)).isEqualTo(3L);
    }

    /** 时间桶查询应委托Mapper。 */
    @Test
    void bucketQueryDelegatesToTaosMapper() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 8, 20, 10, 0);
        LocalDateTime endTime = beginTime.plusHours(1);
        List<GisMonitorDataHistoryVo> expected = List.of(historyVo());
        when(historyMapper.selectBucket("DEV-001", "FLOW", beginTime, endTime)).thenReturn(expected);

        assertThat(store.queryBucket("DEV-001", "FLOW", beginTime, endTime)).isSameAs(expected);
    }

    /** 看板和目标查询应委托Mapper，今日超标时间范围为当天左闭右开。 */
    @Test
    void dashboardAndTargetQueriesDelegateToTaosMapper() {
        GisDashboardQueryBo query = new GisDashboardQueryBo();
        List<GisDashboardChartItemVo> rank = List.of(new GisDashboardChartItemVo());
        List<GisMonitorDataHistoryVo> targetRows = List.of(historyVo());
        when(historyMapper.sumMetricValue("FLOW", query)).thenReturn(12.5D);
        when(historyMapper.selectDrainageRank(query)).thenReturn(rank);
        when(historyMapper.selectTargetHistory("OUTFALL", 1001L)).thenReturn(targetRows);
        when(historyMapper.countExceeded(any(LocalDateTime.class), any(LocalDateTime.class), same(query)))
            .thenReturn(2L);

        assertThat(store.sumMetricValue("FLOW", query)).isEqualTo(12.5D);
        assertThat(store.selectDrainageRank(query)).isSameAs(rank);
        assertThat(store.queryTarget("OUTFALL", 1001L)).isSameAs(targetRows);
        assertThat(store.countExceededToday(query)).isEqualTo(2L);
        ArgumentCaptor<LocalDateTime> beginCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(historyMapper).countExceeded(beginCaptor.capture(), endCaptor.capture(), same(query));
        assertThat(beginCaptor.getValue().toLocalTime()).isEqualTo(java.time.LocalTime.MIDNIGHT);
        assertThat(endCaptor.getValue()).isEqualTo(beginCaptor.getValue().plusDays(1));
    }

    /** 空设备或空指标查询应短路，不访问Mapper。 */
    @Test
    void invalidDeviceQueriesReturnEmptyWithoutMapperAccess() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 8, 20, 0, 0);
        LocalDateTime endTime = beginTime.plusDays(1);

        assertThat(store.queryDeviceHistory(" ", "FLOW", "MINUTE", beginTime, endTime, 0, 10)).isEmpty();
        assertThat(store.queryDeviceAverage(null, "FLOW", "HOUR", beginTime, endTime)).isEmpty();
        assertThat(store.queryBucket("DEV-001", "", beginTime, endTime)).isEmpty();
        assertThat(store.countDeviceHistory("", "FLOW", beginTime, endTime)).isZero();
        verify(historyMapper, never()).selectDeviceHistory(" ", "FLOW", beginTime, endTime, 0, 10);
        verify(historyMapper, never()).selectDeviceAverage(null, "FLOW", "HOUR", beginTime, endTime);
        verify(historyMapper, never()).selectBucket("DEV-001", "", beginTime, endTime);
    }

    /** 构造一条历史监测数据视图。 */
    private GisMonitorDataHistoryVo historyVo() {
        GisMonitorDataHistoryVo history = new GisMonitorDataHistoryVo();
        history.setHistoryId(1001L);
        history.setDeviceId(21L);
        history.setMetricCode("FLOW");
        history.setMetricValue("12.5");
        history.setCollectTime(LocalDateTime.of(2026, 8, 20, 12, 0));
        return history;
    }

    /** 构造一条历史监测数据。 */
    private GisMonitorDataHistory history() {
        GisMonitorDataHistory history = new GisMonitorDataHistory();
        history.setHistoryId(1001L);
        history.setDeviceId(21L);
        history.setMetricCode("FLOW");
        history.setMetricValue("12.5");
        history.setCollectTime(LocalDateTime.of(2026, 8, 20, 12, 0));
        return history;
    }
}

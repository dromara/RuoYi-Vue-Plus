package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    private JdbcTemplate jdbcTemplate;
    private GisMonitorDataHistoryTaosService taosService;
    private GisTdengineMonitorDataHistoryStore store;

    /** 初始化测试对象。 */
    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        taosService = mock(GisMonitorDataHistoryTaosService.class);
        store = new GisTdengineMonitorDataHistoryStore(jdbcTemplate, taosService);
    }

    /** Taos实体批量写入应委托通用Taos服务。 */
    @Test
    void insertBatchDelegatesToCommonTaosService() {
        List<GisMonitorDataHistoryTaos> rows = List.of(
            GisMonitorDataHistoryTaos.from(history(), "DEV-001"));

        store.insertBatch(rows);

        verify(taosService).insertBatch(rows);
        verify(jdbcTemplate, never()).execute(anyString());
        verify(jdbcTemplate, never()).update(anyString());
    }

    /** 启动初始化应只委托通用Taos服务一次。 */
    @Test
    void runInitializesCommonTaosServiceOnce() throws Exception {
        store.run(null);
        store.run(null);

        verify(taosService, times(1)).initialize();
        verify(jdbcTemplate, never()).execute(anyString());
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

    /** 聚合查询应按指标编码分区，避免不同指标混合求平均。 */
    @Test
    @SuppressWarnings("unchecked")
    void queryDeviceAveragePartitionsByMetricCode() {
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(List.of());
        LocalDateTime beginTime = LocalDateTime.of(2026, 8, 20, 0, 0);
        LocalDateTime endTime = beginTime.plusDays(1);

        List<GisMonitorDataHistoryVo> rows = store.queryDeviceAverage(
            "DEV-001", null, "HOUR", beginTime, endTime);

        assertThat(rows).isEmpty();
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(sqlCaptor.capture(), any(RowMapper.class), any(Object[].class));
        assertThat(sqlCaptor.getValue())
            .contains("last(device_id)")
            .contains("collect_time <= ?")
            .contains("partition by metric_code interval(1h)")
            .contains("order by _wstart desc, metric_code");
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

package org.dromara.gis.service.impl;

import org.dromara.gis.config.GisTdengineProperties;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
    private GisTdengineProperties properties;
    private GisTdengineMonitorDataHistoryStore store;

    /** 初始化测试对象。 */
    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        properties = new GisTdengineProperties();
        store = new GisTdengineMonitorDataHistoryStore(jdbcTemplate, properties);
    }

    /** 空设备编码不应尝试写入TDengine。 */
    @Test
    void writeSkipsBlankDeviceCode() {
        GisMonitorDataHistory history = history();

        store.insertBatch(List.of(GisMonitorDataHistoryTaos.from(history, " ")));

        verify(jdbcTemplate, never()).execute(anyString());
        verify(jdbcTemplate, never()).update(anyString());
    }

    /** 启动时应创建数据库和超级表。 */
    @Test
    void runCreatesDatabaseAndStable() throws Exception {
        store.run(null);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate, org.mockito.Mockito.times(2)).execute(sqlCaptor.capture());
        assertThat(sqlCaptor.getAllValues().get(0))
            .isEqualTo("create database if not exists gis");
        assertThat(sqlCaptor.getAllValues().get(1))
            .contains("create stable if not exists gis.gis_monitor_history")
            .contains("history_id bigint composite key")
            .contains("tags (device_code varchar(64), metric_code varchar(64))");
    }

    /** 同一设备指标的历史记录应合并为一条TDengine批量写入SQL。 */
    @Test
    void insertBatchGroupsRowsIntoOneChildTableInsert() {
        GisMonitorDataHistory first = history();
        GisMonitorDataHistory second = history();
        second.setHistoryId(1002L);
        second.setCollectTime(first.getCollectTime().plusSeconds(10));

        store.insertBatch(List.of(
            GisMonitorDataHistoryTaos.from(first, "DEV-001"),
            GisMonitorDataHistoryTaos.from(second, "DEV-001")));

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).update(sqlCaptor.capture());
        assertThat(sqlCaptor.getValue())
            .startsWith("insert into gis.gis_mh_")
            .contains(" using gis.gis_monitor_history")
            .contains("(device_code, metric_code) tags ('DEV-001', 'FLOW')")
            .contains("(collect_time, history_id, device_id")
            .contains("values ('2026-08-20 12:00:00.000', 1001, 21")
            .contains(", ('2026-08-20 12:00:10.000', 1002, 21")
            .doesNotContain("?")
            .doesNotContain("create table");
        verify(jdbcTemplate, never()).execute(anyString());
    }

    /** 单个子表超过1000行时应拆分批次，避免单条SQL过大。 */
    @Test
    void insertBatchSplitsEachChildTableAtOneThousandRows() {
        List<GisMonitorDataHistory> histories = new ArrayList<>();
        for (int index = 0; index < 1001; index++) {
            GisMonitorDataHistory row = history();
            row.setHistoryId(1000L + index);
            row.setCollectTime(row.getCollectTime().plusSeconds(index));
            histories.add(row);
        }

        store.insertBatch(histories.stream()
            .map(history -> GisMonitorDataHistoryTaos.from(history, "DEV-001"))
            .toList());

        verify(jdbcTemplate, org.mockito.Mockito.times(2)).update(anyString());
    }

    /** Taos实体批量入口应按实体子表名称分组。 */
    @Test
    void insertBatchGroupsTaosEntitiesByTableName() {
        GisMonitorDataHistoryTaos first = GisMonitorDataHistoryTaos.from(history(), "DEV-001");
        GisMonitorDataHistory otherHistory = history();
        otherHistory.setMetricCode("PH");
        GisMonitorDataHistoryTaos second = GisMonitorDataHistoryTaos.from(otherHistory, "DEV-002");

        store.insertBatch(List.of(first, second));

        verify(jdbcTemplate, org.mockito.Mockito.times(2)).update(anyString());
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

    /** 非法数据库标识符必须在拼接SQL前被拒绝。 */
    @Test
    void writeRejectsInvalidDatabaseIdentifier() {
        properties.setDatabase("gis;drop");

        GisMonitorDataHistoryTaos row = GisMonitorDataHistoryTaos.from(history(), "DEV-001");
        assertThatThrownBy(() -> store.insertBatch(List.of(row)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("TDengine数据库名称不合法");

        verify(jdbcTemplate, never()).execute(anyString());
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

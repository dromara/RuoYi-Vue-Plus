package org.dromara.gis.service.impl;

import org.dromara.gis.config.GisMonitorHistoryMigrationProperties;
import org.dromara.gis.domain.GisMonitorHistoryMigration;
import org.dromara.gis.domain.param.GisMonitorDataHistoryMigrationRow;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationResult;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationSnapshot;
import org.dromara.gis.mapper.GisMonitorDataHistoryMigrationSourceMapper;
import org.dromara.gis.mapper.GisMonitorHistoryMigrationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * GIS历史监测数据迁移服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryMigrationServiceImplTest {

    private GisMonitorHistoryMigrationMapper stateMapper;
    private GisMonitorDataHistoryMigrationSourceMapper sourceMapper;
    private GisTdengineMonitorDataHistoryStore tdengineStore;
    private GisMonitorHistoryMigrationProperties properties;
    private GisMonitorHistoryMigrationServiceImpl service;

    /** 初始化测试对象。 */
    @BeforeEach
    void setUp() {
        stateMapper = mock(GisMonitorHistoryMigrationMapper.class);
        sourceMapper = mock(GisMonitorDataHistoryMigrationSourceMapper.class);
        tdengineStore = mock(GisTdengineMonitorDataHistoryStore.class);
        properties = new GisMonitorHistoryMigrationProperties();
        properties.setEnabled(true);
        properties.setBatchSize(2);
        service = new GisMonitorHistoryMigrationServiceImpl(stateMapper, sourceMapper, tdengineStore, properties);
    }

    @Test
    void freshRunWritesEverySnapshotRowAndAdvancesCursorAfterEachSuccessfulBatch() {
        when(stateMapper.selectByMigrationKey(anyString())).thenReturn(null);
        when(tdengineStore.countHistory(isNull(), isNull())).thenReturn(100L, 103L);
        when(sourceMapper.selectSourceSnapshot()).thenReturn(snapshot(3L, 3L, 0L));
        when(sourceMapper.selectAfterHistoryId(0L, 3L, 2)).thenReturn(List.of(row(1L), row(2L)));
        when(sourceMapper.selectAfterHistoryId(2L, 3L, 2)).thenReturn(List.of(row(3L)));
        when(sourceMapper.selectAfterHistoryId(3L, 3L, 2)).thenReturn(List.of());

        GisMonitorHistoryMigrationResult result = service.execute();

        ArgumentCaptor<GisMonitorHistoryMigration> stateCaptor =
            ArgumentCaptor.forClass(GisMonitorHistoryMigration.class);
        verify(stateMapper).insertState(stateCaptor.capture());
        GisMonitorHistoryMigration initialState = stateCaptor.getValue();
        assertThat(initialState.getStatus()).isEqualTo("RUNNING");
        assertThat(initialState.getSourceTotal()).isEqualTo(3L);
        assertThat(initialState.getSourceMaxHistoryId()).isEqualTo(3L);
        assertThat(initialState.getMigratedCount()).isZero();
        assertThat(initialState.getLastHistoryId()).isZero();
        assertThat(initialState.getTargetBeforeCount()).isEqualTo(100L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GisMonitorDataHistoryTaos>> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(tdengineStore, org.mockito.Mockito.times(2)).insertBatch(batchCaptor.capture());
        assertThat(batchCaptor.getAllValues().get(0))
            .extracting(GisMonitorDataHistoryTaos::getHistoryId)
            .containsExactly(1L, 2L);
        assertThat(batchCaptor.getAllValues().get(0))
            .extracting(GisMonitorDataHistoryTaos::getDeviceCode)
            .containsOnly("DEV-001");

        InOrder progressOrder = inOrder(tdengineStore, stateMapper);
        progressOrder.verify(tdengineStore).insertBatch(anyList());
        progressOrder.verify(stateMapper).updateProgress(
            org.mockito.ArgumentMatchers.eq(initialState.getMigrationId()),
            org.mockito.ArgumentMatchers.eq(2L),
            org.mockito.ArgumentMatchers.eq(2L));
        progressOrder.verify(tdengineStore).insertBatch(anyList());
        progressOrder.verify(stateMapper).updateProgress(
            org.mockito.ArgumentMatchers.eq(initialState.getMigrationId()),
            org.mockito.ArgumentMatchers.eq(3L),
            org.mockito.ArgumentMatchers.eq(3L));
        verify(stateMapper).markSuccess(org.mockito.ArgumentMatchers.eq(initialState.getMigrationId()),
            org.mockito.ArgumentMatchers.eq(103L),
            org.mockito.ArgumentMatchers.any(LocalDateTime.class));
        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getSourceTotal()).isEqualTo(3L);
        assertThat(result.getMigratedCount()).isEqualTo(3L);
        assertThat(result.getLastHistoryId()).isEqualTo(3L);
        assertThat(result.getErrorMessage()).isNull();
    }

    @Test
    void tdengineFailureMarksStateFailedWithoutAdvancingCursorOrReadingNextPage() {
        when(stateMapper.selectByMigrationKey(anyString())).thenReturn(null);
        when(tdengineStore.countHistory(isNull(), isNull())).thenReturn(100L);
        when(sourceMapper.selectSourceSnapshot()).thenReturn(snapshot(2L, 2L, 0L));
        when(sourceMapper.selectAfterHistoryId(0L, 2L, 2)).thenReturn(List.of(row(1L), row(2L)));
        org.mockito.Mockito.doThrow(new IllegalStateException("TDengine写入失败"))
            .when(tdengineStore).insertBatch(anyList());

        assertThatThrownBy(service::execute)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("TDengine写入失败");

        ArgumentCaptor<GisMonitorHistoryMigration> stateCaptor =
            ArgumentCaptor.forClass(GisMonitorHistoryMigration.class);
        verify(stateMapper).insertState(stateCaptor.capture());
        GisMonitorHistoryMigration initialState = stateCaptor.getValue();
        verify(stateMapper, never()).updateProgress(
            org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyLong());
        verify(stateMapper).markFailed(org.mockito.ArgumentMatchers.eq(initialState.getMigrationId()),
            org.mockito.ArgumentMatchers.contains("TDengine写入失败"),
            org.mockito.ArgumentMatchers.any(LocalDateTime.class));
        verify(sourceMapper).selectAfterHistoryId(0L, 2L, 2);
        verify(sourceMapper, never()).selectAfterHistoryId(2L, 2L, 2);
        assertThat(initialState.getLastHistoryId()).isZero();
        assertThat(initialState.getMigratedCount()).isZero();
    }

    @Test
    void successfulStateIsNoOp() {
        GisMonitorHistoryMigration state = state("SUCCESS", 10L, 10L, 10L, 10L, 200L);
        state.setTargetAfterCount(210L);
        when(stateMapper.selectByMigrationKey(anyString())).thenReturn(state);

        GisMonitorHistoryMigrationResult result = service.execute();

        assertThat(result.getStatus()).isEqualTo("SUCCESS");
        assertThat(result.getMigratedCount()).isEqualTo(10L);
        assertThat(result.getLastHistoryId()).isEqualTo(10L);
        verifyNoInteractions(sourceMapper, tdengineStore);
        verify(stateMapper, never()).updateProgress(
            org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void failedStateResumesStoredCursorWithoutResettingToConfiguredStart() {
        properties.setStartHistoryId(0L);
        GisMonitorHistoryMigration state = state("FAILED", 10L, 3L, 3L, 1L, 100L);
        when(stateMapper.selectByMigrationKey(anyString())).thenReturn(state);
        when(sourceMapper.selectAfterHistoryId(1L, 3L, 2)).thenReturn(List.of(row(2L), row(3L)));
        when(sourceMapper.selectAfterHistoryId(3L, 3L, 2)).thenReturn(List.of());
        when(tdengineStore.countHistory(isNull(), isNull())).thenReturn(103L);

        GisMonitorHistoryMigrationResult result = service.execute();

        verify(stateMapper).updateProgress(10L, 1L, 1L);
        verify(stateMapper).updateProgress(10L, 3L, 3L);
        verify(sourceMapper).selectAfterHistoryId(1L, 3L, 2);
        verify(sourceMapper, never()).selectAfterHistoryId(0L, 3L, 2);
        verify(stateMapper, never()).insertState(org.mockito.ArgumentMatchers.any());
        assertThat(result.getMigratedCount()).isEqualTo(3L);
        assertThat(result.getLastHistoryId()).isEqualTo(3L);
    }

    @Test
    void invalidDeviceCodeSnapshotFailsBeforeAnyTdengineWrite() {
        when(stateMapper.selectByMigrationKey(anyString())).thenReturn(null);
        when(tdengineStore.countHistory(isNull(), isNull())).thenReturn(100L);
        when(sourceMapper.selectSourceSnapshot()).thenReturn(snapshot(2L, 2L, 1L));

        assertThatThrownBy(service::execute)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("设备编号");

        verify(tdengineStore, never()).insertBatch(anyList());
        verify(sourceMapper, never()).selectAfterHistoryId(
            org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyInt());
        verify(stateMapper).markFailed(org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.contains("设备编号"),
            org.mockito.ArgumentMatchers.any(LocalDateTime.class));
    }

    /** 构造迁移源快照。 */
    private GisMonitorHistoryMigrationSnapshot snapshot(long total, long maxId, long invalidDeviceCount) {
        GisMonitorHistoryMigrationSnapshot snapshot = new GisMonitorHistoryMigrationSnapshot();
        snapshot.setSourceTotal(total);
        snapshot.setSourceMaxHistoryId(maxId);
        snapshot.setInvalidDeviceCodeCount(invalidDeviceCount);
        snapshot.setMinCollectTime(LocalDateTime.of(2026, 7, 21, 0, 0));
        snapshot.setMaxCollectTime(LocalDateTime.of(2026, 8, 21, 0, 0));
        return snapshot;
    }

    /** 构造迁移状态。 */
    private GisMonitorHistoryMigration state(String status, long id, long total, long maxId,
                                              long migratedCount, long targetBeforeCount) {
        GisMonitorHistoryMigration state = new GisMonitorHistoryMigration();
        state.setMigrationId(id);
        state.setMigrationKey("gis-monitor-history-tdengine-backfill-v1");
        state.setStatus(status);
        state.setSourceTotal(total);
        state.setSourceMaxHistoryId(maxId);
        state.setMigratedCount(migratedCount);
        state.setLastHistoryId(migratedCount);
        state.setTargetBeforeCount(targetBeforeCount);
        return state;
    }

    /** 构造迁移源数据行。 */
    private GisMonitorDataHistoryMigrationRow row(long historyId) {
        GisMonitorDataHistoryMigrationRow row = new GisMonitorDataHistoryMigrationRow();
        row.setHistoryId(historyId);
        row.setDeviceId(21L);
        row.setDeviceCode("DEV-001");
        row.setMetricCode("FLOW");
        row.setMetricName("流量");
        row.setMetricValue("12.5");
        row.setMetricUnit("m3/h");
        row.setCollectTime(LocalDateTime.of(2026, 8, 20, 12, 0).plusSeconds(historyId));
        row.setDataStatus("NORMAL");
        row.setSourceType("MQTT");
        return row;
    }
}

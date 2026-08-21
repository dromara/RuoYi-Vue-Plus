package org.dromara.gis.service.impl;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.config.GisMonitorHistoryMigrationProperties;
import org.dromara.gis.domain.GisMonitorHistoryMigration;
import org.dromara.gis.domain.param.GisMonitorDataHistoryMigrationRow;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationResult;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationSnapshot;
import org.dromara.gis.mapper.GisMonitorDataHistoryMigrationSourceMapper;
import org.dromara.gis.mapper.GisMonitorHistoryMigrationMapper;
import org.dromara.gis.service.GisMonitorHistoryMigrationService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS历史监测数据迁移服务实现。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
public class GisMonitorHistoryMigrationServiceImpl implements GisMonitorHistoryMigrationService {

    /** 本次迁移任务唯一键。 */
    static final String MIGRATION_KEY = "gis-monitor-history-tdengine-backfill-v1";

    private final GisMonitorHistoryMigrationMapper stateMapper;
    private final GisMonitorDataHistoryMigrationSourceMapper sourceMapper;
    private final GisTdengineMonitorDataHistoryStore tdengineStore;
    private final GisMonitorHistoryMigrationProperties properties;

    /**
     * 创建历史数据迁移服务。
     *
     * @param stateMapper 迁移状态Mapper
     * @param sourceMapper MySQL源数据Mapper
     * @param tdengineStore TDengine历史数据存储
     * @param properties 迁移配置
     */
    public GisMonitorHistoryMigrationServiceImpl(
        GisMonitorHistoryMigrationMapper stateMapper,
        GisMonitorDataHistoryMigrationSourceMapper sourceMapper,
        GisTdengineMonitorDataHistoryStore tdengineStore,
        GisMonitorHistoryMigrationProperties properties) {
        this.stateMapper = stateMapper;
        this.sourceMapper = sourceMapper;
        this.tdengineStore = tdengineStore;
        this.properties = properties;
    }

    @Override
    public GisMonitorHistoryMigrationResult execute() {
        GisMonitorHistoryMigration state = stateMapper.selectByMigrationKey(MIGRATION_KEY);
        if (state != null && "SUCCESS".equals(state.getStatus())) {
            return result(state, null);
        }

        try {
            if (state == null) {
                state = prepareFreshState();
            } else {
                validateResumableState(state);
                stateMapper.updateProgress(state.getMigrationId(), state.getMigratedCount(), state.getLastHistoryId());
            }
            return migrate(state);
        } catch (RuntimeException exception) {
            if (state != null && state.getMigrationId() != null) {
                stateMapper.markFailed(state.getMigrationId(), message(exception), LocalDateTime.now());
            }
            throw exception;
        }
    }

    /** 初始化新的迁移状态并固定源和目标快照。 */
    private GisMonitorHistoryMigration prepareFreshState() {
        long targetBeforeCount = tdengineStore.countHistory(null, null);
        GisMonitorHistoryMigrationSnapshot snapshot = sourceMapper.selectSourceSnapshot();
        if (snapshot == null) {
            throw new IllegalStateException("无法获取MySQL历史数据源快照");
        }
        GisMonitorHistoryMigration state = new GisMonitorHistoryMigration();
        state.setMigrationId(IdUtil.getSnowflakeNextId());
        state.setMigrationKey(MIGRATION_KEY);
        state.setStatus("RUNNING");
        state.setSourceTotal(value(snapshot.getSourceTotal()));
        state.setSourceMaxHistoryId(value(snapshot.getSourceMaxHistoryId()));
        state.setMigratedCount(0L);
        state.setLastHistoryId(properties.getStartHistoryId());
        state.setTargetBeforeCount(targetBeforeCount);
        state.setStartedAt(LocalDateTime.now());
        stateMapper.insertState(state);
        try {
            requireValidSnapshot(snapshot);
        } catch (RuntimeException exception) {
            stateMapper.markFailed(state.getMigrationId(), message(exception), LocalDateTime.now());
            throw exception;
        }
        return state;
    }

    /** 校验可续跑状态，禁止用配置起点覆盖历史游标。 */
    private void validateResumableState(GisMonitorHistoryMigration state) {
        if (state.getSourceTotal() == null || state.getSourceMaxHistoryId() == null
            || state.getMigratedCount() == null || state.getLastHistoryId() == null) {
            throw new IllegalStateException("迁移状态缺少源快照或游标字段");
        }
        if ("RUNNING".equals(state.getStatus())) {
            log.warn("发现上次未完成的GIS历史迁移任务，将从最后成功游标继续：{}", state.getLastHistoryId());
        }
    }

    /** 执行游标批次迁移。 */
    private GisMonitorHistoryMigrationResult migrate(GisMonitorHistoryMigration state) {
        long sourceTotal = value(state.getSourceTotal());
        long sourceMaxHistoryId = value(state.getSourceMaxHistoryId());
        long migratedCount = value(state.getMigratedCount());
        long lastHistoryId = value(state.getLastHistoryId());
        int batchSize = Math.max(1, properties.getBatchSize());

        while (lastHistoryId < sourceMaxHistoryId) {
            List<GisMonitorDataHistoryMigrationRow> rows = sourceMapper.selectAfterHistoryId(
                lastHistoryId, sourceMaxHistoryId, batchSize);
            if (rows.isEmpty()) {
                break;
            }
            List<GisMonitorDataHistoryTaos> taosRows = rows.stream()
                .map(row -> GisMonitorDataHistoryTaos.from(row.toHistory(), row.getDeviceCode()))
                .toList();
            tdengineStore.insertBatch(taosRows);
            lastHistoryId = rows.get(rows.size() - 1).getHistoryId();
            migratedCount += rows.size();
            stateMapper.updateProgress(state.getMigrationId(), migratedCount, lastHistoryId);
        }

        long targetAfterCount = tdengineStore.countHistory(null, null);
        long targetBeforeCount = value(state.getTargetBeforeCount());
        if (targetAfterCount != targetBeforeCount + sourceTotal) {
            throw new IllegalStateException("TDengine迁移后总量校验失败，迁移前=" + targetBeforeCount
                + "，源数据=" + sourceTotal + "，迁移后=" + targetAfterCount);
        }
        stateMapper.markSuccess(state.getMigrationId(), targetAfterCount, LocalDateTime.now());
        return GisMonitorHistoryMigrationResult.builder()
            .status("SUCCESS")
            .sourceTotal(sourceTotal)
            .migratedCount(migratedCount)
            .lastHistoryId(lastHistoryId)
            .build();
    }

    /** 校验源快照中设备编号完整。 */
    private void requireValidSnapshot(GisMonitorHistoryMigrationSnapshot snapshot) {
        if (value(snapshot.getInvalidDeviceCodeCount()) > 0) {
            throw new IllegalStateException("历史数据存在" + snapshot.getInvalidDeviceCodeCount()
                + "条缺少有效设备编号的记录，已停止迁移");
        }
    }

    /** 返回迁移结果。 */
    private GisMonitorHistoryMigrationResult result(GisMonitorHistoryMigration state, String errorMessage) {
        return GisMonitorHistoryMigrationResult.builder()
            .status(state.getStatus())
            .sourceTotal(value(state.getSourceTotal()))
            .migratedCount(value(state.getMigratedCount()))
            .lastHistoryId(value(state.getLastHistoryId()))
            .errorMessage(errorMessage == null ? state.getErrorMessage() : errorMessage)
            .build();
    }

    /** 读取可能为空的数值。 */
    private static long value(Long value) {
        return value == null ? 0L : value;
    }

    /** 提取异常消息。 */
    private static String message(RuntimeException exception) {
        return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
    }
}

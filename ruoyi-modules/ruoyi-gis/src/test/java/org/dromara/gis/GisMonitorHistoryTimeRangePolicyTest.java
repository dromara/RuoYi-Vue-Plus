package org.dromara.gis;

import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.service.support.GisMonitorHistoryTimeRangeSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 历史监测数据采集时间范围兜底策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryTimeRangePolicyTest {

    /** 基准日期：2026年9月14日。 */
    private static final LocalDate BASE = LocalDate.of(2026, 9, 14);

    /**
     * 未指定采集时间时按基准日期所在年份整年兜底。
     */
    @Test
    void appliesWholeBaseYearWhenNoTimeCondition() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", LocalDateTime.of(2026, 1, 1, 0, 0, 0))
            .containsEntry("endTime", LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }

    /**
     * 已给出的采集时间条件保持不变。
     */
    @Test
    void keepsExplicitTimeCondition() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 1, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 31, 20, 0);
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", beginTime)
            .containsEntry("endTime", endTime);
    }

    /**
     * 仅缺少开始时间时，取结束时间所在年份的年首。
     */
    @Test
    void fillsMissingBeginTimeFromEndYearStart() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.getParams().put("endTime", LocalDateTime.of(2025, 3, 20, 10, 0));

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", LocalDateTime.of(2025, 1, 1, 0, 0, 0))
            .containsEntry("endTime", LocalDateTime.of(2025, 3, 20, 10, 0));
    }

    /**
     * 仅缺少结束时间时，取开始时间所在年份的年尾。
     */
    @Test
    void fillsMissingEndTimeFromBeginYearEnd() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.getParams().put("beginTime", LocalDateTime.of(2025, 3, 20, 10, 0));

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", LocalDateTime.of(2025, 3, 20, 10, 0))
            .containsEntry("endTime", LocalDateTime.of(2025, 12, 31, 23, 59, 59));
    }

    /**
     * 前端传入的字符串时间同样被识别，不会覆盖。
     */
    @Test
    void recognizesStringTimeBound() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.getParams().put("beginTime", "2026-02-01 00:00:00");
        bo.getParams().put("endTime", "2026-02-28 23:59:59");

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", "2026-02-01 00:00:00")
            .containsEntry("endTime", "2026-02-28 23:59:59");
    }

    /**
     * 空白或无法识别的时间视为未指定，按今年整年兜底。
     */
    @Test
    void treatsBlankTimeAsMissing() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.getParams().put("beginTime", "  ");
        bo.getParams().put("endTime", "not-a-time");

        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams())
            .containsEntry("beginTime", LocalDateTime.of(2026, 1, 1, 0, 0, 0))
            .containsEntry("endTime", LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }

    /**
     * 空查询条件与空基准日期安全跳过。
     */
    @Test
    void toleratesNullInputs() {
        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(null, BASE);
        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(new GisMonitorDataHistoryBo(), null);

        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setParams(null);
        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo, BASE);

        assertThat(bo.getParams()).isNull();
    }
}

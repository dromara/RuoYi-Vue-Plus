package org.dromara.gis.service.support;

import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.param.GisWarningPopupMetric;
import org.dromara.gis.enums.GisWarningLevelEnum;
import org.dromara.gis.enums.GisWarningPointStatusEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 报警提示窗状态机。
 *
 * <p>把《风险预警提示窗》的口径实现为纯函数：一个点位的一/二/三级风险报警如何合并进同一个提示窗、
 * 如何按最高级别刷新、何时推送、如何确认、何时跨周期刷新。除了入参对象外不依赖任何 Spring 组件，
 * 便于穷举边界、也便于后续把「推送口径」调整集中在一处。</p>
 *
 * <p><b>级别白名单</b>：只有 {@code LEVEL_1/LEVEL_2/LEVEL_3} 进入提示窗，按规则的
 * {@code warning_level} 判定，不硬编码 {@code condition_type}——水位较低 / 设备健康状况等
 * 报警的级别不在白名单内，自然只留在预警历史。</p>
 *
 * <p><b>推送口径</b>：本轮首次开窗推送一次；升级到<b>三级风险</b>时补推一次；升二级、同级持续与
 * 风险回落都只刷新内容、不追加推送；确认后再触发进入新轮时重新推送。该口径取需求文档 §3 状态流
 * （首次一级推送、升二级不推送、升三级推送）与 §4 操作表（升三级 = 是），取舍见 design.md 的 D5。</p>
 *
 * @author Liu Hao
 */
public final class GisWarningPopupStateMachine {

    /**
     * 进入提示窗的风险条件类型白名单。
     *
     * <p>不能只按 {@code warning_level} 过滤：水位较低（WATER_LEVEL_ABNORMAL）与设备健康状况
     * （DEVICE_VALUE_ABNORMAL）的规则级别同样是 LEVEL_1，但按需求口径只在预警历史留存、不入窗。</p>
     */
    private static final Set<String> POPUP_CONDITION_TYPES =
        Set.of("SEVERE_EXCEED", "LEVEL2_BREACH", "RISING_RISK");

    /** 是否已确认：否。 */
    private static final String NOT_CONFIRMED = "0";

    /** 是否已确认：是。 */
    private static final String CONFIRMED = "1";

    private GisWarningPopupStateMachine() {
    }

    /**
     * 判断级别是否进入提示窗。
     *
     * @param warningLevel 报警级别
     * @return true 表示一/二/三级风险
     */
    public static boolean isPopupLevel(String warningLevel) {
        return GisWarningLevelEnum.isValid(warningLevel);
    }

    /**
     * 判断一条报警是否进入提示窗。
     *
     * @param warningLevel 报警级别
     * @param conditionType 条件类型
     * @return true 表示一/二/三级风险，且属于入窗的风险条件类型
     */
    public static boolean isPopupAlarm(String warningLevel, String conditionType) {
        return isPopupLevel(warningLevel) && POPUP_CONDITION_TYPES.contains(conditionType);
    }

    /**
     * 取级别排序权重，级别越高值越大。
     *
     * @param warningLevel 报警级别
     * @return 权重，未知级别为0
     */
    public static int levelRank(String warningLevel) {
        if (GisWarningLevelEnum.LEVEL_3.getCode().equals(warningLevel)) {
            return 3;
        }
        if (GisWarningLevelEnum.LEVEL_2.getCode().equals(warningLevel)) {
            return 2;
        }
        if (GisWarningLevelEnum.LEVEL_1.getCode().equals(warningLevel)) {
            return 1;
        }
        return 0;
    }

    /**
     * 按一条一/二/三级风险报警推进提示窗。
     *
     * @param active 当前活动提示窗，可为null（表示开新轮）
     * @param activeMetrics 当前活动提示窗的指标明细，可为null
     * @param alarm 本条报警
     * @param nextRoundNo 开新轮时的轮次号
     * @return 推进结果
     */
    public static GisWarningPopupDecision onRiskAlarm(GisWarningPopup active,
                                                      Map<String, GisWarningPopupMetric> activeMetrics,
                                                      GisWarningPopupAlarm alarm,
                                                      int nextRoundNo) {
        if (alarm == null || !isPopupAlarm(alarm.warningLevel(), alarm.conditionType())) {
            return GisWarningPopupDecision.ignore(active, activeMetrics);
        }
        Map<String, GisWarningPopupMetric> metrics = merge(activeMetrics, alarm);
        if (active == null || !GisWarningPopupStatusEnum.isActive(active.getPopupStatus())) {
            GisWarningPopup popup = new GisWarningPopup();
            popup.setRoundNo(Math.max(1, nextRoundNo));
            popup.setTriggerWarningId(alarm.warningId());
            popup.setLatestWarningId(alarm.warningId());
            popup.setPopupStatus(GisWarningPopupStatusEnum.ACTIVE.getCode());
            popup.setWarningLevel(alarm.warningLevel());
            popup.setMaxLevel(alarm.warningLevel());
            popup.setWarningName(alarm.warningName());
            popup.setMetricCodes(joinCodes(metrics));
            popup.setFirstTriggerTime(alarm.triggerTime());
            popup.setLatestUpdateTime(alarm.triggerTime());
            popup.setPushCount(1);
            popup.setLastPushTime(alarm.triggerTime());
            popup.setConfirmed(NOT_CONFIRMED);
            popup.setPointStatus(GisWarningPointStatusEnum.of(alarm.warningLevel(), false).getCode());
            return new GisWarningPopupDecision(popup, metrics,
                GisWarningPopupDecision.Action.OPEN, true);
        }
        active.setMetricCodes(joinCodes(metrics));
        active.setLatestUpdateTime(alarm.triggerTime());
        active.setLatestWarningId(alarm.warningId());
        if (levelRank(alarm.warningLevel()) > levelRank(active.getMaxLevel())) {
            active.setWarningLevel(alarm.warningLevel());
            active.setMaxLevel(alarm.warningLevel());
            active.setWarningName(alarm.warningName());
            active.setPointStatus(GisWarningPointStatusEnum.of(alarm.warningLevel(), false).getCode());
            // 升级到三级风险时补推一次：需求文档 §3「升级至三级风险……推送」与
            // §4 操作表「二级风险升级为三级风险 → 是否新增推送 = 是」一致口径。
            // 本轮 maxLevel 只升不降，故同一轮内至多补推一次，不会重复。
            boolean push = GisWarningLevelEnum.LEVEL_3.getCode().equals(alarm.warningLevel());
            if (push) {
                active.setPushCount(count(active.getPushCount()) + 1);
                active.setLastPushTime(alarm.triggerTime());
            }
            return new GisWarningPopupDecision(active, metrics,
                GisWarningPopupDecision.Action.ESCALATE, push);
        }
        // 同级持续或风险短时回落：只刷新最后更新时间与指标明细，保留本轮最高级别
        return new GisWarningPopupDecision(active, metrics,
            GisWarningPopupDecision.Action.REFRESH, false);
    }

    /**
     * 「同级持续」刷新：本条风险的条件仍然成立、但没有产出新的预警记录时，只推进最后更新时间。
     *
     * <p>与 {@link #onRiskAlarm} 的区别是<b>不会开窗</b>：当前没有活动窗（例如业务人员已确认，
     * 或已跨周期刷新）时直接忽略���这一点是硬约束——需求 §5.5「本轮确认结束后，风险必须重新满足
     * 触发条件，才能开启下一轮」，因此「条件仍在持续」不得把已确认的本轮重新拉回活动态。</p>
     *
     * <p>同样不推送、不改 {@code latestWarningId}：没有新的预警记录产生，
     * 「最近来源」不应被同一条记录反复改写。</p>
     *
     * @param active 当前活动提示窗，可为null
     * @param activeMetrics 当前指标明细，可为null
     * @param alarm 持续推进的报警
     * @return 推进结果
     */
    public static GisWarningPopupDecision onRefresh(GisWarningPopup active,
                                                    Map<String, GisWarningPopupMetric> activeMetrics,
                                                    GisWarningPopupAlarm alarm) {
        if (alarm == null || !isPopupAlarm(alarm.warningLevel(), alarm.conditionType())) {
            return GisWarningPopupDecision.ignore(active, activeMetrics);
        }
        if (active == null || !GisWarningPopupStatusEnum.isActive(active.getPopupStatus())) {
            // 无活动窗：不刷新、也不重开本轮（确认后必须重新满足触发条件才开新轮）
            return GisWarningPopupDecision.ignore(active, activeMetrics);
        }
        Map<String, GisWarningPopupMetric> metrics = merge(activeMetrics, alarm);
        active.setMetricCodes(joinCodes(metrics));
        active.setLatestUpdateTime(alarm.triggerTime());
        return new GisWarningPopupDecision(active, metrics,
            GisWarningPopupDecision.Action.REFRESH, false);
    }

    /**
     * 业务人员确认活动提示窗。
     *
     * <p>确认是幂等的：已是终态时不做任何改动。确认刷新点位状态为当前确认级别，
     * 且不产生推送。</p>
     *
     * @param popup 提示窗
     * @param activeMetrics 指标明细
     * @param userId 确认人ID
     * @param time 确认时刻
     * @return 推进结果
     */
    public static GisWarningPopupDecision onConfirm(GisWarningPopup popup,
                                                    Map<String, GisWarningPopupMetric> activeMetrics,
                                                    Long userId, LocalDateTime time) {
        if (popup == null || !GisWarningPopupStatusEnum.isActive(popup.getPopupStatus())) {
            return GisWarningPopupDecision.ignore(popup, activeMetrics);
        }
        popup.setPopupStatus(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        popup.setConfirmed(CONFIRMED);
        popup.setConfirmUserId(userId);
        popup.setConfirmTime(time);
        popup.setLatestUpdateTime(time);
        popup.setPointStatus(GisWarningPointStatusEnum.of(popup.getWarningLevel(), true).getCode());
        return new GisWarningPopupDecision(popup, activeMetrics,
            GisWarningPopupDecision.Action.CONFIRM, false);
    }

    /**
     * 跨重置周期刷新活动提示窗。
     *
     * @param popup 提示窗
     * @param activeMetrics 指标明细
     * @param boundary 被跨越的重置边界时刻
     * @return 推进结果
     */
    public static GisWarningPopupDecision onResetBoundary(GisWarningPopup popup,
                                                          Map<String, GisWarningPopupMetric> activeMetrics,
                                                          LocalDateTime boundary) {
        if (popup == null || !GisWarningPopupStatusEnum.isActive(popup.getPopupStatus())) {
            return GisWarningPopupDecision.ignore(popup, activeMetrics);
        }
        popup.setPopupStatus(GisWarningPopupStatusEnum.EXPIRED.getCode());
        if (boundary != null) {
            popup.setLatestUpdateTime(boundary);
        }
        popup.setPointStatus(GisWarningPointStatusEnum.NONE.getCode());
        return new GisWarningPopupDecision(popup, activeMetrics,
            GisWarningPopupDecision.Action.EXPIRE, false);
    }

    /**
     * 把一条报警合并进指标明细。
     *
     * @param existing 现有明细，可为null
     * @param alarm 本条报警
     * @return 合并后的明细（同指标覆盖，保留插入顺序）
     */
    private static Map<String, GisWarningPopupMetric> merge(Map<String, GisWarningPopupMetric> existing,
                                                            GisWarningPopupAlarm alarm) {
        Map<String, GisWarningPopupMetric> metrics = new LinkedHashMap<>();
        if (existing != null) {
            metrics.putAll(existing);
        }
        metrics.put(alarm.metricCode(), new GisWarningPopupMetric(
            alarm.metricCode(), alarm.metricName(), alarm.warningLevel(),
            alarm.warningName(), alarm.metricValue(), alarm.triggerTime()));
        return metrics;
    }

    /**
     * 空安全计数。
     *
     * @param value 计数值，可为null
     * @return 非空计数值
     */
    private static int count(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 拼接指标编码串。
     *
     * @param metrics 指标明细
     * @return 逗号分隔的指标编码
     */
    private static String joinCodes(Map<String, GisWarningPopupMetric> metrics) {
        return String.join(",", metrics.keySet());
    }
}

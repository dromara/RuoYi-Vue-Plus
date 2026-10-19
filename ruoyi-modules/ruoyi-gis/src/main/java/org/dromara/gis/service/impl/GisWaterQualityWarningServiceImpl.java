package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualityPointKindEnum;
import org.dromara.gis.enums.GisWaterQualityRulePhaseEnum;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.dromara.gis.mapper.GisWaterQualityWarningStateMapper;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.service.IGisWarningPopupService;
import org.dromara.gis.service.IGisWaterQualityThresholdService;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.dromara.gis.service.IGisWaterQualityWarningService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.dromara.gis.service.support.GisWarningResetPeriodSupport;
import org.dromara.gis.service.support.GisWaterQualityDeviceAbnormalSupport;
import org.dromara.gis.service.support.GisWaterQualityDeviceSilenceSupport;
import org.dromara.gis.service.support.GisWaterQualityGateSupport;
import org.dromara.gis.service.support.GisWaterQualityPointDedup;
import org.dromara.gis.service.support.GisWaterQualityRuleDecision;
import org.dromara.gis.service.support.GisWaterQualityRuleStateMachine;
import org.dromara.gis.service.support.GisWarningParticipationSupport;
import org.dromara.gis.service.support.GisWarningPopupStateMachine;
import org.dromara.gis.service.support.GisWaterQualityRuleSupport;
import org.dromara.gis.service.support.GisWaterQualitySegmentSupport;
import org.dromara.gis.service.support.GisWaterQualityValiditySupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 水质报警规则评估Service业务层处理。
 *
 * <p>实现《水质报警规则》§1 的判定顺序。判定顺序由 {@link #RULE_ORDER} 固定，
 * 不依赖数据库返回顺序，因为其中有两处是<b>互斥门</b>而非并列产出：</p>
 *
 * <pre>
 * 去重 → 时间连续性 → 有效值 → 水位异常 → 设备异常 → 设备异常静默窗口 → 阈值取值
 *      → 三级 → 持续上涨 → 二级破阈 → 超阈值
 * </pre>
 *
 * <p>「水位异常」命中时本轮所有其他规则都不参与；「设备异常」命中时该指标的水质报警都不参与；
 * 判为设备异常之后的静默窗口内（默认 30 分钟，见 {@link GisWaterQualityDeviceSilenceSupport}）
 * 该指标的其余报警同样不参与。被门挡住时对应规则的确认与恢复计数<b>一并清零</b>，
 * 这样空窗、设备异常与静默期都不会被误当成恢复证据。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisWaterQualityWarningServiceImpl implements IGisWaterQualityWarningService {

    /** 规则判定顺序，与《水质报警规则》§1 一致。 */
    private static final List<String> RULE_ORDER = List.of(
        "WATER_LEVEL_ABNORMAL",
        "DEVICE_VALUE_ABNORMAL",
        "SEVERE_EXCEED",
        "RISING_RISK",
        "LEVEL2_BREACH",
        "DIRECT_BREACH"
    );

    /** 默认内容模板。规则未配置模板时使用；带上规则名，避免不同报警的正文无法区分。 */
    private static final String DEFAULT_TEMPLATE =
        "{deviceName}({deviceCode})【{metricName}】于{triggerTime}触发{ruleName}，监测值：{metricValue}{thresholdDesc}";

    private final GisWarningRuleCacheService ruleCacheService;
    private final IGisWaterQualityThresholdService thresholdService;
    private final IGisWaterQualityWarningParamService paramService;
    private final GisMonitorDataLatestMapper latestMapper;
    private final GisMonitorDeviceMapper deviceMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisWaterQualityThresholdMapper thresholdMapper;
    private final GisWaterQualityWarningStateMapper stateMapper;
    private final GisWarningRecordMapper recordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisTdengineMonitorDataHistoryStore historyStore;
    private final GisWarningContentTemplateRenderer templateRenderer;
    private final IGisWarningPopupService warningPopupService;

    /** 首次评估的向前回溯分钟数。 */
    @Value("${gis.water-quality-warning.initial-lookback-minutes:1440}")
    private long initialLookbackMinutes;

    /** 水位异常跨指标对齐容忍秒数。 */
    @Value("${gis.water-quality-warning.water-level-align-tolerance-seconds:0}")
    private long alignToleranceSeconds;

    @Override
    public int evaluateOnce(LocalDateTime now) {
        LocalDateTime moment = now == null ? LocalDateTime.now() : now;
        GisWaterQualityAlgorithmParams params = paramService.effectiveParams();
        expireWarningsOfPreviousPeriod(moment, params);
        Map<Long, GisMonitorDevice> devices = loadCandidateDevices();
        if (devices.isEmpty()) {
            return 0;
        }
        int evaluated = 0;
        for (GisMonitorDevice device : devices.values()) {
            try {
                evaluateDevice(device, moment, params);
                evaluated++;
            } catch (Exception e) {
                log.warn("水质报警评估失败，设备={}", device.getDeviceCode(), e);
            }
        }
        return evaluated;
    }

    /**
     * 把上一重置周期尚未闭环的水质预警批量置为「已过期」。
     *
     * <p>每轮评估开始执行至多一次，而非按设备重复——它是一次全局清扫，
     * 与「哪些设备本轮被评估到」无关，设备停报后遗留的欠账也能被清掉。</p>
     *
     * <p>幂等：关闭后 {@code trigger_time < 边界} 不再成立，同一周期内的后续轮次影响 0 行。</p>
     *
     * @param now 当前评估时刻
     * @param params 算法口径参数
     */
    private void expireWarningsOfPreviousPeriod(LocalDateTime now, GisWaterQualityAlgorithmParams params) {
        try {
            LocalDateTime cutoff = GisWarningResetPeriodSupport.cutoffBeforeReset(now, params.resetIntervalHours());
            if (cutoff == null) {
                return;
            }
            int expired = recordMapper.expireOpenWarningsBefore(cutoff);
            int popupExpired = warningPopupService.expireBefore(cutoff);
            if (expired > 0 || popupExpired > 0) {
                log.info("周期重置关闭预警，边界={}，关闭记录数={}，刷新提示窗数={}", cutoff, expired, popupExpired);
            }
        } catch (Exception e) {
            // 清扫失败不能拖垮本轮评估：报警产出比清理欠账更重要
            log.warn("周期重置关闭预警失败", e);
        }
    }

    /**
     * 评估一台设备下的两个指标。
     *
     * <p>水位异常是跨指标判定，因此两个指标必须放在同一台设备的上下文里评估。</p>
     *
     * @param device 设备
     * @param now 当前时刻
     */
    private void evaluateDevice(GisMonitorDevice device, LocalDateTime now,
                                GisWaterQualityAlgorithmParams params) {
        LoadedPoints conductivity = loadPointsIfWarningEnabled(
            device, GisWaterQualityMetricEnum.CONDUCTIVITY, now);
        LoadedPoints cod = loadPointsIfWarningEnabled(device, GisWaterQualityMetricEnum.COD, now);
        Set<LocalDateTime> waterLevelTimes = resolveWaterLevelTimes(cod, conductivity, params);
        if (cod != null) {
            evaluateMetric(device, GisWaterQualityMetricEnum.COD, cod, waterLevelTimes, params);
        }
        if (conductivity != null) {
            evaluateMetric(device, GisWaterQualityMetricEnum.CONDUCTIVITY, conductivity, waterLevelTimes, params);
        }
    }

    /**
     * 指标参与预警时加载评估窗口，不参与时只推进游标。
     *
     * @param device 设备
     * @param metric 指标
     * @param now 当前时刻
     * @return 采样点与游标；指标不参与预警或无最新数据时返回null
     */
    private LoadedPoints loadPointsIfWarningEnabled(GisMonitorDevice device,
                                                    GisWaterQualityMetricEnum metric,
                                                    LocalDateTime now) {
        if (!isWarningEnabled(device, metric)) {
            advanceCursorWithoutEvaluation(device, metric, now);
            return null;
        }
        if (!hasLatestMetric(device.getDeviceId(), metric.getCode())) {
            return null;
        }
        return loadPoints(device, metric, now);
    }

    /**
     * 判断设备指标是否参与预警。
     *
     * <p>没有指标配置时按参与处理，保持未配置指标原有的预警行为。</p>
     *
     * @param device 设备
     * @param metric 指标
     * @return true 表示参与预警
     */
    private boolean isWarningEnabled(GisMonitorDevice device, GisWaterQualityMetricEnum metric) {
        GisDeviceMetricConfigVo config = metricConfigCacheService.selectEnabledByBrandModelAndMetricCode(
            device.getDeviceBrand(), device.getDeviceModel(), metric.getCode());
        return GisWarningParticipationSupport.isEnabled(config);
    }

    /**
     * 指标不参与预警时推进评估游标。
     *
     * <p>只推进游标、不做规则判定：若不推进，停用期间的数据会在重新启用后的首轮被一次性回算，
     * 补发本不该产生的预警。</p>
     *
     * @param device 设备
     * @param metric 指标
     * @param now 当前时刻
     */
    private void advanceCursorWithoutEvaluation(GisMonitorDevice device,
                                                GisWaterQualityMetricEnum metric,
                                                LocalDateTime now) {
        List<GisWaterQualityWarningState> states =
            stateMapper.selectByDeviceAndMetric(device.getDeviceId(), metric.getCode());
        if (states.isEmpty()) {
            GisWaterQualityWarningState cursor =
                newState(device.getDeviceId(), metric.getCode(), RULE_ORDER.get(0));
            cursor.setLastEvalTime(now);
            stateMapper.insert(cursor);
            return;
        }
        for (GisWaterQualityWarningState state : states) {
            state.setLastEvalTime(now);
            stateMapper.updateById(state);
        }
    }

    /**
     * 评估单个指标的增量采样点。
     *
     * @param device 设备
     * @param metric 指标
     * @param loaded 已加载的采样点与游标
     * @param waterLevelTimes 水位异常成立的采样时刻集合
     */
    private void evaluateMetric(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                                LoadedPoints loaded, Set<LocalDateTime> waterLevelTimes,
                                GisWaterQualityAlgorithmParams params) {
        List<GisWaterQualitySamplePoint> points = loaded.points();
        if (points.size() < 2) {
            return;
        }
        List<GisWarningRuleVo> rules = resolveWaterQualityRules(metric.getCode(), metric);
        if (rules.isEmpty()) {
            return;
        }
        int startIndex = firstIndexAfter(points, loaded.cursor());
        // 最后一个点缺少后继点，尖峰判据不可得，推迟到下一轮
        int endIndex = points.size() - 2;
        if (startIndex < 0 || endIndex < startIndex) {
            return;
        }
        GisWaterQualityThreshold threshold = thresholdService
            .getUsableThreshold(device.getDeviceId(), metric.getCode());
        Map<String, GisWaterQualityWarningState> states = loadStates(device.getDeviceId(), metric.getCode());
        // 静默窗口一次性推导：它依赖窗口起点之前的上下文点，逐点累积会漏掉上一轮已发生、
        // 但窗口尚未结束的设备异常（详见 GisWaterQualityDeviceSilenceSupport 的说明）
        Set<LocalDateTime> silencedTimes = GisWaterQualityDeviceSilenceSupport.silencedTimes(
            metric.getCode(), points,
            threshold == null ? null : threshold.getUpperAbnormal(),
            threshold == null ? null : threshold.getUpperNormal(),
            params);
        for (int index = startIndex; index <= endIndex; index++) {
            advancePoint(device, metric, points, index, rules, states, threshold, waterLevelTimes,
                silencedTimes, params);
        }
        LocalDateTime evaluatedThrough = points.get(endIndex).collectTime();
        for (GisWaterQualityWarningState state : states.values()) {
            state.setLastEvalTime(evaluatedThrough);
            persistState(state);
        }
    }

    /**
     * 推进单个采样点上的全部规则。
     *
     * @param device 设备
     * @param metric 指标
     * @param points 采样点序列
     * @param index 当前点下标
     * @param rules 该指标的启用规则
     * @param states 状态键到状态的映射
     * @param threshold 当前有效阈值，可为null
     * @param waterLevelTimes 水位异常成立的采样时刻集合
     * @param silencedTimes 因设备异常而无效的采样时刻集合
     */
    private void advancePoint(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                              List<GisWaterQualitySamplePoint> points, int index,
                              List<GisWarningRuleVo> rules,
                              Map<String, GisWaterQualityWarningState> states,
                              GisWaterQualityThreshold threshold,
                              Set<LocalDateTime> waterLevelTimes,
                              Set<LocalDateTime> silencedTimes,
                              GisWaterQualityAlgorithmParams params) {
        GisWaterQualitySamplePoint point = points.get(index);
        double value = point.value();
        GisWaterQualityPointKindEnum kind = GisWaterQualityValiditySupport.classify(metric.getCode(), value, params);
        GisWaterQualitySamplePoint previous = index > 0 ? points.get(index - 1) : null;
        boolean sameSegment = previous != null && previous.collectTime() != null && point.collectTime() != null
            && GisWaterQualitySegmentSupport.isContinuous(previous.collectTime(), point.collectTime(), params);
        // 跨过重置边界即视为断段：截断语义的本意是「不许与上一周期的读数连着算」。
        // 只清零计数而不断段，会让「本点较前一点上涨」这类判据仍借用上一周期的点。
        boolean resetPeriod = previous != null
            && GisWarningResetPeriodSupport.isResetCrossed(
                previous.collectTime(), point.collectTime(), params.resetIntervalHours());
        if (resetPeriod) {
            sameSegment = false;
        }
        boolean waterLevelTime = waterLevelTimes.contains(point.collectTime());
        boolean silenced = silencedTimes.contains(point.collectTime());
        GisWaterQualityDeviceAbnormalSupport.Result deviceAbnormal = GisWaterQualityDeviceAbnormalSupport.check(
            metric.getCode(), points, index, threshold == null ? null : threshold.getUpperAbnormal(), params);
        Double t2 = threshold == null ? null : threshold.getT2();

        for (GisWarningRuleVo rule : rules) {
            String stateKey = GisWaterQualityRuleSupport.stateKey(rule.getConditionType());
            GisWaterQualityWarningState state = states.get(stateKey);
            if (resetPeriod) {
                // 跨过重置边界：该指标全部状态行的计数清零、阶段回 NORMAL、未闭环指针清空。
                // 不在这里关单——上一周期的记录已由全局清扫按时间关闭（见 expireWarningsOfPreviousPeriod），
                // 两处各自关单会产生竞态。
                resetForNewPeriod(state);
            } else if (!sameSegment) {
                GisWaterQualityRuleStateMachine.resetOnSegmentBreak(state);
            }
            boolean risingActive = isRisingActive(states.get(
                GisWarningConditionTypeEnum.RISING_RISK.getCode()));
            RuleGround ground = resolveGround(rule, metric, kind, value, previous, sameSegment,
                waterLevelTime, deviceAbnormal.abnormal(), silenced, threshold, risingActive, t2, params);
            int confirm = GisWaterQualityRuleSupport.confirmPoints(rule.getConfirmPoints(), rule.getConditionType());
            if (GisWarningConditionTypeEnum.RISING_RISK.getCode().equals(rule.getConditionType())) {
                confirm = GisWaterQualityRuleSupport.requiredRiseCount(rule.getConfirmPoints());
            }
            int recover = GisWaterQualityRuleSupport.recoverPoints(rule.getRecoverPoints(), rule.getConditionType());
            GisWaterQualityRuleDecision decision = GisWaterQualityRuleStateMachine
                .advance(state, ground.conditionMet(), ground.recoverMet(), confirm, recover);
            applyDecision(device, metric, rule, state, decision, point, ground, index, points.size(), t2);
        }
        for (GisWaterQualityWarningState state : states.values()) {
            state.setLastPointTime(point.collectTime());
            state.setLastPointValue(value);
        }
    }

    /**
     * 按规则求本点的触发条件与恢复条件。
     *
     * @param rule 规则
     * @param metric 指标
     * @param kind 本点的有效值分类
     * @param value 本点数值
     * @param previous 前一个采样点
     * @param sameSegment 本点与前一点是否同一连续段
     * @param waterLevelTime 本点是否为水位异常时刻
     * @param deviceAbnormal 本点是否设备异常
     * @param silenced 本点是否落在设备异常静默窗口内
     * @param threshold 当前有效阈值
     * @param risingActive 持续上涨风险是否处于报警中
     * @param t2 当前有效 T2
     * @return 条件求值结果
     */
    private RuleGround resolveGround(GisWarningRuleVo rule, GisWaterQualityMetricEnum metric,
                                     GisWaterQualityPointKindEnum kind, double value,
                                     GisWaterQualitySamplePoint previous, boolean sameSegment,
                                     boolean waterLevelTime, boolean deviceAbnormal, boolean silenced,
                                     GisWaterQualityThreshold threshold, boolean risingActive, Double t2,
                                     GisWaterQualityAlgorithmParams params) {
        String conditionType = rule.getConditionType();
        boolean participable = kind == GisWaterQualityPointKindEnum.VALID;
        // 四道互斥门（水位异常 > 设备异常 > 设备异常静默窗口 > 阈值缺失）由纯函数统一判定，
        // 顺序与语义集中在那里维护
        if (GisWaterQualityGateSupport.blocked(conditionType, metric,
            waterLevelTime, deviceAbnormal, silenced, t2)) {
            return RuleGround.NEITHER;
        }
        return switch (conditionType) {
            case "WATER_LEVEL_ABNORMAL" -> waterLevelTime
                ? new RuleGround(true, false)
                : new RuleGround(false, true);
            case "DEVICE_VALUE_ABNORMAL" -> deviceAbnormal
                ? new RuleGround(true, false)
                : new RuleGround(false, true);
            case "SEVERE_EXCEED" -> {
                Double severe = severeThreshold(rule, metric, t2);
                // 阈值缺失已由门挡住，这里的判空只是避免拆箱 NPE 的兜底
                if (severe == null) {
                    yield RuleGround.NEITHER;
                }
                yield new RuleGround(value > severe, value <= severe);
            }
            case "RISING_RISK" -> risingGround(value, previous, sameSegment, participable, params);
            case "LEVEL2_BREACH", "DIRECT_BREACH" -> {
                boolean gated = "LEVEL2_BREACH".equals(conditionType) ? risingActive : !risingActive;
                yield new RuleGround(gated && participable && sameSegment && value >= t2, value < t2);
            }
            default -> RuleGround.NEITHER;
        };
    }

    /**
     * 持续上涨风险的条件与恢复。
     *
     * <p>触发：本点与前一点<b>均合格</b>、位于同一连续段、且本点高于前一点。
     * 恢复：两点均合格且本点不再上涨。不设最小涨幅。</p>
     *
     * @param value 本点数值
     * @param previous 前一个采样点
     * @param sameSegment 是否同一连续段
     * @param participable 本点是否合格
     * @return 条件求值结果
     */
    private RuleGround risingGround(double value, GisWaterQualitySamplePoint previous,
                                    boolean sameSegment, boolean participable,
                                    GisWaterQualityAlgorithmParams params) {
        if (!participable || previous == null || !previous.hasValue()) {
            return RuleGround.NEITHER;
        }
        GisWaterQualityPointKindEnum previousKind =
            GisWaterQualityValiditySupport.classify(previous.metricCode(), previous.value(), params);
        if (previousKind != GisWaterQualityPointKindEnum.VALID || !sameSegment) {
            // 跨段不成立，且不计入恢复——否则空窗会被误当成不再上涨
            return RuleGround.NEITHER;
        }
        return new RuleGround(value > previous.value(), value <= previous.value());
    }

    /**
     * 取三级严重超标的阈值：COD 用固定阈值，电导率用 T2 的倍数。
     *
     * @param rule 规则
     * @param metric 指标
     * @param t2 当前有效 T2
     * @return 三级阈值；电导率尚无阈值时返回null
     */
    private Double severeThreshold(GisWarningRuleVo rule, GisWaterQualityMetricEnum metric, Double t2) {
        Double configured = rule.getThresholdValue();
        if (configured != null && configured > 0) {
            // 定值优先：COD 用固定阈值，电导率按需求改为定值 1000
            return configured;
        }
        if (metric == GisWaterQualityMetricEnum.COD) {
            return GisWaterQualityRuleSupport.severeAbsoluteThreshold(null);
        }
        if (t2 == null) {
            return null;
        }
        return GisWaterQualityRuleSupport.thresholdMultiplier(rule.getThresholdMultiplier()) * t2;
    }

    /**
     * 按判定结果开单或闭环。
     *
     * @param device 设备
     * @param metric 指标
     * @param rule 规则
     * @param state 状态
     * @param decision 推进结果
     * @param point 当前采样点
     * @param ground 条件求值结果
     * @param index 当前点下标
     * @param pointCount 采样点总数
     * @param t2 当前有效 T2，用于报警内容中的阈值说明
     */
    private void applyDecision(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                               GisWarningRuleVo rule, GisWaterQualityWarningState state,
                               GisWaterQualityRuleDecision decision, GisWaterQualitySamplePoint point,
                               RuleGround ground, int index, int pointCount, Double t2) {
        if (decision.fire()) {
            GisWarningRecord record = createWarning(device, metric, rule, point, ground, t2);
            state.setOpenWarningId(record.getWarningId());
            state.setRemark(decision.reason());
            return;
        }
        if (decision.recover()) {
            closeWarning(state, point, decision.reason());
            state.setRemark(decision.reason());
            return;
        }
        if (decision.phase() == GisWaterQualityRulePhaseEnum.FIRING) {
            refreshOpenWarning(state, point);
            // 同级持续：同步刷新提示窗的最后更新时间（不推送、不重开轮）。
            // 需求 §3 要求「同级别持续只刷新最后更新时间」，此前该分支只刷新了预警记录，
            // 提示窗的时间会一直停在本轮开窗时刻。
            warningPopupService.onRiskRefresh(device, rule,
                point.hasValue() ? String.valueOf(point.value()) : null, point.collectTime());
        }
    }

    /**
     * 产出预警记录与待发送通知。
     *
     * @param device 设备
     * @param metric 指标
     * @param rule 规则
     * @param point 触发采样点
     * @param ground 条件求值结果
     * @param t2 当前有效 T2
     * @return 预警记录
     */
    private GisWarningRecord createWarning(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                                           GisWarningRuleVo rule, GisWaterQualitySamplePoint point,
                                           RuleGround ground, Double t2) {
        LocalDateTime triggerTime = point.collectTime() == null ? LocalDateTime.now() : point.collectTime();
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningCode("WQ-" + device.getDeviceId() + "-" + System.currentTimeMillis());
        record.setWarningTitle(rule.getRuleName());
        record.setWarningLevel(rule.getWarningLevel());
        record.setWarningType(rule.getWarningType());
        record.setRuleId(rule.getRuleId());
        record.setDeviceId(device.getDeviceId());
        record.setDeptId(point.deptId() == null ? device.getDeptId() : point.deptId());
        record.setEnterpriseId(point.enterpriseId());
        record.setMetricCode(metric.getCode());
        record.setMetricValue(String.valueOf(point.value()));
        // 首次值同时也是此刻的最新值；后续点由 refreshOpenWarning 只更新 latestMetricValue
        record.setLatestMetricValue(String.valueOf(point.value()));
        record.setThresholdDesc(thresholdDesc(rule, metric, t2));
        record.setWarningContent(warningContent(device, metric, rule, point, triggerTime, t2));
        record.setTriggerTime(triggerTime);
        record.setLatestTriggerTime(triggerTime);
        record.setTriggerCount(1);
        record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
        recordMapper.insert(record);

        if (GisWarningPopupStateMachine.isPopupAlarm(rule.getWarningLevel(), rule.getConditionType())) {
            // 一/二/三级风险并入点位提示窗：推送由提示窗统一承担「一轮一次」，
            // 不再按每条记录各自推送，避免同轮升级重复推送。
            warningPopupService.onRiskAlarm(device, rule, record.getMetricValue(), triggerTime,
                record.getWarningId());
        } else {
            GisNotificationLog log = new GisNotificationLog();
            log.setBizType("WARNING");
            log.setBizId(record.getWarningId());
            log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
            log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
            log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
            notificationLogMapper.insert(log);
        }
        return record;
    }

    /**
     * 跨过重置边界时重置某条状态行。
     *
     * <p>清零全部计数、阶段回到 {@code NORMAL}、清空未闭环指针。指针必须清空：上一周期的记录
     * 已由全局清扫按时间关闭，若指针还留着，后续评估可能再次落到那条已终态的记录上。</p>
     *
     * <p>不在本方法内关单：记录侧由 {@code expireOpenWarningsBefore} 按时间统一处理，
     * 状态侧只负责清指针。两处各自关单会产生「谁先谁后」的竞态。</p>
     *
     * @param state 状态行
     */
    private void resetForNewPeriod(GisWaterQualityWarningState state) {
        state.setConfirmCount(0);
        state.setRecoverCount(0);
        state.setRiseCount(0);
        state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
        state.setOpenWarningId(null);
        state.setRemark("跨重置周期，计数清零");
    }

    /**
     * 自动闭环一条预警记录。
     *
     * <p>只更新状态、关闭时间与备注，<b>不写</b> {@code gis_warning_process_record}：
     * 自动恢复不是人工处置动作，写处置轨迹会让运维无法区分两者。</p>
     *
     * @param state 状态
     * @param point 触发恢复的采样点
     * @param reason 恢复说明
     */
    private void closeWarning(GisWaterQualityWarningState state, GisWaterQualitySamplePoint point, String reason) {
        Long warningId = state.getOpenWarningId();
        state.setOpenWarningId(null);
        if (warningId == null) {
            return;
        }
        if (!isOpenWarning(warningId)) {
            // 记录已被周期重置关闭（或其他终态）：终态不可变，跳过写入
            return;
        }
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningId(warningId);
        record.setWarningStatus(GisWarningStatusEnum.AUTO_RECOVERED.getCode());
        record.setCloseTime(point.collectTime() == null ? LocalDateTime.now() : point.collectTime());
        record.setRemark("自动恢复：" + reason);
        recordMapper.updateById(record);
    }

    /**
     * 判断某条记录当前是否仍属未闭环状态。
     *
     * <p>用于「终态不可变」的写入侧兜底：{@code closeWarning} 与 {@code refreshOpenWarning}
     * 原本只按状态行的指针定位记录、不检查记录自身状态，一旦上游漏清指针，已终态的记录
     * 就会被改回 {@code AUTO_RECOVERED} 或被刷新计数，而运行期不报任何错。</p>
     *
     * @param warningId 预警记录ID
     * @return true 表示仍可被引擎改动
     */
    private boolean isOpenWarning(Long warningId) {
        GisWarningRecord record = recordMapper.selectById(warningId);
        return record != null && isOpenStatus(record.getWarningStatus());
    }

    /**
     * 判断处置状态是否属于「未闭环」。
     *
     * @param status 处置状态
     * @return true 表示未闭环
     */
    private boolean isOpenStatus(String status) {
        return GisWarningStatusEnum.PENDING.getCode().equals(status)
            || GisWarningStatusEnum.PROCESSING.getCode().equals(status)
            || GisWarningStatusEnum.PROCESSED.getCode().equals(status);
    }

    /**
     * 更新未闭环预警记录的最近触发时间、次数与最新读数。
     *
     * <p><b>刻意不改 {@code metric_value}</b>：它是首次触发时的读数，写入后即固定，
     * 列表上的「触发值」必须能被阈值复核（例如二级破阈的触发值应 ≥ T2）。
     * 报警期间的滚动读数写到 {@code latest_metric_value}。</p>
     *
     * @param state 状态
     * @param point 当前采样点
     */
    private void refreshOpenWarning(GisWaterQualityWarningState state, GisWaterQualitySamplePoint point) {
        Long warningId = state.getOpenWarningId();
        if (warningId == null) {
            return;
        }
        GisWarningRecord current = recordMapper.selectById(warningId);
        if (current == null) {
            state.setOpenWarningId(null);
            return;
        }
        if (!isOpenStatus(current.getWarningStatus())) {
            // 已是终态（如被周期重置关闭的 EXPIRED）：终态不可变，跳过刷新并清指针
            state.setOpenWarningId(null);
            return;
        }
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(warningId);
        update.setLatestTriggerTime(point.collectTime());
        update.setTriggerCount((current.getTriggerCount() == null ? 0 : current.getTriggerCount()) + 1);
        if (point.hasValue()) {
            update.setLatestMetricValue(String.valueOf(point.value()));
        }
        recordMapper.updateById(update);
    }

    /**
     * 渲染预警内容。
     *
     * @param device 设备
     * @param metric 指标
     * @param rule 规则
     * @param point 采样点
     * @param triggerTime 触发时间
     * @param t2 当前有效 T2
     * @return 预警内容
     */
    private String warningContent(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                                  GisWarningRuleVo rule, GisWaterQualitySamplePoint point,
                                  LocalDateTime triggerTime, Double t2) {
        String template = StringUtils.blankToDefault(rule.getContentTemplate(), DEFAULT_TEMPLATE);
        Map<String, Object> variables = new HashMap<>();
        variables.put("ruleName", rule.getRuleName());
        variables.put("warningLevel", rule.getWarningLevel());
        variables.put("deviceName", StringUtils.blankToDefault(device.getDeviceName(), ""));
        variables.put("deviceCode", StringUtils.blankToDefault(device.getDeviceCode(), ""));
        variables.put("metricName", metric.getInfo());
        variables.put("metricCode", metric.getCode());
        variables.put("metricValue", point.hasValue() ? String.valueOf(point.value()) : "");
        variables.put("triggerTime", TRIGGER_TIME_FORMATTER.format(triggerTime));
        variables.put("reason", "数值异常");
        variables.put("thresholdDesc", thresholdDesc(rule, metric, t2));
        variables.put("t2", t2 == null ? "" : String.valueOf(t2));
        return templateRenderer.render(template, variables);
    }

    /**
     * 构建阈值说明。
     *
     * <p>只覆盖确实带阈值的报警类型；水位异常、设备异常、持续上涨风险没有阈值可比，
     * 返回空串。<b>刻意不回落 {@code rule.remark}</b>——remark 是供运维阅读的规则备注
     * （如「按 COD 状态机独立判断」「不设最小涨幅」），把它拼进报警正文会让告警文案
     * 混入与现场判断无关的说明。</p>
     *
     * @param rule 规则
     * @param metric 指标
     * @param t2 当前有效 T2，无阈值时为null
     * @return 阈值说明；无阈值语义时返回空串
     */
    private String thresholdDesc(GisWarningRuleVo rule, GisWaterQualityMetricEnum metric, Double t2) {
        String conditionType = rule.getConditionType();
        if (GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode().equals(conditionType)) {
            Double configured = rule.getThresholdValue();
            if (configured != null && configured > 0) {
                return "，阈值>" + configured;
            }
            if (metric == GisWaterQualityMetricEnum.COD) {
                return "，阈值>" + GisWaterQualityRuleSupport.severeAbsoluteThreshold(null);
            }
            return "，阈值>" + GisWaterQualityRuleSupport.thresholdMultiplier(rule.getThresholdMultiplier()) + "×T2";
        }
        if (GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode().equals(conditionType)
            || GisWarningConditionTypeEnum.DIRECT_BREACH.getCode().equals(conditionType)) {
            return t2 == null ? "" : "，二级阈值 T2=" + t2;
        }
        return "";
    }

    /**
     * 计算水位异常成立的采样时刻集合。
     *
     * <p>规则文档要求 COD 与电导率「当前点同时满足」。默认按采样时刻精确相等对齐；
     * 出现实际错位时可放大 {@code water-level-align-tolerance-seconds}。</p>
     *
     * @param cod COD 采样点
     * @param conductivity 电导率采样点
     * @return 水位异常成立的 COD 采样时刻集合
     */
    private Set<LocalDateTime> resolveWaterLevelTimes(LoadedPoints cod, LoadedPoints conductivity,
                                                      GisWaterQualityAlgorithmParams params) {
        if (cod == null || conductivity == null) {
            return Set.of();
        }
        TreeSet<LocalDateTime> bottomTimes = new TreeSet<>();
        for (GisWaterQualitySamplePoint point : conductivity.points()) {
            if (point.hasValue() && GisWaterQualityValiditySupport.isBottom(
                GisWaterQualityMetricEnum.CONDUCTIVITY.getCode(), point.value(), params)
                && point.collectTime() != null) {
                bottomTimes.add(point.collectTime());
            }
        }
        if (bottomTimes.isEmpty()) {
            return Set.of();
        }
        Set<LocalDateTime> result = new HashSet<>();
        for (GisWaterQualitySamplePoint point : cod.points()) {
            if (point.collectTime() == null || !point.hasValue()) {
                continue;
            }
            if (!GisWaterQualityValiditySupport.isBottom(
                GisWaterQualityMetricEnum.COD.getCode(), point.value(), params)) {
                continue;
            }
            if (alignToleranceSeconds <= 0 ? bottomTimes.contains(point.collectTime())
                : withinTolerance(bottomTimes, point.collectTime())) {
                result.add(point.collectTime());
            }
        }
        return result;
    }

    /**
     * 判断给定时刻在容忍窗口内是否存在电导率贴底点。
     *
     * @param bottomTimes 电导率贴底时刻集合
     * @param target 目标时刻
     * @return true 表示存在
     */
    private boolean withinTolerance(TreeSet<LocalDateTime> bottomTimes, LocalDateTime target) {
        LocalDateTime floor = bottomTimes.floor(target);
        if (floor != null && Math.abs(java.time.Duration.between(floor, target).getSeconds()) <= alignToleranceSeconds) {
            return true;
        }
        LocalDateTime ceiling = bottomTimes.ceiling(target);
        return ceiling != null
            && Math.abs(java.time.Duration.between(ceiling, target).getSeconds()) <= alignToleranceSeconds;
    }

    /**
     * 加载某设备某指标的评估窗口。
     *
     * <p>加载范围从「游标 - 上下文」开始，但只评估游标之后的点：设备异常需要最近 8 点、
     * 持续上涨需要前一点，没有上下文就判不了。</p>
     *
     * @param device 设备
     * @param metric 指标
     * @param now 当前时刻
     * @return 采样点与游标
     */
    private LoadedPoints loadPoints(GisMonitorDevice device, GisWaterQualityMetricEnum metric, LocalDateTime now) {
        LocalDateTime cursor = resolveCursor(device.getDeviceId(), metric.getCode(), now);
        LocalDateTime loadFrom = cursor.minusMinutes(GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES);
        List<GisMonitorDataHistoryVo> history = historyStore.queryDeviceHistory(
            device.getDeviceCode(), metric.getCode(), null, loadFrom, now, 0,
            GisWaterQualityWarningConstants.EVALUATION_MAX_POINTS);
        List<GisWaterQualitySamplePoint> raw = new ArrayList<>(history.size());
        for (GisMonitorDataHistoryVo item : history) {
            GisWaterQualitySamplePoint point = GisWaterQualitySamplePoint.of(item, metric.getCode());
            if (point != null) {
                raw.add(point);
            }
        }
        return new LoadedPoints(GisWaterQualityPointDedup.dedup(raw), cursor);
    }

    /**
     * 取某设备某指标的评估游标。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param now 当前时刻
     * @return 游标时刻；从未评估过时取「当前时刻 - 首次回溯」。
     */
    private LocalDateTime resolveCursor(Long deviceId, String metricCode, LocalDateTime now) {
        LocalDateTime latest = null;
        for (GisWaterQualityWarningState state : stateMapper.selectByDeviceAndMetric(deviceId, metricCode)) {
            if (state.getLastEvalTime() != null
                && (latest == null || state.getLastEvalTime().isAfter(latest))) {
                latest = state.getLastEvalTime();
            }
        }
        return latest == null ? now.minusMinutes(initialLookbackMinutes) : latest;
    }

    /**
     * 找出第一个晚于游标的采样点下标。
     *
     * @param points 采样点序列
     * @param cursor 游标
     * @return 下标；全部不晚于游标时返回-1
     */
    private int firstIndexAfter(List<GisWaterQualitySamplePoint> points, LocalDateTime cursor) {
        for (int i = 0; i < points.size(); i++) {
            LocalDateTime time = points.get(i).collectTime();
            if (time != null && time.isAfter(cursor)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 加载该设备的全部水质状态。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 状态键到状态的映射，缺失的键在首次访问时补齐
     */
    private Map<String, GisWaterQualityWarningState> loadStates(Long deviceId, String metricCode) {
        Map<String, GisWaterQualityWarningState> states = new LinkedHashMap<>();
        for (GisWaterQualityWarningState existing : stateMapper.selectByDeviceAndMetric(deviceId, metricCode)) {
            states.put(existing.getStateKey(), existing);
        }
        for (String stateKey : RULE_ORDER) {
            states.computeIfAbsent(stateKey, key -> newState(deviceId, metricCode, key));
        }
        return states;
    }

    /**
     * 构造新状态行。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param stateKey 状态键
     * @return 状态行
     */
    private GisWaterQualityWarningState newState(Long deviceId, String metricCode, String stateKey) {
        GisWaterQualityWarningState state = new GisWaterQualityWarningState();
        state.setDeviceId(deviceId);
        state.setMetricCode(metricCode);
        state.setStateKey(stateKey);
        state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
        state.setConfirmCount(0);
        state.setRecoverCount(0);
        return state;
    }

    /**
     * 保存状态行。
     *
     * @param state 状态
     */
    private void persistState(GisWaterQualityWarningState state) {
        if (state.getStateId() == null) {
            stateMapper.insert(state);
            return;
        }
        stateMapper.updateById(state);
    }

    /**
     * 判断持续上涨风险是否正处于报警中，用作二级破阈与超阈值的门。
     *
     * @param risingState 持续上涨风险的状态
     * @return true 表示已形成上涨风险
     */
    private boolean isRisingActive(GisWaterQualityWarningState risingState) {
        return risingState != null
            && risingState.getOpenWarningId() != null
            && GisWaterQualityRulePhaseEnum.FIRING.getCode().equals(risingState.getState());
    }

    /**
     * 取某指标启用的水质规则，并按判定顺序排序。
     *
     * @param metricCode 指标编码
     * @param metric 指标
     * @return 规则列表
     */
    private List<GisWarningRuleVo> resolveWaterQualityRules(String metricCode, GisWaterQualityMetricEnum metric) {
        List<GisWarningRuleVo> all = ruleCacheService.selectEnabledMetricRules(metricCode).getItems();
        List<GisWarningRuleVo> matched = new ArrayList<>();
        for (GisWarningRuleVo rule : all) {
            if (GisWarningConditionTypeEnum.isWaterQualityRule(rule.getConditionType())) {
                matched.add(rule);
            }
        }
        matched.sort(Comparator.comparingInt(rule -> {
            int position = RULE_ORDER.indexOf(rule.getConditionType());
            return position < 0 ? Integer.MAX_VALUE : position;
        }));
        return matched;
    }

    /**
     * 判断某设备是否有该指标的最新数据。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return true 表示有数据
     */
    private boolean hasLatestMetric(Long deviceId, String metricCode) {
        return latestMapper.selectByDeviceIdAndMetricCode(deviceId, metricCode) != null;
    }

    /**
     * 加载候选设备：存在水质指标最新数据的设备。
     *
     * @return 设备列表
     */
    private Map<Long, GisMonitorDevice> loadCandidateDevices() {
        List<String> metricCodes = new ArrayList<>();
        for (GisWaterQualityMetricEnum metric : GisWaterQualityMetricEnum.values()) {
            metricCodes.add(metric.getCode());
        }
        List<GisMonitorDataLatest> pairs = latestMapper.selectMetricPairs(metricCodes);
        if (pairs.isEmpty()) {
            return Map.of();
        }
        List<Long> deviceIds = pairs.stream()
            .map(GisMonitorDataLatest::getDeviceId)
            .filter(java.util.Objects::nonNull)
            .distinct()
            .toList();
        Map<Long, GisMonitorDevice> devices = new LinkedHashMap<>();
        for (GisMonitorDevice device : deviceMapper.selectMonitorDevicesByIds(deviceIds)) {
            if (StringUtils.isNotBlank(device.getDeviceCode())) {
                devices.put(device.getDeviceId(), device);
            }
        }
        return devices;
    }

    /**
     * 规则在本点的条件求值结果。
     *
     * @param conditionMet 是否满足触发条件
     * @param recoverMet 是否满足恢复条件
     */
    private record RuleGround(boolean conditionMet, boolean recoverMet) {

        /** 两个条件都不满足。 */
        private static final RuleGround NEITHER = new RuleGround(false, false);
    }

    /**
     * 已加载的采样点与评估游标。
     *
     * @param points 去重升序的采样点
     * @param cursor 已评估到的时刻（不含）
     */
    private record LoadedPoints(List<GisWaterQualitySamplePoint> points, LocalDateTime cursor) {
    }

    /** 触发时间格式。 */
    private static final java.time.format.DateTimeFormatter TRIGGER_TIME_FORMATTER =
        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
}

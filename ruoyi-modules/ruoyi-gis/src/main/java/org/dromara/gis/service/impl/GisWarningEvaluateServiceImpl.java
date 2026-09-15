package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * GIS预警规则计算Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningEvaluateServiceImpl implements IGisWarningEvaluateService {

    private static final DateTimeFormatter WARNING_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * 连续上升趋势窗口内最多回看的采样点数。
     */
    private static final int RISING_WINDOW_MAX_POINTS = 1000;

    private final GisWarningRuleCacheService ruleCacheService;
    private final GisWarningRecordMapper recordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisWarningContentTemplateRenderer templateRenderer;

    /**
     * TDengine历史数据存储。
     *
     * <p>必须经由本存储访问 TDengine，不能直接注入 {@code GisMonitorDataHistoryTaosMapper}：
     * 预警评估跑在 {@code IGisMonitorDataWriteService#write} 的 MySQL 事务里，
     * 事务已把主库连接绑定到当前线程，此时一个没有 {@code @DS("tdengine")}
     * 且未挂起事务的 Mapper 会继续走主库，表现为
     * {@code Unknown database 'gis'}（TDengine 的库名被当成 MySQL 库名）。
     * 本存储类上同时声明了 {@code @DS("tdengine")} 与
     * {@code @Transactional(propagation = NOT_SUPPORTED)}，才会真正切库。</p>
     */
    private final GisTdengineMonitorDataHistoryStore historyStore;

    /**
     * 根据监测数据计算预警。
     *
     * @param history 历史监测数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void evaluateMonitorData(GisMonitorDataHistoryVo history) {
        if (history == null || history.getDeviceId() == null || history.getMetricCode() == null) {
            return;
        }
        List<GisWarningRuleVo> rules = ruleCacheService.selectEnabledMetricRules(history.getMetricCode()).getItems();
        for (GisWarningRuleVo rule : rules) {
            if (GisWarningConditionTypeEnum.CONTINUOUS_RISING.getCode().equals(rule.getConditionType())) {
                if (matchesRising(rule, history) && !hasOpenRisingWarning(rule, history)) {
                    createWarning(rule, history);
                }
                continue;
            }
            if (!matches(rule, history)) {
                continue;
            }
            createWarning(rule, history);
        }
    }

    /**
     * 判断规则是否命中。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @return true 表示命中
     */
    private boolean matches(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        if (GisWarningConditionTypeEnum.DATA_ABNORMAL.getCode().equals(rule.getConditionType())
            && !"NORMAL".equals(history.getDataStatus())) {
            return true;
        }
        double value;
        try {
            value = Double.parseDouble(history.getMetricValue());
        } catch (NumberFormatException e) {
            return false;
        }
        return switch (rule.getConditionType()) {
            case "GT" -> rule.getThresholdValue() != null && value > rule.getThresholdValue();
            case "LT" -> rule.getThresholdValue() != null && value < rule.getThresholdValue();
            case "OUT_OF_RANGE" -> (rule.getThresholdMin() != null && value < rule.getThresholdMin())
                || (rule.getThresholdMax() != null && value > rule.getThresholdMax());
            default -> false;
        };
    }

    /**
     * 判断连续上升规则是否命中。
     * 取当前数据采集时间往前推{@code durationMinutes}分钟的窗口，窗口内采样点逐点不下降，
     * 且窗口末值减首值达到最小升幅{@code riseValue}，可选叠加末值超过绝对阈值{@code thresholdValue}。
     *
     * @param rule 预警规则
     * @param history 当前监测数据
     * @return true 表示命中
     */
    private boolean matchesRising(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        if (rule.getDurationMinutes() == null || rule.getDurationMinutes() <= 0
            || rule.getRiseValue() == null || rule.getRiseValue() <= 0) {
            return false;
        }
        LocalDateTime endTime = history.getCollectTime() == null ? LocalDateTime.now() : history.getCollectTime();
        LocalDateTime beginTime = endTime.minusMinutes(rule.getDurationMinutes());
        List<GisMonitorDataHistoryVo> window = selectRisingWindow(history, beginTime, endTime);
        if (window == null) {
            return false;
        }
        return isRisingMatch(rule, window);
    }

    /**
     * 查询连续上升评估窗口内的历史采样点。
     *
     * <p>窗口取原始采样点（不做时间聚合），因此时间粒度传 {@code null}。</p>
     *
     * @param history 当前监测数据
     * @param beginTime 窗口开始时间
     * @param endTime 窗口结束时间
     * @return 采样点列表，无法查询时返回null
     */
    private List<GisMonitorDataHistoryVo> selectRisingWindow(GisMonitorDataHistoryVo history, LocalDateTime beginTime, LocalDateTime endTime) {
        String deviceCode = history.getDevice() == null ? null : history.getDevice().getDeviceCode();
        if (StringUtils.isBlank(deviceCode)) {
            return null;
        }
        return historyStore.queryDeviceHistory(
            deviceCode, history.getMetricCode(), null, beginTime, endTime, 0, RISING_WINDOW_MAX_POINTS);
    }

    /**
     * 判断窗口采样点是否满足连续上升条件。
     * 采样点按采集时间升序排序后判断：
     * 逐点不下降：窗口内每个采样点都大于等于前一个点；
     * 总升幅达标：末值减首值达到最小升幅；
     * 可选绝对阈值：配置时末值还需大于该阈值。
     *
     * @param rule 预警规则
     * @param points 窗口采样点（顺序不限）
     * @return true 表示满足连续上升
     */
    static boolean isRisingMatch(GisWarningRuleVo rule, List<GisMonitorDataHistoryVo> points) {
        if (points == null || points.size() < 2) {
            return false;
        }
        List<GisMonitorDataHistoryVo> ordered = new ArrayList<>(points);
        ordered.sort(Comparator.comparing(GisMonitorDataHistoryVo::getCollectTime,
            Comparator.nullsLast(Comparator.naturalOrder())));
        List<Double> values = new ArrayList<>();
        for (GisMonitorDataHistoryVo point : ordered) {
            try {
                values.add(Double.parseDouble(point.getMetricValue()));
            } catch (NumberFormatException | NullPointerException e) {
                return false;
            }
        }
        for (int i = 1; i < values.size(); i++) {
            if (values.get(i) < values.get(i - 1)) {
                return false;
            }
        }
        double totalRise = values.get(values.size() - 1) - values.get(0);
        if (totalRise < rule.getRiseValue()) {
            return false;
        }
        return rule.getThresholdValue() == null || values.get(values.size() - 1) > rule.getThresholdValue();
    }

    /**
     * 判断同规则、设备、指标下是否已存在未闭环的预警记录。
     *
     * @param rule 预警规则
     * @param history 当前监测数据
     * @return true 表示已存在未闭环记录
     */
    private boolean hasOpenRisingWarning(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        return recordMapper.selectOpenByRuleAndDeviceMetric(rule.getRuleId(), history.getDeviceId(),
            history.getMetricCode(), history.getTargetType(), history.getTargetId()) != null;
    }

    /**
     * 创建预警记录和待发送通知。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     */
    private void createWarning(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        LocalDateTime triggerTime = history.getCollectTime() == null ? LocalDateTime.now() : history.getCollectTime();
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningCode("WRN-" + System.currentTimeMillis());
        record.setWarningTitle(rule.getRuleName());
        record.setWarningLevel(rule.getWarningLevel());
        record.setWarningType(rule.getWarningType());
        record.setRuleId(rule.getRuleId());
        record.setDeviceId(history.getDeviceId());
        record.setTargetType(history.getTargetType());
        record.setTargetId(history.getTargetId());
        record.setDeptId(history.getDeptId());
        record.setEnterpriseId(history.getEnterpriseId());
        record.setMetricCode(history.getMetricCode());
        record.setMetricValue(history.getMetricValue());
        record.setThresholdDesc(thresholdDesc(rule));
        record.setWarningContent(warningContent(rule, history, triggerTime));
        record.setTriggerTime(triggerTime);
        record.setLatestTriggerTime(triggerTime);
        record.setTriggerCount(1);
        record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
        recordMapper.insert(record);

        GisNotificationLog log = new GisNotificationLog();
        log.setBizType("WARNING");
        log.setBizId(record.getWarningId());
        log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
        log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
        log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
        notificationLogMapper.insert(log);
    }

    /**
     * 构建阈值说明。
     *
     * @param rule 预警规则
     * @return 阈值说明
     */
    private String thresholdDesc(GisWarningRuleVo rule) {
        return switch (rule.getConditionType()) {
            case "GT" -> ">" + rule.getThresholdValue();
            case "LT" -> "<" + rule.getThresholdValue();
            case "OUT_OF_RANGE" -> rule.getThresholdMin() + "~" + rule.getThresholdMax();
            case "CONTINUOUS_RISING" -> risingDesc(rule);
            default -> rule.getConditionType();
        };
    }

    /**
     * 构建连续上升阈值说明。
     *
     * @param rule 预警规则
     * @return 阈值说明
     */
    private String risingDesc(GisWarningRuleVo rule) {
        String desc = rule.getDurationMinutes() + "分钟内连续上升且总升幅≥" + rule.getRiseValue();
        if (rule.getThresholdValue() != null) {
            desc += "，且值>" + rule.getThresholdValue();
        }
        return desc;
    }

    /**
     * 渲染指标预警内容。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @param triggerTime 触发时间
     * @return 预警内容
     */
    private String warningContent(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
        String template = StringUtils.blankToDefault(rule.getContentTemplate(),
            "{targetName}({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}{conditionText}{thresholdDesc}");
        return templateRenderer.render(template, warningVariables(rule, history, triggerTime));
    }

    /**
     * 构建指标预警模板变量。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @param triggerTime 触发时间
     * @return 模板变量
     */
    private Map<String, Object> warningVariables(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
        return Map.ofEntries(
            Map.entry("ruleName", value(rule.getRuleName())),
            Map.entry("warningLevel", value(rule.getWarningLevel())),
            Map.entry("warningType", value(rule.getWarningType())),
            Map.entry("triggerTime", WARNING_TIME_FORMATTER.format(triggerTime)),
            Map.entry("enterpriseName", history.getEnterprise() == null ? "" : value(history.getEnterprise().getEnterpriseName())),
            Map.entry("targetType", value(history.getTargetType())),
            Map.entry("targetName", value(history.getTargetName())),
            Map.entry("targetCode", value(history.getTargetCode())),
            Map.entry("deviceName", history.getDevice() == null ? "" : value(history.getDevice().getDeviceName())),
            Map.entry("deviceCode", history.getDevice() == null ? "" : value(history.getDevice().getDeviceCode())),
            Map.entry("metricName", value(history.getMetricName())),
            Map.entry("metricCode", value(history.getMetricCode())),
            Map.entry("metricValue", value(history.getMetricValue())),
            Map.entry("thresholdValue", value(rule.getThresholdValue())),
            Map.entry("thresholdMin", value(rule.getThresholdMin())),
            Map.entry("thresholdMax", value(rule.getThresholdMax())),
            Map.entry("riseValue", value(rule.getRiseValue())),
            Map.entry("durationMinutes", value(rule.getDurationMinutes())),
            Map.entry("thresholdDesc", thresholdDesc(rule)),
            Map.entry("conditionText", conditionText(rule.getConditionType()))
        );
    }

    /**
     * 转换变量值。
     *
     * @param value 变量值
     * @return 字符串值
     */
    private String value(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    /**
     * 条件类型展示文本。
     *
     * @param conditionType 条件类型
     * @return 展示文本
     */
    private String conditionText(String conditionType) {
        return switch (conditionType) {
            case "GT" -> "大于";
            case "LT" -> "小于";
            case "OUT_OF_RANGE" -> "区间外";
            case "DATA_ABNORMAL" -> "数据异常";
            case "CONTINUOUS_RISING" -> "持续上升";
            default -> StringUtils.blankToDefault(conditionType, "");
        };
    }
}

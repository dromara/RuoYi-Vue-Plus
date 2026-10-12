package org.dromara.gis.domain.param;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 水质报警规则的算法口径参数。
 *
 * <p>《水质报警规则》里的标定值（85% 覆盖率、30 天周期、8 点回看、75% 贴底率等）原先固化在
 * {@code GisWaterQualityWarningConstants} 里，改一次要改代码、重编译、重启。试运行阶段这些值
 * 几乎一定会被调，因此改为<b>数据库表承载 + 内存缓存</b>：表里的值覆盖本类的默认值，
 * 修改后刷新缓存即生效，不需要重启。</p>
 *
 * <p>本类同时是「默认值清单」：{@link #DEFAULT_VALUES} 列出全部参数键与出厂取值，
 * 表里缺行时自动回落到默认值，因此<b>打补丁式的表数据不会让引擎崩</b>。</p>
 *
 * <p><b>关于键的命名</b>：全局参数用扁平键（{@code mode_window_ratio}）；
 * 按指标取值不同的参数用 {@code 指标编码.键} 的形式（{@code COD.tolerance_floor}）。
 * 取值只走 {@code '.*'} 这一层，不再引入设备级覆盖——同一型号的水质仪表量程一致，
 * 设备级参数会让「为什么这台设备和那台不一样」变得无法回答。</p>
 *
 * <p><b>⚠️ 本类不得声明为 {@code final}</b>：它被 {@code @Cacheable} 直接缓存，而 RuoYi 的缓存
 * 用 Redisson {@code TypedJsonJackson3Codec}——写入按运行时类序列化，在
 * {@code DefaultTyping.NON_FINAL} 下 final 类<b>不写类型信息</b>；读取却固定按 {@code Object}
 * 反序列化、要求必须带类型信息。两端不对称，final 类的对象一旦落库就再也读不出来
 * （报 {@code need Array value to contain As.WRAPPER_ARRAY type information for class java.lang.Object}）。
 * 实测踩过：阈值重算与报警评估全线失败，且日志只报「重算失败」，看不出与缓存有关。
 * 构造函数显式标注 {@code @JsonCreator}，避免依赖 Jackson 的构造器推断。
 * 该约束由 {@code GisCachePolicyTest} 静态守住。</p>
 *
 * @author Liu Hao
 */
public class GisWaterQualityAlgorithmParams {

    /** 按指标参数的键分隔符。 */
    public static final String METRIC_KEY_SEPARATOR = ".";

    /** 85% 众数区间覆盖率。 */
    public static final String KEY_MODE_WINDOW_RATIO = "mode_window_ratio";
    /** MAD 到标准差的一致性系数。 */
    public static final String KEY_MAD_TO_SIGMA = "mad_to_sigma";
    /** 阈值的中位数标准差倍数。 */
    public static final String KEY_SIGMA_MULTIPLIER = "sigma_multiplier";
    /** 容差的窗口宽度比例。 */
    public static final String KEY_TOLERANCE_RATIO = "tolerance_ratio";
    /** 异常上界相对日常上界的倍数。 */
    public static final String KEY_ABNORMAL_UPPER_MULTIPLIER = "abnormal_upper_multiplier";
    /** 支撑阈值统计的最小有效样本数。 */
    public static final String KEY_MIN_THRESHOLD_SAMPLE_COUNT = "min_threshold_sample_count";
    /** 阈值重算周期（天）。 */
    public static final String KEY_THRESHOLD_REFRESH_PERIOD_DAYS = "threshold_refresh_period_days";
    /** 阈值取样窗口长度（天）。 */
    public static final String KEY_THRESHOLD_SAMPLE_WINDOW_DAYS = "threshold_sample_window_days";
    /** 手动计算单次最大设备数。 */
    public static final String KEY_MANUAL_CALC_MAX_DEVICES = "manual_calc_max_devices";
    /** 手动计算单次最大时间跨度（天）。 */
    public static final String KEY_MANUAL_CALC_MAX_WINDOW_DAYS = "manual_calc_max_window_days";
    /** 设备异常回看点数量。 */
    public static final String KEY_DEVICE_ABNORMAL_LOOKBACK = "device_abnormal_lookback";
    /** 设备异常贴底率阈值。 */
    public static final String KEY_DEVICE_ABNORMAL_BOTTOM_RATIO = "device_abnormal_bottom_ratio";
    /** 设备异常静默窗口（分钟）。 */
    public static final String KEY_DEVICE_ABNORMAL_SILENCE_MINUTES = "device_abnormal_silence_minutes";
    /** 尖峰判据的倍数。 */
    public static final String KEY_SPIKE_MULTIPLIER = "spike_multiplier";
    /** 尖峰判据的邻点差异比例。 */
    public static final String KEY_SPIKE_NEIGHBOR_DIFF_RATIO = "spike_neighbor_diff_ratio";
    /** 时间连续性下界（分钟）。 */
    public static final String KEY_CONTINUITY_MIN_MINUTES = "continuity_min_minutes";
    /** 时间连续性上界（分钟）。 */
    public static final String KEY_CONTINUITY_MAX_MINUTES = "continuity_max_minutes";
    /**
     * 重置周期（小时）。
     *
     * <p>语义是<b>周期长度</b>而非「每日时刻」：24 表示每日 00:00 重置、12 表示每日 00:00 与 12:00、
     * 48 表示隔日 00:00。边界锚定 00:00 的等间隔网格，由
     * {@code GisWarningResetPeriodSupport} 计算。</p>
     */
    public static final String KEY_RESET_INTERVAL_HOURS = "reset_interval_hours";
    /** 容差下限（按指标）。 */
    public static final String KEY_TOLERANCE_FLOOR = "tolerance_floor";
    /** 贴底上界（按指标，COD 用）。 */
    public static final String KEY_BOTTOM_UPPER = "bottom_upper";
    /** 贴底取值（按指标，电导率用）。 */
    public static final String KEY_BOTTOM_VALUE = "bottom_value";
    /** 量程上界（按指标，COD 用）。 */
    public static final String KEY_OVER_RANGE = "over_range";
    /**
     * 阈值统计的剔除下界（按指标）。
     *
     * <p>低于该值的样本不纳入阈值统计：COD 低于 {@code 0.1}、电导率低于 {@code 100}。
     * 该口径只作用于阈值计算，<b>不</b>改变预警评估链路里
     * {@code GisWaterQualityValiditySupport} 的有效值/设备异常判定。</p>
     */
    public static final String KEY_THRESHOLD_EXCLUDE_LOWER_BOUND = "threshold_exclude_lower_bound";
    /** 阈值物理下界（按指标，COD 用）。 */
    public static final String KEY_T2_LOWER_BOUND = "t2_lower_bound";
    /** 阈值物理上界（按指标，COD 用）。 */
    public static final String KEY_T2_UPPER_BOUND = "t2_upper_bound";

    /**
     * 出厂默认值。
     *
     * <p>键的顺序即运维界面的展示顺序。数值全部来自《水质报警规则》文档，
     * 是「甲方认可的口径」，改动前应先取得确认。</p>
     */
    private static final Map<String, Double> DEFAULT_VALUES;

    static {
        Map<String, Double> defaults = new LinkedHashMap<>();
        defaults.put(KEY_MODE_WINDOW_RATIO, 0.85D);
        defaults.put(KEY_MAD_TO_SIGMA, 1.4826D);
        defaults.put(KEY_SIGMA_MULTIPLIER, 3D);
        defaults.put(KEY_TOLERANCE_RATIO, 0.05D);
        defaults.put(KEY_ABNORMAL_UPPER_MULTIPLIER, 2D);
        defaults.put(KEY_MIN_THRESHOLD_SAMPLE_COUNT, 20D);
        defaults.put(KEY_THRESHOLD_REFRESH_PERIOD_DAYS, 30D);
        defaults.put(KEY_THRESHOLD_SAMPLE_WINDOW_DAYS, 30D);
        defaults.put(KEY_MANUAL_CALC_MAX_DEVICES, 100D);
        defaults.put(KEY_MANUAL_CALC_MAX_WINDOW_DAYS, 365D);
        defaults.put(KEY_DEVICE_ABNORMAL_LOOKBACK, 8D);
        defaults.put(KEY_DEVICE_ABNORMAL_BOTTOM_RATIO, 0.75D);
        defaults.put(KEY_DEVICE_ABNORMAL_SILENCE_MINUTES, 30D);
        defaults.put(KEY_SPIKE_MULTIPLIER, 3D);
        defaults.put(KEY_SPIKE_NEIGHBOR_DIFF_RATIO, 0.3D);
        defaults.put(KEY_CONTINUITY_MIN_MINUTES, 5D);
        defaults.put(KEY_CONTINUITY_MAX_MINUTES, 25D);
        defaults.put(KEY_RESET_INTERVAL_HOURS, 24D);
        for (GisWaterQualityMetricEnum metric : GisWaterQualityMetricEnum.values()) {
            defaults.put(metricKey(metric, KEY_TOLERANCE_FLOOR),
                metric == GisWaterQualityMetricEnum.COD ? 0.1D : 1.0D);
            // 异常低值剔除下界：COD 低于 0.1、电导率低于 100 不纳入阈值统计
            defaults.put(metricKey(metric, KEY_THRESHOLD_EXCLUDE_LOWER_BOUND),
                metric == GisWaterQualityMetricEnum.COD ? 0.1D : 100D);
        }
        defaults.put(metricKey(GisWaterQualityMetricEnum.COD, KEY_BOTTOM_UPPER), 0.1D);
        defaults.put(metricKey(GisWaterQualityMetricEnum.COD, KEY_OVER_RANGE), 499D);
        defaults.put(metricKey(GisWaterQualityMetricEnum.COD, KEY_T2_LOWER_BOUND), 0.1D);
        defaults.put(metricKey(GisWaterQualityMetricEnum.COD, KEY_T2_UPPER_BOUND), 499D);
        defaults.put(metricKey(GisWaterQualityMetricEnum.CONDUCTIVITY, KEY_BOTTOM_VALUE), 0D);
        DEFAULT_VALUES = Map.copyOf(defaults);
    }

    /** 生效值，已合并默认值与数据库覆盖。 */
    private final Map<String, Double> values;

    /**
     * 构造参数对象。
     *
     * <p>显式声明为 Jackson 的构造器：该类要能被缓存反序列化还原。若依赖 Jackson 的
     * 构造器推断，单参数构造器存在被当成「委托构造器」的风险，会把整个 JSON 当成
     * {@code values} 参数传入，静默产出错误的参数值。</p>
     *
     * @param values 完整生效值
     */
    @JsonCreator
    private GisWaterQualityAlgorithmParams(@JsonProperty("values") Map<String, Double> values) {
        this.values = values;
    }

    /**
     * 取出厂默认参数。
     *
     * @return 参数对象
     */
    public static GisWaterQualityAlgorithmParams defaults() {
        return new GisWaterQualityAlgorithmParams(new LinkedHashMap<>(DEFAULT_VALUES));
    }

    /**
     * 用数据库取值覆盖默认值。
     *
     * <p>只覆盖 {@link #DEFAULT_VALUES} 中已声明的键：表里多出的脏键会被忽略，
     * 以免把拼错的参数当成生效值；表里缺失的键保留默认值，打补丁式数据不会让引擎崩。</p>
     *
     * @param stored 数据库取值，键为参数键，可为null
     * @return 参数对象
     */
    public static GisWaterQualityAlgorithmParams of(Map<String, Double> stored) {
        Map<String, Double> merged = new LinkedHashMap<>(DEFAULT_VALUES);
        if (stored != null) {
            stored.forEach((key, value) -> {
                if (key != null && value != null && DEFAULT_VALUES.containsKey(key)) {
                    merged.put(key, value);
                }
            });
        }
        return new GisWaterQualityAlgorithmParams(merged);
    }

    /**
     * 取出厂默认值清单，供初始化脚本与运维界面使用。
     *
     * @return 参数键到默认值的映射（不可变）
     */
    public static Map<String, Double> defaultValues() {
        return DEFAULT_VALUES;
    }

    /**
     * 判断是否为已声明的参数键。
     *
     * @param key 参数键
     * @return true 表示已声明
     */
    public static boolean isKnownKey(String key) {
        return key != null && DEFAULT_VALUES.containsKey(key);
    }

    /**
     * 构造按指标的参数键。
     *
     * @param metric 指标
     * @param key 参数键
     * @return 组合键
     */
    public static String metricKey(GisWaterQualityMetricEnum metric, String key) {
        return metric.getCode() + METRIC_KEY_SEPARATOR + key;
    }

    /**
     * 构造按指标的参数键。
     *
     * @param metricCode 指标编码
     * @param key 参数键
     * @return 组合键
     */
    public static String metricKey(String metricCode, String key) {
        return metricCode + METRIC_KEY_SEPARATOR + key;
    }

    /** @return 85% 众数区间覆盖率。 */
    public double modeWindowRatio() {
        return value(KEY_MODE_WINDOW_RATIO);
    }

    /** @return MAD 到标准差的一致性系数。 */
    public double madToSigma() {
        return value(KEY_MAD_TO_SIGMA);
    }

    /** @return 阈值的中位数标准差倍数。 */
    public double sigmaMultiplier() {
        return value(KEY_SIGMA_MULTIPLIER);
    }

    /** @return 容差的窗口宽度比例。 */
    public double toleranceRatio() {
        return value(KEY_TOLERANCE_RATIO);
    }

    /** @return 异常上界倍数。 */
    public double abnormalUpperMultiplier() {
        return value(KEY_ABNORMAL_UPPER_MULTIPLIER);
    }

    /** @return 支撑阈值统计的最小有效样本数。 */
    public int minThresholdSampleCount() {
        return intValue(KEY_MIN_THRESHOLD_SAMPLE_COUNT);
    }

    /** @return 阈值重算周期（天）。 */
    public int thresholdRefreshPeriodDays() {
        return intValue(KEY_THRESHOLD_REFRESH_PERIOD_DAYS);
    }

    /** @return 阈值取样窗口长度（天）。 */
    public int thresholdSampleWindowDays() {
        return intValue(KEY_THRESHOLD_SAMPLE_WINDOW_DAYS);
    }

    /**
     * 取手动计算单次最大设备数。
     *
     * <p>限制同步接口的读取量：全量候选设备同步计算可能读取十万点级 TDengine 数据，
     * 超过上限直接拒绝并提示缩小范围。</p>
     *
     * @return 单次最大设备数
     */
    public int manualCalcMaxDevices() {
        return intValue(KEY_MANUAL_CALC_MAX_DEVICES);
    }

    /**
     * 取手动计算单次最大时间跨度（天）。
     *
     * @return 单次最大时间跨度（天）
     */
    public int manualCalcMaxWindowDays() {
        return intValue(KEY_MANUAL_CALC_MAX_WINDOW_DAYS);
    }

    /** @return 设备异常回看点数量。 */
    public int deviceAbnormalLookback() {
        return intValue(KEY_DEVICE_ABNORMAL_LOOKBACK);
    }

    /** @return 设备异常贴底率阈值。 */
    public double deviceAbnormalBottomRatio() {
        return value(KEY_DEVICE_ABNORMAL_BOTTOM_RATIO);
    }

    /**
     * @return 设备异常静默窗口（分钟）；取 0 表示关闭该窗口，只保留点位级的设备异常门。
     */
    public int deviceAbnormalSilenceMinutes() {
        return intValue(KEY_DEVICE_ABNORMAL_SILENCE_MINUTES);
    }

    /** @return 尖峰判据倍数。 */
    public double spikeMultiplier() {
        return value(KEY_SPIKE_MULTIPLIER);
    }

    /** @return 尖峰判据的邻点差异比例。 */
    public double spikeNeighborDiffRatio() {
        return value(KEY_SPIKE_NEIGHBOR_DIFF_RATIO);
    }

    /** @return 时间连续性下界（分钟）。 */
    public int continuityMinMinutes() {
        return intValue(KEY_CONTINUITY_MIN_MINUTES);
    }

    /** @return 时间连续性上界（分钟）。 */
    public int continuityMaxMinutes() {
        return intValue(KEY_CONTINUITY_MAX_MINUTES);
    }

    /**
     * 取重置周期（小时）。
     *
     * <p>返回值即参数语义本身：周期长度。调用方不应把它当「每日几点」解释——
     * 边界由 {@code GisWarningResetPeriodSupport} 依等间隔网格算出。</p>
     *
     * @return 重置周期（小时）
     */
    public int resetIntervalHours() {
        return intValue(KEY_RESET_INTERVAL_HOURS);
    }

    /**
     * 取指标的容差下限。
     *
     * @param metricCode 指标编码
     * @return 容差下限
     */
    public double toleranceFloor(String metricCode) {
        return metricValue(metricCode, KEY_TOLERANCE_FLOOR);
    }

    /**
     * 取指标的贴底上界（COD：`x <= 该值` 判为贴底）。
     *
     * @param metricCode 指标编码
     * @return 贴底上界
     */
    public double bottomUpper(String metricCode) {
        return metricValue(metricCode, KEY_BOTTOM_UPPER);
    }

    /**
     * 取指标的贴底取值（电导率：`x == 该值` 判为贴底）。
     *
     * @param metricCode 指标编码
     * @return 贴底取值
     */
    public double bottomValue(String metricCode) {
        return metricValue(metricCode, KEY_BOTTOM_VALUE);
    }

    /**
     * 取指标的量程上界。
     *
     * @param metricCode 指标编码
     * @return 量程上界
     */
    public double overRange(String metricCode) {
        return metricValue(metricCode, KEY_OVER_RANGE);
    }

    /**
     * 取阈值统计的剔除下界。
     *
     * <p>低于该值的样本不纳入阈值统计。该口径只作用于阈值计算，
     * 不影响预警评估链路的有效值判定。</p>
     *
     * @param metricCode 指标编码
     * @return 剔除下界
     */
    public double thresholdExcludeLowerBound(String metricCode) {
        return metricValue(metricCode, KEY_THRESHOLD_EXCLUDE_LOWER_BOUND);
    }

    /**
     * 取指标阈值的物理下界。
     *
     * @param metricCode 指标编码
     * @return 物理下界
     */
    public double t2LowerBound(String metricCode) {
        return metricValue(metricCode, KEY_T2_LOWER_BOUND);
    }

    /**
     * 取指标阈值的物理上界。
     *
     * @param metricCode 指标编码
     * @return 物理上界
     */
    public double t2UpperBound(String metricCode) {
        return metricValue(metricCode, KEY_T2_UPPER_BOUND);
    }

    /**
     * 取按指标的参数值。
     *
     * @param metricCode 指标编码
     * @param key 参数键
     * @return 参数值；未声明时返回0
     */
    private double metricValue(String metricCode, String key) {
        return value(metricKey(metricCode, key));
    }

    /**
     * 取参数值。
     *
     * @param key 参数键
     * @return 参数值；未声明时返回0
     */
    private double value(String key) {
        Double current = values.get(key);
        return current == null ? 0D : current;
    }

    /**
     * 取整数参数值。
     *
     * @param key 参数键
     * @return 四舍五入后的整数
     */
    private int intValue(String key) {
        return (int) Math.round(value(key));
    }
}

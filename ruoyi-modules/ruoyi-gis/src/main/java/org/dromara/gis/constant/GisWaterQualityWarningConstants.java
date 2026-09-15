package org.dromara.gis.constant;

/**
 * 水质报警规则的工程常量。
 *
 * <p><b>本类只放「工程性」取值</b>——加载窗口、单轮上限、规则默认点数这类改了会影响运行行为、
 * 但不属于业务口径的值。它们不随试运行调参而变化，因此保持为具名常量。</p>
 *
 * <p><b>业务口径参数（85% 覆盖率、30 天周期、8 点回看、75% 贴底率、5/25 分钟连续性等）
 * 不在这里</b>，已迁到数据库表 {@code gis_water_quality_warning_param}，由
 * {@code GisWaterQualityAlgorithmParams} 承载默认值并接受表值覆盖。理由是这些值在试运行阶段
 * 几乎一定会被调整，固化在代码里意味着每次调参都要改代码、重编译、重启。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityWarningConstants {

    /**
     * 单设备单指标一次阈值计算最多读取的采样点数。
     */
    public static final int THRESHOLD_WINDOW_MAX_POINTS = 20000;

    /**
     * 阈值派生各输出量保留的小数位数。
     *
     * <p>取整在派生器内完成（而不是只在页面或导出时格式化），使「判定用的 T2」
     * 与「核查页看到的 T2」是同一个值——否则运维按页面上的数复核报警时会得到不一致的结论。</p>
     */
    public static final int THRESHOLD_VALUE_SCALE = 2;

    /**
     * 评估时在游标之前额外加载的上下文分钟数。
     *
     * <p>设备异常需要最近 8 点、持续上涨需要 5 点、窗口型报警需要 4 点，
     * 这些都要求候选点之前还有足够的历史可比对。按最大间隔 25 分钟算，
     * 8 个点最多跨越 175 分钟，取 240 分钟留出余量。</p>
     *
     * <p>注意：这里的 25 分钟若通过参数表被放大，本值也应同步放大，否则上下文不够。</p>
     */
    public static final int EVALUATION_CONTEXT_MINUTES = 240;

    /**
     * 某设备某指标首次评估时向前回溯的分钟数。
     *
     * <p>不做历史回算，只从启用时刻起增量生效，因此首轮取一个够用的窗口即可。</p>
     */
    public static final int DEFAULT_INITIAL_LOOKBACK_MINUTES = 1440;

    /**
     * 单设备单指标一轮评估最多加载的采样点数。
     */
    public static final int EVALUATION_MAX_POINTS = 5000;

    /**
     * 水位异常跨指标对齐的默认容忍秒数（0 表示按采样时刻精确相等）。
     */
    public static final int DEFAULT_WATER_LEVEL_ALIGN_TOLERANCE_SECONDS = 0;

    /**
     * 持续上涨风险的默认确认点数（连续上涨次数 + 1）。
     */
    public static final int DEFAULT_RISING_CONFIRM_POINTS = 5;

    /**
     * 持续上涨风险的默认恢复点数（连续不再上涨次数）。
     */
    public static final int DEFAULT_RISING_RECOVER_POINTS = 2;

    /**
     * 二级破阈报警的默认确认点数。
     */
    public static final int DEFAULT_LEVEL2_CONFIRM_POINTS = 4;

    /**
     * 二级破阈与超阈值报警的默认恢复点数。
     */
    public static final int DEFAULT_BREACH_RECOVER_POINTS = 4;

    /**
     * 超阈值报警的默认确认点数。
     */
    public static final int DEFAULT_DIRECT_BREACH_CONFIRM_POINTS = 3;

    /**
     * 瞬时型报警（水位异常、设备异常、三级）的默认确认点数。
     */
    public static final int DEFAULT_INSTANT_CONFIRM_POINTS = 1;

    /**
     * COD 三级严重超标报警的默认固定阈值（规则表可覆盖）。
     */
    public static final double DEFAULT_COD_SEVERE_THRESHOLD = 40D;

    /**
     * 电导率三级严重超标报警相对 T2 的默认倍数（规则表可覆盖）。
     */
    public static final double DEFAULT_CONDUCTIVITY_SEVERE_MULTIPLIER = 1.3D;

    private GisWaterQualityWarningConstants() {
    }
}

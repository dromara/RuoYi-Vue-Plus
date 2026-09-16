package org.dromara.gis.service.support;

import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;

import java.util.Set;

/**
 * 水质报警判定的门控规则。
 *
 * <p>《水质报警规则》§1 规定了几条「例外优先」条款，实现上表现为四道<b>互斥门</b>：
 * 命中时不是「顺延到下一条」，而是该规则本点<b>既不确认也不恢复</b>——计数一并清零。
 * 这些门是整套判定里最容易改错的部分，因此从编排层抽出来做成纯函数：
 * 判断只取决于条件类型与输入标志，不需要 Spring 上下文就能穷举验证。</p>
 *
 * <p>四道门的优先级：水位异常 &gt; 设备异常 &gt; 设备异常静默窗口 &gt; 阈值缺失。
 * 调用方按此顺序依次询问，任一命中即终止该规则的判定。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityGateSupport {

    /**
     * 依赖派生阈值 T2 的条件类型。
     *
     * <p>刻意<b>不含</b> {@code RISING_RISK}（持续上涨风险）：它的判据只有「连续 4 次上涨」，
     * 与 T2 无关。曾按「属于水质报警」这个分类把它一并划进来，等于用一个不相关的统计量
     * 去抑制一个纯趋势信号；也不含 COD 的三级严重超标（用固定阈值 40，冷启动期间应照常生效）。</p>
     */
    private static final Set<String> T2_DEPENDENT_CONDITION_TYPES = Set.of(
        GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
        GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()
    );

    /**
     * 设备异常静默窗口<b>不</b>挡的规则。
     *
     * <p>这里用「豁免清单」而不是「拦截清单」：静默期数据的语义是「不可信，先别报」，
     * 因此将来新增的规则默认落在静默范围内，而不会因为漏配而绕过去。</p>
     *
     * <ul>
     *   <li><b>设备异常自身</b>——挡住它会让报警永远无法自动恢复（恢复条件同为「不再满足设备异常」）。</li>
     *   <li><b>水位异常</b>——它是「两指标同时贴底」的跨指标判定，与某单个指标的读数形态不是一回事；
     *       且它是判定顺序里的第一道门，被后面的门挡住会直接破坏「水位异常优先」这一既有语义。</li>
     * </ul>
     */
    private static final Set<String> DEVICE_SILENCE_EXEMPT_CONDITION_TYPES = Set.of(
        GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode(),
        GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode()
    );

    private GisWaterQualityGateSupport() {
    }

    /**
     * 第一道门：水位异常。
     *
     * <p>水位异常命中的时刻，除水位异常自身以外的所有规则都不参与判定。
     * 「COD 与电导率同时贴底」几乎必然连带触发设备异常判据（贴底率）与阈值比较，
     * 若不设这道门，同一时刻会同时冒出多条含义重复的报警。</p>
     *
     * @param conditionType 条件类型
     * @param waterLevelTime 本点是否为水位异常时刻
     * @return true 表示该规则本点被门挡住
     */
    public static boolean blockedByWaterLevel(String conditionType, boolean waterLevelTime) {
        return waterLevelTime
            && !GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode().equals(conditionType);
    }

    /**
     * 第二道门：设备异常。
     *
     * <p>检测值已判为设备异常时，基于该数值的大小比较没有意义，因此三级严重超标、
     * 二级破阈、超阈值报警都不参与判定。</p>
     *
     * <p>刻意<b>不挡</b>两类规则：</p>
     * <ul>
     *   <li><b>设备异常自身</b>——挡住它会让报警永远无法自动恢复（恢复条件同为「不再满足设备异常」）。</li>
     *   <li><b>持续上涨风险</b>——它是趋势信号，设备偶尔贴底不影响「连着四次比上一次高」这一事实；
     *       挡掉它会让设备越不稳定的站点越报不出上涨。</li>
     * </ul>
     *
     * @param conditionType 条件类型
     * @param deviceAbnormal 本点是否判为设备异常
     * @return true 表示该规则本点被门挡住
     */
    public static boolean blockedByDeviceAbnormal(String conditionType, boolean deviceAbnormal) {
        if (!deviceAbnormal) {
            return false;
        }
        return T2_DEPENDENT_CONDITION_TYPES.contains(conditionType)
            || GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode().equals(conditionType);
    }

    /**
     * 第三道门：设备异常之后的静默窗口。
     *
     * <p>判为设备异常的时刻起算、长度由参数
     * {@code device_abnormal_silence_minutes}（默认 30 分钟）决定的窗口内，该指标的数据一律视为
     * 因设备异常而无效，除设备异常自身与水位异常外<b>其余规则一律不参与</b>——
     * 包括 {@link #blockedByDeviceAbnormal} 刻意放过的持续上涨风险。</p>
     *
     * <p><b>与第二道门的关系</b>：本门在行为上覆盖了第二道门（窗口必然包含开启它的那个设备异常点），
     * 但两者表达的是两件事——第二道门说「<i>本点</i>的数值不可信」，本门说「<i>触发之后一段时间</i>
     * 的数据不可信」。保留第二道门不仅让点位级语义可独立验证，也保证把静默窗口参数置 0
     * （窗口关闭）时设备异常的处置不随之消失。</p>
     *
     * @param conditionType 条件类型
     * @param silenced 本点是否落在设备异常静默窗口内
     * @return true 表示该规则本点被门挡住
     */
    public static boolean blockedByDeviceSilence(String conditionType, boolean silenced) {
        return silenced && !DEVICE_SILENCE_EXEMPT_CONDITION_TYPES.contains(conditionType);
    }

    /**
     * 第三道门：无可用派生阈值。
     *
     * <p>该设备该指标尚无阈值（冷启动样本不足、或派生结果超出物理范围）时，
     * 依赖 T2 的规则一律不参与——用不足的样本算出的阈值报警会让运维对报警失去信任。</p>
     *
     * <p>例外：COD 的三级严重超标用固定阈值 {@code 40}，不依赖 T2，冷启动期间照常生效；
     * 电导率的三级用 {@code 1.3 × T2}，因此需要 T2。</p>
     *
     * @param conditionType 条件类型
     * @param metric 指标
     * @param t2 当前有效 T2，无阈值时为null
     * @return true 表示该规则本点被门挡住
     */
    public static boolean blockedByMissingThreshold(String conditionType, GisWaterQualityMetricEnum metric,
                                                    Double t2) {
        if (t2 != null) {
            return false;
        }
        if (T2_DEPENDENT_CONDITION_TYPES.contains(conditionType)) {
            return true;
        }
        return GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode().equals(conditionType)
            && metric == GisWaterQualityMetricEnum.CONDUCTIVITY;
    }

    /**
     * 依次询问四道门。
     *
     * <p>供编排层一次性判断，避免调用方把顺序写反——顺序写反的表现是
     * 「水位异常被设备异常抢先报出」，且不会有任何报错。</p>
     *
     * @param conditionType 条件类型
     * @param metric 指标
     * @param waterLevelTime 本点是否为水位异常时刻
     * @param deviceAbnormal 本点是否判为设备异常
     * @param silenced 本点是否落在设备异常静默窗口内
     * @param t2 当前有效 T2，无阈值时为null
     * @return true 表示该规则本点被任一门挡住
     */
    public static boolean blocked(String conditionType, GisWaterQualityMetricEnum metric,
                                  boolean waterLevelTime, boolean deviceAbnormal, boolean silenced, Double t2) {
        return blockedByWaterLevel(conditionType, waterLevelTime)
            || blockedByDeviceAbnormal(conditionType, deviceAbnormal)
            || blockedByDeviceSilence(conditionType, silenced)
            || blockedByMissingThreshold(conditionType, metric, t2);
    }
}

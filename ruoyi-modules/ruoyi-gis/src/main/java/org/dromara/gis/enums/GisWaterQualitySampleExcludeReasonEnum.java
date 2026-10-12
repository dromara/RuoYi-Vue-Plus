package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 阈值统计样本的剔除原因。
 *
 * <p>用于「阈值计算样本明细」：每条候选采样点若未参与阈值统计，都会带一个可读的剔除原因，
 * 使运维能回答「这次阈值到底用了哪些点、为什么没用某个点」。</p>
 *
 * <p>本枚举只服务阈值统计，<b>不</b>等同于预警评估链路的
 * {@link GisWaterQualityPointKindEnum}——同一份数据在两条链路上的口径可以不同。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualitySampleExcludeReasonEnum {

    /**
     * 无效值（小于 0）。
     */
    INVALID("INVALID", "无效值"),

    /**
     * 超量程（COD 大于等于量程上界）。
     */
    OVER_RANGE("OVER_RANGE", "超量程"),

    /**
     * 低于阈值统计的剔除下界（COD 低于 0.1，电导率低于 100）。
     */
    BELOW_EXCLUDE_LOWER_BOUND("BELOW_EXCLUDE_LOWER_BOUND", "低于剔除下界"),

    /**
     * 贴底（COD 等于贴底上界，电导率等于贴底取值）。
     */
    BOTTOM("BOTTOM", "贴底"),

    /**
     * 不在众数区间内，未进入 T2 计算样本集。
     */
    OUT_OF_MODE_WINDOW("OUT_OF_MODE_WINDOW", "超出众数区间"),

    /**
     * 超出异常上界，未进入 COD 的 T2 计算样本集。
     */
    ABOVE_ABNORMAL_UPPER("ABOVE_ABNORMAL_UPPER", "超出异常上界"),

    /**
     * 样本本身有效，但本次计算未产出 T2（样本不足或超出物理范围），无法进入阈值样本集。
     */
    NO_THRESHOLD_PRODUCED("NO_THRESHOLD_PRODUCED", "本次未产出阈值");

    /**
     * 原因编码。
     */
    private final String code;

    /**
     * 原因说明。
     */
    private final String info;

    /**
     * 按编码查找枚举。
     *
     * @param code 原因编码
     * @return 枚举实例，编码为空或不受支持时返回null
     */
    public static GisWaterQualitySampleExcludeReasonEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (GisWaterQualitySampleExcludeReasonEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}

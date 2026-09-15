package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 水质采样点的有效值分类。
 *
 * <p>对应《水质报警规则》§2.2 与 §2.3 的有效值检查。其中
 * {@link #INVALID} 与 {@link #OVER_RANGE} 同时判为设备异常且不参与水质报警；
 * {@link #BOTTOM} 仅表示本点不参与水质报警（不单独判设备异常）。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualityPointKindEnum {

    /**
     * 无效值（小于 0）。
     */
    INVALID("INVALID", "无效", true),

    /**
     * 超量程（COD 大于等于 499）。
     */
    OVER_RANGE("OVER_RANGE", "超量程", true),

    /**
     * 贴底（COD 小于等于 0.1，电导率等于 0）。
     */
    BOTTOM("BOTTOM", "贴底", false),

    /**
     * 可参与判定。
     */
    VALID("VALID", "可参与判定", false);

    /**
     * 分类编码。
     */
    private final String code;

    /**
     * 分类说明。
     */
    private final String info;

    /**
     * 是否直接判定为设备异常。
     */
    private final boolean deviceAbnormal;

    /**
     * 判断该分类是否可参与阈值统计与水质的窗口判定。
     *
     * @return true 表示可参与
     */
    public boolean participable() {
        return this == VALID;
    }
}

package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 水质阈值派生结果状态。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualityThresholdStatusEnum {

    /**
     * 已产出可用阈值。
     */
    OK("OK", "已产出"),

    /**
     * 样本不足，未产出阈值。
     */
    INSUFFICIENT("INSUFFICIENT", "样本不足"),

    /**
     * 阈值超出物理范围，未产出阈值。
     */
    OUT_OF_RANGE("OUT_OF_RANGE", "超出物理范围");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 判断该状态下阈值是否可用于报警判定。
     *
     * @return true 表示可用
     */
    public boolean usable() {
        return this == OK;
    }
}

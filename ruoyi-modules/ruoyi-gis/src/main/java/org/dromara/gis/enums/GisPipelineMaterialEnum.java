package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS管网管材枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineMaterialEnum {

    /**
     * PVC。
     */
    PVC("PVC", "PVC"),

    /**
     * HDPE。
     */
    HDPE("HDPE", "HDPE"),

    /**
     * 砼。
     */
    CONCRETE("砼", "砼"),

    /**
     * 波纹管。
     */
    CORRUGATED_PIPE("波纹管", "波纹管"),

    /**
     * 钢。
     */
    STEEL("钢", "钢"),

    /**
     * PE。
     */
    PE("PE", "PE"),

    /**
     * 砖石。
     */
    MASONRY("砖石", "砖石"),

    /**
     * 玻璃钢。
     */
    FRP("玻璃钢", "玻璃钢"),

    /**
     * 铸铁。
     */
    CAST_IRON("铸铁", "铸铁"),

    /**
     * 铁。
     */
    IRON("铁", "铁"),

    /**
     * 拖拉管。
     */
    TRACTION_PIPE("拖拉管", "拖拉管"),

    /**
     * 方渠。
     */
    SQUARE_CHANNEL("方渠", "方渠"),

    /**
     * 渠。
     */
    CHANNEL("渠", "渠"),

    /**
     * 空管。
     */
    EMPTY_PIPE("空管", "空管");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisPipelineMaterialEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}

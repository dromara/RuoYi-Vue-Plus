package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS排水节点类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineNodeTypeEnum {

    /**
     * 检查井。
     */
    INSPECTION_WELL("INSPECTION_WELL", "检查井"),

    /**
     * 雨水井。
     */
    RAIN_WELL("RAIN_WELL", "雨水井"),

    /**
     * 雨水篦。
     */
    RAIN_GRATE("RAIN_GRATE", "雨水篦"),

    /**
     * 污水井。
     */
    SEWAGE_WELL("SEWAGE_WELL", "污水井"),

    /**
     * 三通井。
     */
    THREE_WAY_WELL("THREE_WAY_WELL", "三通井"),

    /**
     * 管网端点。
     */
    PIPELINE_ENDPOINT("PIPELINE_ENDPOINT", "管网端点"),

    /**
     * 窨井。
     */
    CELLAR_WELL("CELLAR_WELL", "窨井"),

    /**
     * 化粪池。
     */
    SEPTIC_TANK("SEPTIC_TANK", "化粪池"),

    /**
     * 预留口。
     */
    RESERVED_OUTLET("RESERVED_OUTLET", "预留口"),

    /**
     * 户出。
     */
    HOUSEHOLD_OUTLET("HOUSEHOLD_OUTLET", "户出"),

    /**
     * 泵站。
     */
    PUMP_STATION("PUMP_STATION", "泵站"),

    /**
     * 出水口。
     */
    OUTLET("OUTLET", "出水口"),

    /**
     * 进水口。
     */
    INLET("INLET", "进水口"),

    /**
     * 暗井。
     */
    BLIND_WELL("BLIND_WELL", "暗井"),

    /**
     * 排口。
     */
    DISCHARGE_OUTLET("DISCHARGE_OUTLET", "排口"),

    /**
     * 检修井。
     */
    MAINTENANCE_WELL("MAINTENANCE_WELL", "检修井"),

    /**
     * 立管。
     */
    RISER("RISER", "立管"),

    /**
     * 其他节点。
     */
    OTHER("OTHER", "其他");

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
        return fromCode(code).isPresent();
    }

    /**
     * 根据编码查询节点类型。
     *
     * @param code 类型编码
     * @return 节点类型
     */
    public static Optional<GisPipelineNodeTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
    }
}

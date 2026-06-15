package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS空间要素类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisFeatureTypeEnum {

    /**
     * 雨水管网。
     */
    RAINWATER_NETWORK("rainwater_network", "雨水管网"),

    /**
     * 污水管网。
     */
    SEWAGE_NETWORK("sewage_network", "污水管网"),

    /**
     * 小区管网。
     */
    COMMUNITY_NETWORK("community_network", "小区管网"),

    /**
     * 排水户。
     */
    DRAINAGE_USER("drainage_user", "排水户"),

    /**
     * 企业。
     */
    ENTERPRISE("enterprise", "企业"),

    /**
     * 排口。
     */
    OUTFALL("outfall", "排口"),

    /**
     * 河道。
     */
    RIVER("river", "河道"),

    /**
     * 闸门。
     */
    SLUICE_GATE("sluice_gate", "闸门"),

    /**
     * 泵站。
     */
    PUMP_STATION("pump_station", "泵站"),

    /**
     * 应急池。
     */
    EMERGENCY_POOL("emergency_pool", "应急池"),

    /**
     * 监测设备。
     */
    MONITORING_DEVICE("monitoring_device", "监测设备"),

    /**
     * 视频点位。
     */
    VIDEO_POINT("video_point", "视频点位"),

    /**
     * 用户标注。
     */
    USER_ANNOTATION("user_annotation", "用户标注");

    /**
     * 要素类型编码。
     */
    private final String code;

    /**
     * 要素类型说明。
     */
    private final String info;
}

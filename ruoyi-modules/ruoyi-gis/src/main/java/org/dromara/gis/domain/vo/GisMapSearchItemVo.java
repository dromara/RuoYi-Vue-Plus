package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图检索结果项。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 地图要素ID。
     */
    private String featureId;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务ID。
     */
    private Long bizId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 名称。
     */
    private String name;

    /**
     * 编码。
     */
    private String code;

    /**
     * 状态。
     */
    private String status;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 几何数据。
     */
    private String geometry;

    /**
     * 是否可定位。
     */
    private Boolean located;

    /**
     * 业务详情对象。
     */
    private Object detail;
}

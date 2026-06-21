package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * GIS地图要素详情视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapFeatureDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 要素ID。
     */
    private String featureId;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

    /**
     * 业务对象ID。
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
     * 摘要信息。
     */
    private Map<String, Object> summary;

    /**
     * 原始业务详情对象。
     */
    private Object detail;
}

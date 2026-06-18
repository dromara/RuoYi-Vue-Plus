package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * GIS地图要素视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapFeatureVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 要素ID。
     */
    private String featureId;

    /**
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 要素名称。
     */
    private String name;

    /**
     * 要素编码。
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
     * 几何JSON。
     */
    private String geometry;

    /**
     * 样式键。
     */
    private String styleKey;

    /**
     * 摘要信息。
     */
    private Map<String, Object> summary;
}

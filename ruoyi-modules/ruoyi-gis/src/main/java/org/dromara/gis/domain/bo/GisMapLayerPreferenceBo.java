package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图图层偏好保存对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapLayerPreferenceBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 是否显示。
     * 枚举值：0=隐藏，1=显示。
     */
    private String visible;
}

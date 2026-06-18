package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图底图视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapBaseLayerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 底图编码。
     */
    private String code;

    /**
     * 底图名称。
     */
    private String name;

    /**
     * 底图类型。
     */
    private String type;

    /**
     * 是否默认底图。
     */
    private Boolean defaultLayer;
}

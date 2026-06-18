package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图图层数据查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapLayerDataBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层编码列表。
     */
    private List<String> layerCodes;

    /**
     * 最小经度。
     */
    private Double minLongitude;

    /**
     * 最小纬度。
     */
    private Double minLatitude;

    /**
     * 最大经度。
     */
    private Double maxLongitude;

    /**
     * 最大纬度。
     */
    private Double maxLatitude;

    /**
     * 当前缩放级别。
     */
    private Integer zoom;
}

package org.dromara.gis.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * GIS地图周边设施结果项。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class GisMapNearbyItemVo extends GisMapSearchItemVo {

    /**
     * 距离中心点米数。
     */
    private Double distanceMeters;
}

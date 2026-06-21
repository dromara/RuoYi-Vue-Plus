package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图周边设施查询结果。
 *
 * @author Liu Hao
 */
@Data
public class GisMapNearbyResultVo {

    /**
     * 源要素摘要。
     */
    private GisMapSearchItemVo source;

    /**
     * 中心点经度。
     */
    private Double centerLongitude;

    /**
     * 中心点纬度。
     */
    private Double centerLatitude;

    /**
     * 实际查询半径米数。
     */
    private Integer radiusMeters;

    /**
     * 返回结果总数。
     */
    private Long total;

    /**
     * 周边设施分组列表。
     */
    private List<GisMapNearbyGroupVo> groups;
}

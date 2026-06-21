package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图周边设施分组结果。
 *
 * @author Liu Hao
 */
@Data
public class GisMapNearbyGroupVo {

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

    /**
     * 分组结果数量。
     */
    private Long count;

    /**
     * 周边设施列表。
     */
    private List<GisMapNearbyItemVo> items;
}

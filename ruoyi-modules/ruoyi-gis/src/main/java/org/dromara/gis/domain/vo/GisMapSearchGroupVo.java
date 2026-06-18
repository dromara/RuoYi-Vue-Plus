package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索分组结果。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchGroupVo {

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

    /**
     * 结果数量。
     */
    private Long count;

    /**
     * 结果项列表。
     */
    private List<GisMapSearchItemVo> items;
}

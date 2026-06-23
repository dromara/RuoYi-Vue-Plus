package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS轻量拓扑查询结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisTopologyResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 源地图要素摘要。
     */
    private GisMapSearchItemVo source;

    /**
     * 拓扑分组。
     */
    private List<GisTopologyGroupVo> groups;

    /**
     * 拓扑边总数。
     */
    private Long total;
}

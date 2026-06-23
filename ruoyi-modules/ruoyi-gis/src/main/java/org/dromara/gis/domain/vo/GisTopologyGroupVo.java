package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS轻量拓扑查询分组视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisTopologyGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前对象视角方向。
     */
    private String direction;

    /**
     * 当前对象视角方向名称。
     */
    private String directionName;

    /**
     * 关系类型。
     */
    private String edgeType;

    /**
     * 关系类型名称。
     */
    private String edgeTypeName;

    /**
     * 分组数量。
     */
    private Long total;

    /**
     * 拓扑边列表。
     */
    private List<GisTopologyEdgeVo> items;
}

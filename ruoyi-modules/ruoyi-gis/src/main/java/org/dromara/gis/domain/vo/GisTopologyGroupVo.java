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
     * 关系类型。
     */
    private String edgeType;

    /**
     * 拓扑边列表。
     */
    private List<GisTopologyEdgeVo> items;
}

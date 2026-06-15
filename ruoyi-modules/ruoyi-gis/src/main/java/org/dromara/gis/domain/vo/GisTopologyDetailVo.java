package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS弹窗上下游拓扑详情视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisTopologyDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前节点
     */
    private GisTopologyNodeVo current;

    /**
     * 上游节点
     */
    private List<GisTopologyNodeVo> upstreams;

    /**
     * 下游节点
     */
    private List<GisTopologyNodeVo> downstreams;
}

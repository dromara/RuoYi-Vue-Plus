package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS上下游拓扑边对象 gis_topology_edge
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_topology_edge")
public class GisTopologyEdge extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 拓扑边ID
     */
    @TableId(value = "edge_id")
    private Long edgeId;

    /**
     * 上游要素类型
     */
    private String upstreamFeatureType;

    /**
     * 上游业务ID
     */
    private Long upstreamBusinessId;

    /**
     * 下游要素类型
     */
    private String downstreamFeatureType;

    /**
     * 下游业务ID
     */
    private Long downstreamBusinessId;

    /**
     * 关系类型
     */
    private String relationType;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;
}

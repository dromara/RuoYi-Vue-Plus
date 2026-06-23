package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS轻量拓扑边关系对象 gis_topology_edge。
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
     * 拓扑边ID。
     */
    @TableId(value = "edge_id")
    private Long edgeId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 起点对象类型。
     */
    private String sourceType;

    /**
     * 起点对象ID。
     */
    private Long sourceId;

    /**
     * 终点对象类型。
     */
    private String targetType;

    /**
     * 终点对象ID。
     */
    private Long targetId;

    /**
     * 关系类型。
     */
    private String edgeType;

    /**
     * 流向描述。
     */
    private String flowDirection;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}

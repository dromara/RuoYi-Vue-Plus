package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisTopologyEdge;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS上下游拓扑边业务对象 gis_topology_edge
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisTopologyEdge.class, reverseConvertGenerate = false)
public class GisTopologyEdgeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 拓扑边ID
     */
    @NotNull(message = "拓扑边ID不能为空", groups = { EditGroup.class })
    private Long edgeId;

    /**
     * 上游要素类型
     */
    @NotBlank(message = "上游要素类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String upstreamFeatureType;

    /**
     * 上游业务ID
     */
    @NotNull(message = "上游业务ID不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long upstreamBusinessId;

    /**
     * 下游要素类型
     */
    @NotBlank(message = "下游要素类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String downstreamFeatureType;

    /**
     * 下游业务ID
     */
    @NotNull(message = "下游业务ID不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long downstreamBusinessId;

    /**
     * 关系类型
     */
    @NotBlank(message = "关系类型不能为空", groups = { AddGroup.class, EditGroup.class })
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
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 查询参数
     */
    private Map<String, Object> params = new HashMap<>();
}

package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisTopologyEdge;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS上下游拓扑边视图对象 gis_topology_edge
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisTopologyEdge.class)
public class GisTopologyEdgeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 拓扑边ID
     */
    @ExcelProperty(value = "拓扑边ID")
    private Long edgeId;

    /**
     * 上游要素类型
     */
    @ExcelProperty(value = "上游要素类型")
    private String upstreamFeatureType;

    /**
     * 上游业务ID
     */
    @ExcelProperty(value = "上游业务ID")
    private Long upstreamBusinessId;

    /**
     * 下游要素类型
     */
    @ExcelProperty(value = "下游要素类型")
    private String downstreamFeatureType;

    /**
     * 下游业务ID
     */
    @ExcelProperty(value = "下游业务ID")
    private Long downstreamBusinessId;

    /**
     * 关系类型
     */
    @ExcelProperty(value = "关系类型")
    private String relationType;

    /**
     * 排序
     */
    @ExcelProperty(value = "排序")
    private Integer sortOrder;

    /**
     * 状态
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 创建部门
     */
    private Long createDept;

    /**
     * 创建者
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;
}

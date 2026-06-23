package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisTopologyEdge;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS轻量拓扑边关系视图对象 gis_topology_edge。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisTopologyEdge.class)
public class GisTopologyEdgeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 拓扑边ID。
     */
    @ExcelProperty(value = "拓扑边ID")
    private Long edgeId;

    /**
     * 部门ID。
     */
    @ExcelProperty(value = "部门ID")
    private Long deptId;

    /**
     * 起点对象类型。
     */
    @ExcelProperty(value = "起点对象类型")
    private String sourceType;

    /**
     * 起点对象ID。
     */
    @ExcelProperty(value = "起点对象ID")
    private Long sourceId;

    /**
     * 起点对象名称。
     */
    @ExcelProperty(value = "起点对象名称")
    private String sourceName;

    /**
     * 起点对象编号。
     */
    @ExcelProperty(value = "起点对象编号")
    private String sourceCode;

    /**
     * 起点是否可定位。
     */
    private Boolean sourceLocated;

    /**
     * 终点对象类型。
     */
    @ExcelProperty(value = "终点对象类型")
    private String targetType;

    /**
     * 终点对象ID。
     */
    @ExcelProperty(value = "终点对象ID")
    private Long targetId;

    /**
     * 终点对象名称。
     */
    @ExcelProperty(value = "终点对象名称")
    private String targetName;

    /**
     * 终点对象编号。
     */
    @ExcelProperty(value = "终点对象编号")
    private String targetCode;

    /**
     * 终点是否可定位。
     */
    private Boolean targetLocated;

    /**
     * 关系类型。
     */
    @ExcelProperty(value = "关系类型")
    private String edgeType;

    /**
     * 流向描述。
     */
    @ExcelProperty(value = "流向描述")
    private String flowDirection;

    /**
     * 状态。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 创建部门。
     */
    @ExcelProperty(value = "创建部门")
    private Long createDept;

    /**
     * 创建者。
     */
    @ExcelProperty(value = "创建者")
    private Long createBy;

    /**
     * 创建时间。
     */
    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 更新者。
     */
    @ExcelProperty(value = "更新者")
    private Long updateBy;

    /**
     * 更新时间。
     */
    @ExcelProperty(value = "更新时间")
    private LocalDateTime updateTime;
}

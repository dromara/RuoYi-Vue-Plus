package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisTopologyEdge;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS轻量拓扑边关系业务对象 gis_topology_edge。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisTopologyEdge.class, reverseConvertGenerate = false)
public class GisTopologyEdgeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 拓扑边ID。
     */
    @ExcelProperty(value = "拓扑边ID")
    @NotNull(message = "拓扑边ID不能为空", groups = {EditGroup.class})
    private Long edgeId;

    /**
     * 部门ID。
     */
    @ExcelProperty(value = "部门ID")
    private Long deptId;

    /**
     * 起点对象类型。
     * 枚举值：OUTFALL=排口，PIPELINE_NODE=节点，PIPELINE=管网，ENTERPRISE=排水户，RIVER=河道，MONITOR_DEVICE=监测设备。
     */
    @ExcelProperty(value = "起点对象类型")
    @NotBlank(message = "起点对象类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String sourceType;

    /**
     * 起点对象ID。
     */
    @ExcelProperty(value = "起点对象ID")
    @NotNull(message = "起点对象ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long sourceId;

    /**
     * 终点对象类型。
     * 枚举值：OUTFALL=排口，PIPELINE_NODE=节点，PIPELINE=管网，ENTERPRISE=排水户，RIVER=河道，MONITOR_DEVICE=监测设备。
     */
    @ExcelProperty(value = "终点对象类型")
    @NotBlank(message = "终点对象类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String targetType;

    /**
     * 终点对象ID。
     */
    @ExcelProperty(value = "终点对象ID")
    @NotNull(message = "终点对象ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long targetId;

    /**
     * 关系类型。
     * 枚举值：UPSTREAM=上游，DOWNSTREAM=下游，CONNECT_TO=接入，DRAIN_TO=排向，
     * RELATED=关联。
     */
    @ExcelProperty(value = "关系类型")
    @NotBlank(message = "关系类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String edgeType;

    /**
     * 流向描述。
     */
    @ExcelProperty(value = "流向描述")
    private String flowDirection;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 关键词。
     */
    private String keyword;
}

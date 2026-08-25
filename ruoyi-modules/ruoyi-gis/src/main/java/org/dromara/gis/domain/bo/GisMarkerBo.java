package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMarker;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS用户标注点业务对象 gis_marker。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarker.class, reverseConvertGenerate = false)
public class GisMarkerBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注点ID。
     */
    @ExcelProperty(value = "标注点ID")
    @NotNull(message = "标注点ID不能为空", groups = {EditGroup.class})
    private Long markerId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 标注编号。
     */
    @ExcelProperty(value = "标注编号")
    private String markerCode;

    /**
     * 标注名称。
     */
    @ExcelProperty(value = "标注名称")
    @NotBlank(message = "标注名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String markerName;

    /**
     * 标注类型。
     * 枚举值：PROBLEM=问题点，INSPECTION=巡查点，RISK=隐患点，
     * EMERGENCY=应急处置点，OTHER=其他。
     */
    @ExcelProperty(value = "标注类型")
    @NotBlank(message = "标注类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String markerType;

    /**
     * 详细描述。
     */
    @ExcelProperty(value = "详细描述")
    private String description;

    /**
     * 所属排水户ID。
     */
    @ExcelProperty(value = "所属排水户ID")
    private Long enterpriseId;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    @NotNull(message = "经度不能为空", groups = {AddGroup.class, EditGroup.class})
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    @NotNull(message = "纬度不能为空", groups = {AddGroup.class, EditGroup.class})
    private Double latitude;

    /**
     * 坐标系。
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 可见范围。
     * 枚举值：PRIVATE=仅自己可见，ENTERPRISE=同企业用户可见，PARK=园区内可见，
     * PUBLIC=全平台可见。
     */
    @ExcelProperty(value = "可见范围")
    @NotBlank(message = "可见范围不能为空", groups = {AddGroup.class, EditGroup.class})
    private String visibilityScope;

    /**
     * 处理状态。
     * 枚举值：PENDING=待处理，PROCESSING=处理中，PROCESSED=已处理，CLOSED=已关闭。
     */
    @ExcelProperty(value = "处理状态")
    private String processStatus;

    /**
     * 创建人ID。
     */
    @ExcelProperty(value = "创建人ID")
    private Long createUserId;

    /**
     * 标注时间。
     */
    @ExcelProperty(value = "标注时间")
    private LocalDateTime markerTime;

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
}

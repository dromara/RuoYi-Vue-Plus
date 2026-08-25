package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisMarker;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS用户标注点视图对象 gis_marker。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarker.class)
public class GisMarkerVo extends LayerBaseVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注点ID。
     */
    @ExcelProperty(value = "标注点ID")
    private Long markerId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelProperty(value = "所属园区名称")
    private String deptName;

    /**
     * 标注编号。
     */
    @ExcelProperty(value = "标注编号")
    private String markerCode;

    /**
     * 标注名称。
     */
    @ExcelProperty(value = "标注名称")
    private String markerName;

    /**
     * 标注类型。
     */
    @ExcelProperty(value = "标注类型")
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
     * 所属排水户名称。
     */
    @ExcelIgnore
    private String enterpriseName;

    /**
     * 所属排水户对象。
     */
    @ExcelIgnore
    private GisEnterpriseVo enterprise;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    private Double latitude;

    /**
     * 坐标系。
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 可见范围。
     */
    @ExcelProperty(value = "可见范围")
    private String visibilityScope;

    /**
     * 处理状态。
     */
    @ExcelProperty(value = "处理状态")
    private String processStatus;

    /**
     * 创建人ID。
     */
    @ExcelProperty(value = "创建人ID")
    private Long createUserId;

    /**
     * 创建人名称。
     */
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "createUserId")
    private String createUserName;

    /**
     * 标注时间。
     */
    @ExcelProperty(value = "标注时间")
    private LocalDateTime markerTime;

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

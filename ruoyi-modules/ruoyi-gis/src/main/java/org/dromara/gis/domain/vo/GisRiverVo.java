package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisRiver;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 河道基础信息视图对象 gis_river。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisRiver.class)
public class GisRiverVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 河道ID。
     */
    @ExcelProperty(value = "河道ID")
    private Long riverId;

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
     * 河道编号。
     */
    @ExcelProperty(value = "河道编号")
    private String riverCode;

    /**
     * 河道名称。
     */
    @ExcelProperty(value = "河道名称")
    private String riverName;

    /**
     * 河道等级。
     */
    @ExcelProperty(value = "河道等级")
    private String riverLevel;

    /**
     * 起点描述。
     */
    @ExcelProperty(value = "起点描述")
    private String startLocation;

    /**
     * 终点描述。
     */
    @ExcelProperty(value = "终点描述")
    private String endLocation;

    /**
     * 河道长度。
     */
    @ExcelProperty(value = "河道长度")
    private Double length;

    /**
     * 河道中心线JSON。
     */
    @ExcelProperty(value = "河道中心线JSON")
    private String centerlineJson;

    /**
     * 流域面积。
     */
    @ExcelProperty(value = "流域面积")
    private Double basinArea;

    /**
     * 管理单位。
     */
    @ExcelProperty(value = "管理单位")
    private String managementUnit;

    /**
     * 联系人。
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话。
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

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
     * 创建时间。
     */
    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 更新时间。
     */
    @ExcelProperty(value = "更新时间")
    private LocalDateTime updateTime;
}

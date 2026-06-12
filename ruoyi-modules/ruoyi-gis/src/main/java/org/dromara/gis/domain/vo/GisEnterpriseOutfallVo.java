package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisEnterpriseOutfall;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * GIS企业排口视图对象 gis_enterprise_outfall
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisEnterpriseOutfall.class)
public class GisEnterpriseOutfallVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID
     */
    @ExcelProperty(value = "排口ID")
    private Long outfallId;

    /**
     * 所属组织/园区ID
     */
    @ExcelProperty(value = "所属组织/园区ID")
    private Long deptId;

    /**
     * 所属企业ID
     */
    @ExcelProperty(value = "所属企业ID")
    private Long enterpriseId;

    /**
     * 排口编号
     */
    @ExcelProperty(value = "排口编号")
    private String outfallCode;

    /**
     * 排口名称
     */
    @ExcelProperty(value = "排口名称")
    private String outfallName;

    /**
     * 排口类型
     */
    @ExcelProperty(value = "排口类型")
    private String outfallType;

    /**
     * 排放类型
     */
    @ExcelProperty(value = "排放类型")
    private String dischargeType;

    /**
     * 排放去向
     */
    @ExcelProperty(value = "排放去向")
    private String dischargeDirection;

    /**
     * 接入河道ID
     */
    @ExcelProperty(value = "接入河道ID")
    private Long riverId;

    /**
     * 经度
     */
    @ExcelProperty(value = "经度")
    private BigDecimal longitude;

    /**
     * 纬度
     */
    @ExcelProperty(value = "纬度")
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 管径
     */
    @ExcelProperty(value = "管径")
    private BigDecimal pipeDiameter;

    /**
     * 管底高程
     */
    @ExcelProperty(value = "管底高程")
    private BigDecimal pipeBottomElevation;

    /**
     * 建设时间
     */
    @ExcelProperty(value = "建设时间")
    private LocalDate buildTime;

    /**
     * 运维单位
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 联系人
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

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
    private Date createTime;

    /**
     * 更新者
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

}

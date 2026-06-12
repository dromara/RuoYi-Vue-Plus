package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisEmergencyPool;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * GIS应急池视图对象 gis_emergency_pool
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisEmergencyPool.class)
public class GisEmergencyPoolVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应急池ID
     */
    @ExcelProperty(value = "应急池ID")
    private Long poolId;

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
     * 应急池编号
     */
    @ExcelProperty(value = "应急池编号")
    private String poolCode;

    /**
     * 应急池名称
     */
    @ExcelProperty(value = "应急池名称")
    private String poolName;

    /**
     * 应急池类型
     */
    @ExcelProperty(value = "应急池类型")
    private String poolType;

    /**
     * 位置描述
     */
    @ExcelProperty(value = "位置描述")
    private String locationDesc;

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
     * 总容量
     */
    @ExcelProperty(value = "总容量")
    private BigDecimal totalCapacity;

    /**
     * 可用容量
     */
    @ExcelProperty(value = "可用容量")
    private BigDecimal availableCapacity;

    /**
     * 当前液位
     */
    @ExcelProperty(value = "当前液位")
    private BigDecimal currentLevel;

    /**
     * 可用状态
     */
    @ExcelProperty(value = "可用状态")
    private String availableStatus;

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

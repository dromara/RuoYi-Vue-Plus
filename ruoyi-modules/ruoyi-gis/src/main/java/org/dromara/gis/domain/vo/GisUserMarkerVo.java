package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisUserMarker;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS用户标注视图对象 gis_user_marker
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisUserMarker.class)
public class GisUserMarkerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注ID
     */
    @ExcelProperty(value = "标注ID")
    private Long markerId;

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
     * 标注编号
     */
    @ExcelProperty(value = "标注编号")
    private String markerCode;

    /**
     * 标注名称
     */
    @ExcelProperty(value = "标注名称")
    private String markerName;

    /**
     * 标注类型
     */
    @ExcelProperty(value = "标注类型")
    private String markerType;

    /**
     * 详细描述
     */
    @ExcelProperty(value = "详细描述")
    private String description;

    /**
     * 位置描述
     */
    @ExcelProperty(value = "位置描述")
    private String locationDesc;

    /**
     * 经度
     */
    @ExcelProperty(value = "经度")
    private Double longitude;

    /**
     * 纬度
     */
    @ExcelProperty(value = "纬度")
    private Double latitude;

    /**
     * 坐标系
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 可见范围
     */
    @ExcelProperty(value = "可见范围")
    private String visibleScope;

    /**
     * 标注时间
     */
    @ExcelProperty(value = "标注时间")
    private LocalDateTime markerTime;

    /**
     * 处理状态
     */
    @ExcelProperty(value = "处理状态")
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

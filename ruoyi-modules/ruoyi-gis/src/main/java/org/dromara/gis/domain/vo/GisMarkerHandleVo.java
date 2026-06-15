package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisMarkerHandle;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS标注处理记录视图对象 gis_marker_handle
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisMarkerHandle.class)
public class GisMarkerHandleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理记录ID
     */
    @ExcelProperty(value = "处理记录ID")
    private Long handleId;

    /**
     * 标注ID
     */
    @ExcelProperty(value = "标注ID")
    private Long markerId;

    /**
     * 处理后状态
     */
    @ExcelProperty(value = "处理后状态")
    private String handleStatus;

    /**
     * 处理内容
     */
    @ExcelProperty(value = "处理内容")
    private String handleContent;

    /**
     * 处理结果
     */
    @ExcelProperty(value = "处理结果")
    private String handleResult;

    /**
     * 处理时间
     */
    @ExcelProperty(value = "处理时间")
    private LocalDateTime handleTime;

    /**
     * 处理人ID
     */
    @ExcelProperty(value = "处理人ID")
    private Long handlerId;

    /**
     * 处理人名称
     */
    @ExcelProperty(value = "处理人名称")
    private String handlerName;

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

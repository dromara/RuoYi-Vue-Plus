package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisMarkerProcessRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS标注处理记录视图对象 gis_marker_process_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarkerProcessRecord.class)
public class GisMarkerProcessRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理记录ID。
     */
    @ExcelProperty(value = "处理记录ID")
    private Long recordId;

    /**
     * 标注点ID。
     */
    @ExcelProperty(value = "标注点ID")
    private Long markerId;

    /**
     * 处理人ID。
     */
    @ExcelProperty(value = "处理人ID")
    private Long processUserId;

    /**
     * 处理人姓名。
     */
    @Translation(type = TransConstant.USER_ID_TO_NICKNAME, mapper = "processUserId")
    private String processUserName;

    /**
     * 处理时间。
     */
    @ExcelProperty(value = "处理时间")
    private LocalDateTime processTime;

    /**
     * 处理内容。
     */
    @ExcelProperty(value = "处理内容")
    private String processContent;

    /**
     * 处理结果。
     */
    @ExcelProperty(value = "处理结果")
    private String processResult;

    /**
     * 处理前状态。
     */
    @ExcelProperty(value = "处理前状态")
    private String beforeStatus;

    /**
     * 处理后状态。
     */
    @ExcelProperty(value = "处理后状态")
    private String afterStatus;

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

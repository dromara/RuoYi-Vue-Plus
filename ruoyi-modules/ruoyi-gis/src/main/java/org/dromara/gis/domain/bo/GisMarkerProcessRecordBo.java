package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisMarkerProcessRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS标注处理记录业务对象 gis_marker_process_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarkerProcessRecord.class, reverseConvertGenerate = false)
public class GisMarkerProcessRecordBo implements Serializable {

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
     * 处理时间。
     */
    @ExcelProperty(value = "处理时间")
    private LocalDateTime processTime;

    /**
     * 处理内容。
     */
    @ExcelProperty(value = "处理内容")
    @NotBlank(message = "处理内容不能为空")
    private String processContent;

    /**
     * 处理结果。
     */
    @ExcelProperty(value = "处理结果")
    private String processResult;

    /**
     * 处理前状态。
     * 枚举值：PENDING=待处理，PROCESSING=处理中，PROCESSED=已处理，CLOSED=已关闭。
     */
    @ExcelProperty(value = "处理前状态")
    private String beforeStatus;

    /**
     * 处理后状态。
     * 枚举值：PENDING=待处理，PROCESSING=处理中，PROCESSED=已处理，CLOSED=已关闭。
     */
    @ExcelProperty(value = "处理后状态")
    private String afterStatus;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}

package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisPipelineOperationRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS管网运维记录业务对象 gis_pipeline_operation_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipelineOperationRecord.class, reverseConvertGenerate = false)
public class GisPipelineOperationRecordBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 运维记录ID。
     */
    @ExcelProperty(value = "运维记录ID")
    private Long recordId;

    /**
     * 管网ID。
     */
    @ExcelProperty(value = "管网ID")
    private Long pipelineId;

    /**
     * 运维时间。
     */
    @ExcelProperty(value = "运维时间")
    private LocalDateTime operationTime;

    /**
     * 运维内容。
     */
    @ExcelProperty(value = "运维内容")
    @NotBlank(message = "运维内容不能为空")
    private String operationContent;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 负责人。
     */
    @ExcelProperty(value = "负责人")
    private String principal;

    /**
     * 现场图片OSS ID列表。
     */
    @ExcelProperty(value = "现场图片OSS ID列表")
    private String siteImageOssIds;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 查询扩展参数。
     */
    private Map<String, Object> params = new HashMap<>();
}

package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisOperationRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS要素运维记录业务对象 gis_operation_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOperationRecord.class, reverseConvertGenerate = false)
public class GisOperationRecordBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 运维记录ID。
     */
    @ExcelProperty(value = "运维记录ID")
    private Long recordId;

    /**
     * GIS要素类型。取值：ENTERPRISE企业、OUTFALL排口、EMERGENCY_POOL应急池、RIVER河道、
     * HYDRAULIC_FACILITY河道水利设施、PIPELINE管网、PIPELINE_NODE管网节点、
     * MONITOR_DEVICE监测设备、MARKER用户标注点。
     */
    @ExcelProperty(value = "业务类型")
    private String bizType;

    /**
     * GIS要素ID。
     */
    @ExcelProperty(value = "业务ID")
    private Long bizId;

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
     * 现场图片OSS ID集合。
     */
    private List<Long> ossIds;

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

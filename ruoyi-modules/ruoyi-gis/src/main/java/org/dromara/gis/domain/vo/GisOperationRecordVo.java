package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisOperationRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS要素运维记录视图对象 gis_operation_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOperationRecord.class)
public class GisOperationRecordVo implements Serializable {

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
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 现场图片附件列表。
     */
    private List<GisAttachmentVo> siteImages;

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

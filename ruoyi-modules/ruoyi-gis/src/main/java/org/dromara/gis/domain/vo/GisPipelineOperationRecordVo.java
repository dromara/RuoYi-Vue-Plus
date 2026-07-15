package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisPipelineOperationRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS管网运维记录视图对象 gis_pipeline_operation_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipelineOperationRecord.class)
public class GisPipelineOperationRecordVo implements Serializable {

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

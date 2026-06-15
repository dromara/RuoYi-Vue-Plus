package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisMarkerAttachment;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS标注附件视图对象 gis_marker_attachment
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisMarkerAttachment.class)
public class GisMarkerAttachmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件ID
     */
    @ExcelProperty(value = "附件ID")
    private Long attachmentId;

    /**
     * 标注ID
     */
    @ExcelProperty(value = "标注ID")
    private Long markerId;

    /**
     * OSS文件ID
     */
    @ExcelProperty(value = "OSS文件ID")
    private Long ossId;

    /**
     * 附件类型
     */
    @ExcelProperty(value = "附件类型")
    private String attachmentType;

    /**
     * 文件名称
     */
    @ExcelProperty(value = "文件名称")
    private String fileName;

    /**
     * 排序
     */
    @ExcelProperty(value = "排序")
    private Integer sortOrder;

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

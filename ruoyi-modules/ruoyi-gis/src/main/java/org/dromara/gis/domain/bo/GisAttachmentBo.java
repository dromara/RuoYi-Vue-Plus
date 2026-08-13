package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisAttachment;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS通用附件业务对象 gis_attachment。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisAttachment.class, reverseConvertGenerate = false)
public class GisAttachmentBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件ID。
     */
    @ExcelProperty(value = "附件ID")
    private Long attachmentId;

    /**
     * 关联业务类型。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    @ExcelProperty(value = "关联业务类型")
    private String bizType;

    /**
     * 关联业务标识。
     */
    @ExcelProperty(value = "关联业务标识")
    private String bizId;

    /**
     * 附件业务类型。
     * 枚举值：MARKER_IMAGE=标注图片，ENTERPRISE_ATTACHMENT=企业附件，
     * DESIGN_DRAWING=设计图纸，ACCEPTANCE_REPORT=验收报告，
     * SITE_IMAGE=现场图片，DETECTION_VIDEO=检测视频，DETECTION_IMAGE=检测图片，
     * DETECTION_REPORT=检测报告，
     * EXTERNAL_FILE=对外文件，OTHER=其他附件。
     */
    @ExcelProperty(value = "附件业务类型")
    private String attachmentType;

    /**
     * OSS对象ID。
     */
    @ExcelProperty(value = "OSS对象ID")
    private Long ossId;

    /**
     * 缩略图OSS对象ID。
     */
    @ExcelProperty(value = "缩略图OSS对象ID")
    private Long thumbnailOssId;

    /**
     * 文件名称。
     */
    @ExcelProperty(value = "文件名称")
    private String fileName;

    /**
     * 文件扩展名。
     */
    @ExcelProperty(value = "文件扩展名")
    private String fileExtension;

    /**
     * 文件大小，单位字节。
     */
    @ExcelProperty(value = "文件大小")
    private Long fileSize;

    /**
     * 水印文本。
     */
    @ExcelProperty(value = "水印文本")
    private String watermarkText;

    /**
     * 排序号。
     */
    @ExcelProperty(value = "排序号")
    private Integer sortOrder;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}

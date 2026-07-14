package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisAttachment;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS通用附件视图对象 gis_attachment。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisAttachment.class)
public class GisAttachmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件ID。
     */
    @ExcelProperty(value = "附件ID")
    private Long attachmentId;

    /**
     * 关联业务类型。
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
     * 原文件地址，由OSS对象ID翻译生成。
     */
    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "ossId")
    private String fileUrl;

    /**
     * 缩略图地址，由缩略图OSS对象ID翻译生成。
     */
    @Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "thumbnailOssId")
    private String thumbnailUrl;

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
     */
    @ExcelProperty(value = "状态")
    private String status;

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
     * 创建者，即上传人。
     */
    @ExcelProperty(value = "创建者")
    private Long createBy;

    /**
     * 创建时间，即上传时间。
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

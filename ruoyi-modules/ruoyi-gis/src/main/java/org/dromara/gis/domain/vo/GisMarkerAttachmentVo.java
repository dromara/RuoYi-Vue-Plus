package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisMarkerAttachment;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS标注图片视图对象 gis_marker_attachment。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarkerAttachment.class)
public class GisMarkerAttachmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注图片ID。
     */
    @ExcelProperty(value = "标注图片ID")
    private Long attachmentId;

    /**
     * 标注点ID。
     */
    @ExcelProperty(value = "标注点ID")
    private Long markerId;

    /**
     * OSS对象ID。
     */
    @ExcelProperty(value = "OSS对象ID")
    private Long ossId;

    /**
     * 文件名称。
     */
    @ExcelProperty(value = "文件名称")
    private String fileName;

    /**
     * 文件地址。
     */
    @ExcelProperty(value = "文件地址")
    private String fileUrl;

    /**
     * 缩略图地址。
     */
    @ExcelProperty(value = "缩略图地址")
    private String thumbnailUrl;

    /**
     * 文件大小，单位字节。
     */
    @ExcelProperty(value = "文件大小")
    private Long fileSize;

    /**
     * 文件MIME类型。
     */
    @ExcelProperty(value = "文件MIME类型")
    private String contentType;

    /**
     * 水印文本。
     */
    @ExcelProperty(value = "水印文本")
    private String watermarkText;

    /**
     * 上传人ID。
     */
    @ExcelProperty(value = "上传人ID")
    private Long uploadUserId;

    /**
     * 上传时间。
     */
    @ExcelProperty(value = "上传时间")
    private LocalDateTime uploadTime;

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
     * 鉴权下载地址。
     */
    private String downloadUrl;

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

package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS标注图片对象 gis_marker_attachment。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_marker_attachment")
public class GisMarkerAttachment extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标注图片ID。
     */
    @TableId(value = "attachment_id")
    private Long attachmentId;

    /**
     * 标注点ID。
     */
    private Long markerId;

    /**
     * OSS对象ID。
     */
    private Long ossId;

    /**
     * 文件名称。
     */
    private String fileName;

    /**
     * 文件地址。
     */
    private String fileUrl;

    /**
     * 缩略图地址。
     */
    private String thumbnailUrl;

    /**
     * 文件大小，单位字节。
     */
    private Long fileSize;

    /**
     * 文件MIME类型。
     */
    private String contentType;

    /**
     * 水印文本。
     */
    private String watermarkText;

    /**
     * 上传人ID。
     */
    private Long uploadUserId;

    /**
     * 上传时间。
     */
    private LocalDateTime uploadTime;

    /**
     * 排序号。
     */
    private Integer sortOrder;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}

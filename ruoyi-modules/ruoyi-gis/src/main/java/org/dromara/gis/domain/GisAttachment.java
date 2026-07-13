package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS通用附件对象 gis_attachment。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_attachment")
public class GisAttachment extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件ID。
     */
    @TableId(value = "attachment_id")
    private Long attachmentId;

    /**
     * 关联业务类型。
     */
    private String bizType;

    /**
     * 关联业务标识，优先使用业务编码。
     */
    private String bizId;

    /**
     * 附件业务类型。
     */
    private String attachmentType;

    /**
     * OSS对象ID。
     */
    private Long ossId;

    /**
     * 文件名称。
     */
    private String fileName;

    /**
     * 文件扩展名。
     */
    private String fileExtension;

    /**
     * 原文件地址。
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

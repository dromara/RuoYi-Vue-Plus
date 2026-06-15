package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMarkerAttachment;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS标注附件业务对象 gis_marker_attachment
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarkerAttachment.class, reverseConvertGenerate = false)
public class GisMarkerAttachmentBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 附件ID
     */
    @NotNull(message = "附件ID不能为空", groups = { EditGroup.class })
    private Long attachmentId;

    /**
     * 标注ID
     */
    @NotNull(message = "标注ID不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long markerId;

    /**
     * OSS文件ID
     */
    @NotNull(message = "OSS文件ID不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long ossId;

    /**
     * 附件类型
     */
    @NotBlank(message = "附件类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String attachmentType;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 查询参数
     */
    private Map<String, Object> params = new HashMap<>();

}

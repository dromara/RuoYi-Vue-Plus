package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMarkerHandle;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS标注处理记录业务对象 gis_marker_handle
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMarkerHandle.class, reverseConvertGenerate = false)
public class GisMarkerHandleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理记录ID
     */
    @NotNull(message = "处理记录ID不能为空", groups = { EditGroup.class })
    private Long handleId;

    /**
     * 标注ID
     */
    @NotNull(message = "标注ID不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long markerId;

    /**
     * 处理后状态
     */
    @NotBlank(message = "处理后状态不能为空", groups = { AddGroup.class, EditGroup.class })
    private String handleStatus;

    /**
     * 处理内容
     */
    @NotBlank(message = "处理内容不能为空", groups = { AddGroup.class, EditGroup.class })
    private String handleContent;

    /**
     * 处理结果
     */
    private String handleResult;

    /**
     * 处理时间
     */
    private LocalDateTime handleTime;

    /**
     * 处理人ID
     */
    private Long handlerId;

    /**
     * 处理人名称
     */
    private String handlerName;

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

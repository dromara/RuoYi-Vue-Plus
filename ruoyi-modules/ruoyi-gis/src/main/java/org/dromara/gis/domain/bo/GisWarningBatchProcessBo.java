package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS预警记录批量处置业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisWarningBatchProcessBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 预警ID集合。
     */
    @NotEmpty(message = "预警ID不能为空")
    private List<Long> warningIds;

    /**
     * 处置动作。
     */
    @NotBlank(message = "处置动作不能为空")
    private String processAction;

    /**
     * 处置内容。
     */
    private String processContent;

    /**
     * 附件ID集合。
     */
    private String attachmentIds;
}

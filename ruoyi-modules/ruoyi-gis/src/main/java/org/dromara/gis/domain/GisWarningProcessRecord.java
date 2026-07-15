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
 * GIS预警处置记录对象 gis_warning_process_record。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_warning_process_record")
public class GisWarningProcessRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 处置记录ID。 */
    @TableId(value = "process_id")
    private Long processId;
    /** 预警ID。 */
    private Long warningId;
    /** 处置人ID。 */
    private Long processUserId;
    /** 处置时间。 */
    private LocalDateTime processTime;
    /** 处置动作。 */
    private String processAction;
    /** 处置内容。 */
    private String processContent;
    /** 处置前状态。 */
    private String beforeStatus;
    /** 处置后状态。 */
    private String afterStatus;
    /** 附件ID集合。 */
    private String attachmentIds;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}

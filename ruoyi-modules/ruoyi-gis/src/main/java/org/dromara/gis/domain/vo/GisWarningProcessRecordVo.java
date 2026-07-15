package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWarningProcessRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS预警处置记录视图对象 gis_warning_process_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningProcessRecord.class)
public class GisWarningProcessRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 处置记录ID。 */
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
}

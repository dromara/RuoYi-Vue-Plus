package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisChangeLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS业务变更日志视图对象 gis_change_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisChangeLog.class)
public class GisChangeLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更日志ID。
     */
    private Long changeLogId;

    /**
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;

    /**
     * 操作类型。
     */
    private String operationType;

    /**
     * 变更前内容。
     */
    private String beforeContent;

    /**
     * 变更后内容。
     */
    private String afterContent;

    /**
     * 操作人ID。
     */
    private Long operationUserId;

    /**
     * 操作人名称。
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "operationUserId")
    private String operationUserName;

    /**
     * 操作时间。
     */
    private LocalDateTime operationTime;

    /**
     * 操作IP。
     */
    private String operationIp;

    /**
     * 备注。
     */
    private String remark;
}

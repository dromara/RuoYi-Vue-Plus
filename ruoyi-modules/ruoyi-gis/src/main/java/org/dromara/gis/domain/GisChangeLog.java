package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS业务变更日志对象 gis_change_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_change_log")
public class GisChangeLog extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更日志ID。
     */
    @TableId(value = "change_log_id")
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

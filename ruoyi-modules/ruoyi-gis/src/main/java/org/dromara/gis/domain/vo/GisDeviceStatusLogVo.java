package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.gis.domain.GisDeviceStatusLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS设备状态日志视图对象 gis_device_status_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceStatusLog.class)
public class GisDeviceStatusLogVo extends BaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 状态日志ID。
     */
    private Long statusLogId;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 变化前状态。
     */
    private String beforeStatus;

    /**
     * 变化后状态。
     */
    private String afterStatus;

    /**
     * 变化原因。
     */
    private String changeReason;

    /**
     * 变化时间。
     */
    private LocalDateTime changeTime;

    /**
     * 备注。
     */
    private String remark;
}

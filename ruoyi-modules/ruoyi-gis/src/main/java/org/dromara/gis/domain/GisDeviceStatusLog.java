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
 * GIS设备状态日志对象 gis_device_status_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_status_log")
public class GisDeviceStatusLog extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 状态日志ID。
     */
    @TableId(value = "status_log_id")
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

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}

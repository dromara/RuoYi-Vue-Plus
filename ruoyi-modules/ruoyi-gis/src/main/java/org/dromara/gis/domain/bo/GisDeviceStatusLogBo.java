package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisDeviceStatusLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS设备状态日志业务对象 gis_device_status_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceStatusLog.class, reverseConvertGenerate = false)
public class GisDeviceStatusLogBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 状态日志ID。 */
    @NotNull(message = "状态日志ID不能为空", groups = {EditGroup.class})
    private Long statusLogId;

    /** 设备ID。 */
    private Long deviceId;

    /** 变化前状态。 */
    private String beforeStatus;

    /** 变化后状态。 */
    private String afterStatus;

    /** 变化原因。 */
    private String changeReason;

    /** 变化时间。 */
    private LocalDateTime changeTime;

    /** 备注。 */
    private String remark;

    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}

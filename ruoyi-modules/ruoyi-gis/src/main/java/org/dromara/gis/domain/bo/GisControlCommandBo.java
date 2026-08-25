package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisControlCommand;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS远程控制指令业务对象 gis_control_command。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisControlCommand.class, reverseConvertGenerate = false)
public class GisControlCommandBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 指令ID。 */
    @NotNull(message = "指令ID不能为空", groups = {EditGroup.class})
    private Long commandId;
    /** 指令编号。 */
    private String commandCode;
    /** 设备ID。 */
    private Long deviceId;
    /** 设备SN（设备编号），未传设备ID时用于解析设备。 */
    private String deviceCode;
    /** 控制对象类型。 */
    private String targetType;
    /** 控制对象ID。 */
    private Long targetId;
    /** 兼容旧接口的动作编码字段，发送链路以actionCode为准。 */
    private String commandType;
    /** 设备动作编码。 */
    private String actionCode;
    /** 设备动作参数JSON。 */
    private String actionParams;
    /** 指令参数。 */
    private String commandPayload;
    /** 发起人ID。 */
    private Long requestUserId;
    /** 发起时间。 */
    private LocalDateTime requestTime;
    /** 二次认证状态。 */
    private String authStatus;
    /** 执行状态。 */
    private String executeStatus;
    /** 执行结果。 */
    private String executeResult;
    /** 反馈时间。 */
    private LocalDateTime feedbackTime;
    /** 备注。 */
    private String remark;
    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}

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
 * GIS远程控制指令对象 gis_control_command。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_control_command")
public class GisControlCommand extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 指令ID。 */
    @TableId(value = "command_id")
    private Long commandId;
    /** 指令编号。 */
    private String commandCode;
    /** 设备ID。 */
    private Long deviceId;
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
    /** 删除标志。 */
    private String delFlag;
}

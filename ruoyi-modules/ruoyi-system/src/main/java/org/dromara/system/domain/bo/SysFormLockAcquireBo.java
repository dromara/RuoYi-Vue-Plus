package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;

/**
 * 表单编辑锁申请对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockAcquireBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务类型。
     */
    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    /**
     * 业务ID。
     */
    @NotBlank(message = "业务ID不能为空")
    private String bizId;

    /**
     * 业务名称。
     */
    private String bizName;

    /**
     * IP地址。
     */
    private String ipaddr;

    /**
     * 浏览器。
     */
    private String browser;

    /**
     * 操作系统。
     */
    private String os;
}

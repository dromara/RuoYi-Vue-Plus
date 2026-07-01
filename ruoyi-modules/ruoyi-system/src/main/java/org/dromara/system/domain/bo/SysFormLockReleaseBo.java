package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import jakarta.validation.constraints.NotBlank;

/**
 * 表单编辑锁释放对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockReleaseBo implements Serializable {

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
}

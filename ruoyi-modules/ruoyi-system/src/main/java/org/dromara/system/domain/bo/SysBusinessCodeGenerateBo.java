package org.dromara.system.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统业务编码正式取号请求对象。
 *
 * @author Liu Hao
 */
@Data
public class SysBusinessCodeGenerateBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务类型。
     */
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 业务字段值。
     */
    private Map<String, Object> fieldValues = new HashMap<>();
}

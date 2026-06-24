package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 系统业务编码预览请求对象。
 *
 * @author Liu Hao
 */
@Data
public class SysBusinessCodePreviewBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务类型。
     */
    private String businessType;

    /**
     * 草稿规则。
     */
    private SysBusinessCodeRuleBo rule;

    /**
     * 业务字段值。
     */
    private Map<String, Object> fieldValues = new HashMap<>();
}

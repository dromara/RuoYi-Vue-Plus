package org.dromara.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.system.domain.SysBusinessCodeRule;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统业务编码规则业务对象 sys_business_code_rule。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = SysBusinessCodeRule.class, reverseConvertGenerate = false)
public class SysBusinessCodeRuleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID。
     */
    @jakarta.validation.constraints.NotNull(message = "规则ID不能为空", groups = {EditGroup.class})
    private Long ruleId;

    /**
     * 业务类型。
     */
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 规则编码。
     */
    @NotBlank(message = "规则编码不能为空")
    private String ruleCode;

    /**
     * 规则名称。
     */
    @NotBlank(message = "规则名称不能为空")
    private String ruleName;

    /**
     * 默认段间分隔符。
     */
    private String defaultSeparator;

    /**
     * 是否新增显示。
     */
    private String showOnAdd;

    /**
     * 是否允许修改。
     */
    private String allowEdit;

    /**
     * 使用状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 编码段。
     */
    private List<SysBusinessCodeSegmentBo> segments;

    /**
     * 请求参数。
     */
    private Map<String, Object> params = new HashMap<>();
}

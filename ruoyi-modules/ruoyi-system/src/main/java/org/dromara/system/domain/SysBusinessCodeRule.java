package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 系统业务编码规则对象 sys_business_code_rule。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_business_code_rule")
public class SysBusinessCodeRule extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID。
     */
    @TableId(value = "rule_id")
    private Long ruleId;

    /**
     * 业务类型。
     */
    private String businessType;

    /**
     * 规则编码。
     */
    private String ruleCode;

    /**
     * 规则名称。
     */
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
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}

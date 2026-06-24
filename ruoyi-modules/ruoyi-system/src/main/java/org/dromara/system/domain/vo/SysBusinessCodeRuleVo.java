package org.dromara.system.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.system.domain.SysBusinessCodeRule;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统业务编码规则视图对象 sys_business_code_rule。
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = SysBusinessCodeRule.class)
public class SysBusinessCodeRuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID。
     */
    @ExcelProperty(value = "规则ID")
    private Long ruleId;

    /**
     * 业务类型。
     */
    @ExcelProperty(value = "业务类型")
    private String businessType;

    /**
     * 规则编码。
     */
    @ExcelProperty(value = "规则编码")
    private String ruleCode;

    /**
     * 规则名称。
     */
    @ExcelProperty(value = "规则名称")
    private String ruleName;

    /**
     * 默认段间分隔符。
     */
    @ExcelProperty(value = "默认段间分隔符")
    private String defaultSeparator;

    /**
     * 是否新增显示。
     */
    @ExcelProperty(value = "是否新增显示")
    private String showOnAdd;

    /**
     * 是否允许修改。
     */
    @ExcelProperty(value = "是否允许修改")
    private String allowEdit;

    /**
     * 使用状态。
     */
    @ExcelProperty(value = "使用状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 更新时间。
     */
    @ExcelProperty(value = "更新时间")
    private LocalDateTime updateTime;

    /**
     * 编码段。
     */
    private List<SysBusinessCodeSegmentVo> segments;
}

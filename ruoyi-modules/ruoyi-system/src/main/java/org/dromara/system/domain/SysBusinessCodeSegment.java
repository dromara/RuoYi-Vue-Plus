package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 系统业务编码规则段对象 sys_business_code_segment。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_business_code_segment")
public class SysBusinessCodeSegment extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 段ID。
     */
    @TableId(value = "segment_id")
    private Long segmentId;

    /**
     * 规则ID。
     */
    private Long ruleId;

    /**
     * 段序号。
     */
    private Integer segmentOrder;

    /**
     * 段类型。
     */
    private String segmentType;

    /**
     * 当前段前分隔符。
     */
    @TableField("cur_separator")
    private String separator;

    /**
     * 随机码长度。
     */
    private Integer randomLength;

    /**
     * 常量值。
     */
    private String constantValue;

    /**
     * 日期格式。
     */
    private String dateFormat;

    /**
     * 业务对象字段名。
     */
    private String fieldKey;

    /**
     * 流水号长度。
     */
    private Integer sequenceLength;

    /**
     * 流水号起始值。
     */
    private Long sequenceStart;

    /**
     * 流水号步长。
     */
    private Long sequenceStep;

    /**
     * 是否断号补偿。
     */
    private String gapFillEnabled;
}

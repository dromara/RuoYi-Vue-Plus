package org.dromara.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.system.domain.SysBusinessCodeSegment;

import java.io.Serial;
import java.io.Serializable;

/**
 * 系统业务编码规则段业务对象 sys_business_code_segment。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = SysBusinessCodeSegment.class, reverseConvertGenerate = false)
public class SysBusinessCodeSegmentBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 段ID。
     */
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
    private String curSeparator;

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

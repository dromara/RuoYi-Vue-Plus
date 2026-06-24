package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统业务编码断号池对象 sys_business_code_sequence_gap。
 *
 * @author Liu Hao
 */
@Data
@TableName("sys_business_code_sequence_gap")
public class SysBusinessCodeSequenceGap implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 断号ID。
     */
    @TableId(value = "gap_id")
    private Long gapId;

    /**
     * 规则ID。
     */
    private Long ruleId;

    /**
     * 流水维度键。
     */
    private String sequenceKey;

    /**
     * 可补偿流水值。
     */
    private Long sequenceValue;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;
}

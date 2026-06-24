package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统业务编码流水状态对象 sys_business_code_sequence。
 *
 * @author Liu Hao
 */
@Data
@TableName("sys_business_code_sequence")
public class SysBusinessCodeSequence implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 流水状态ID。
     */
    @TableId(value = "sequence_id")
    private Long sequenceId;

    /**
     * 规则ID。
     */
    private Long ruleId;

    /**
     * 流水维度键。
     */
    private String sequenceKey;

    /**
     * 当前流水值。
     */
    private Long currentValue;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;
}

package org.dromara.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysBusinessCodeSequence;

/**
 * 系统业务编码流水状态数据层。
 *
 * @author Liu Hao
 */
public interface SysBusinessCodeSequenceMapper extends BaseMapperPlus<SysBusinessCodeSequence, SysBusinessCodeSequence> {

    /**
     * 锁定并查询规则流水状态。
     *
     * @param ruleId      规则ID
     * @param sequenceKey 流水维度键
     * @return 流水状态
     */
    SysBusinessCodeSequence selectByRuleIdForUpdate(@Param("ruleId") Long ruleId, @Param("sequenceKey") String sequenceKey);
}

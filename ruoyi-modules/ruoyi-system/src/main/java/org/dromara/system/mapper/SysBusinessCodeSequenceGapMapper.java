package org.dromara.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysBusinessCodeSequenceGap;

/**
 * 系统业务编码断号池数据层。
 *
 * @author Liu Hao
 */
public interface SysBusinessCodeSequenceGapMapper extends BaseMapperPlus<SysBusinessCodeSequenceGap, SysBusinessCodeSequenceGap> {

    /**
     * 锁定并查询最小断号。
     *
     * @param ruleId      规则ID
     * @param sequenceKey 流水维度键
     * @return 最小断号
     */
    SysBusinessCodeSequenceGap selectFirstByRuleIdForUpdate(@Param("ruleId") Long ruleId, @Param("sequenceKey") String sequenceKey);

    /**
     * 判断断号是否已存在。
     *
     * @param ruleId        规则ID
     * @param sequenceKey   流水维度键
     * @param sequenceValue 流水值
     * @return 是否存在
     */
    default boolean existsByRuleIdAndSequenceValue(Long ruleId, String sequenceKey, Long sequenceValue) {
        return this.lambda()
            .eq(SysBusinessCodeSequenceGap::getRuleId, ruleId)
            .eq(SysBusinessCodeSequenceGap::getSequenceKey, sequenceKey)
            .eq(SysBusinessCodeSequenceGap::getSequenceValue, sequenceValue)
            .exists();
    }
}

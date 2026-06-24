package org.dromara.system.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysBusinessCodeRule;
import org.dromara.system.domain.vo.SysBusinessCodeRuleVo;

/**
 * 系统业务编码规则数据层。
 *
 * @author Liu Hao
 */
public interface SysBusinessCodeRuleMapper extends BaseMapperPlus<SysBusinessCodeRule, SysBusinessCodeRuleVo> {

    /**
     * 根据业务类型查询规则。
     *
     * @param businessType 业务类型
     * @return 规则
     */
    default SysBusinessCodeRuleVo selectOneVoByBusinessType(String businessType) {
        return selectVoOne(Wrappers.lambdaQuery(SysBusinessCodeRule.class)
            .eq(SysBusinessCodeRule::getBusinessType, businessType));
    }

    /**
     * 判断规则编码是否存在。
     *
     * @param ruleCode  规则编码
     * @param excludeId 排除的规则ID
     * @return true 表示存在
     */
    default boolean existsByRuleCode(String ruleCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(SysBusinessCodeRule.class)
            .eq(SysBusinessCodeRule::getRuleCode, ruleCode)
            .ne(excludeId != null, SysBusinessCodeRule::getRuleId, excludeId));
    }

    /**
     * 判断业务类型是否存在。
     *
     * @param businessType 业务类型
     * @param excludeId    排除的规则ID
     * @return true 表示存在
     */
    default boolean existsByBusinessType(String businessType, Long excludeId) {
        return exists(Wrappers.lambdaQuery(SysBusinessCodeRule.class)
            .eq(SysBusinessCodeRule::getBusinessType, businessType)
            .ne(excludeId != null, SysBusinessCodeRule::getRuleId, excludeId));
    }
}

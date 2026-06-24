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
}

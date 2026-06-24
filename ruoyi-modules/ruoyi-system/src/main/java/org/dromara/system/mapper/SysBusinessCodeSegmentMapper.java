package org.dromara.system.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysBusinessCodeSegment;
import org.dromara.system.domain.vo.SysBusinessCodeSegmentVo;

import java.util.List;

/**
 * 系统业务编码规则段数据层。
 *
 * @author Liu Hao
 */
public interface SysBusinessCodeSegmentMapper extends BaseMapperPlus<SysBusinessCodeSegment, SysBusinessCodeSegmentVo> {

    /**
     * 根据规则ID查询编码段。
     *
     * @param ruleId 规则ID
     * @return 编码段列表
     */
    default List<SysBusinessCodeSegmentVo> selectVoListByRuleId(Long ruleId) {
        return selectVoList(Wrappers.lambdaQuery(SysBusinessCodeSegment.class)
            .eq(SysBusinessCodeSegment::getRuleId, ruleId)
            .orderByAsc(SysBusinessCodeSegment::getSegmentOrder)
            .orderByAsc(SysBusinessCodeSegment::getSegmentId));
    }
}

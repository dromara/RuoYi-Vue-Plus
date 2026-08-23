package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMqttTopicRule;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;

import java.util.List;

/**
 * GIS MQTT Topic规则Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMqttTopicRuleMapper extends BaseMapperPlus<GisMqttTopicRule, GisMqttTopicRuleVo> {
    /**
     * 查询优先级最高的启用规则。
     *
     * @return 优先级最高的启用规则
     */
    default GisMqttTopicRuleVo selectHighestPriorityEnabled() {
        return selectVoOne(Wrappers.lambdaQuery(GisMqttTopicRule.class)
            .eq(GisMqttTopicRule::getStatus, "0")
            .orderByAsc(GisMqttTopicRule::getPriority)
            .last("limit 1"));
    }

    /**
     * 查询全部启用规则。
     *
     * @return 启用规则列表
     */
    default List<GisMqttTopicRuleVo> selectEnabledRules() {
        return selectVoList(Wrappers.lambdaQuery(GisMqttTopicRule.class)
            .eq(GisMqttTopicRule::getStatus, "0")
            .orderByAsc(GisMqttTopicRule::getPriority, GisMqttTopicRule::getRuleId));
    }
}

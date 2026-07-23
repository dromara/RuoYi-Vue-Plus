package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningRule;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisWarningRuleScopeEnum;

import java.util.List;

/**
 * GIS预警规则Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningRuleMapper extends BaseMapperPlus<GisWarningRule, GisWarningRuleVo> {

    /**
     * 构建启用指标预警规则查询条件。
     *
     * @param metricCode 指标编码
     * @return 查询条件
     */
    static LambdaQueryWrapper<GisWarningRule> enabledMetricRulesWrapper(String metricCode) {
        return Wrappers.lambdaQuery(GisWarningRule.class)
            .eq(GisWarningRule::getEnabled, "0")
            .eq(GisWarningRule::getStatus, "0")
            .eq(GisWarningRule::getRuleScope, GisWarningRuleScopeEnum.METRIC_DATA.getCode())
            .eq(GisWarningRule::getMetricCode, metricCode)
            .orderByAsc(GisWarningRule::getRuleId);
    }

    /**
     * 查询启用的指标预警规则。
     *
     * @param metricCode 指标编码
     * @return 预警规则列表
     */
    default List<GisWarningRuleVo> selectEnabledMetricRules(String metricCode) {
        return selectVoList(enabledMetricRulesWrapper(metricCode));
    }

    /**
     * 查询启用的指标预警规则。
     *
     * @param metricCode 指标编码
     * @return 预警规则列表
     */
    default List<GisWarningRuleVo> selectEnabledRules(String metricCode) {
        return selectEnabledMetricRules(metricCode);
    }

    /**
     * 构建启用设备状态预警规则查询条件。
     *
     * @param conditionType 条件类型
     * @return 查询条件
     */
    static LambdaQueryWrapper<GisWarningRule> enabledDeviceStatusRulesWrapper(String conditionType) {
        return Wrappers.lambdaQuery(GisWarningRule.class)
            .eq(GisWarningRule::getEnabled, "0")
            .eq(GisWarningRule::getStatus, "0")
            .eq(GisWarningRule::getRuleScope, GisWarningRuleScopeEnum.DEVICE_STATUS.getCode())
            .eq(GisWarningRule::getConditionType, conditionType)
            .orderByAsc(GisWarningRule::getRuleId);
    }

    /**
     * 查询启用的设备状态预警规则。
     *
     * @param conditionType 条件类型
     * @return 预警规则列表
     */
    default List<GisWarningRuleVo> selectEnabledDeviceStatusRules(String conditionType) {
        return selectVoList(enabledDeviceStatusRulesWrapper(conditionType));
    }

    /**
     * 判断规则编号是否存在。
     *
     * @param ruleCode 规则编号
     * @param excludeId 排除的规则ID
     * @return true 表示存在
     */
    default boolean existsByRuleCode(String ruleCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisWarningRule.class)
            .eq(GisWarningRule::getRuleCode, ruleCode)
            .ne(excludeId != null, GisWarningRule::getRuleId, excludeId));
    }
}

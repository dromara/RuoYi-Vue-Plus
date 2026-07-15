package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningRule;
import org.dromara.gis.domain.vo.GisWarningRuleVo;

import java.util.List;

/**
 * GIS预警规则Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningRuleMapper extends BaseMapperPlus<GisWarningRule, GisWarningRuleVo> {

    /**
     * 查询启用的指标预警规则。
     *
     * @param deviceType 设备类型
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 预警规则列表
     */
    default List<GisWarningRuleVo> selectEnabledRules(String deviceType, Long deviceId, String metricCode) {
        return selectVoList(Wrappers.lambdaQuery(GisWarningRule.class)
            .eq(GisWarningRule::getEnabled, "0")
            .eq(GisWarningRule::getStatus, "0")
            .and(wrapper -> wrapper.isNull(GisWarningRule::getDeviceType).or().eq(GisWarningRule::getDeviceType, deviceType))
            .and(wrapper -> wrapper.isNull(GisWarningRule::getMetricCode).or().eq(GisWarningRule::getMetricCode, metricCode))
            .orderByAsc(GisWarningRule::getRuleId));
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

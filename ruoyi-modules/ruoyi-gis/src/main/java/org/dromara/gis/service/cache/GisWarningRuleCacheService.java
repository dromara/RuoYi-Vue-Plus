package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * GIS预警规则缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningRuleCacheService {

    private final GisWarningRuleMapper ruleMapper;

    /**
     * 查询启用的指标预警规则。
     *
     * @param metricCode 指标编码
     * @return 预警规则列表
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_WARNING_RULE, key = "'metric:' + #metricCode",
        condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#metricCode)")
    public GisCacheListValue<GisWarningRuleVo> selectEnabledMetricRules(String metricCode) {
        if (StringUtils.isBlank(metricCode)) {
            return GisCacheListValue.of(List.of());
        }
        return GisCacheListValue.of(Optional.ofNullable(ruleMapper.selectEnabledMetricRules(metricCode)).orElse(List.of()));
    }

    /**
     * 查询启用的设备状态预警规则。
     *
     * @param conditionType 条件类型
     * @return 预警规则列表
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_WARNING_RULE, key = "'deviceStatus:' + #conditionType",
        condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#conditionType)")
    public GisCacheListValue<GisWarningRuleVo> selectEnabledDeviceStatusRules(String conditionType) {
        if (StringUtils.isBlank(conditionType)) {
            return GisCacheListValue.of(List.of());
        }
        return GisCacheListValue.of(Optional.ofNullable(ruleMapper.selectEnabledDeviceStatusRules(conditionType)).orElse(List.of()));
    }

    /**
     * 清空预警规则缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_WARNING_RULE);
    }
}

package org.dromara.gis.service.cache;

import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS预警规则缓存服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningRuleCacheServiceTest {

    @Test
    void selectEnabledMetricRulesDelegatesToMapper() {
        GisWarningRuleMapper ruleMapper = mock(GisWarningRuleMapper.class);
        GisWarningRuleCacheService cacheService = new GisWarningRuleCacheService(ruleMapper);
        when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule("FLOW")));

        List<GisWarningRuleVo> rules = cacheService.selectEnabledMetricRules("FLOW").getItems();

        assertThat(rules).extracting(GisWarningRuleVo::getMetricCode).containsExactly("FLOW");
        verify(ruleMapper).selectEnabledMetricRules("FLOW");
    }

    @Test
    void selectEnabledDeviceStatusRulesReturnsEmptyWhenMapperReturnsNull() {
        GisWarningRuleMapper ruleMapper = mock(GisWarningRuleMapper.class);
        GisWarningRuleCacheService cacheService = new GisWarningRuleCacheService(ruleMapper);
        when(ruleMapper.selectEnabledDeviceStatusRules("OFFLINE")).thenReturn(null);

        List<GisWarningRuleVo> rules = cacheService.selectEnabledDeviceStatusRules("OFFLINE").getItems();

        assertThat(rules).isEmpty();
        verify(ruleMapper).selectEnabledDeviceStatusRules("OFFLINE");
    }

    @Test
    void selectEnabledMetricRulesSkipsBlankMetricCode() {
        GisWarningRuleMapper ruleMapper = mock(GisWarningRuleMapper.class);
        GisWarningRuleCacheService cacheService = new GisWarningRuleCacheService(ruleMapper);

        List<GisWarningRuleVo> rules = cacheService.selectEnabledMetricRules(" ").getItems();

        assertThat(rules).isEmpty();
        verify(ruleMapper, never()).selectEnabledMetricRules(" ");
    }

    private GisWarningRuleVo rule(String metricCode) {
        GisWarningRuleVo rule = new GisWarningRuleVo();
        rule.setMetricCode(metricCode);
        return rule;
    }
}

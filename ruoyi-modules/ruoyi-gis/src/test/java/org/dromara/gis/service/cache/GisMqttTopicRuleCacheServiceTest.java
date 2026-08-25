package org.dromara.gis.service.cache;

import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS MQTT Topic规则缓存服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttTopicRuleCacheServiceTest {

    @Test
    void selectEnabledRulesDelegatesToMapper() {
        GisMqttTopicRuleMapper topicRuleMapper = mock(GisMqttTopicRuleMapper.class);
        GisMqttTopicRuleCacheService cacheService = new GisMqttTopicRuleCacheService(topicRuleMapper);
        GisMqttTopicRuleVo rule = new GisMqttTopicRuleVo();
        rule.setRuleId(10L);
        when(topicRuleMapper.selectEnabledRules()).thenReturn(List.of(rule));

        List<GisMqttTopicRuleVo> rules = cacheService.selectEnabledRules().getItems();

        assertThat(rules).extracting(GisMqttTopicRuleVo::getRuleId).containsExactly(10L);
        verify(topicRuleMapper).selectEnabledRules();
    }

    @Test
    void selectEnabledRulesReturnsEmptyWhenMapperReturnsNull() {
        GisMqttTopicRuleMapper topicRuleMapper = mock(GisMqttTopicRuleMapper.class);
        GisMqttTopicRuleCacheService cacheService = new GisMqttTopicRuleCacheService(topicRuleMapper);
        when(topicRuleMapper.selectEnabledRules()).thenReturn(null);

        List<GisMqttTopicRuleVo> rules = cacheService.selectEnabledRules().getItems();

        assertThat(rules).isEmpty();
    }
}

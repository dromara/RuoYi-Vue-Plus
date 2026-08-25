package org.dromara.gis.mqtt.router;

import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisMqttTopicRuleCacheService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * MQTT数据库规则路由服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class GisMqttRouteServiceTest {

    @Test
    void rejectsUnknownTopicPlaceholder() {
        assertThatThrownBy(() -> new GisMqttTopicMatcher(List.of(
            new GisMqttTopicMatcher.Rule("device/{serialNo}/osd", "TELEMETRY", "FBOX_JSON"))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("deviceCode");
    }
    @Mock private GisMqttTopicRuleCacheService topicRuleCacheService;

    @Test
    void resolvesHighestPriorityEnabledRuleAndMetricPaths() {
        GisMqttTopicRuleVo rule = new GisMqttTopicRuleVo();
        rule.setRuleId(10L);
        rule.setTopicTemplate("device/{deviceCode}/osd");
        rule.setMessageType("TELEMETRY");
        rule.setAdapterCode("FBOX_JSON");
        when(topicRuleCacheService.selectEnabledRules()).thenReturn(GisCacheListValue.of(List.of(rule)));

        GisMqttRouteService.ResolvedRoute route = new GisMqttRouteService(topicRuleCacheService)
            .resolve("device/SN1787118957/osd");

        assertThat(route.context().deviceCode()).isEqualTo("SN1787118957");
        assertThat(route.context().adapterCode()).isEqualTo("FBOX_JSON");
    }
}

package org.dromara.gis.mqtt.router;

import org.dromara.gis.domain.vo.GisMqttMetricMappingVo;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.mapper.GisMqttMetricMappingMapper;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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
    @Mock private GisMqttTopicRuleMapper topicRuleMapper;
    @Mock private GisMqttMetricMappingMapper metricMappingMapper;

    @Test
    void resolvesHighestPriorityEnabledRuleAndMetricPaths() {
        GisMqttTopicRuleVo rule = new GisMqttTopicRuleVo();
        rule.setRuleId(10L);
        rule.setTopicTemplate("device/{deviceCode}/osd");
        rule.setMessageType("TELEMETRY");
        rule.setAdapterCode("FBOX_JSON");
        GisMqttMetricMappingVo mapping = new GisMqttMetricMappingVo();
        mapping.setMetricCode("PUMP_STATUS");
        mapping.setJsonPointer("/status");
        when(topicRuleMapper.selectEnabledRules()).thenReturn(List.of(rule));
        when(metricMappingMapper.selectEnabledByRuleId(10L)).thenReturn(List.of(mapping));

        GisMqttRouteService.ResolvedRoute route = new GisMqttRouteService(topicRuleMapper, metricMappingMapper)
            .resolve("device/SN1787118957/osd");

        assertThat(route.context().deviceCode()).isEqualTo("SN1787118957");
        assertThat(route.context().adapterCode()).isEqualTo("FBOX_JSON");
        assertThat(route.metricPaths()).containsEntry("PUMP_STATUS", "/status");
    }
}

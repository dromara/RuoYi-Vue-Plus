package org.dromara.gis.mqtt.router;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS MQTT Topic匹配器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttTopicMatcherTest {
    @Test
    void extractsDeviceCodeFromVendorTopic() {
        GisMqttTopicMatcher matcher = new GisMqttTopicMatcher(List.of(
            new GisMqttTopicMatcher.Rule("factory-a/{deviceCode}/telemetry", "TELEMETRY", "GENERIC_JSON")));
        GisMqttDeviceContext context = matcher.match("factory-a/dev-001/telemetry");
        assertThat(context).isNotNull();
        assertThat(context.deviceCode()).isEqualTo("dev-001");
        assertThat(context.adapterCode()).isEqualTo("GENERIC_JSON");
    }

    @Test
    void rejectsUnknownTopic() {
        GisMqttTopicMatcher matcher = new GisMqttTopicMatcher(List.of(
            new GisMqttTopicMatcher.Rule("factory-a/{deviceCode}/telemetry", "TELEMETRY", "GENERIC_JSON")));
        assertThat(matcher.match("factory-b/dev-001/telemetry")).isNull();
    }

    @Test
    void supportsSingleAndMultiLevelWildcards() {
        GisMqttTopicMatcher matcher = new GisMqttTopicMatcher(List.of(
            new GisMqttTopicMatcher.Rule("factory-b/{deviceCode}/+/data/#", "TELEMETRY", "VENDOR_B")));

        GisMqttDeviceContext context = matcher.match("factory-b/dev-002/site-a/data/values/current");

        assertThat(context).isNotNull();
        assertThat(context.deviceCode()).isEqualTo("dev-002");
        assertThat(matcher.match("factory-b/dev-002/status")).isNull();
    }

    @Test
    void rejectsMalformedTemplate() {
        assertThatThrownBy(() -> new GisMqttTopicMatcher(List.of(
            new GisMqttTopicMatcher.Rule("factory/#/data", "TELEMETRY", "GENERIC_JSON"))))
            .isInstanceOf(IllegalArgumentException.class);
    }
}

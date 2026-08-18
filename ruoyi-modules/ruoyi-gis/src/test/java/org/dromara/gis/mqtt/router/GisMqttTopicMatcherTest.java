package org.dromara.gis.mqtt.router;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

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
}

package org.dromara.gis.mqtt.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class GisMqttPropertiesTest {
    @Test
    void defaultsKeepMqttDisabledAndUseReliableCommandSettings() {
        GisMqttProperties properties = new GisMqttProperties();
        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getQos()).isEqualTo(1);
        assertThat(properties.getCommandTimeoutSeconds()).isEqualTo(30);
        assertThat(properties.getMaxRetryCount()).isEqualTo(3);
    }
}

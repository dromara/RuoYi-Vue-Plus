package org.dromara.gis.mqtt.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.beans.Introspector;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT运行配置测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttPropertiesTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(GisMqttConfiguration.class);

    @Test
    void bindsSharedSubscriptionAndCommandTimeout() {
        GisMqttProperties properties = new Binder(new MapConfigurationPropertySource(Map.of(
                "gis.mqtt.enabled", "true",
                "gis.mqtt.shared-subscription-group", "gis-access",
                "gis.mqtt.command-timeout-seconds", "30")))
            .bind("gis.mqtt", Bindable.of(GisMqttProperties.class))
            .get();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getSharedSubscriptionGroup()).isEqualTo("gis-access");
        assertThat(properties.getCommandTimeoutSeconds()).isEqualTo(30);
    }

    @Test
    void bindsFboxSuccessErrorCodesAndSharedTopics() {
        GisMqttProperties properties = new Binder(new MapConfigurationPropertySource(Map.of(
                "gis.mqtt.receive-topic-filters[0]", "$share/gis-access/device/+/osd",
                "gis.mqtt.receive-topic-filters[1]", "$share/gis-access/device/+/server_reply",
                "gis.mqtt.fbox-success-error-codes[0]", "0")))
            .bind("gis.mqtt", Bindable.of(GisMqttProperties.class))
            .get();

        assertThat(properties.getReceiveTopicFilters()).containsExactly(
            "$share/gis-access/device/+/osd", "$share/gis-access/device/+/server_reply");
        assertThat(properties.getFboxSuccessErrorCodes()).containsExactly("0");
    }

    @Test
    void registersClientOnlyWhenGisMqttIsEnabled() {
        contextRunner
            .withPropertyValues("gis.mqtt.enabled=false")
            .run(context -> assertThat(context).doesNotHaveBean(GisMqttClient.class));

        contextRunner
            .withPropertyValues("gis.mqtt.enabled=true")
            .run(context -> assertThat(context).hasSingleBean(GisMqttClient.class));
    }

    @Test
    void defaultsKeepMqttDisabledAndUseReliableCommandSettings() {
        GisMqttProperties properties = new GisMqttProperties();
        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getQos()).isEqualTo(1);
        assertThat(properties.getCommandTimeoutSeconds()).isEqualTo(30);
        assertThat(properties.getMaxRetryCount()).isEqualTo(3);
    }

    @Test
    void keepsBrokerCredentialsOutsideGisBusinessProperties() throws Exception {
        assertThat(java.util.Arrays.stream(Introspector.getBeanInfo(GisMqttProperties.class).getPropertyDescriptors())
            .map(java.beans.PropertyDescriptor::getName))
            .doesNotContain("brokerUrl", "clientIdPrefix", "username", "password", "tls");
    }
}

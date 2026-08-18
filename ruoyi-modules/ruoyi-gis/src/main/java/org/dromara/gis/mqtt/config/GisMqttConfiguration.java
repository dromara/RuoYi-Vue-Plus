package org.dromara.gis.mqtt.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * GIS MQTT接入配置。
 *
 * @author Liu Hao
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GisMqttProperties.class)
public class GisMqttConfiguration {

    /**
     * 创建GIS MQTT平台客户端门面。
     *
     * @param properties GIS MQTT运行配置
     * @return GIS MQTT平台客户端
     */
    @Bean
    @ConditionalOnProperty(prefix = "gis.mqtt", name = "enabled", havingValue = "true")
    public GisMqttClient gisMqttClient(GisMqttProperties properties) {
        return new GisMqttClient(properties);
    }
}

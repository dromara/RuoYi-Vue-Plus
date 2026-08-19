package org.dromara.gis.mqtt.config;

import lombok.Getter;

/**
 * GIS MQTT平台客户端门面。
 *
 * @author Liu Hao
 */
@Getter
public class GisMqttClient {

    /**
     * 获取运行配置。
     *
     */
    private final GisMqttProperties properties;

    /**
     * 创建客户端门面，不会在初始化阶段建立网络连接。
     *
     * @param properties GIS MQTT运行配置
     */
    public GisMqttClient(GisMqttProperties properties) {
        this.properties = properties;
    }

}

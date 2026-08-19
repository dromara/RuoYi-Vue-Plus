package org.dromara.gis.mqtt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * GIS MQTT接入运行配置。
 *
 * @author Liu Hao
 */
@Data
@ConfigurationProperties(prefix = "gis.mqtt")
public class GisMqttProperties {

    /**
     * 是否启用GIS MQTT接入。
     */
    private boolean enabled;
    /**
     * EMQX服务端地址。
     */
    private String brokerUrl = "tcp://127.0.0.1:1883";
    /**
     * 平台客户端ID前缀。
     */
    private String clientIdPrefix = "gis-access";
    /**
     * 共享订阅组名称。
     */
    private String sharedSubscriptionGroup = "gis-access";
    /**
     * MQTT消息服务质量等级。
     */
    private int qos = 1;
    /**
     * 平台接收的Topic过滤器。
     */
    private List<String> receiveTopicFilters = new ArrayList<>();
    /**
     * 控制指令超时时间，单位为秒。
     */
    private int commandTimeoutSeconds = 30;
    /**
     * 控制指令最大重试次数。
     */
    private int maxRetryCount = 3;
    /**
     * 单条MQTT消息允许的最大字节数。
     */
    private int maxPayloadBytes = 1024 * 1024;
    /**
     * TLS连接配置。
     */
    private final Tls tls = new Tls();

    /**
     * 设置MQTT服务质量等级。
     *
     * @param qos MQTT QoS，取值范围为0到2
     */
    public void setQos(int qos) {
        if (qos < 0 || qos > 2) {
            throw new IllegalArgumentException("MQTT QoS必须为0、1或2");
        }
        this.qos = qos;
    }

    /**
     * 设置控制指令超时时间。
     *
     * @param value 超时时间，单位为秒
     */
    public void setCommandTimeoutSeconds(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("MQTT控制超时必须大于0");
        }
        this.commandTimeoutSeconds = value;
    }

    /**
     * 设置控制指令最大重试次数。
     *
     * @param value 最大重试次数
     */
    public void setMaxRetryCount(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("MQTT最大重试次数不能小于0");
        }
        this.maxRetryCount = value;
    }

    /**
     * MQTT TLS传输层安全配置。
     *
     * @author Liu Hao
     */
    @Data
    public static class Tls {
        /**
         * 是否启用TLS。
         */
        private Boolean enabled = false;
        /**
         * 是否校验服务端主机名。
         */
        private Boolean verifyHostname = true;
        /**
         * 信任库路径。
         */
        private String trustStore;
        /**
         * 信任库密码。
         */
        private String trustStorePassword;
    }
}

package org.dromara.gis.mqtt.adapter;

/**
 * MQTT协议适配失败异常。
 *
 * @author Liu Hao
 */
public class GisMqttProtocolException extends IllegalArgumentException {

    /**
     * 创建协议异常。
     *
     * @param message 异常说明
     */
    public GisMqttProtocolException(String message) {
        super(message);
    }

    /**
     * 创建带根因的协议异常。
     *
     * @param message 异常说明
     * @param cause   根因
     */
    public GisMqttProtocolException(String message, Throwable cause) {
        super(message, cause);
    }
}

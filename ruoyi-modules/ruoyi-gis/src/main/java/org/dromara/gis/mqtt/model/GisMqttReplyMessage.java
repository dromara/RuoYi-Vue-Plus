package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制回执。
 * <p>
 * messageId：对应的控制指令ID
 * success：设备是否执行成功。
 * reason：失败原因或设备说明。
 * </p>
 *
 * @author Liu Hao
 */
public record GisMqttReplyMessage(
    String messageId,
    boolean success,
    String reason) {
}

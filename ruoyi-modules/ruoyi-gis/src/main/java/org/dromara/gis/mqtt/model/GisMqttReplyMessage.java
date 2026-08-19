package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制回执。
 *
 * @param messageId 对应的控制指令ID
 * @param success 设备是否执行成功，null表示成功码尚未确认
 * @param stateConfirmationRequired 是否需要等待遥测状态确认
 * @param reason 失败原因或设备说明
 * @param errorCode 设备错误码原值
 * @param deviceTimestamp 设备回执毫秒时间戳
 * @author Liu Hao
 */
public record GisMqttReplyMessage(
    String messageId,
    Boolean success,
    boolean stateConfirmationRequired,
    String reason,
    String errorCode,
    Long deviceTimestamp) {

    /**
     * 创建通用协议回执，兼容既有调用方。
     *
     * @param messageId 消息ID
     * @param success 是否成功
     * @param reason 原因
     */
    public GisMqttReplyMessage(String messageId, boolean success, String reason) {
        this(messageId, success, false, reason, null, null);
    }
}

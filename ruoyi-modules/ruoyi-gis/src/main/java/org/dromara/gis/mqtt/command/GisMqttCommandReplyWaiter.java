package org.dromara.gis.mqtt.command;

import org.dromara.common.mqtt.core.MqttChan;
import org.dromara.common.mqtt.core.model.CommonTopicResponse;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.springframework.stereotype.Component;

/**
 * MQTT控制指令回执同步等待器，供同步执行接口等待设备回执。
 * 基于Redis阻塞队列（leftPop/rightPush）实现，等待状态可跨实例共享。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttCommandReplyWaiter {

    /**
     * 写入指定消息ID的设备回执，供同步执行接口消费。
     *
     * @param messageId 消息唯一ID
     * @param reply 设备回执
     */
    public void complete(String messageId, GisControlCommandReplyVo reply) {
        MqttChan.getInstance().put(new CommonTopicResponse<>(messageId, reply));
    }

    /**
     * 在指定超时时间内等待设备回执。
     *
     * @param messageId 消息唯一ID
     * @param timeoutSeconds 超时秒数
     * @return 设备回执，超时返回null
     */
    public GisControlCommandReplyVo await(String messageId, long timeoutSeconds) {
        CommonTopicResponse<GisControlCommandReplyVo> response =
            MqttChan.getInstance().get(messageId, timeoutSeconds * 1000L);
        return response == null ? null : response.getData();
    }
}

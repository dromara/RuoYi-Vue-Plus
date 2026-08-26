package org.dromara.gis.mqtt.command;

import org.dromara.common.mqtt.core.MqttChan;
import org.dromara.common.mqtt.core.model.CommonTopicResponse;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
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
     * 写入指定消息ID的设备回执，供同步执行接口第一阶段消费。
     *
     * @param messageId 消息唯一ID
     * @param reply 设备回执
     * @param ttlSeconds 队列过期秒数，必须覆盖动作超时
     */
    public void completeReply(String messageId, GisControlCommandReplyVo reply, long ttlSeconds) {
        MqttChan.getInstance().put(new CommonTopicResponse<>(messageId + ":reply", reply), ttlSeconds);
    }

    /**
     * 在指定超时时间内等待设备回执。
     *
     * @param messageId 消息唯一ID
     * @param timeoutSeconds 超时秒数
     * @return 设备回执，超时返回null
     */
    public GisControlCommandReplyVo awaitReply(String messageId, long timeoutSeconds) {
        CommonTopicResponse<GisControlCommandReplyVo> response =
            MqttChan.getInstance().get(messageId + ":reply", timeoutSeconds * 1000L);
        return response == null ? null : response.getData();
    }

    /**
     * 写入指定消息ID的状态确认最终结果，供同步执行接口第二阶段消费。
     *
     * @param messageId 消息唯一ID
     * @param result 最终执行结果
     * @param ttlSeconds 队列过期秒数，必须覆盖动作超时
     */
    public void completeFinal(String messageId, GisControlCommandExecuteResultVo result, long ttlSeconds) {
        MqttChan.getInstance().put(new CommonTopicResponse<>(messageId + ":final", result), ttlSeconds);
    }

    /**
     * 在指定超时时间内等待状态确认最终结果。
     *
     * @param messageId 消息唯一ID
     * @param timeoutSeconds 超时秒数
     * @return 最终执行结果，超时返回null
     */
    public GisControlCommandExecuteResultVo awaitFinal(String messageId, long timeoutSeconds) {
        CommonTopicResponse<GisControlCommandExecuteResultVo> response =
            MqttChan.getInstance().get(messageId + ":final", timeoutSeconds * 1000L);
        return response == null ? null : response.getData();
    }
}

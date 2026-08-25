package org.dromara.gis.mqtt.command;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.dromara.mica.mqtt.spring.client.MqttClientTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * MQTT控制指令发布器。
 *
 * @author Liu Hao
 */
@Component
@Slf4j
public class GisMqttCommandPublisher {
    private final GisControlCommandMapper commandMapper;
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisMqttPublishPort publishPort;
    private final GisMqttMetrics metrics;

    /**
     * 创建控制指令发布器。
     *
     * @param commandMapper 控制指令Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param publishPort MQTT消息发布端口
     */
    public GisMqttCommandPublisher(GisControlCommandMapper commandMapper,
                                   GisControlCommandOutboxMapper outboxMapper,
                                   GisMqttPublishPort publishPort) {
        this(commandMapper, outboxMapper, publishPort, new GisMqttMetrics());
    }

    /**
     * 创建带运行计数器的控制指令发布器。
     *
     * @param commandMapper 控制指令Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param publishPort MQTT消息发布端口
     * @param metrics MQTT运行计数器
     */
    public GisMqttCommandPublisher(GisControlCommandMapper commandMapper,
                                   GisControlCommandOutboxMapper outboxMapper, GisMqttPublishPort publishPort,
                                   GisMqttMetrics metrics) {
        this.commandMapper = commandMapper;
        this.outboxMapper = outboxMapper;
        this.publishPort = publishPort;
        this.metrics = metrics;
    }

    /**
     * 创建使用平台MQTT客户端的控制指令发布器。
     *
     * @param commandMapper 控制指令Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param client 平台MQTT客户端
     * @param metrics MQTT运行计数器
     */
    @Autowired
    public GisMqttCommandPublisher(GisControlCommandMapper commandMapper,
                                   GisControlCommandOutboxMapper outboxMapper,
                                   MqttClientTemplate client,
                                   GisMqttMetrics metrics) {
        this(commandMapper, outboxMapper, (topic, payload, qos) -> client.publish(topic,
            payload.getBytes(StandardCharsets.UTF_8),
            org.dromara.mica.mqtt.codec.MqttQoS.valueOf("QOS" + qos)), metrics);
    }

    /**
     * 发布一条待执行控制指令。
     *
     * @param outbox 待发布的Outbox记录
     * @return 是否发布成功
     */
    public boolean publish(GisControlCommandOutbox outbox) {
        if (outbox == null || !GisControlOutboxStatusEnum.PENDING.getCode().equals(outbox.getExecuteStatus())) return false;
        try {
            String endpoint = outbox.getEndpoint() == null ? outbox.getTopic() : outbox.getEndpoint();
            String requestPayload = outbox.getRequestPayload() == null ? outbox.getPayload() : outbox.getRequestPayload();
            boolean accepted = publishPort.publish(endpoint, requestPayload,
                outbox.getQos() == null ? 1 : outbox.getQos());
            if (accepted) {
                metrics.published();
                outbox.setExecuteStatus(GisControlOutboxStatusEnum.SENT.getCode());
                outbox.setPublishedTime(LocalDateTime.now());
                outbox.setLastError(null);
            } else {
                recordFailure(outbox, "MQTT发布未确认");
            }
            outboxMapper.updateById(outbox);
            if (accepted) {
                advanceCommandToExecuting(outbox);
            }
            return accepted;
        } catch (RuntimeException ex) {
            recordFailure(outbox, ex.getMessage());
            outboxMapper.updateById(outbox);
            return false;
        }
    }

    private void advanceCommandToExecuting(GisControlCommandOutbox outbox) {
        if (commandMapper == null || outbox.getCommandId() == null) {
            return;
        }
        try {
            GisControlCommand command = new GisControlCommand();
            command.setExecuteStatus(GisControlExecuteStatusEnum.EXECUTING.getCode());
            commandMapper.update(command, Wrappers.lambdaUpdate(GisControlCommand.class)
                .eq(GisControlCommand::getCommandId, outbox.getCommandId())
                .eq(GisControlCommand::getExecuteStatus, GisControlExecuteStatusEnum.PENDING.getCode()));
        } catch (RuntimeException ex) {
            log.warn("MQTT控制指令已发布，但主指令状态推进失败，commandId={}", outbox.getCommandId(), ex);
        }
    }

    private void recordFailure(GisControlCommandOutbox outbox, String error) {
        metrics.retried();
        outbox.setRetryCount((outbox.getRetryCount() == null ? 0 : outbox.getRetryCount()) + 1);
        outbox.setLastError(error);
        outbox.setNextRetryTime(LocalDateTime.now().plusSeconds(Math.min(60, 1L << Math.min(6, outbox.getRetryCount()))));
    }
}

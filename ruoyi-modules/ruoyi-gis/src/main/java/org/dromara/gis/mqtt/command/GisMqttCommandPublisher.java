package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.dromara.mica.mqtt.spring.client.MqttClientTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class GisMqttCommandPublisher {
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisMqttPublishPort publishPort;
    private final GisMqttMetrics metrics;

    public GisMqttCommandPublisher(GisControlCommandOutboxMapper outboxMapper, GisMqttPublishPort publishPort) {
        this(outboxMapper, publishPort, new GisMqttMetrics());
    }

    public GisMqttCommandPublisher(GisControlCommandOutboxMapper outboxMapper, GisMqttPublishPort publishPort,
                                   GisMqttMetrics metrics) {
        this.outboxMapper = outboxMapper;
        this.publishPort = publishPort;
        this.metrics = metrics;
    }

    @Autowired
    public GisMqttCommandPublisher(GisControlCommandOutboxMapper outboxMapper,
                                   MqttClientTemplate client,
                                   GisMqttMetrics metrics) {
        this(outboxMapper, (topic, payload, qos) -> client.publish(topic, payload,
            org.dromara.mica.mqtt.codec.MqttQoS.valueOf("QOS" + qos)), metrics);
    }

    public boolean publish(GisControlCommandOutbox outbox) {
        if (outbox == null || !"PENDING".equals(outbox.getExecuteStatus())) return false;
        try {
            boolean accepted = publishPort.publish(outbox.getTopic(), outbox.getPayload(),
                outbox.getQos() == null ? 1 : outbox.getQos());
            if (accepted) {
                metrics.published();
                outbox.setExecuteStatus("SENT");
                outbox.setPublishedTime(LocalDateTime.now());
                outbox.setLastError(null);
            } else {
                recordFailure(outbox, "MQTT发布未确认");
            }
            outboxMapper.updateById(outbox);
            return accepted;
        } catch (RuntimeException ex) {
            recordFailure(outbox, ex.getMessage());
            outboxMapper.updateById(outbox);
            return false;
        }
    }

    private void recordFailure(GisControlCommandOutbox outbox, String error) {
        metrics.retried();
        outbox.setRetryCount((outbox.getRetryCount() == null ? 0 : outbox.getRetryCount()) + 1);
        outbox.setLastError(error);
        outbox.setNextRetryTime(LocalDateTime.now().plusSeconds(Math.min(60, 1L << Math.min(6, outbox.getRetryCount()))));
    }
}

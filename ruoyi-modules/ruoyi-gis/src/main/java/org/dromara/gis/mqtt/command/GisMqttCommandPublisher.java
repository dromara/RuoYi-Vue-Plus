package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnBean(org.dromara.mica.mqtt.spring.client.MqttClientTemplate.class)
public class GisMqttCommandPublisher {
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisMqttPublishPort publishPort;

    public GisMqttCommandPublisher(GisControlCommandOutboxMapper outboxMapper, GisMqttPublishPort publishPort) {
        this.outboxMapper = outboxMapper;
        this.publishPort = publishPort;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public GisMqttCommandPublisher(GisControlCommandOutboxMapper outboxMapper,
                                   org.dromara.mica.mqtt.spring.client.MqttClientTemplate client) {
        this(outboxMapper, (GisMqttPublishPort) (topic, payload, qos) -> client.publish(topic, payload,
            org.dromara.mica.mqtt.codec.MqttQoS.valueOf("QOS" + qos)));
    }

    public boolean publish(GisControlCommandOutbox outbox) {
        if (outbox == null || !"PENDING".equals(outbox.getExecuteStatus())) return false;
        try {
            boolean accepted = publishPort.publish(outbox.getTopic(), outbox.getPayload(),
                outbox.getQos() == null ? 1 : outbox.getQos());
            if (accepted) {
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
        outbox.setRetryCount((outbox.getRetryCount() == null ? 0 : outbox.getRetryCount()) + 1);
        outbox.setLastError(error);
        outbox.setNextRetryTime(LocalDateTime.now().plusSeconds(Math.min(60, 1L << Math.min(6, outbox.getRetryCount()))));
    }
}

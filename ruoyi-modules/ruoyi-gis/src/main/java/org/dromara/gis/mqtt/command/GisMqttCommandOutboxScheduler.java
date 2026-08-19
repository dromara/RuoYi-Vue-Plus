package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;


@Component
@ConditionalOnBean(GisMqttCommandPublisher.class)
public class GisMqttCommandOutboxScheduler {
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisControlCommandMapper commandMapper;
    private final GisMqttCommandPublisher publisher;
    private final int maxRetryCount;
    private final GisMqttMetrics metrics;

    @Autowired
    public GisMqttCommandOutboxScheduler(GisControlCommandOutboxMapper outboxMapper, GisControlCommandMapper commandMapper,
                                         GisMqttCommandPublisher publisher, GisMqttMetrics metrics) {
        this(outboxMapper, commandMapper, publisher, 3, metrics);
    }

    public GisMqttCommandOutboxScheduler(GisControlCommandOutboxMapper outboxMapper, GisControlCommandMapper commandMapper,
                                         GisMqttCommandPublisher publisher, int maxRetryCount) {
        this(outboxMapper, commandMapper, publisher, maxRetryCount, new GisMqttMetrics());
    }

    public GisMqttCommandOutboxScheduler(GisControlCommandOutboxMapper outboxMapper, GisControlCommandMapper commandMapper,
                                         GisMqttCommandPublisher publisher, int maxRetryCount, GisMqttMetrics metrics) {
        this.outboxMapper = outboxMapper;
        this.commandMapper = commandMapper;
        this.publisher = publisher;
        this.maxRetryCount = Math.max(0, maxRetryCount);
        this.metrics = metrics;
    }

    @Scheduled(fixedDelay = 1000)
    public void dispatch() {
        for (GisControlCommandOutbox outbox : outboxMapper.selectExpiredForUpdate(LocalDateTime.now(), 100)) {
            timeout(outbox);
        }
        for (GisControlCommandOutbox outbox : outboxMapper.selectPendingForUpdate(LocalDateTime.now(), 100)) {
            if (outbox.getRetryCount() != null && outbox.getRetryCount() >= maxRetryCount) {
                timeout(outbox);
                continue;
            }
            publisher.publish(outbox);
        }
    }

    private void timeout(GisControlCommandOutbox outbox) {
        metrics.timedOut();
        outbox.setExecuteStatus("TIMEOUT");
        outbox.setLastError("MQTT发布重试次数耗尽");
        outboxMapper.updateById(outbox);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus("TIMEOUT");
        command.setExecuteResult(outbox.getLastError());
        command.setFeedbackTime(LocalDateTime.now());
        commandMapper.updateById(command);
    }
}

package org.dromara.gis.mqtt.command;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MQTT控制指令Outbox调度器。
 *
 * @author Liu Hao
 */
@Component
@ConditionalOnBean(GisMqttCommandPublisher.class)
@RequiredArgsConstructor
public class GisMqttCommandOutboxScheduler {
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisControlCommandMapper commandMapper;
    private final GisMqttCommandPublisher publisher;
    private final GisMqttMetrics metrics;


    @Scheduled(fixedDelay = 1000)
    public void dispatch() {
        for (GisControlCommandOutbox outbox : outboxMapper.selectExpiredForUpdate(LocalDateTime.now(), 100)) {
            timeout(outbox);
        }
        for (GisControlCommandOutbox outbox : outboxMapper.selectPendingForUpdate(LocalDateTime.now(), 100)) {
            if (!isMqtt(outbox)) {
                continue;
            }
            if (!isAuthorized(outbox)) {
                continue;
            }
            publisher.publish(outbox);
        }
    }

    private boolean isAuthorized(GisControlCommandOutbox outbox) {
        return outbox != null && (outbox.getAuthStatus() == null
            || GisControlAuthStatusEnum.PASSED.getCode().equals(outbox.getAuthStatus()));
    }

    /**
     * 判断Outbox是否属于MQTT传输。空值仅为兼容历史MQTT记录。
     *
     * @param outbox Outbox记录
     * @return true表示由MQTT调度器处理
     */
    private boolean isMqtt(GisControlCommandOutbox outbox) {
        return outbox != null && (outbox.getProtocolType() == null || outbox.getProtocolType().isBlank()
            || "MQTT".equalsIgnoreCase(outbox.getProtocolType()));
    }

    private void timeout(GisControlCommandOutbox outbox) {
        int rows = outboxMapper.markTimedOutIfActive(outbox.getOutboxId(), "执行指令超时");
        if (rows == 0) {
            return;
        }
        metrics.timedOut();
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus(GisControlExecuteStatusEnum.TIMEOUT.getCode());
        command.setExecuteResult("执行指令超时");
        command.setFeedbackTime(LocalDateTime.now());
        commandMapper.updateById(command);
    }
}

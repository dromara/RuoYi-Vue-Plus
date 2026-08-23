package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.springframework.beans.factory.annotation.Autowired;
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
public class GisMqttCommandOutboxScheduler {
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisControlCommandMapper commandMapper;
    private final GisMqttCommandPublisher publisher;
    private final int maxRetryCount;
    private final GisMqttMetrics metrics;

    /**
     * 创建使用默认重试次数的Outbox调度器。
     *
     * @param outboxMapper 控制指令Outbox Mapper
     * @param commandMapper 控制指令Mapper
     * @param publisher MQTT控制指令发布器
     * @param metrics MQTT运行计数器
     */
    @Autowired
    public GisMqttCommandOutboxScheduler(GisControlCommandOutboxMapper outboxMapper, GisControlCommandMapper commandMapper,
                                         GisMqttCommandPublisher publisher, GisMqttMetrics metrics) {
        this(outboxMapper, commandMapper, publisher, 3, metrics);
    }

    /**
     * 创建指定最大重试次数的Outbox调度器。
     *
     * @param outboxMapper 控制指令Outbox Mapper
     * @param commandMapper 控制指令Mapper
     * @param publisher MQTT控制指令发布器
     * @param maxRetryCount 最大重试次数
     */
    public GisMqttCommandOutboxScheduler(GisControlCommandOutboxMapper outboxMapper, GisControlCommandMapper commandMapper,
                                         GisMqttCommandPublisher publisher, int maxRetryCount) {
        this(outboxMapper, commandMapper, publisher, maxRetryCount, new GisMqttMetrics());
    }

    /**
     * 创建带运行计数器的Outbox调度器。
     *
     * @param outboxMapper 控制指令Outbox Mapper
     * @param commandMapper 控制指令Mapper
     * @param publisher MQTT控制指令发布器
     * @param maxRetryCount 最大重试次数
     * @param metrics MQTT运行计数器
     */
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
            if (!isMqtt(outbox)) {
                continue;
            }
            if (!isAuthorized(outbox)) {
                continue;
            }
            if (outbox.getRetryCount() != null && outbox.getRetryCount() >= maxRetryCount) {
                timeout(outbox);
                continue;
            }
            publisher.publish(outbox);
        }
    }

    private boolean isAuthorized(GisControlCommandOutbox outbox) {
        return outbox != null && (outbox.getAuthStatus() == null
            || GisControlAuthStatusEnum.PASSED.getCode().equals(outbox.getAuthStatus())
            || GisControlAuthStatusEnum.NOT_REQUIRED.getCode().equals(outbox.getAuthStatus()));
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
        metrics.timedOut();
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.TIMEOUT.getCode());
        outbox.setLastError("协议请求重试次数耗尽");
        outboxMapper.updateById(outbox);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus(GisControlExecuteStatusEnum.TIMEOUT.getCode());
        command.setExecuteResult(outbox.getLastError());
        command.setFeedbackTime(LocalDateTime.now());
        commandMapper.updateById(command);
    }
}

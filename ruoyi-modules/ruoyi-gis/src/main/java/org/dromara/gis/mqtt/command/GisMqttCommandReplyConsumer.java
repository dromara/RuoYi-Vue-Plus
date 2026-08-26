package org.dromara.gis.mqtt.command;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.gis.control.reply.GisControlReplyDecision;
import org.dromara.gis.control.reply.GisControlReplyRuleEvaluator;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandReply;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.adapter.GisMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * MQTT控制指令回执消费者。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttCommandReplyConsumer {
    private final GisControlCommandMapper commandMapper;
    private final GisControlCommandReplyMapper replyMapper;
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisMqttAdapterRegistry adapterRegistry;
    private final GisMqttProtocolAdapter compatibilityAdapter;
    private final GisMqttMetrics metrics;
    private final GisMqttCommandReplyWaiter replyWaiter;

    /**
     * 创建控制指令回执消费者。
     *
     * @param commandMapper 控制指令Mapper
     * @param replyMapper 控制指令回执Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param adapter MQTT协议适配器注册表
     */
    public GisMqttCommandReplyConsumer(GisControlCommandMapper commandMapper,
                                       GisControlCommandReplyMapper replyMapper,
                                       GisControlCommandOutboxMapper outboxMapper,
                                       GisMqttProtocolAdapter adapter) {
        this.commandMapper = commandMapper;
        this.replyMapper = replyMapper;
        this.outboxMapper = outboxMapper;
        this.adapterRegistry = null;
        this.compatibilityAdapter = adapter;
        this.metrics = new GisMqttMetrics();
        this.replyWaiter = null;
    }

    /**
     * 创建带运行计数器的控制指令回执消费者。
     *
     * @param commandMapper 控制指令Mapper
     * @param replyMapper 控制指令回执Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param adapterRegistry MQTT协议适配器
     * @param metrics MQTT运行计数器
     */
    public GisMqttCommandReplyConsumer(GisControlCommandMapper commandMapper,
                                       GisControlCommandReplyMapper replyMapper,
                                       GisControlCommandOutboxMapper outboxMapper,
                                       GisMqttAdapterRegistry adapterRegistry,
                                       GisMqttMetrics metrics) {
        this(commandMapper, replyMapper, outboxMapper, adapterRegistry, metrics, null);
    }

    /**
     * 创建带运行计数器和回执等待器的控制指令回执消费者。
     *
     * @param commandMapper 控制指令Mapper
     * @param replyMapper 控制指令回执Mapper
     * @param outboxMapper 控制指令Outbox Mapper
     * @param adapterRegistry MQTT协议适配器
     * @param metrics MQTT运行计数器
     * @param replyWaiter 回执同步等待器
     */
    @Autowired
    public GisMqttCommandReplyConsumer(GisControlCommandMapper commandMapper,
                                       GisControlCommandReplyMapper replyMapper,
                                       GisControlCommandOutboxMapper outboxMapper,
                                       GisMqttAdapterRegistry adapterRegistry,
                                       GisMqttMetrics metrics,
                                       GisMqttCommandReplyWaiter replyWaiter) {
        this.commandMapper = commandMapper;
        this.replyMapper = replyMapper;
        this.outboxMapper = outboxMapper;
        this.adapterRegistry = adapterRegistry;
        this.compatibilityAdapter = null;
        this.metrics = metrics;
        this.replyWaiter = replyWaiter;
    }

    /**
     * 消费设备控制指令回执。
     *
     * @param deviceId 监测设备ID
     * @param topic 回执Topic
     * @param payload 原始回执载荷
     * @return 是否成功保存新的合法回执
     */
    public boolean consume(Long deviceId, String topic, String payload) {
        return consume(deviceId, "GENERIC_JSON", topic, payload);
    }

    /**
     * 使用指定协议适配器消费设备控制指令回执。
     *
     * @param deviceId 监测设备ID
     * @param adapterCode 协议适配器编码
     * @param topic 回执Topic
     * @param payload 原始回执载荷
     * @return 是否成功保存新的合法回执
     */
    public boolean consume(Long deviceId, String adapterCode, String topic, String payload) {
        GisMqttProtocolAdapter adapter = compatibilityAdapter != null
            ? compatibilityAdapter : adapterRegistry.getRequired(adapterCode);
        var reply = adapter.parseReply(payload);
        if (replyMapper.selectByMessageId(reply.messageId()) != null) {
            return false;
        }
        GisControlCommandOutbox outbox = outboxMapper.selectOne(Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getMessageId, reply.messageId()).last("limit 1"));
        if (outbox == null || (deviceId != null && !deviceId.equals(outbox.getDeviceId()))) {
            return false;
        }
        GisControlReplyDecision decision = GisControlReplyRuleEvaluator.evaluate(outbox.getReplyRule(), payload);
        LocalDateTime replyTime = LocalDateTime.now();
        boolean success = Boolean.TRUE.equals(decision.success());
        boolean needsStateConfirmation = success && "0".equals(outbox.getStateConfirmationRequired());
        String replyStatus = needsStateConfirmation
            ? GisControlExecuteStatusEnum.REPLIED.getCode()
            : (success ? GisControlExecuteStatusEnum.SUCCESS.getCode()
            : GisControlExecuteStatusEnum.FAILED.getCode());
        String targetStatus = needsStateConfirmation
            ? GisControlOutboxStatusEnum.WAITING_STATE.getCode()
            : (success ? GisControlOutboxStatusEnum.SUCCESS.getCode()
            : GisControlOutboxStatusEnum.FAILED.getCode());
        GisControlCommandReply saved = new GisControlCommandReply();
        saved.setCommandId(outbox.getCommandId());
        // MQTT回执Topic通常不携带平台设备ID，设备可能为空；Outbox已按messageId关联到设备，直接复用其设备ID。
        saved.setDeviceId(deviceId != null ? deviceId : outbox.getDeviceId());
        saved.setMessageId(reply.messageId());
        saved.setTopic(topic);
        saved.setPayload(payload);
        saved.setExecuteStatus(replyStatus);
        saved.setReason(decision.reason());
        saved.setResponseCode(decision.responseCode());
        saved.setReplyTime(replyTime);
        replyMapper.insert(saved);
        if (replyWaiter != null) {
            GisControlCommandReplyVo replyVo = buildCommonReplyVo(saved, decision);
            long ttlSeconds = resolvePhaseSeconds(outbox);
            replyWaiter.completeReply(reply.messageId(), replyVo, ttlSeconds > 0 ? ttlSeconds : 30);
        }
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus(targetStatus);
        command.setExecuteResult(decision.reason());
        command.setFeedbackTime(replyTime);
        commandMapper.updateById(command);
        outbox.setExecuteStatus(targetStatus);
        if (needsStateConfirmation) {
            outbox.setStateConfirmationStartedTime(replyTime);
            outbox.setTimeoutTime(extendTimeout(outbox, replyTime));
        }
        outboxMapper.updateById(outbox);
        metrics.replied();
        return true;
    }

    /**
     * 回执进入状态确认阶段后按“回执时间 + 原执行阶段超时时长”顺延截止时间，
     * 无法推导时长时保留原截止时间，避免立即误判超时。
     *
     * @param outbox 控制指令Outbox
     * @param replyTime 回执时间
     * @return 顺延后的超时时间
     */
    private static LocalDateTime extendTimeout(GisControlCommandOutbox outbox, LocalDateTime replyTime) {
        long phaseSeconds = resolvePhaseSeconds(outbox);
        if (phaseSeconds > 0) {
            return replyTime.plusSeconds(phaseSeconds);
        }
        return outbox.getTimeoutTime() == null ? replyTime.plusSeconds(30) : outbox.getTimeoutTime();
    }

    /**
     * 推导当前执行阶段超时时长，无法推导时返回-1。
     *
     * @param outbox 控制指令Outbox
     * @return 阶段超时秒数
     */
    private static long resolvePhaseSeconds(GisControlCommandOutbox outbox) {
        if (outbox.getPublishedTime() == null || outbox.getTimeoutTime() == null) {
            return -1;
        }
        long seconds = Duration.between(outbox.getPublishedTime(), outbox.getTimeoutTime()).getSeconds();
        return seconds > 0 ? seconds : -1;
    }

    private static @NonNull GisControlCommandReplyVo buildCommonReplyVo(GisControlCommandReply saved,
                                                                       GisControlReplyDecision decision) {
        GisControlCommandReplyVo replyVo = new GisControlCommandReplyVo();
        replyVo.setReplyId(saved.getReplyId());
        replyVo.setCommandId(saved.getCommandId());
        replyVo.setDeviceId(saved.getDeviceId());
        replyVo.setMessageId(saved.getMessageId());
        replyVo.setTopic(saved.getTopic());
        replyVo.setPayload(saved.getPayload());
        replyVo.setExecuteStatus(saved.getExecuteStatus());
        replyVo.setReason(saved.getReason());
        replyVo.setResponseCode(decision.responseCode());
        replyVo.setReplyTime(saved.getReplyTime());
        return replyVo;
    }
}

package org.dromara.gis.mqtt.command;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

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
        GisControlCommandReply saved = new GisControlCommandReply();
        saved.setCommandId(outbox.getCommandId());
        // MQTT回执Topic通常不携带平台设备ID，设备可能为空；Outbox已按messageId关联到设备，直接复用其设备ID。
        saved.setDeviceId(deviceId != null ? deviceId : outbox.getDeviceId());
        saved.setMessageId(reply.messageId());
        saved.setTopic(topic);
        saved.setPayload(payload);
        boolean waitingState = reply.stateConfirmationRequired() && (reply.success() == null || reply.success());
        String executeStatus = waitingState ? GisControlExecuteStatusEnum.REPLIED.getCode()
            : (Boolean.TRUE.equals(reply.success()) ? GisControlExecuteStatusEnum.SUCCESS.getCode()
            : GisControlExecuteStatusEnum.FAILED.getCode());
        saved.setExecuteStatus(executeStatus);
        saved.setReason(reply.reason());
        saved.setReplyTime(LocalDateTime.now());
        replyMapper.insert(saved);
        if (replyWaiter != null) {
            GisControlCommandReplyVo replyVo = new GisControlCommandReplyVo();
            replyVo.setReplyId(saved.getReplyId());
            replyVo.setCommandId(saved.getCommandId());
            replyVo.setDeviceId(saved.getDeviceId());
            replyVo.setMessageId(saved.getMessageId());
            replyVo.setTopic(saved.getTopic());
            replyVo.setPayload(saved.getPayload());
            replyVo.setExecuteStatus(saved.getExecuteStatus());
            replyVo.setReason(saved.getReason());
            replyVo.setReplyTime(saved.getReplyTime());
            replyWaiter.complete(reply.messageId(), replyVo);
        }
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus(waitingState ? GisControlExecuteStatusEnum.WAITING_STATE.getCode()
            : (Boolean.TRUE.equals(reply.success()) ? GisControlExecuteStatusEnum.SUCCESS.getCode()
            : GisControlExecuteStatusEnum.FAILED.getCode()));
        command.setExecuteResult(reply.reason());
        command.setFeedbackTime(LocalDateTime.now());
        commandMapper.updateById(command);
        outbox.setExecuteStatus(waitingState ? GisControlOutboxStatusEnum.WAITING_STATE.getCode()
            : (Boolean.TRUE.equals(reply.success()) ? GisControlOutboxStatusEnum.SUCCESS.getCode()
            : GisControlOutboxStatusEnum.FAILED.getCode()));
        outboxMapper.updateById(outbox);
        metrics.replied();
        return true;
    }
}

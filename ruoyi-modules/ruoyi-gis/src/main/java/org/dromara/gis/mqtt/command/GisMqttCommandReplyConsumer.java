package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandReply;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.adapter.GisMqttProtocolAdapter;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class GisMqttCommandReplyConsumer {
    private final GisControlCommandMapper commandMapper;
    private final GisControlCommandReplyMapper replyMapper;
    private final GisControlCommandOutboxMapper outboxMapper;
    private final GisMqttProtocolAdapter adapter;
    private final GisMqttMetrics metrics;

    public GisMqttCommandReplyConsumer(GisControlCommandMapper commandMapper,
                                       GisControlCommandReplyMapper replyMapper,
                                       GisControlCommandOutboxMapper outboxMapper,
                                       GisMqttProtocolAdapter adapter) {
        this(commandMapper, replyMapper, outboxMapper, adapter, new GisMqttMetrics());
    }

    @Autowired
    public GisMqttCommandReplyConsumer(GisControlCommandMapper commandMapper,
                                       GisControlCommandReplyMapper replyMapper,
                                       GisControlCommandOutboxMapper outboxMapper,
                                       GisMqttProtocolAdapter adapter,
                                       GisMqttMetrics metrics) {
        this.commandMapper = commandMapper;
        this.replyMapper = replyMapper;
        this.outboxMapper = outboxMapper;
        this.adapter = adapter;
        this.metrics = metrics;
    }

    public boolean consume(Long deviceId, String topic, String payload) {
        var reply = adapter.parseReply(payload);
        if (replyMapper.selectByMessageId(reply.messageId()) != null) return false;
        GisControlCommandOutbox outbox = outboxMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery(GisControlCommandOutbox.class)
            .eq(GisControlCommandOutbox::getMessageId, reply.messageId()).last("limit 1"));
        if (outbox == null || (deviceId != null && !deviceId.equals(outbox.getDeviceId()))) return false;
        GisControlCommandReply saved = new GisControlCommandReply();
        saved.setCommandId(outbox.getCommandId());
        saved.setDeviceId(deviceId);
        saved.setMessageId(reply.messageId());
        saved.setTopic(topic);
        saved.setPayload(payload);
        saved.setExecuteStatus(reply.success() ? "SUCCESS" : "FAILED");
        saved.setReason(reply.reason());
        saved.setReplyTime(LocalDateTime.now());
        replyMapper.insert(saved);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(outbox.getCommandId());
        command.setExecuteStatus(reply.success() ? "SUCCESS" : "FAILED");
        command.setExecuteResult(reply.reason());
        command.setFeedbackTime(LocalDateTime.now());
        commandMapper.updateById(command);
        outbox.setExecuteStatus(reply.success() ? "SUCCESS" : "FAILED");
        outboxMapper.updateById(outbox);
        metrics.replied();
        return true;
    }
}

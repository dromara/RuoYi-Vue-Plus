package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.GisControlCommandReply;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.adapter.GisMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MQTT控制指令回执消费者测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttCommandReplyConsumerTest {

    private static final String FBOX_RULE = """
        {"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]},
         "responseCodePointer":"/flexem_error_code","reasonPointer":"/flexem_message"}
        """;

    private final GisControlCommandMapper commandMapper = mock(GisControlCommandMapper.class);
    private final GisControlCommandReplyMapper replyMapper = mock(GisControlCommandReplyMapper.class);
    private final GisControlCommandOutboxMapper outboxMapper = mock(GisControlCommandOutboxMapper.class);

    @Test
    void successReplyWithoutStateConfirmationMarksDirectSuccess() {
        GisControlCommandOutbox outbox = baseOutbox("m1");
        outbox.setStateConfirmationRequired("1");
        outbox.setReplyRule(FBOX_RULE);

        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);
        assertThat(consumer.consume(2L, "reply", "{\"flexem_error_code\":200,\"flexem_message\":\"成功\"}")).isTrue();

        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
        verify(outboxMapper).updateById(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())));
    }

    @Test
    void successReplyWithStateConfirmationEntersWaitingStateAndExtendsTimeout() {
        GisControlCommandOutbox outbox = baseOutbox("m2");
        outbox.setStateConfirmationRequired("0");
        outbox.setReplyRule(FBOX_RULE);
        outbox.setPublishedTime(LocalDateTime.now().minusSeconds(2));
        LocalDateTime originalTimeout = LocalDateTime.now().plusSeconds(28);
        outbox.setTimeoutTime(originalTimeout);

        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);
        assertThat(consumer.consume(2L, "reply", "{\"flexem_error_code\":200,\"flexem_message\":\"设备已受理\"}")).isTrue();

        ArgumentCaptor<GisControlCommandReply> captor = ArgumentCaptor.forClass(GisControlCommandReply.class);
        verify(replyMapper).insert(captor.capture());
        assertThat(captor.getValue().getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.REPLIED.getCode());
        assertThat(captor.getValue().getReason()).isEqualTo("设备已受理");
        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.WAITING_STATE.getCode().equals(c.getExecuteStatus())));
        verify(outboxMapper).updateById(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.WAITING_STATE.getCode().equals(o.getExecuteStatus())
                && o.getStateConfirmationStartedTime() != null
                && o.getTimeoutTime() != null
                && o.getTimeoutTime().isAfter(originalTimeout)));
    }

    @Test
    void failedReplyMarksFailed() {
        GisControlCommandOutbox outbox = baseOutbox("m3");
        outbox.setStateConfirmationRequired("0");
        outbox.setReplyRule(FBOX_RULE);

        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);
        assertThat(consumer.consume(2L, "reply", "{\"flexem_error_code\":500,\"flexem_message\":\"设备拒绝\"}")).isTrue();

        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.FAILED.getCode().equals(c.getExecuteStatus())));
        verify(outboxMapper).updateById(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())));
    }

    @Test
    void undecidedReplyWithoutRuleMarksFailed() {
        GisControlCommandOutbox outbox = baseOutbox("m4");
        outbox.setStateConfirmationRequired("0");

        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);
        assertThat(consumer.consume(2L, "reply", "{}")).isTrue();

        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.FAILED.getCode().equals(c.getExecuteStatus())));
        verify(outboxMapper).updateById(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())));
    }

    @Test
    void duplicateReplyIsIgnored() {
        GisControlCommandOutbox outbox = baseOutbox("m5");
        outbox.setReplyRule(FBOX_RULE);
        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);

        when(replyMapper.selectByMessageId("m5")).thenReturn(mock(GisControlCommandReplyVo.class));
        assertThat(consumer.consume(2L, "reply", "{\"flexem_error_code\":200}")).isFalse();
        verify(outboxMapper, never()).updateById(any(GisControlCommandOutbox.class));
    }

    @Test
    void replyWithoutDeviceIdFallsBackToOutboxDevice() {
        GisControlCommandOutbox outbox = baseOutbox("m6");
        outbox.setReplyRule(FBOX_RULE);
        GisMqttCommandReplyConsumer consumer = consumerWith(outbox);

        assertThat(consumer.consume(null, "reply", "{\"flexem_error_code\":200}")).isTrue();
        ArgumentCaptor<GisControlCommandReply> captor = ArgumentCaptor.forClass(GisControlCommandReply.class);
        verify(replyMapper).insert(captor.capture());
        assertThat(captor.getValue().getDeviceId()).isEqualTo(2L);
    }

    @Test
    void replyCarriesEvaluatedResponseCodeAndReasonToWaiter() {
        GisControlCommandOutbox outbox = baseOutbox("m7");
        outbox.setReplyRule(FBOX_RULE);
        GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m7", true, null));
        GisMqttAdapterRegistry registry = mock(GisMqttAdapterRegistry.class);
        when(registry.getRequired("GENERIC_JSON")).thenReturn(adapter);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(
            commandMapper, replyMapper, outboxMapper, registry, new GisMqttMetrics(), waiter);
        when(outboxMapper.selectOne(any())).thenReturn(outbox);

        assertThat(consumer.consume(2L, "GENERIC_JSON", "reply",
            "{\"flexem_error_code\":200,\"flexem_message\":\"已处理\"}")).isTrue();

        ArgumentCaptor<GisControlCommandReplyVo> captor = ArgumentCaptor.forClass(GisControlCommandReplyVo.class);
        verify(waiter).completeReply(eq("m7"), captor.capture(), anyLong());
        assertThat(captor.getValue().getResponseCode()).isEqualTo("200");
        assertThat(captor.getValue().getReason()).isEqualTo("已处理");
    }

    private GisMqttCommandReplyConsumer consumerWith(GisControlCommandOutbox outbox) {
        GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage(outbox.getMessageId(), true, null));
        when(outboxMapper.selectOne(any())).thenReturn(outbox);
        return new GisMqttCommandReplyConsumer(commandMapper, replyMapper, outboxMapper, adapter);
    }

    private GisControlCommandOutbox baseOutbox(String messageId) {
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(9L);
        outbox.setDeviceId(2L);
        outbox.setMessageId(messageId);
        return outbox;
    }
}

package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.*;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.adapter.GisMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * MQTT控制指令回执消费者测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttCommandReplyConsumerTest {
    @Test void validReplyUpdatesCommandAndDuplicateIsIgnored() {
        GisControlCommandMapper commands=mock(GisControlCommandMapper.class); GisControlCommandReplyMapper replies=mock(GisControlCommandReplyMapper.class); GisControlCommandOutboxMapper outboxes=mock(GisControlCommandOutboxMapper.class); GisMqttProtocolAdapter adapter=mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m1", true, null)); GisControlCommandOutbox outbox=new GisControlCommandOutbox(); outbox.setCommandId(9L); outbox.setDeviceId(2L); when(outboxes.selectOne(any())).thenReturn(outbox);
        GisMqttCommandReplyConsumer consumer=new GisMqttCommandReplyConsumer(commands,replies,outboxes,adapter);
        assertThat(consumer.consume(2L,"reply","{}")).isTrue(); verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c) -> GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
        when(replies.selectByMessageId("m1")).thenReturn(mock(org.dromara.gis.domain.vo.GisControlCommandReplyVo.class)); assertThat(consumer.consume(2L,"reply","{}")).isFalse();
    }

    @Test void fboxUnknownCodeMarkedFailed() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m2", null, true, "已处理", "7", 1L));
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(10L);
        outbox.setDeviceId(2L);
        when(outboxes.selectOne(any())).thenReturn(outbox);
        GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(commands, replies, outboxes, adapter);
        assertThat(consumer.consume(2L, "reply", "{}")).isTrue();
        verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c)
            -> GisControlExecuteStatusEnum.FAILED.getCode().equals(c.getExecuteStatus())));
        verify(outboxes).updateById(argThat((GisControlCommandOutbox o)
            -> GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())));
    }

    @Test void fboxSuccessReplyMarksDirectSuccess() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m4", true, true, "success", "200", 1L));
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(12L);
        outbox.setDeviceId(2L);
        when(outboxes.selectOne(any())).thenReturn(outbox);
        GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(commands, replies, outboxes, adapter);
        assertThat(consumer.consume(2L, "reply", "{}")).isTrue();
        ArgumentCaptor<org.dromara.gis.domain.GisControlCommandReply> captor = ArgumentCaptor.forClass(org.dromara.gis.domain.GisControlCommandReply.class);
        verify(replies).insert(captor.capture());
        assertThat(captor.getValue().getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
        verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c)
            -> GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
        verify(outboxes).updateById(argThat((GisControlCommandOutbox o)
            -> GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())));
    }

    @Test void replyWithoutDeviceIdFallsBackToOutboxDevice() {
        GisControlCommandMapper commands=mock(GisControlCommandMapper.class); GisControlCommandReplyMapper replies=mock(GisControlCommandReplyMapper.class); GisControlCommandOutboxMapper outboxes=mock(GisControlCommandOutboxMapper.class); GisMqttProtocolAdapter adapter=mock(GisMqttProtocolAdapter.class);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m3", true, null)); GisControlCommandOutbox outbox=new GisControlCommandOutbox(); outbox.setCommandId(11L); outbox.setDeviceId(2L); when(outboxes.selectOne(any())).thenReturn(outbox);
        GisMqttCommandReplyConsumer consumer=new GisMqttCommandReplyConsumer(commands,replies,outboxes,adapter);
        assertThat(consumer.consume(null,"reply","{}")).isTrue();
        ArgumentCaptor<org.dromara.gis.domain.GisControlCommandReply> captor=ArgumentCaptor.forClass(org.dromara.gis.domain.GisControlCommandReply.class);
        verify(replies).insert(captor.capture());
        assertThat(captor.getValue().getDeviceId()).isEqualTo(2L);
    }

    @Test
    void replyCarriesResponseCodeToWaiter() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
        GisMqttAdapterRegistry registry = mock(GisMqttAdapterRegistry.class);
        when(registry.getRequired("GENERIC_JSON")).thenReturn(adapter);
        when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m5", false, false, "failed", "7", null));
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(13L);
        outbox.setDeviceId(2L);
        when(outboxes.selectOne(any())).thenReturn(outbox);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(
            commands, replies, outboxes, registry, new GisMqttMetrics(), waiter);
        assertThat(consumer.consume(2L, "GENERIC_JSON", "reply", "{}")).isTrue();
        ArgumentCaptor<GisControlCommandReplyVo> captor = ArgumentCaptor.forClass(GisControlCommandReplyVo.class);
        verify(waiter).complete(eq("m5"), captor.capture());
        assertThat(captor.getValue().getResponseCode()).isEqualTo("7");
    }
}

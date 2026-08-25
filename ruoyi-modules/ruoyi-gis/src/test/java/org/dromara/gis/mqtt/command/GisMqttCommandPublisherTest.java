package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.dromara.mica.mqtt.codec.MqttQoS;
import org.dromara.mica.mqtt.spring.client.MqttClientTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;

/**
 * MQTT控制指令发布器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttCommandPublisherTest {
    @Test void publishSuccessAdvancesPendingCommandToExecuting() {
        GisControlCommandOutboxMapper mapper = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = new GisMqttCommandPublisher(commands, mapper,
            (GisMqttPublishPort) (t, p, q) -> true);
        GisControlCommandOutbox outbox = pending();
        outbox.setCommandId(100L);
        assertThat(publisher.publish(outbox)).isTrue();
        assertThat(outbox.getExecuteStatus()).isEqualTo(GisControlOutboxStatusEnum.SENT.getCode());
        verify(mapper).updateById(outbox);
        verify(commands).update(any(GisControlCommand.class), any());
    }
    @Test void publishFailureDoesNotAdvanceCommand() {
        GisControlCommandOutboxMapper mapper = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = new GisMqttCommandPublisher(commands, mapper,
            (GisMqttPublishPort) (t, p, q) -> false);
        GisControlCommandOutbox outbox = pending();
        outbox.setCommandId(100L);

        assertThat(publisher.publish(outbox)).isFalse();
        assertThat(outbox.getExecuteStatus()).isEqualTo(GisControlOutboxStatusEnum.FAILED.getCode());
        assertThat(outbox.getLastError()).isNotNull();
        verify(commands, never()).update(any(GisControlCommand.class), any());
    }

    @Test void commandStatusFailureDoesNotTurnPublishedOutboxIntoRetry() {
        GisControlCommandOutboxMapper mapper = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        doThrow(new IllegalStateException("database unavailable"))
            .when(commands).update(any(GisControlCommand.class), any());
        GisMqttCommandPublisher publisher = new GisMqttCommandPublisher(commands, mapper,
            (GisMqttPublishPort) (t, p, q) -> true);
        GisControlCommandOutbox outbox = pending();
        outbox.setCommandId(100L);

        assertThat(publisher.publish(outbox)).isTrue();
        assertThat(outbox.getExecuteStatus()).isEqualTo(GisControlOutboxStatusEnum.SENT.getCode());
        assertThat(outbox.getRetryCount()).isNull();
        assertThat(outbox.getLastError()).isNull();
        verify(mapper).updateById(outbox);
    }

    @Test void publishesRawUtf8BytesThroughMicaClientToAvoidDoubleJsonEncoding() {
        GisControlCommandOutboxMapper mapper = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        MqttClientTemplate client = mock(MqttClientTemplate.class);
        when(client.publish(anyString(), any(byte[].class), any(MqttQoS.class))).thenReturn(true);
        GisMqttCommandPublisher publisher = new GisMqttCommandPublisher(commands, mapper, client, new GisMqttMetrics());
        GisControlCommandOutbox outbox = pending();
        outbox.setRequestPayload("{\"remote_stop\":1,\"flexem_message_id\":\"m-1\",\"flexem_timestamp\":1787643907129}");

        assertThat(publisher.publish(outbox)).isTrue();

        ArgumentCaptor<byte[]> payloadCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(client).publish(eq("a"), payloadCaptor.capture(), eq(MqttQoS.QOS1));
        assertThat(payloadCaptor.getValue()).isEqualTo(
            outbox.getRequestPayload().getBytes(StandardCharsets.UTF_8));
    }

    private GisControlCommandOutbox pending() { GisControlCommandOutbox value = new GisControlCommandOutbox(); value.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode()); value.setQos(1); value.setTopic("a"); value.setPayload("{}"); return value; }
}

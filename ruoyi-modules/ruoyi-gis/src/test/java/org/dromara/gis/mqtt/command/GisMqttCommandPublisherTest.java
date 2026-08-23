package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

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
    private GisControlCommandOutbox pending() { GisControlCommandOutbox value = new GisControlCommandOutbox(); value.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode()); value.setQos(1); value.setTopic("a"); value.setPayload("{}"); return value; }
}

package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** FBOX控制状态确认测试。 @author Liu Hao */
@Tag("dev")
class GisFboxCommandStateConfirmerTest {
    @Test void confirmsPumpStartOnlyAfterPublishedTelemetry() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(1L); outbox.setDeviceId(2L); outbox.setExecuteStatus(GisControlOutboxStatusEnum.WAITING_STATE.getCode());
        outbox.setPayload("{\"remote_open\":1}"); outbox.setPublishedTime(LocalDateTime.of(2026, 8, 19, 10, 0));
        when(outboxes.selectWaitingForState(2L, 100)).thenReturn(List.of(outbox));
        GisFboxCommandStateConfirmer confirmer = new GisFboxCommandStateConfirmer(commands, outboxes);
        assertThat(confirmer.confirm(2L, Map.of("status", "1"), LocalDateTime.of(2026, 8, 19, 10, 1))).isTrue();
        verify(outboxes).updateById(argThat((GisControlCommandOutbox o) -> GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())));
        verify(commands).updateById(argThat((GisControlCommand c) -> GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
    }

    @Test void ignoresTelemetryCollectedBeforePublish() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(1L); outbox.setDeviceId(2L); outbox.setPayload("{\"remote_open\":1}");
        outbox.setPublishedTime(LocalDateTime.of(2026, 8, 19, 10, 0));
        when(outboxes.selectWaitingForState(2L, 100)).thenReturn(List.of(outbox));
        assertThat(new GisFboxCommandStateConfirmer(commands, outboxes)
            .confirm(2L, Map.of("status", "1"), LocalDateTime.of(2026, 8, 19, 9, 59))).isFalse();
        verify(outboxes, never()).updateById(any(GisControlCommandOutbox.class));
    }
}

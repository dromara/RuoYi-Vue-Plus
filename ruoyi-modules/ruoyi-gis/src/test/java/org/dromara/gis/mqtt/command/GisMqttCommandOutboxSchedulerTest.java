package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import java.time.LocalDateTime;
import java.util.List;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * MQTT控制指令Outbox调度器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttCommandOutboxSchedulerTest {
    @Test void retryExhaustionMarksCommandTimeout() {
        GisControlCommandOutboxMapper outboxes=mock(GisControlCommandOutboxMapper.class); GisControlCommandMapper commands=mock(GisControlCommandMapper.class); GisMqttCommandPublisher publisher=mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox=new GisControlCommandOutbox(); outbox.setCommandId(7L); outbox.setRetryCount(3); outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode()); when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of()); when(outboxes.selectPendingForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of(outbox));
        new GisMqttCommandOutboxScheduler(outboxes,commands,publisher,3).dispatch();
        verify(outboxes).updateById(argThat((GisControlCommandOutbox o) -> GisControlOutboxStatusEnum.TIMEOUT.getCode().equals(o.getExecuteStatus()))); verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c) -> GisControlExecuteStatusEnum.TIMEOUT.getCode().equals(c.getExecuteStatus()))); verifyNoInteractions(publisher);
    }

    @Test void nonMqttProtocolIsNotPublishedByMqttScheduler() {
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setProtocolType("HTTP");
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of());
        when(outboxes.selectPendingForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of(outbox));

        new GisMqttCommandOutboxScheduler(outboxes, commands, publisher, 3).dispatch();

        verifyNoInteractions(publisher);
    }
}

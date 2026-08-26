package org.dromara.gis.mqtt.command;

import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisControlCommand;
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

    static {
        GisTestMyBatisPlusUtils.initTableInfo(GisControlCommandOutbox.class);
    }

    @Test void unauthenticatedOutboxIsNotPublished() {
        GisControlCommandOutboxMapper outboxes=mock(GisControlCommandOutboxMapper.class); GisControlCommandMapper commands=mock(GisControlCommandMapper.class); GisMqttCommandPublisher publisher=mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox=new GisControlCommandOutbox(); outbox.setCommandId(7L); outbox.setAuthStatus(org.dromara.gis.enums.GisControlAuthStatusEnum.PENDING.getCode()); outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode()); when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of()); when(outboxes.selectPendingForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of(outbox));
        new GisMqttCommandOutboxScheduler(outboxes,commands,publisher,3).dispatch();
        verifyNoInteractions(publisher);
        verify(outboxes, never()).updateById(any(GisControlCommandOutbox.class));
    }

    @Test void authorizedPendingOutboxIsPublishedWithoutRetry() {
        GisControlCommandOutboxMapper outboxes=mock(GisControlCommandOutboxMapper.class); GisControlCommandMapper commands=mock(GisControlCommandMapper.class); GisMqttCommandPublisher publisher=mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox=new GisControlCommandOutbox(); outbox.setCommandId(7L); outbox.setAuthStatus(org.dromara.gis.enums.GisControlAuthStatusEnum.PASSED.getCode()); outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode()); when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of()); when(outboxes.selectPendingForUpdate(any(LocalDateTime.class),eq(100))).thenReturn(List.of(outbox));
        new GisMqttCommandOutboxScheduler(outboxes,commands,publisher,3).dispatch();
        verify(publisher).publish(outbox);
        verify(outboxes, never()).updateById(any(GisControlCommandOutbox.class));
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

    @Test
    void expiredWaitingStateOutboxIsTimedOutWithConditionalUpdate() {
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class,
            withSettings().defaultAnswer(CALLS_REAL_METHODS));
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setOutboxId(8L);
        outbox.setCommandId(8L);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.WAITING_STATE.getCode());
        when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of(outbox));
        when(outboxes.selectPendingForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of());
        when(outboxes.update(any(GisControlCommandOutbox.class), any())).thenReturn(1);

        new GisMqttCommandOutboxScheduler(outboxes, commands, publisher, 3).dispatch();

        verify(outboxes).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.TIMEOUT.getCode().equals(o.getExecuteStatus())
                && "执行指令超时".equals(o.getLastError())), any());
        verify(commands).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.TIMEOUT.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void alreadyTerminalOutboxIsNotOverwrittenBySchedulerTimeout() {
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class,
            withSettings().defaultAnswer(CALLS_REAL_METHODS));
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setOutboxId(9L);
        outbox.setCommandId(9L);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.SUCCESS.getCode());
        when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of(outbox));
        when(outboxes.selectPendingForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of());
        when(outboxes.update(any(GisControlCommandOutbox.class), any())).thenReturn(0);

        new GisMqttCommandOutboxScheduler(outboxes, commands, publisher, 3).dispatch();

        verify(commands, never()).updateById(any(GisControlCommand.class));
    }
}

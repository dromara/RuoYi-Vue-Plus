package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mqtt.command.GisMqttCommandOutboxScheduler;
import org.dromara.gis.mqtt.command.GisMqttCommandPublisher;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * GIS控制指令认证发送闸门测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisControlCommandAuthenticationTest {

    @Test
    void pendingAuthenticationNeverReachesPublisher() {
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        outbox.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        outbox.setRetryCount(0);
        when(outboxes.selectExpiredForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of());
        when(outboxes.selectPendingForUpdate(any(LocalDateTime.class), eq(100))).thenReturn(List.of(outbox));

        new GisMqttCommandOutboxScheduler(outboxes, commands, publisher, 3).dispatch();

        verifyNoInteractions(publisher);
    }
}

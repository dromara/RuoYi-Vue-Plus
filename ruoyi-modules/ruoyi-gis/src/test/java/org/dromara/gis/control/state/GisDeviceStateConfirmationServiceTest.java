package org.dromara.gis.control.state;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.mqtt.command.GisMqttCommandReplyWaiter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;
import static org.mockito.Mockito.CALLS_REAL_METHODS;

/**
 * GIS设备状态确认服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisDeviceStateConfirmationServiceTest {

    static {
        GisTestMyBatisPlusUtils.initTableInfo(GisControlCommandOutbox.class);
    }

    private final GisControlCommandOutboxMapper outboxMapper =
        mock(GisControlCommandOutboxMapper.class, withSettings().defaultAnswer(CALLS_REAL_METHODS));
    private final GisControlCommandMapper commandMapper = mock(GisControlCommandMapper.class);
    private final GisDeviceStateConfirmationAdapterRegistry registry =
        mock(GisDeviceStateConfirmationAdapterRegistry.class);

    @Test
    void confirmedTerminatesOutboxAndCommandAndCounts() {
        GisControlCommandOutbox outbox = waitingOutbox(1L, "FBOX_STATE_CONFIRM");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.confirmed("设备状态确认成功"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);
        when(outboxMapper.update(any(), any())).thenReturn(1);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "1"), LocalDateTime.now());

        assertThat(count).isEqualTo(1);
        verify(outboxMapper).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())
                && o.getStateConfirmationTime() != null), any());
        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void rejectedBeforeTimeoutKeepsWaitingState() {
        GisControlCommandOutbox outbox = waitingOutbox(2L, "FBOX_STATE_CONFIRM");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.rejected("未达到目标状态: PUMP_STATUS=0"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "0"), LocalDateTime.now());

        assertThat(count).isZero();
        verify(outboxMapper, never()).update(any(), any());
        verify(commandMapper, never()).updateById(any(GisControlCommand.class));
    }

    @Test
    void rejectedAfterTimeoutTerminatesOutboxAsFailed() {
        GisControlCommandOutbox outbox = waitingOutbox(2L, "FBOX_STATE_CONFIRM");
        outbox.setTimeoutTime(LocalDateTime.now().minusSeconds(1));
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.rejected("未达到目标状态"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);
        when(outboxMapper.update(any(), any())).thenReturn(1);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "0"), LocalDateTime.now());

        assertThat(count).isZero();
        verify(outboxMapper).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())), any());
        verify(commandMapper).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.FAILED.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void pendingKeepsWaitingState() {
        GisControlCommandOutbox outbox = waitingOutbox(3L, "FBOX_STATE_CONFIRM");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.pending("指标尚未出现"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of(), LocalDateTime.now());

        assertThat(count).isZero();
        verify(outboxMapper, never()).update(any(), any());
        verify(commandMapper, never()).updateById(any(GisControlCommand.class));
    }

    @Test
    void alreadyTerminalOutboxIsNotOverwrittenByConfirmation() {
        GisControlCommandOutbox outbox = waitingOutbox(4L, "FBOX_STATE_CONFIRM");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.confirmed("设备状态确认成功"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);
        when(outboxMapper.update(any(), any())).thenReturn(0);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "1"), LocalDateTime.now());

        assertThat(count).isZero();
        verify(commandMapper, never()).updateById(any(GisControlCommand.class));
    }

    @Test
    void unknownAdapterRejectedAfterTimeoutIsFailed() {
        GisControlCommandOutbox outbox = waitingOutbox(5L, "UNKNOWN_STATE");
        outbox.setTimeoutTime(LocalDateTime.now().minusSeconds(1));
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        when(registry.getRequired("UNKNOWN_STATE")).thenThrow(new ServiceException(
            "状态确认适配器未注册: UNKNOWN_STATE"));
        when(outboxMapper.update(any(), any())).thenReturn(1);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "1"), LocalDateTime.now());

        assertThat(count).isZero();
        verify(outboxMapper).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())), any());
    }

    @Test
    void terminalConfirmationNotifiesSyncExecutor() {
        GisControlCommandOutbox outbox = waitingOutbox(6L, "FBOX_STATE_CONFIRM");
        outbox.setMessageId("m-confirm-1");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        IGisDeviceStateConfirmationAdapter adapter = adapter(
            GisStateConfirmationResult.confirmed("设备状态确认成功"));
        when(registry.getRequired("FBOX_STATE_CONFIRM")).thenReturn(adapter);
        when(outboxMapper.update(any(), any())).thenReturn(1);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry, waiter)
            .confirm(2L, Map.of("PUMP_STATUS", "1"), LocalDateTime.now());

        assertThat(count).isEqualTo(1);
        ArgumentCaptor<GisControlCommandExecuteResultVo> captor =
            ArgumentCaptor.forClass(GisControlCommandExecuteResultVo.class);
        verify(waiter).completeFinal(eq("m-confirm-1"), captor.capture(), anyLong());
        assertThat(captor.getValue().getSuccess()).isTrue();
        assertThat(captor.getValue().getExecuteStatus())
            .isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
    }

    @Test
    void expressionAdapterReceivesOutboxRuleSnapshot() {
        GisControlCommandOutbox outbox = waitingOutbox(7L, "METRIC_EXPRESSION_CONFIRM");
        outbox.setStateConfirmationRule(
            "{\"combine\":\"AND\",\"conditions\":[{\"metric\":\"PUMP_STATUS\",\"operator\":\"EQ\",\"value\":\"1\"}]}");
        when(outboxMapper.selectWaitingForState(2L, 20)).thenReturn(List.of(outbox));
        when(registry.getRequired("METRIC_EXPRESSION_CONFIRM"))
            .thenReturn(new MetricExpressionStateConfirmationAdapter());
        when(outboxMapper.update(any(), any())).thenReturn(1);

        int count = new GisDeviceStateConfirmationService(outboxMapper, commandMapper, registry)
            .confirm(2L, Map.of("PUMP_STATUS", "1"), LocalDateTime.now());

        assertThat(count).isEqualTo(1);
        verify(outboxMapper).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())), any());
    }

    private GisControlCommandOutbox waitingOutbox(Long outboxId, String adapterCode) {
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setOutboxId(outboxId);
        outbox.setCommandId(100L);
        outbox.setDeviceId(2L);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.WAITING_STATE.getCode());
        outbox.setStateConfirmationAdapterCode(adapterCode);
        outbox.setStateConfirmationStartedTime(LocalDateTime.now().minusSeconds(5));
        outbox.setTimeoutTime(LocalDateTime.now().plusSeconds(10));
        return outbox;
    }

    private IGisDeviceStateConfirmationAdapter adapter(GisStateConfirmationResult result) {
        IGisDeviceStateConfirmationAdapter adapter = mock(IGisDeviceStateConfirmationAdapter.class);
        when(adapter.confirm(any(GisStateConfirmationContext.class))).thenReturn(result);
        return adapter;
    }
}

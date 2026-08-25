package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisControlCommandOutboxVo;
import org.dromara.gis.domain.vo.GisControlCommandProgressVo;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.GisDeviceControlActionResolver;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * FBOX MQTT控制指令服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisControlCommandServiceFboxTest {

    @Test
    void sendWritesRealFboxTopicAndPayloadToOutbox() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setDeviceType("PUMP_STATION");
        device.setDeviceBrand("FLEXEM");
        device.setProtocolType("MQTT");
        device.setAccessConfigId(30L);
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectVoById(20L)).thenReturn(device);
        when(commands.insert(any(GisControlCommand.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommand>getArgument(0).setCommandId(100L);
            return 1;
        });
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(17);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        GisDeviceControlRequest request = new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
            "fixed-id", "device/SN1787118957/server", "{}",
            "{\"remote_open\":1,\"flexem_message_id\":\"fixed-id\",\"flexem_timestamp\":1}", 17);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request);

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setTargetType("MONITOR_DEVICE");
        bo.setTargetId(20L);
        bo.setActionCode("PUMP_START");
        bo.setCommandPayload("ignored");

        new GisControlCommandServiceImpl(commands, outboxes, devices, resolver, registry, null).send(bo);

        ArgumentCaptor<GisControlCommandOutbox> captor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(captor.capture());
        GisControlCommandOutbox outbox = captor.getValue();
        assertThat(outbox.getMessageId()).isEqualTo("fixed-id");
        assertThat(outbox.getTopic()).isEqualTo("device/SN1787118957/server");
        assertThat(outbox.getPayload()).contains("remote_open", "fixed-id");
        assertThat(outbox.getProtocolType()).isEqualTo("MQTT");
        assertThat(outbox.getAdapterCode()).isEqualTo("FBOX_JSON");
        assertThat(outbox.getAccessConfigId()).isEqualTo(30L);
        assertThat(outbox.getEndpoint()).isEqualTo(outbox.getTopic());
        assertThat(outbox.getTimeoutTime()).isNotNull();
    }

    @Test
    void sendReusesExistingCommandInsteadOfInsertingDuplicateCommandCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        device.setProtocolType("MQTT");
        when(devices.selectVoById(20L)).thenReturn(device);
        GisControlCommand existing = new GisControlCommand();
        existing.setCommandId(100L);
        existing.setCommandCode("CTRL-EXISTING");
        existing.setDeviceId(20L);
        existing.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        existing.setExecuteStatus(GisControlExecuteStatusEnum.PENDING.getCode());
        when(commands.selectById(100L)).thenReturn(existing);
        when(commands.updateById(any(GisControlCommand.class))).thenReturn(1);
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(30);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any()))
            .thenReturn(new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
                "fixed-id", "device/SN1787118957/server", null,
                "{\"remote_open\":1}", 30));

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandId(100L);
        bo.setDeviceId(20L);
        bo.setActionCode("PUMP_START");

        new GisControlCommandServiceImpl(commands, outboxes, devices, resolver, registry, null).send(bo);

        verify(commands, never()).insert(any(GisControlCommand.class));
        verify(commands).updateById(any(GisControlCommand.class));
        ArgumentCaptor<GisControlCommandOutbox> captor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(captor.capture());
        assertThat(captor.getValue().getCommandId()).isEqualTo(100L);
        assertThat(captor.getValue().getAuthStatus()).isEqualTo(GisControlAuthStatusEnum.PASSED.getCode());
    }

    @Test
    void sendResolvesDeviceBySnWhenDeviceIdMissing() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setDeviceType("PUMP_STATION");
        device.setDeviceBrand("FLEXEM");
        device.setProtocolType("MQTT");
        device.setAccessConfigId(30L);
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.insert(any(GisControlCommand.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommand>getArgument(0).setCommandId(101L);
            return 1;
        });
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(30);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any()))
            .thenReturn(new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
                "fixed-id", "device/SN1787118957/server", "{}",
                "{\"remote_open\":1}", 30));

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceCode("SN1787118957");
        bo.setActionCode("PUMP_START");

        GisControlCommandVo result = new GisControlCommandServiceImpl(
            commands, outboxes, devices, resolver, registry, null).send(bo);

        assertThat(result.getDeviceId()).isEqualTo(20L);
        ArgumentCaptor<GisControlCommand> commandCaptor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).insert(commandCaptor.capture());
        assertThat(commandCaptor.getValue().getDeviceId()).isEqualTo(20L);
        ArgumentCaptor<GisControlCommandOutbox> outboxCaptor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(outboxCaptor.capture());
        assertThat(outboxCaptor.getValue().getDeviceId()).isEqualTo(20L);
    }

    @Test
    void precheckRejectsMissingDeviceAndSn() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);

        GisControlCommandBo bo = new GisControlCommandBo();
        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, null, devices).precheck(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备不存在");
    }

    @Test
    void insertInitializesRequiredLifecycleFields() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setActionCode("DEVICE_START_CUSTOM");

        when(commands.existsByCommandCode(any(), org.mockito.ArgumentMatchers.isNull())).thenReturn(false);
        when(commands.insert(any(GisControlCommand.class))).thenReturn(1);

        new GisControlCommandServiceImpl(commands, null, devices).insertByBo(bo);

        ArgumentCaptor<GisControlCommand> captor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).insert(captor.capture());
        GisControlCommand command = captor.getValue();
        assertThat(command.getRequestTime()).isNotNull();
        assertThat(command.getAuthStatus()).isEqualTo(GisControlAuthStatusEnum.PENDING.getCode());
        assertThat(command.getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.PENDING.getCode());
    }

    @Test
    void insertBackfillsLegacyCommandTypeFromActionCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setActionCode("DEVICE_START_CUSTOM");

        when(commands.existsByCommandCode(any(), org.mockito.ArgumentMatchers.isNull())).thenReturn(false);
        when(commands.insert(any(GisControlCommand.class))).thenReturn(1);

        new GisControlCommandServiceImpl(commands, null, devices).insertByBo(bo);

        ArgumentCaptor<GisControlCommand> captor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).insert(captor.capture());
        assertThat(captor.getValue().getCommandType()).isEqualTo("DEVICE_START_CUSTOM");
    }

    @Test
    void updateBackfillsLegacyCommandTypeFromActionCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandId(100L);
        bo.setCommandCode("CTRL-UPDATE");
        bo.setDeviceId(20L);
        bo.setActionCode("DEVICE_START_CUSTOM");

        when(commands.existsByCommandCode("CTRL-UPDATE", 100L)).thenReturn(false);
        when(commands.updateById(any(GisControlCommand.class))).thenReturn(1);

        new GisControlCommandServiceImpl(commands, null, devices).updateByBo(bo);

        ArgumentCaptor<GisControlCommand> captor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).updateById(captor.capture());
        assertThat(captor.getValue().getCommandType()).isEqualTo("DEVICE_START_CUSTOM");
    }

    @Test
    void insertRejectsDuplicateCommandCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        when(commands.existsByCommandCode("CTRL-DUPLICATE", null)).thenReturn(true);

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandCode("CTRL-DUPLICATE");
        bo.setDeviceId(20L);
        bo.setActionCode("DEVICE_START_CUSTOM");

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, null, devices).insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指令编号已存在");
    }

    @Test
    void updateRejectsDuplicateCommandCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        when(commands.existsByCommandCode("CTRL-DUPLICATE", 100L)).thenReturn(true);

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandId(100L);
        bo.setCommandCode("CTRL-DUPLICATE");
        bo.setDeviceId(20L);
        bo.setActionCode("DEVICE_START_CUSTOM");

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, null, devices).updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指令编号已存在");
    }

    @Test
    void queryByIdReturnsDeviceNameAlongsideDeviceId() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisControlCommandVo command = new GisControlCommandVo();
        command.setCommandId(100L);
        command.setDeviceId(20L);
        when(commands.selectVoById(100L)).thenReturn(command);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceName("一号泵站");
        when(devices.selectVoByIds(java.util.List.of(20L))).thenReturn(java.util.List.of(device));

        GisControlCommandVo result = new GisControlCommandServiceImpl(commands, null, devices).queryById(100L);

        assertThat(result.getDeviceId()).isEqualTo(20L);
        assertThat(result.getDeviceName()).isEqualTo("一号泵站");
    }

    @Test
    void authMovesPendingCommandToPassed() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        command.setCommandCode("CTRL100");
        command.setActionCode("DEVICE_START_CUSTOM");
        when(commands.selectById(100L)).thenReturn(command);
        when(commands.updateById(any(GisControlCommand.class))).thenReturn(1);

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandId(100L);
        Boolean result = new GisControlCommandServiceImpl(commands, outboxes, mock(GisMonitorDeviceMapper.class)).auth(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisControlCommand> captor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).updateById(captor.capture());
        assertThat(captor.getValue().getAuthStatus()).isEqualTo(GisControlAuthStatusEnum.PASSED.getCode());
        ArgumentCaptor<GisControlCommandOutbox> outboxCaptor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).update(outboxCaptor.capture(), any());
        assertThat(outboxCaptor.getValue().getAuthStatus()).isEqualTo(GisControlAuthStatusEnum.PASSED.getCode());
    }

    @Test
    void authRejectsAlreadyFailedCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setAuthStatus(GisControlAuthStatusEnum.FAILED.getCode());
        when(commands.selectById(100L)).thenReturn(command);

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setCommandId(100L);
        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, null, mock(GisMonitorDeviceMapper.class)).auth(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("仅待认证指令允许认证");
    }

    @Test
    void queryProgressReturnsLatestOutboxReplyAndTerminalState() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisControlCommandVo command = new GisControlCommandVo();
        command.setCommandId(100L);
        command.setExecuteStatus(GisControlExecuteStatusEnum.SUCCESS.getCode());
        GisControlCommandOutboxVo outbox = new GisControlCommandOutboxVo();
        outbox.setOutboxId(300L);
        outbox.setCommandId(100L);
        outbox.setMessageId("m-100");
        outbox.setExecuteStatus("SUCCESS");
        GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
        reply.setMessageId("m-100");
        when(commands.selectVoById(100L)).thenReturn(command);
        when(outboxes.selectLatestByCommandId(100L)).thenReturn(outbox);
        when(replies.selectByMessageId("m-100")).thenReturn(reply);

        GisControlCommandProgressVo progress = new GisControlCommandServiceImpl(
            commands, outboxes, replies, mock(GisMonitorDeviceMapper.class), null, null, null).queryProgress(100L);

        assertThat(progress.getCommand()).isSameAs(command);
        assertThat(progress.getOutbox()).isSameAs(outbox);
        assertThat(progress.getReply()).isSameAs(reply);
        assertThat(progress.getTerminal()).isTrue();
    }

    @Test
    void queryProgressRejectsMissingCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        when(commands.selectVoById(404L)).thenReturn(null);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, mock(GisControlCommandOutboxMapper.class), mock(GisControlCommandReplyMapper.class),
            mock(GisMonitorDeviceMapper.class), null, null, null).queryProgress(404L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("远程控制指令不存在");
    }
}

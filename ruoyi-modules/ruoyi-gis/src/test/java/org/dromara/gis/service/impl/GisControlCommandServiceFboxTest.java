package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisControlCommandExecuteBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisControlCommandOutboxVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteLogVo;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.command.GisMqttCommandPublisher;
import org.dromara.gis.mqtt.command.GisMqttCommandReplyWaiter;
import org.dromara.gis.service.GisDeviceControlActionResolver;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * FBOX MQTT控制指令服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisControlCommandServiceFboxTest {

    static {
        GisTestMyBatisPlusUtils.initTableInfo(GisControlCommandOutbox.class);
    }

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
        GisControlCommand existing = new GisControlCommand();
        existing.setCommandId(100L);
        existing.setCommandCode("CTRL-PUMP-START");
        existing.setDeviceId(20L);
        existing.setTargetType("MONITOR_DEVICE");
        existing.setTargetId(20L);
        existing.setActionCode("PUMP_START");
        existing.setCommandPayload("ignored");
        existing.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        when(commands.selectById(100L)).thenReturn(existing);
        when(commands.updateById(any(GisControlCommand.class))).thenReturn(1);
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(17);
        action.setActionConfigId(501L);
        action.setReplyRule("{\"success\":{\"operator\":\"TRUE\"}}");
        action.setStateConfirmationRequired("1");
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        GisDeviceControlRequest request = new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
            "fixed-id", "device/SN1787118957/server", "{}",
            "{\"remote_open\":1,\"flexem_message_id\":\"fixed-id\",\"flexem_timestamp\":1}", 17);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request);

        new GisControlCommandServiceImpl(commands, outboxes, devices, resolver, registry, null).send(100L);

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
        assertThat(outbox.getActionConfigId()).isEqualTo(501L);
        assertThat(outbox.getActionCode()).isEqualTo("PUMP_START");
        assertThat(outbox.getReplyRule()).contains("\"operator\":\"TRUE\"");
        assertThat(outbox.getStateConfirmationRequired()).isEqualTo("1");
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
        existing.setActionCode("PUMP_START");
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

        new GisControlCommandServiceImpl(commands, outboxes, devices, resolver, registry, null).send(100L);

        verify(commands, never()).insert(any(GisControlCommand.class));
        verify(commands).updateById(any(GisControlCommand.class));
        ArgumentCaptor<GisControlCommandOutbox> captor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(captor.capture());
        assertThat(captor.getValue().getCommandId()).isEqualTo(100L);
        assertThat(captor.getValue().getAuthStatus()).isEqualTo(GisControlAuthStatusEnum.PASSED.getCode());
    }

    @Test
    void sendRejectsUnauthenticatedCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectVoById(20L)).thenReturn(device);
        GisControlCommand existing = new GisControlCommand();
        existing.setCommandId(100L);
        existing.setDeviceId(20L);
        existing.setActionCode("PUMP_START");
        existing.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        when(commands.selectById(100L)).thenReturn(existing);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, outboxes, devices).send(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("指令未认证通过，禁止发送");
    }

    @Test
    void executeBySnPublishesAndWaitsForReply() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<GisMqttCommandPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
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
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setDeviceId(20L);
        command.setActionCode("PUMP_START");
        command.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        when(commands.selectList(any())).thenReturn(List.of(command));
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(10);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any()))
            .thenReturn(new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
                "fixed-id", "device/SN1787118957/server", "{}",
                "{\"remote_open\":1}", 10));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
        reply.setMessageId("m-exec-1");
        reply.setExecuteStatus(GisControlExecuteStatusEnum.SUCCESS.getCode());
        reply.setReason("ok");
        reply.setReplyTime(LocalDateTime.now());
        when(waiter.awaitReply(anyString(), eq(10L))).thenReturn(reply);

        GisControlCommandExecuteBo bo = new GisControlCommandExecuteBo();
        bo.setDeviceSN("SN1787118957");
        bo.setActionCode("PUMP_START");

        GisControlCommandExecuteResultVo result = new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo);

        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getMessageId()).isEqualTo("m-exec-1");
        assertThat(result.getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
        verify(outboxes).insert(any(GisControlCommandOutbox.class));
        verify(publisher).publish(any(GisControlCommandOutbox.class));
    }

    @Test
    void executeTimesOutAfterWaitingAndMarksCommandTimeout() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class,
            withSettings().defaultAnswer(CALLS_REAL_METHODS));
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<GisMqttCommandPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setProtocolType("MQTT");
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setDeviceId(20L);
        command.setActionCode("PUMP_START");
        command.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        when(commands.selectList(any())).thenReturn(List.of(command));
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(10);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any()))
            .thenReturn(new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
                "fixed-id", "device/SN1787118957/server", "{}",
                "{\"remote_open\":1}", 10));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        when(outboxes.insert(any(GisControlCommandOutbox.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommandOutbox>getArgument(0).setOutboxId(902L);
            return 1;
        });
        when(waiter.awaitReply(anyString(), eq(10L))).thenReturn(null);
        when(outboxes.update(any(GisControlCommandOutbox.class), any())).thenReturn(1);

        GisControlCommandExecuteBo bo = new GisControlCommandExecuteBo();
        bo.setDeviceSN("SN1787118957");
        bo.setActionCode("PUMP_START");

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("执行指令超时");
        verify(outboxes).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.TIMEOUT.getCode().equals(o.getExecuteStatus())), any());
        verify(commands).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.TIMEOUT.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void executeRejectsUnauthenticatedCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setDeviceId(20L);
        command.setActionCode("PUMP_START");
        command.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        when(commands.selectList(any())).thenReturn(List.of(command));

        GisControlCommandExecuteBo bo = new GisControlCommandExecuteBo();
        bo.setDeviceSN("SN1787118957");
        bo.setActionCode("PUMP_START");

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, null, null, null, null, null).execute(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("指令未认证通过，禁止执行");
    }

    @Test
    void executeRejectsNonUniqueCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        GisControlCommand first = new GisControlCommand();
        first.setCommandId(100L);
        first.setDeviceId(20L);
        first.setActionCode("PUMP_START");
        first.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        GisControlCommand second = new GisControlCommand();
        second.setCommandId(101L);
        second.setDeviceId(20L);
        second.setActionCode("PUMP_START");
        second.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        when(commands.selectList(any())).thenReturn(List.of(first, second));

        GisControlCommandExecuteBo bo = new GisControlCommandExecuteBo();
        bo.setDeviceSN("SN1787118957");
        bo.setActionCode("PUMP_START");

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, null, null, null, null, null).execute(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备SN与动作编码对应的执行指令不唯一");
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
    void queryExecuteLogsReturnsPagedOutboxReplies() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisControlCommandVo command = new GisControlCommandVo();
        command.setCommandId(100L);
        GisControlCommandOutboxVo outboxOne = new GisControlCommandOutboxVo();
        outboxOne.setOutboxId(300L);
        outboxOne.setCommandId(100L);
        outboxOne.setMessageId("m-100");
        outboxOne.setExecuteStatus("SUCCESS");
        GisControlCommandOutboxVo outboxTwo = new GisControlCommandOutboxVo();
        outboxTwo.setOutboxId(301L);
        outboxTwo.setCommandId(100L);
        outboxTwo.setMessageId("m-101");
        outboxTwo.setExecuteStatus("FAILED");
        GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
        reply.setMessageId("m-100");
        when(commands.selectVoById(100L)).thenReturn(command);
        Page<GisControlCommandOutboxVo> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(outboxOne, outboxTwo));
        when(outboxes.selectVoPage(any(), any())).thenReturn(page);
        when(replies.selectByMessageId("m-100")).thenReturn(reply);

        PageResult<GisControlCommandExecuteLogVo> logs = new GisControlCommandServiceImpl(
            commands, outboxes, replies, mock(GisMonitorDeviceMapper.class), null, null, null)
            .queryExecuteLogs(100L, new org.dromara.common.mybatis.core.page.PageQuery());

        assertThat(logs.getTotal()).isEqualTo(2);
        List<GisControlCommandExecuteLogVo> rows = new java.util.ArrayList<>(logs.getRows());
        assertThat(rows).hasSize(2);
        GisControlCommandExecuteLogVo first = rows.get(0);
        assertThat(first.getOutbox().getOutboxId()).isEqualTo(300L);
        assertThat(first.getReply().getMessageId()).isEqualTo("m-100");
        GisControlCommandExecuteLogVo second = rows.get(1);
        assertThat(second.getReply()).isNull();
    }

    @Test
    void queryExecuteLogsRejectsMissingCommand() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        when(commands.selectVoById(404L)).thenReturn(null);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, mock(GisControlCommandOutboxMapper.class), mock(GisControlCommandReplyMapper.class),
            mock(GisMonitorDeviceMapper.class), null, null, null)
            .queryExecuteLogs(404L, new org.dromara.common.mybatis.core.page.PageQuery()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("远程控制指令不存在");
    }

    @Test
    void cancelOutboxCancelsPendingExecutionAndCommandWithoutOtherActiveLogs() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setOutboxId(400L);
        outbox.setCommandId(100L);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        when(outboxes.selectById(400L)).thenReturn(outbox);
        when(outboxes.selectActiveByCommandId(100L)).thenReturn(null);
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(100L);
        command.setExecuteStatus(GisControlExecuteStatusEnum.EXECUTING.getCode());
        when(commands.selectById(100L)).thenReturn(command);

        Boolean result = new GisControlCommandServiceImpl(commands, outboxes, mock(GisMonitorDeviceMapper.class))
            .cancelOutbox(400L);

        assertThat(result).isTrue();
        ArgumentCaptor<GisControlCommandOutbox> outboxCaptor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).updateById(outboxCaptor.capture());
        assertThat(outboxCaptor.getValue().getExecuteStatus()).isEqualTo(GisControlOutboxStatusEnum.CANCELED.getCode());
        ArgumentCaptor<GisControlCommand> commandCaptor = ArgumentCaptor.forClass(GisControlCommand.class);
        verify(commands).updateById(commandCaptor.capture());
        assertThat(commandCaptor.getValue().getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.CANCELED.getCode());
    }

    @Test
    void cancelOutboxRejectsTerminalExecution() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setOutboxId(401L);
        outbox.setCommandId(100L);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.SUCCESS.getCode());
        when(outboxes.selectById(401L)).thenReturn(outbox);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(commands, outboxes, mock(GisMonitorDeviceMapper.class))
            .cancelOutbox(401L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("仅待发布或已发布未完成的执行允许撤销");
    }

    @Test
    void queryByIdReturnsDeviceCodeAndActionName() {
        org.dromara.gis.GisTestMyBatisPlusUtils.initTableInfo(GisDeviceControlAction.class);
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionMapper actionMapper = mock(GisDeviceControlActionMapper.class);
        GisControlCommandVo command = new GisControlCommandVo();
        command.setCommandId(100L);
        command.setDeviceId(20L);
        command.setActionCode("PUMP_START");
        when(commands.selectVoById(100L)).thenReturn(command);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceName("一号泵站");
        device.setDeviceCode("SN1787118957");
        when(devices.selectVoByIds(java.util.List.of(20L))).thenReturn(java.util.List.of(device));
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setActionName("启动水泵");
        when(actionMapper.selectVoList(any())).thenReturn(java.util.List.of(action));

        GisControlCommandVo result = new GisControlCommandServiceImpl(
            commands, mock(GisControlCommandOutboxMapper.class), mock(GisControlCommandReplyMapper.class),
            devices, null, null, null, actionMapper, null, null).queryById(100L);

        assertThat(result.getDeviceName()).isEqualTo("一号泵站");
        assertThat(result.getDeviceCode()).isEqualTo("SN1787118957");
        assertThat(result.getActionName()).isEqualTo("启动水泵");
    }
}

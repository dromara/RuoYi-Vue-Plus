package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisControlCommandExecuteBo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.command.GisMqttCommandPublisher;
import org.dromara.gis.mqtt.command.GisMqttCommandReplyWaiter;
import org.dromara.gis.service.GisDeviceControlActionResolver;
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
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * GIS控制指令同步执行与配置快照测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisControlCommandServiceExecuteTest {

    static {
        GisTestMyBatisPlusUtils.initTableInfo(GisControlCommandOutbox.class);
    }

    private static final String FBOX_RULE = """
        {"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]}}
        """;

    @Test
    void sendSavesActionSnapshotFieldsToOutbox() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectVoById(20L)).thenReturn(device);
        GisControlCommand existing = new GisControlCommand();
        existing.setCommandId(100L);
        existing.setCommandCode("CTRL-PUMP-SNAP");
        existing.setDeviceId(20L);
        existing.setTargetType("MONITOR_DEVICE");
        existing.setTargetId(20L);
        existing.setActionCode("PUMP_START");
        existing.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        when(commands.selectById(100L)).thenReturn(existing);
        when(commands.updateById(any(GisControlCommand.class))).thenReturn(1);
        GisDeviceControlActionVo action = action("PUMP_START", "1");
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(
            new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
                "snap-id", "device/SN1787118957/server", "{}", "{\"remote_open\":1}", 17));

        new GisControlCommandServiceImpl(commands, outboxes, devices, resolver, registry, null).send(100L);

        ArgumentCaptor<GisControlCommandOutbox> captor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(captor.capture());
        GisControlCommandOutbox outbox = captor.getValue();
        assertThat(outbox.getActionConfigId()).isEqualTo(501L);
        assertThat(outbox.getActionCode()).isEqualTo("PUMP_START");
        assertThat(outbox.getReplyRule()).contains("\"operator\":\"IN\"");
        assertThat(outbox.getStateConfirmationRequired()).isEqualTo("1");
        assertThat(outbox.getStateConfirmationAdapterCode()).isEqualTo("FBOX_STATE_CONFIRM");
    }

    @Test
    void executeRejectsWhenDeviceHasWaitingStateConfirmation() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action("PUMP_START", "1"));
        GisControlCommandOutbox waiting = new GisControlCommandOutbox();
        waiting.setExecuteStatus(GisControlOutboxStatusEnum.WAITING_STATE.getCode());
        when(outboxes.selectActiveStateConfirmationByDeviceId(20L)).thenReturn(waiting);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("请勿并发执行");
    }

    @Test
    void executeWithoutStateConfirmationReturnsAfterReply() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action("PUMP_START", "1"));
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request(device));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        GisControlCommandReplyVo reply = reply("m-exec-1", GisControlExecuteStatusEnum.SUCCESS.getCode(), "ok");
        when(waiter.awaitReply(anyString(), eq(10L))).thenReturn(reply);

        GisControlCommandExecuteResultVo result = new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo());

        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getMessageId()).isEqualTo("m-exec-1");
        assertThat(result.getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
        verify(waiter, org.mockito.Mockito.never()).awaitFinal(anyString(), eq(10L));
    }

    @Test
    void executeWithStateConfirmationWaitsForFinalConfirmation() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action("PUMP_START", "0"));
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request(device));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        GisControlCommandReplyVo reply = reply("m-exec-2", GisControlExecuteStatusEnum.REPLIED.getCode(), "已受理");
        when(waiter.awaitReply(anyString(), eq(10L))).thenReturn(reply);
        GisControlCommandExecuteResultVo finalResult = new GisControlCommandExecuteResultVo();
        finalResult.setSuccess(true);
        finalResult.setMessageId("m-exec-2");
        finalResult.setExecuteStatus(GisControlExecuteStatusEnum.SUCCESS.getCode());
        finalResult.setReason("设备状态确认成功");
        when(waiter.awaitFinal(anyString(), eq(10L))).thenReturn(finalResult);

        GisControlCommandExecuteResultVo result = new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo());

        assertThat(result.getSuccess()).isTrue();
        assertThat(result.getMessageId()).isEqualTo("m-exec-2");
        assertThat(result.getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
        assertThat(result.getReason()).isEqualTo("设备状态确认成功");
        verify(waiter).awaitFinal(anyString(), eq(10L));
    }

    @Test
    void executeTimesOutOnReplyAndMarksTimeout() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class,
            withSettings().defaultAnswer(CALLS_REAL_METHODS));
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action("PUMP_START", "1"));
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request(device));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        when(outboxes.insert(any(GisControlCommandOutbox.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommandOutbox>getArgument(0).setOutboxId(900L);
            return 1;
        });
        when(waiter.awaitReply(anyString(), eq(10L))).thenReturn(null);
        when(outboxes.update(any(GisControlCommandOutbox.class), any())).thenReturn(1);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("执行指令超时");
        verify(outboxes).update(argThat((GisControlCommandOutbox o) ->
            GisControlOutboxStatusEnum.TIMEOUT.getCode().equals(o.getExecuteStatus())), any());
        verify(commands).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.TIMEOUT.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void executeTimesOutOnFinalConfirmation() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class,
            withSettings().defaultAnswer(CALLS_REAL_METHODS));
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action("PUMP_START", "0"));
        org.mockito.Mockito.doReturn(null).when(outboxes).selectActiveStateConfirmationByDeviceId(20L);
        when(registry.prepare(eq("FBOX_JSON"), any(), any(), any(), any())).thenReturn(request(device));
        when(publisher.publish(any(GisControlCommandOutbox.class))).thenReturn(true);
        when(outboxes.insert(any(GisControlCommandOutbox.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommandOutbox>getArgument(0).setOutboxId(901L);
            return 1;
        });
        when(waiter.awaitReply(anyString(), eq(10L)))
            .thenReturn(reply("m-exec-3", GisControlExecuteStatusEnum.REPLIED.getCode(), "已受理"));
        when(waiter.awaitFinal(anyString(), eq(10L))).thenReturn(null);
        when(outboxes.update(any(GisControlCommandOutbox.class), any())).thenReturn(1);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("执行指令状态确认超时");
        verify(commands).updateById(argThat((GisControlCommand c) ->
            GisControlExecuteStatusEnum.TIMEOUT.getCode().equals(c.getExecuteStatus())));
    }

    @Test
    void executeRejectsMissingStateConfirmationAdapterCode() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
        GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
        GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
        GisMqttCommandPublisher publisher = mock(GisMqttCommandPublisher.class);
        ObjectProvider<GisMqttCommandPublisher> provider = publisherProvider(publisher);
        GisMqttCommandReplyWaiter waiter = mock(GisMqttCommandReplyWaiter.class);
        GisMonitorDeviceVo device = device();
        when(devices.selectByDeviceCode("SN1787118957")).thenReturn(device);
        when(commands.selectList(any())).thenReturn(List.of(command(100L)));
        GisDeviceControlActionVo action = action("PUMP_START", "0");
        action.setStateConfirmationAdapterCode(null);
        when(resolver.resolve(device, "PUMP_START")).thenReturn(action);

        assertThatThrownBy(() -> new GisControlCommandServiceImpl(
            commands, outboxes, replies, devices, resolver, registry, null, provider, waiter).execute(bo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认适配器编码不能为空");
    }

    private GisControlCommandExecuteBo bo() {
        GisControlCommandExecuteBo bo = new GisControlCommandExecuteBo();
        bo.setDeviceSN("SN1787118957");
        bo.setActionCode("PUMP_START");
        return bo;
    }

    private GisMonitorDeviceVo device() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setDeviceType("PUMP_STATION");
        device.setDeviceBrand("FLEXEM");
        device.setProtocolType("MQTT");
        device.setAccessConfigId(30L);
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        return device;
    }

    private GisControlCommand command(Long commandId) {
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(commandId);
        command.setDeviceId(20L);
        command.setActionCode("PUMP_START");
        command.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        return command;
    }

    private GisDeviceControlActionVo action(String actionCode, String stateConfirmationRequired) {
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionConfigId(501L);
        action.setActionCode(actionCode);
        action.setAdapterCode("FBOX_JSON");
        action.setTimeoutSeconds(17);
        action.setReplyRule(FBOX_RULE);
        action.setStateConfirmationRequired(stateConfirmationRequired);
        action.setStateConfirmationAdapterCode("FBOX_STATE_CONFIRM");
        return action;
    }

    private GisDeviceControlRequest request(GisMonitorDeviceVo device) {
        return new GisDeviceControlRequest(device, "PUMP_START", "FBOX_JSON", "{}",
            "exec-id", "device/SN1787118957/server", "{}", "{\"remote_open\":1}", 17);
    }

    private GisControlCommandReplyVo reply(String messageId, String status, String reason) {
        GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
        reply.setMessageId(messageId);
        reply.setExecuteStatus(status);
        reply.setReason(reason);
        reply.setReplyTime(LocalDateTime.now());
        return reply;
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<GisMqttCommandPublisher> publisherProvider(GisMqttCommandPublisher publisher) {
        ObjectProvider<GisMqttCommandPublisher> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(publisher);
        return provider;
    }
}

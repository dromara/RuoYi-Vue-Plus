package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.command.GisFboxMqttCommandFactory;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
        GisFboxMqttCommandFactory factory = mock(GisFboxMqttCommandFactory.class);
        GisMqttProperties properties = new GisMqttProperties();
        properties.setCommandTimeoutSeconds(17);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setDeviceCode("SN1787118957");
        device.setDeviceType("PUMP_STATION");
        device.setDeviceBrand("FLEXEM");
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        when(devices.selectVoById(20L)).thenReturn(device);
        when(commands.insert(any(GisControlCommand.class))).thenAnswer(invocation -> {
            invocation.<GisControlCommand>getArgument(0).setCommandId(100L);
            return 1;
        });
        when(factory.create(any(), any(), any()))
            .thenReturn(new GisMqttCommandMessage("fixed-id", "device/SN1787118957/server",
                "{\"remote_open\":1,\"flexem_message_id\":\"fixed-id\",\"flexem_timestamp\":1}"));

        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setTargetType("MONITOR_DEVICE");
        bo.setTargetId(20L);
        bo.setCommandType("START");
        bo.setCommandPayload("ignored");

        new GisControlCommandServiceImpl(commands, outboxes, devices, factory, properties).send(bo);

        ArgumentCaptor<GisControlCommandOutbox> captor = ArgumentCaptor.forClass(GisControlCommandOutbox.class);
        verify(outboxes).insert(captor.capture());
        GisControlCommandOutbox outbox = captor.getValue();
        assertThat(outbox.getMessageId()).isEqualTo("fixed-id");
        assertThat(outbox.getTopic()).isEqualTo("device/SN1787118957/server");
        assertThat(outbox.getPayload()).contains("remote_open", "fixed-id");
        assertThat(outbox.getTimeoutTime()).isNotNull();
    }

    @Test
    void insertInitializesRequiredLifecycleFields() {
        GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
        GisMonitorDeviceMapper devices = mock(GisMonitorDeviceMapper.class);
        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setCommandType("START");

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
}

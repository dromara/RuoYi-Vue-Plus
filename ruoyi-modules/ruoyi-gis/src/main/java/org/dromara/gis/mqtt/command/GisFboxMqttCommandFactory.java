package org.dromara.gis.mqtt.command;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisControlCommandTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * FBOX MQTT控制指令构建工厂。
 *
 * @author Liu Hao
 */
@Component
public class GisFboxMqttCommandFactory {
    private static final Map<String, String> PUMP_COMMANDS = Map.of(
        GisControlCommandTypeEnum.START.getCode(), "remote_open",
        GisControlCommandTypeEnum.STOP.getCode(), "remote_stop");
    private static final Map<String, String> GATE_COMMANDS = Map.of(
        GisControlCommandTypeEnum.OPEN.getCode(), "remote_ascent",
        GisControlCommandTypeEnum.STOP.getCode(), "remote_stop",
        GisControlCommandTypeEnum.CLOSE.getCode(), "remote_descent");
    private final GisMqttAdapterRegistry adapterRegistry;

    /**
     * 创建FBOX控制指令工厂。
     *
     * @param adapterRegistry MQTT适配器注册表
     */
    public GisFboxMqttCommandFactory(GisMqttAdapterRegistry adapterRegistry) {
        this.adapterRegistry = adapterRegistry;
    }

    /**
     * 按设备类型生成FBOX控制报文。
     *
     * @param device 目标设备
     * @param commandType 系统控制类型
     * @param messageId 控制消息ID
     * @return FBOX控制报文
     */
    public GisMqttCommandMessage create(GisMonitorDeviceVo device, String commandType, String messageId) {
        if (device == null || device.getDeviceCode() == null) {
            throw new ServiceException("FBOX控制设备编号不能为空");
        }
        Map<String, String> commands;
        if (GisDeviceTypeEnum.GATE.getCode().equalsIgnoreCase(device.getDeviceType())) {
            commands = GATE_COMMANDS;
        } else if (GisDeviceTypeEnum.PUMP_STATION.getCode().equalsIgnoreCase(device.getDeviceType())) {
            commands = PUMP_COMMANDS;
        } else {
            throw new ServiceException("FBOX设备类型不支持控制: " + device.getDeviceType());
        }
        String field = commands.get(commandType);
        if (field == null) {
            throw new ServiceException("FBOX设备不支持控制类型: " + commandType);
        }
        GisMqttDeviceContext context = new GisMqttDeviceContext(device.getDeviceCode(), "COMMAND",
            "FBOX_JSON", "device/" + device.getDeviceCode() + "/server");
        return adapterRegistry.getRequired("FBOX_JSON").buildCommand(context, messageId, Map.of(field, 1));
    }
}

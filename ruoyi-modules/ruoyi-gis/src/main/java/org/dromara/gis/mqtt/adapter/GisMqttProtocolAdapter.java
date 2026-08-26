package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;

import java.util.List;
import java.util.Map;

/**
 * 厂商MQTT协议适配器。
 *
 * @author Liu Hao
 */
public interface GisMqttProtocolAdapter {
    /**
     * 返回适配器唯一编码。
     *
     * @return 适配器编码
     */
    String code();

    /**
     * 返回适配器显示名称，供配置页面选择器展示与筛选。
     *
     * @return 适配器名称
     */
    default String name() {
        return code();
    }

    /**
     * 返回适配器备注说明，供配置页面选择器展示。
     *
     * @return 适配器备注
     */
    default String remark() {
        return "";
    }

    /**
     * 将厂商监测报文转换为统一模型。
     *
     * @param context Topic解析出的设备上下文
     * @param payload 原始报文
     * @param metricConfigs 设备指标配置
     * @return 统一监测消息
     */
    GisMqttTelemetryMessage parseTelemetry(GisMqttDeviceContext context, String payload,
                                           List<GisDeviceMetricConfigVo> metricConfigs);

    /**
     * 构建厂商控制报文。
     *
     * @param context 目标设备上下文
     * @param messageId 控制指令ID
     * @param command 控制参数
     * @return 待发布的控制报文
     */
    GisMqttCommandMessage buildCommand(GisMqttDeviceContext context, String messageId, Map<String, Object> command);

    /**
     * 解析设备控制回执。
     *
     * @param payload 原始回执报文
     * @return 统一控制回执
     */
    GisMqttReplyMessage parseReply(String payload);
}

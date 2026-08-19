package org.dromara.gis.mqtt.service;

import org.dromara.gis.domain.GisMqttMessageLog;

/**
 * MQTT入站原始消息日志契约。
 *
 * @author Liu Hao
 */
public interface IGisMqttMessageLogService {

    /**
     * 保存一条入站消息日志。
     *
     * @param messageLog 入站消息日志
     * @return 已保存的消息日志
     */
    GisMqttMessageLog save(GisMqttMessageLog messageLog);

    /**
     * 更新消息处理状态和错误原因。
     *
     * @param messageLog 待更新的消息日志
     */
    void updateStatus(GisMqttMessageLog messageLog);
}

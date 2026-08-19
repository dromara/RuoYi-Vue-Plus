package org.dromara.gis.mqtt.service;

import org.dromara.gis.domain.GisMqttMessageLog;

/**
 * MQTT入站原始消息日志契约。
 */
public interface IGisMqttMessageLogService {

    /**
     * 保存一条入站消息日志。
     */
    GisMqttMessageLog save(GisMqttMessageLog messageLog);

    /**
     * 更新消息处理状态和错误原因。
     */
    void updateStatus(GisMqttMessageLog messageLog);
}

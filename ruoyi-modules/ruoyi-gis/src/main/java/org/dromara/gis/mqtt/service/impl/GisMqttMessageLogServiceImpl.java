package org.dromara.gis.mqtt.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.mapper.GisMqttMessageLogMapper;
import org.dromara.gis.mqtt.service.IGisMqttMessageLogService;
import org.springframework.stereotype.Service;

/**
 * MQTT入站原始消息日志服务。
 */
@Service
@RequiredArgsConstructor
public class GisMqttMessageLogServiceImpl implements IGisMqttMessageLogService {
    private final GisMqttMessageLogMapper messageLogMapper;

    @Override
    public GisMqttMessageLog save(GisMqttMessageLog messageLog) {
        messageLogMapper.insert(messageLog);
        return messageLog;
    }

    @Override
    public void updateStatus(GisMqttMessageLog messageLog) {
        messageLogMapper.updateById(messageLog);
    }
}

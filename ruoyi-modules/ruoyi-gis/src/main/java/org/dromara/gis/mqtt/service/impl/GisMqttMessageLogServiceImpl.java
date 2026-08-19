package org.dromara.gis.mqtt.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.mapper.GisMqttMessageLogMapper;
import org.dromara.gis.mqtt.service.IGisMqttMessageLogService;
import org.springframework.stereotype.Service;

/**
 * MQTT入站原始消息日志服务。
 *
 * @author Liu Hao
 */
@Service
@RequiredArgsConstructor
public class GisMqttMessageLogServiceImpl implements IGisMqttMessageLogService {
    private final GisMqttMessageLogMapper messageLogMapper;

    /**
     * 保存一条入站消息日志。
     *
     * @param messageLog 入站消息日志
     * @return 已保存的消息日志
     */
    @Override
    public GisMqttMessageLog save(GisMqttMessageLog messageLog) {
        messageLogMapper.insert(messageLog);
        return messageLog;
    }

    /**
     * 更新消息处理状态和错误原因。
     *
     * @param messageLog 待更新的消息日志
     */
    @Override
    public void updateStatus(GisMqttMessageLog messageLog) {
        messageLogMapper.updateById(messageLog);
    }
}

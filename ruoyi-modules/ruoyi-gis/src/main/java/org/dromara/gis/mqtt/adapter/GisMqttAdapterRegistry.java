package org.dromara.gis.mqtt.adapter;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * MQTT协议适配器注册表。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttAdapterRegistry {
    /** 按适配器编码索引的协议适配器。 */
    private final Map<String, GisMqttProtocolAdapter> adapters;

    /**
     * 创建适配器注册表。
     *
     * @param adapters Spring容器发现的协议适配器
     */
    public GisMqttAdapterRegistry(List<GisMqttProtocolAdapter> adapters) {
        Map<String, GisMqttProtocolAdapter> index = new LinkedHashMap<>();
        for (GisMqttProtocolAdapter adapter : adapters) {
            if (adapter == null || adapter.code() == null || adapter.code().isBlank()) {
                throw new IllegalArgumentException("MQTT协议适配器编码不能为空");
            }
            if (index.putIfAbsent(adapter.code(), adapter) != null) {
                throw new IllegalArgumentException("MQTT协议适配器编码重复: " + adapter.code());
            }
        }
        this.adapters = Map.copyOf(index);
    }

    /**
     * 按编码获取适配器，不存在时拒绝处理消息。
     *
     * @param code 适配器编码
     * @return 协议适配器
     */
    public GisMqttProtocolAdapter getRequired(String code) {
        GisMqttProtocolAdapter adapter = adapters.get(code);
        if (adapter == null) {
            throw new IllegalArgumentException("未注册MQTT协议适配器: " + code);
        }
        return adapter;
    }
}
    /**
     * 按编码获取适配器，不存在时拒绝处理消息。
     *
     * @param code 适配器编码
     * @return 协议适配器
     */

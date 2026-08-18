package org.dromara.gis.mqtt.adapter;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** MQTT协议适配器注册表。 */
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
        this.adapters = adapters.stream().collect(Collectors.toUnmodifiableMap(GisMqttProtocolAdapter::code, Function.identity()));
    }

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

package org.dromara.gis.mqtt.adapter;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisMqttAdapterVo;
import org.springframework.stereotype.Component;

import java.util.Collections;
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
    /**
     * 按适配器编码索引的协议适配器。
     */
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
        this.adapters = Collections.unmodifiableMap(index);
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

    /**
     * 按名称或编码过滤列出已注册的MQTT协议适配器，供配置页面选择器使用。
     *
     * @param name 适配器名称关键字，为空时不过滤
     * @param code 适配器编码关键字，为空时不过滤
     * @return MQTT协议适配器元数据列表
     */
    public List<GisMqttAdapterVo> list(String name, String code) {
        String nameKeyword = normalizeKeyword(name);
        String codeKeyword = normalizeKeyword(code);
        return adapters.values().stream()
            .filter(adapter -> matches(adapter.name(), nameKeyword))
            .filter(adapter -> matches(adapter.code(), codeKeyword))
            .map(adapter -> toVo(adapter))
            .toList();
    }

    /**
     * 列出全部已注册的MQTT协议适配器。
     *
     * @return MQTT协议适配器元数据列表
     */
    public List<GisMqttAdapterVo> list() {
        return list(null, null);
    }

    /**
     * 规范化筛选关键字。
     *
     * @param value 原始关键字
     * @return 去除首尾空白并转为小写的关键字，为空时返回null
     */
    private String normalizeKeyword(String value) {
        return StringUtils.isBlank(value) ? null : value.trim().toLowerCase();
    }

    /**
     * 判断字段是否命中关键字。
     *
     * @param value 字段值
     * @param keyword 规范化后的关键字
     * @return 命中返回true
     */
    private boolean matches(String value, String keyword) {
        return keyword == null || (value != null && value.toLowerCase().contains(keyword));
    }

    /**
     * 将适配器转换为视图对象。
     *
     * @param adapter MQTT协议适配器
     * @return 适配器视图对象
     */
    private GisMqttAdapterVo toVo(GisMqttProtocolAdapter adapter) {
        GisMqttAdapterVo vo = new GisMqttAdapterVo();
        vo.setCode(adapter.code());
        vo.setName(adapter.name());
        vo.setRemark(adapter.remark());
        return vo;
    }
}

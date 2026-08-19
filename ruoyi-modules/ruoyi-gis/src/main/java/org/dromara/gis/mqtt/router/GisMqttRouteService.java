package org.dromara.gis.mqtt.router;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisMqttMetricMappingVo;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.mapper.GisMqttMetricMappingMapper;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MQTT数据库规则路由服务。
 *
 * @author Liu Hao
 */
@Service
@RequiredArgsConstructor
public class GisMqttRouteService {
    private final GisMqttTopicRuleMapper topicRuleMapper;
    private final GisMqttMetricMappingMapper metricMappingMapper;

    /**
     * 按启用规则解析业务Topic。
     *
     * @param topic 业务Topic，不含共享订阅前缀
     * @return 路由结果，未匹配时返回null
     */
    public ResolvedRoute resolve(String topic) {
        for (GisMqttTopicRuleVo rule : topicRuleMapper.selectEnabledRules()) {
            GisMqttTopicMatcher matcher = new GisMqttTopicMatcher(java.util.List.of(
                new GisMqttTopicMatcher.Rule(rule.getTopicTemplate(), rule.getMessageType(), rule.getAdapterCode())));
            GisMqttDeviceContext context = matcher.match(topic);
            if (context != null) {
                Map<String, String> paths = new LinkedHashMap<>();
                for (GisMqttMetricMappingVo mapping : metricMappingMapper.selectEnabledByRuleId(rule.getRuleId())) {
                    paths.put(mapping.getMetricCode(), mapping.getJsonPointer());
                }
                return new ResolvedRoute(context, paths);
            }
        }
        return null;
    }

    /** MQTT规则路由结果。 */
    public record ResolvedRoute(GisMqttDeviceContext context, Map<String, String> metricPaths) {
    }
}

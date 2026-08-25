package org.dromara.gis.mqtt.router;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.service.cache.GisMqttTopicRuleCacheService;
import org.springframework.stereotype.Service;


/**
 * MQTT数据库规则路由服务。
 *
 * @author Liu Hao
 */
@Service
@RequiredArgsConstructor
public class GisMqttRouteService {
    private final GisMqttTopicRuleCacheService topicRuleCacheService;

    /**
     * 按启用规则解析业务Topic。
     *
     * @param topic 业务Topic，不含共享订阅前缀
     * @return 路由结果，未匹配时返回null
     */
    public ResolvedRoute resolve(String topic) {
        for (GisMqttTopicRuleVo rule : topicRuleCacheService.selectEnabledRules().getItems()) {
            GisMqttTopicMatcher matcher = new GisMqttTopicMatcher(java.util.List.of(
                new GisMqttTopicMatcher.Rule(rule.getTopicTemplate(), rule.getMessageType(), rule.getAdapterCode())));
            GisMqttDeviceContext context = matcher.match(topic);
            if (context != null) {
                return new ResolvedRoute(context);
            }
        }
        return null;
    }

    /** MQTT规则路由结果。 */
    public record ResolvedRoute(GisMqttDeviceContext context) {
    }
}

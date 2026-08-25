package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * GIS MQTT Topic规则缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMqttTopicRuleCacheService {

    private final GisMqttTopicRuleMapper topicRuleMapper;

    /**
     * 查询全部启用规则。
     *
     * @return 启用规则列表
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_MQTT_TOPIC_RULE, key = "'enabled'")
    public GisCacheListValue<GisMqttTopicRuleVo> selectEnabledRules() {
        return GisCacheListValue.of(Optional.ofNullable(topicRuleMapper.selectEnabledRules()).orElse(List.of()));
    }

    /**
     * 清空MQTT Topic规则缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_MQTT_TOPIC_RULE);
    }
}

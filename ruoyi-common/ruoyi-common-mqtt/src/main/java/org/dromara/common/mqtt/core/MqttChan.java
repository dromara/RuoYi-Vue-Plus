package org.dromara.common.mqtt.core;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.mqtt.core.model.CommonTopicResponse;
import org.dromara.common.redis.utils.RedisUtils;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 用于缓存收到MQTT消息
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class MqttChan {

    private static final String RESP_KEY_PREFIX = GlobalConstants.GLOBAL_REDIS_KEY + "chan:resp:";

    public static MqttChan getInstance() {
        return new MqttChan();
    }

    /**
     * 阻塞获取指定消息ID的回执。
     *
     * @param tid 消息唯一ID
     * @param timeout 最大等待时长（毫秒）
     * @return 回执内容，超时返回null
     */
    public <T> CommonTopicResponse<T> get(String tid, long timeout) {
        try {
            String key = RESP_KEY_PREFIX + tid;
            CommonTopicResponse<T> result = RedisUtils.leftPop(key, timeout, TimeUnit.MILLISECONDS);
            if (Objects.isNull(result)) {
                return null;
            }
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 写入指定消息ID的回执，供等待方消费。
     *
     * @param response 回执内容
     */
    public void put(CommonTopicResponse response) {
        put(response, 10);
    }

    /**
     * 写入指定消息ID的回执，并指定队列过期秒数；等待方必须能在过期前完成消费。
     *
     * @param response 回执内容
     * @param ttlSeconds 队列过期秒数
     */
    public void put(CommonTopicResponse response, long ttlSeconds) {
        String key = RESP_KEY_PREFIX + response.getTid();
        RedisUtils.rightPush(key, response);
        RedisUtils.expire(key, Duration.ofSeconds(Math.max(1, ttlSeconds)));
    }
}

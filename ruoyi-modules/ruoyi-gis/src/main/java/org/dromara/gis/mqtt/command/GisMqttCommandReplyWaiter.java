package org.dromara.gis.mqtt.command;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * MQTT控制指令回执同步等待器，供同步执行接口等待设备回执。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttCommandReplyWaiter {

    /**
     * 消息唯一ID到回执完成信号的映射。
     */
    private final ConcurrentMap<String, CompletableFuture<GisControlCommandReplyVo>> futures = new ConcurrentHashMap<>();

    /**
     * 注册等待指定消息ID的设备回执。
     *
     * @param messageId 消息唯一ID
     * @return 回执完成信号
     */
    public CompletableFuture<GisControlCommandReplyVo> register(String messageId) {
        CompletableFuture<GisControlCommandReplyVo> future = new CompletableFuture<>();
        futures.put(messageId, future);
        return future;
    }

    /**
     * 完成指定消息ID的回执等待。
     *
     * @param messageId 消息唯一ID
     * @param reply 设备回执
     */
    public void complete(String messageId, GisControlCommandReplyVo reply) {
        CompletableFuture<GisControlCommandReplyVo> future = futures.get(messageId);
        if (future != null) {
            future.complete(reply);
        }
    }

    /**
     * 放弃等待指定消息ID的设备回执并清理等待状态。
     *
     * @param messageId 消息唯一ID
     */
    public void discard(String messageId) {
        CompletableFuture<GisControlCommandReplyVo> future = futures.remove(messageId);
        if (future != null) {
            future.cancel(true);
        }
    }

    /**
     * 在指定超时时间内等待设备回执。
     *
     * @param messageId 消息唯一ID
     * @param timeoutSeconds 超时秒数
     * @return 设备回执，超时返回null
     */
    public GisControlCommandReplyVo await(String messageId, long timeoutSeconds) {
        CompletableFuture<GisControlCommandReplyVo> future = futures.get(messageId);
        if (future == null) {
            return null;
        }
        try {
            GisControlCommandReplyVo reply = future.get(timeoutSeconds, TimeUnit.SECONDS);
            futures.remove(messageId, future);
            return reply;
        } catch (TimeoutException e) {
            futures.remove(messageId, future);
            future.cancel(true);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            futures.remove(messageId, future);
            future.cancel(true);
            throw new ServiceException("执行指令等待被中断");
        } catch (ExecutionException e) {
            futures.remove(messageId, future);
            throw new ServiceException("执行指令等待失败: " + e.getCause().getMessage());
        }
    }
}

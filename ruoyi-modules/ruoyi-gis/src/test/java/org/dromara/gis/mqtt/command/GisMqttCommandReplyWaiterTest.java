package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MQTT控制指令回执同步等待器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttCommandReplyWaiterTest {

    /**
     * 校验回执到达后能立即完成等待。
     */
    @Test
    void completeResolvesWaitingFuture() {
        GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
        waiter.register("m-1");
        GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
        reply.setMessageId("m-1");
        waiter.complete("m-1", reply);
        assertThat(waiter.await("m-1", 1)).isSameAs(reply);
    }

    /**
     * 校验超过等待时间后返回空并清理等待状态。
     */
    @Test
    void awaitReturnsNullAfterTimeout() {
        GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
        waiter.register("m-2");
        assertThat(waiter.await("m-2", 1)).isNull();
        assertThat(waiter.await("m-2", 1)).isNull();
    }

    /**
     * 校验放弃等待后返回空。
     */
    @Test
    void discardCancelsWaitingFuture() {
        GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
        waiter.register("m-3");
        waiter.discard("m-3");
        assertThat(waiter.await("m-3", 1)).isNull();
    }
}

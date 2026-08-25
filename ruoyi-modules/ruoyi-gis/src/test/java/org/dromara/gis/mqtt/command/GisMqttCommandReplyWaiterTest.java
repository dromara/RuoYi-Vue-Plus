package org.dromara.gis.mqtt.command;

import org.dromara.common.mqtt.core.MqttChan;
import org.dromara.common.mqtt.core.model.CommonTopicResponse;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MQTT控制指令回执同步等待器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttCommandReplyWaiterTest {

    /**
     * 校验回执写入Redis通道且携带消息ID与回执内容。
     */
    @Test
    void completeWritesReplyToRedisChan() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
            reply.setMessageId("m-1");
            waiter.complete("m-1", reply);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<CommonTopicResponse<GisControlCommandReplyVo>> captor =
                ArgumentCaptor.forClass(CommonTopicResponse.class);
            verify(chan).put(captor.capture());
            assertThat(captor.getValue().getTid()).isEqualTo("m-1");
            assertThat(captor.getValue().getData()).isSameAs(reply);
        }
    }

    /**
     * 校验能从Redis通道取出回执完成等待。
     */
    @Test
    void awaitReturnsReplyFromRedisChan() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
            reply.setMessageId("m-2");
            when(chan.get(anyString(), anyLong())).thenReturn(new CommonTopicResponse<>("m-2", reply));
            assertThat(waiter.await("m-2", 1)).isSameAs(reply);
        }
    }

    /**
     * 校验超过等待时间后返回空。
     */
    @Test
    void awaitReturnsNullWhenNoReply() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            when(chan.get(anyString(), anyLong())).thenReturn(null);
            assertThat(waiter.await("m-3", 1)).isNull();
        }
    }
}

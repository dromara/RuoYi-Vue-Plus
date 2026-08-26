package org.dromara.gis.mqtt.command;

import org.dromara.common.mqtt.core.MqttChan;
import org.dromara.common.mqtt.core.model.CommonTopicResponse;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
     * 校验回执写入带reply后缀的Redis通道且携带过期秒数。
     */
    @Test
    void completeReplyWritesReplyKeyWithTtl() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
            reply.setMessageId("m-1");
            waiter.completeReply("m-1", reply, 30);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<CommonTopicResponse<GisControlCommandReplyVo>> captor =
                ArgumentCaptor.forClass(CommonTopicResponse.class);
            verify(chan).put(captor.capture(), eq(30L));
            assertThat(captor.getValue().getTid()).isEqualTo("m-1:reply");
            assertThat(captor.getValue().getData()).isSameAs(reply);
        }
    }

    /**
     * 校验能从回执通道取出回执完成第一阶段等待。
     */
    @Test
    void awaitReplyReturnsReplyFromReplyKey() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            GisControlCommandReplyVo reply = new GisControlCommandReplyVo();
            reply.setMessageId("m-2");
            when(chan.get("m-2:reply", 1000L)).thenReturn(new CommonTopicResponse<>("m-2:reply", reply));
            assertThat(waiter.awaitReply("m-2", 1)).isSameAs(reply);
        }
    }

    /**
     * 校验超过等待时间后第一阶段返回空。
     */
    @Test
    void awaitReplyReturnsNullWhenNoReply() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            when(chan.get(anyString(), anyLong())).thenReturn(null);
            assertThat(waiter.awaitReply("m-3", 1)).isNull();
        }
    }

    /**
     * 校验最终结果写入带final后缀的通道，并能从final通道取出。
     */
    @Test
    void completeFinalAndAwaitFinalUseFinalKey() {
        try (MockedStatic<MqttChan> mocked = mockStatic(MqttChan.class)) {
            MqttChan chan = mock(MqttChan.class);
            mocked.when(MqttChan::getInstance).thenReturn(chan);
            GisMqttCommandReplyWaiter waiter = new GisMqttCommandReplyWaiter();
            GisControlCommandExecuteResultVo result = new GisControlCommandExecuteResultVo();
            result.setMessageId("m-4");
            waiter.completeFinal("m-4", result, 30);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<CommonTopicResponse<GisControlCommandExecuteResultVo>> captor =
                ArgumentCaptor.forClass(CommonTopicResponse.class);
            verify(chan).put(captor.capture(), eq(30L));
            assertThat(captor.getValue().getTid()).isEqualTo("m-4:final");
            assertThat(captor.getValue().getData()).isSameAs(result);

            when(chan.get("m-4:final", 2000L)).thenReturn(new CommonTopicResponse<>("m-4:final", result));
            assertThat(waiter.awaitFinal("m-4", 2)).isSameAs(result);
        }
    }
}

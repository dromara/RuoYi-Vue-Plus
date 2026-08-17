package org.dromara.gis.hj212.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.timeout.IdleStateEvent;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.service.GisHj212HandleResult;
import org.dromara.gis.hj212.service.IGisHj212UploadService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * HJ212 Netty连接处理器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212ServerHandlerTest {

    @Test
    void writesProtocolResponseReturnedByBusinessService() {
        IGisHj212UploadService uploadService = mock(IGisHj212UploadService.class);
        GisHj212Frame frame = frame("QN=20260817122930000;CN=2011");
        String response = "##0019QN=1;CN=9014;QnRtn=1ABCD\r\n";
        when(uploadService.handle(frame)).thenReturn(new GisHj212HandleResult(response, false));
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212ServerHandler(uploadService));

        assertThat(channel.writeInbound(frame)).isFalse();

        ByteBuf outbound = channel.readOutbound();
        assertThat(outbound.toString(StandardCharsets.US_ASCII)).isEqualTo(response);
        outbound.release();
        channel.finishAndReleaseAll();
    }

    @Test
    void doesNotWriteWhenFlagDoesNotRequireResponse() {
        IGisHj212UploadService uploadService = mock(IGisHj212UploadService.class);
        GisHj212Frame frame = frame("QN=20260817122930000;CN=2011");
        when(uploadService.handle(frame)).thenReturn(new GisHj212HandleResult("", false));
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212ServerHandler(uploadService));

        assertThat(channel.writeInbound(frame)).isFalse();

        Object outbound = channel.readOutbound();
        assertThat(outbound).isNull();
        assertThat(channel.isActive()).isTrue();
        channel.finishAndReleaseAll();
    }

    @Test
    void closesIdleConnection() {
        EmbeddedChannel channel = new EmbeddedChannel(
            new GisHj212ServerHandler(mock(IGisHj212UploadService.class)));

        channel.pipeline().fireUserEventTriggered(IdleStateEvent.READER_IDLE_STATE_EVENT);

        channel.runPendingTasks();
        assertThat(channel.isActive()).isFalse();
        channel.finishAndReleaseAll();
    }

    @Test
    void recordsFrameDecodeFailureAndKeepsOtherChannelsIndependent() {
        IGisHj212UploadService uploadService = mock(IGisHj212UploadService.class);
        GisHj212ServerHandler handler = new GisHj212ServerHandler(uploadService);
        EmbeddedChannel badChannel = new EmbeddedChannel(handler);
        GisHj212FrameDecodeException exception = new GisHj212FrameDecodeException(
            "##9999", "报文数据段超过最大长度", true);

        badChannel.pipeline().fireExceptionCaught(exception);
        badChannel.runPendingTasks();

        verify(uploadService).recordFrameFailure(eq("##9999"), eq("报文数据段超过最大长度"), any(LocalDateTime.class));
        assertThat(badChannel.isActive()).isFalse();

        GisHj212Frame validFrame = frame("QN=20260817122930001;CN=2011");
        String response = "##0019QN=2;CN=9014;QnRtn=1ABCD\r\n";
        when(uploadService.handle(validFrame)).thenReturn(new GisHj212HandleResult(response, false));
        EmbeddedChannel healthyChannel = new EmbeddedChannel(handler);

        healthyChannel.writeInbound(validFrame);

        ByteBuf outbound = healthyChannel.readOutbound();
        assertThat(outbound.toString(StandardCharsets.US_ASCII)).isEqualTo(response);
        outbound.release();
        badChannel.finishAndReleaseAll();
        healthyChannel.finishAndReleaseAll();
    }

    private GisHj212Frame frame(String dataSegment) {
        return new GisHj212Frame("##" + dataSegment, dataSegment, "ABCD", LocalDateTime.now());
    }
}

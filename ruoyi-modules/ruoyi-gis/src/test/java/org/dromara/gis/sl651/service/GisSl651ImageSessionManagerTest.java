package org.dromara.gis.sl651.service;

import org.dromara.gis.config.GisSl651Properties;
import org.dromara.gis.sl651.protocol.GisSl651ImagePacket;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SL 651-2014 图片报分片会话测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651ImageSessionManagerTest {

    @Test
    void shouldAssembleTwoPacketImage() {
        GisSl651ImageSessionManager manager = new GisSl651ImageSessionManager(new GisSl651Properties());
        LocalDateTime sendTime = LocalDateTime.of(2023, 7, 19, 17, 35, 28);
        LocalDateTime observeTime = LocalDateTime.of(2023, 7, 19, 17, 35);
        byte[] firstData = new byte[512];
        firstData[0] = (byte) 0xFF;
        firstData[1] = (byte) 0xD8;
        byte[] secondData = new byte[340];
        secondData[338] = (byte) 0xFF;
        secondData[339] = (byte) 0xD9;

        GisSl651ImageSessionManager.ImageAcceptResult first = manager.accept(new GisSl651ImagePacket(
            1, "0000000001", "0000", 2, 1, 79, sendTime, observeTime, firstData, false, new byte[0]));
        assertThat(first.imageData()).isNull();
        assertThat(first.received()).isEqualTo(1);
        assertThat(first.sequence()).isEqualTo(79);

        GisSl651ImageSessionManager.ImageAcceptResult last = manager.accept(new GisSl651ImagePacket(
            1, "0000000001", "0000", 2, 2, 0, null, null, secondData, true, new byte[0]));
        assertThat(last.imageData()).hasSize(852);
        assertThat(last.imageData()[0]).isEqualTo((byte) 0xFF);
        assertThat(last.imageData()[1]).isEqualTo((byte) 0xD8);
        assertThat(last.imageData()[850]).isEqualTo((byte) 0xFF);
        assertThat(last.imageData()[851]).isEqualTo((byte) 0xD9);
    }

    @Test
    void shouldAssembleEightySixPacketImage() {
        GisSl651ImageSessionManager manager = new GisSl651ImageSessionManager(new GisSl651Properties());
        LocalDateTime sendTime = LocalDateTime.of(2023, 7, 19, 17, 35, 28);
        LocalDateTime observeTime = LocalDateTime.of(2023, 7, 19, 17, 35);
        byte[] firstData = new byte[512];
        firstData[0] = (byte) 0xFF;
        firstData[1] = (byte) 0xD8;
        manager.accept(new GisSl651ImagePacket(1, "0000000001", "0000", 86, 1, 79,
            sendTime, observeTime, firstData, false, new byte[0]));
        for (int packetNo = 2; packetNo <= 85; packetNo++) {
            manager.accept(new GisSl651ImagePacket(1, "0000000001", "0000", 86, packetNo, 79,
                null, null, new byte[512], false, new byte[0]));
        }
        byte[] lastData = new byte[340];
        lastData[338] = (byte) 0xFF;
        lastData[339] = (byte) 0xD9;
        GisSl651ImageSessionManager.ImageAcceptResult last = manager.accept(new GisSl651ImagePacket(
            1, "0000000001", "0000", 86, 86, 79, null, null, lastData, true, new byte[0]));

        assertThat(last.imageData()).hasSize(43_860);
        assertThat(last.received()).isEqualTo(86);
        assertThat(last.imageData()[0]).isEqualTo((byte) 0xFF);
        assertThat(last.imageData()[1]).isEqualTo((byte) 0xD8);
        assertThat(last.imageData()[43_858]).isEqualTo((byte) 0xFF);
        assertThat(last.imageData()[43_859]).isEqualTo((byte) 0xD9);
    }

    @Test
    void shouldRejectOutOfOrderPacket() {
        GisSl651ImageSessionManager manager = new GisSl651ImageSessionManager(new GisSl651Properties());
        manager.accept(new GisSl651ImagePacket(1, "0000000001", "0000", 2, 1, 79, null, null,
            new byte[10], false, new byte[0]));

        assertThatThrownBy(() -> manager.accept(new GisSl651ImagePacket(1, "0000000001", "0000", 2, 3, 79,
            null, null, new byte[10], true, new byte[0])))
            .isInstanceOf(GisSl651ProtocolException.class)
            .hasMessageContaining("分包号不连续");
    }
}

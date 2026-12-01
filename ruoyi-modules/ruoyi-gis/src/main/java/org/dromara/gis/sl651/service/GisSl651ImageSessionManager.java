package org.dromara.gis.sl651.service;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.config.GisSl651Properties;
import org.dromara.gis.sl651.protocol.GisSl651ImagePacket;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SL 651-2014 图片报分片会话管理器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisSl651ImageSessionManager {

    private static final int MAX_IMAGE_PACKETS = 4095;

    private final GisSl651Properties properties;

    private final Map<String, ImageSession> sessions = new ConcurrentHashMap<>();

    /**
     * 接收一个图片分包。
     *
     * @param packet 图片分包
     * @return 会话接收结果，末包时包含完整图片
     */
    public synchronized ImageAcceptResult accept(GisSl651ImagePacket packet) {
        cleanupExpired();
        String key = packet.stationAddress();
        if (packet.packetNo() == 1) {
            if (packet.totalPackets() > Math.min(properties.getMaxImagePackets(), MAX_IMAGE_PACKETS)) {
                throw new GisSl651ProtocolException(6, "SL651图片报总包数超过限制");
            }
            ImageSession session = new ImageSession(packet.totalPackets(), packet.sequence(), packet.sendTime(),
                packet.observeTime(), LocalDateTime.now().plusSeconds(properties.getImageSessionTimeoutSeconds()));
            sessions.put(key, session);
            return append(session, packet);
        }
        ImageSession session = sessions.get(key);
        if (session == null) {
            throw new GisSl651ProtocolException(5, "SL651图片报会话不存在或已超时");
        }
        if (session.totalPackets != packet.totalPackets()) {
            sessions.remove(key);
            throw new GisSl651ProtocolException(5, "SL651图片报总包数不一致");
        }
        if (packet.packetNo() != session.received + 1) {
            sessions.remove(key);
            throw new GisSl651ProtocolException(5, "SL651图片报分包号不连续");
        }
        return append(session, packet);
    }

    /**
     * 丢弃指定测站的图片会话。
     *
     * @param stationAddress 测站地址
     */
    public synchronized void discard(String stationAddress) {
        sessions.remove(stationAddress);
    }

    /**
     * 追加分包并在末包时合并图片。
     *
     * @param session 图片会话
     * @param packet  图片分包
     * @return 接收结果
     */
    private ImageAcceptResult append(ImageSession session, GisSl651ImagePacket packet) {
        session.chunks.add(packet.data());
        session.totalBytes += packet.data().length;
        if (session.totalBytes > properties.getMaxImageBytes()) {
            sessions.remove(packet.stationAddress());
            throw new GisSl651ProtocolException(6, "SL651图片报超过最大字节数");
        }
        session.received++;
        session.expiresAt = LocalDateTime.now().plusSeconds(properties.getImageSessionTimeoutSeconds());
        if (!packet.lastPacket()) {
            return new ImageAcceptResult(session.sequence, session.totalPackets, session.received, null,
                session.sendTime, session.observeTime);
        }
        if (session.received != session.totalPackets) {
            sessions.remove(packet.stationAddress());
            throw new GisSl651ProtocolException(5, "SL651图片报分包数量不完整");
        }
        sessions.remove(packet.stationAddress());
        return new ImageAcceptResult(session.sequence, session.totalPackets, session.received,
            join(session.chunks), session.sendTime, session.observeTime);
    }

    /**
     * 合并图片分片。
     *
     * @param chunks 分片列表
     * @return 完整图片字节
     */
    private byte[] join(List<byte[]> chunks) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        for (byte[] chunk : chunks) {
            output.writeBytes(chunk);
        }
        return output.toByteArray();
    }

    /**
     * 清理超时会话。
     */
    private void cleanupExpired() {
        LocalDateTime now = LocalDateTime.now();
        sessions.entrySet().removeIf(entry -> entry.getValue().expiresAt.isBefore(now));
    }

    /**
     * 图片会话接收结果。
     *
     * @param sequence     图片报流水号
     * @param totalPackets 总包数
     * @param received     已接收包数
     * @param imageData    完整图片字节，非末包为 null
     * @param sendTime     发报时间
     * @param observeTime  观测时间
     */
    public record ImageAcceptResult(int sequence, int totalPackets, int received, byte[] imageData,
                                    LocalDateTime sendTime, LocalDateTime observeTime) {
    }

    /**
     * 图片会话状态。
     */
    private static final class ImageSession {

        /**
         * 总包数。
         */
        private final int totalPackets;

        /**
         * 图片报流水号。
         */
        private final int sequence;

        /**
         * 发报时间。
         */
        private final LocalDateTime sendTime;

        /**
         * 观测时间。
         */
        private final LocalDateTime observeTime;

        /**
         * 图片分片。
         */
        private final List<byte[]> chunks = new ArrayList<>();

        /**
         * 已接收包数。
         */
        private int received;

        /**
         * 累计字节数。
         */
        private int totalBytes;

        /**
         * 会话过期时间。
         */
        private LocalDateTime expiresAt;

        /**
         * 创建图片会话。
         *
         * @param totalPackets 总包数
         * @param sequence     流水号
         * @param sendTime     发报时间
         * @param observeTime  观测时间
         * @param expiresAt    过期时间
         */
        private ImageSession(int totalPackets, int sequence, LocalDateTime sendTime,
                             LocalDateTime observeTime, LocalDateTime expiresAt) {
            this.totalPackets = totalPackets;
            this.sequence = sequence;
            this.sendTime = sendTime;
            this.observeTime = observeTime;
            this.expiresAt = expiresAt;
        }
    }
}

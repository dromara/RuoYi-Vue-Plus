package org.dromara.gis.sl651.protocol;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SL 651-2014 定时报消息。
 *
 * @param centerAddress  中心地址
 * @param stationAddress 测站地址（10位十六进制字符串）
 * @param password       密码（十六进制字符串）
 * @param sequence       流水号
 * @param sendTime       发报时间
 * @param observeTime    观测时间
 * @param metrics        指标列表
 * @param rawBytes       完整原始字节
 * @author Liu Hao
 */
public record GisSl651TimingMessage(int centerAddress, String stationAddress, String password,
                                    int sequence, LocalDateTime sendTime, LocalDateTime observeTime,
                                    List<GisSl651MetricValue> metrics, byte[] rawBytes) {

    /**
     * 构造定时报消息，复制指标列表。
     */
    public GisSl651TimingMessage {
        metrics = metrics == null ? List.of() : List.copyOf(metrics);
    }
}

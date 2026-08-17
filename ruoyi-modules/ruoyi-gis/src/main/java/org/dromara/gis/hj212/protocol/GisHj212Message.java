package org.dromara.gis.hj212.protocol;

import java.time.LocalDateTime;
import java.util.List;

/**
 * HJ212协议消息。
 *
 * @param qn 请求编号
 * @param st 系统编码
 * @param cn 命令编码
 * @param pw 访问密码
 * @param mn 设备编号
 * @param flag 应答标志
 * @param cp CP业务数据
 * @param collectTime 采集时间
 * @param metrics 指标值列表
 * @author Liu Hao
 */
public record GisHj212Message(String qn, String st, String cn, String pw, String mn, String flag, String cp,
                              LocalDateTime collectTime, List<GisHj212MetricValue> metrics) {

    /**
     * 规范化指标列表，避免消息被外部修改。
     */
    public GisHj212Message {
        metrics = metrics == null ? List.of() : List.copyOf(metrics);
    }

    /**
     * 判断设备是否要求平台返回应答。
     *
     * @return true表示Flag最低位为1
     */
    public boolean requiresResponse() {
        try {
            return (Integer.parseInt(flag) & 1) == 1;
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}

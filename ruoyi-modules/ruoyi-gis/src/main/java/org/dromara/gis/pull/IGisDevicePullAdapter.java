package org.dromara.gis.pull;

import java.util.List;

/**
 * 设备主动拉取适配器。
 *
 * <p>与既有的三条被动通道（HTTP 上报、MQTT 订阅、HJ212 TCP 服务）相反：
 * 数据不会自己送上门，必须由本侧发起请求去取。因此协议编码即分发键，
 * 由 {@code gis_device_access_config.protocol_type} 决定使用哪个适配器。</p>
 *
 * <p><b>契约：一次调用只抓一次。</b>适配器拿到的是「同一接入配置下的全部设备」，
 * 必须把该配置涉及的数据一次性取回并按站点拆分，不得逐设备发请求——
 * 否则 49 个站点会变成 49 次请求/分钟。</p>
 *
 * <p><b>契约：采集时间取平台的采样时间。</b>不要用抓取时刻，
 * 否则平台的固有上报延迟会被抹平，趋势图整体右移，也看不出站点掉数。</p>
 *
 * @author Liu Hao
 */
public interface IGisDevicePullAdapter {

    /**
     * 协议编码，对应 {@code gis_device_access_config.protocol_type}。
     *
     * @return 协议编码
     */
    String code();

    /**
     * 适配器名称。
     *
     * @return 名称
     */
    String name();

    /**
     * 适配器说明。
     *
     * @return 说明，缺省为空
     */
    default String remark() {
        return null;
    }

    /**
     * 执行一次抓取。
     *
     * <p>平台侧确定性故障抛 {@link GisDevicePullPlatformException}；会话失效、网络异常
     * 等可重试问题由适配器内部按 {@code retry_count} 自行重试，最终仍失败抛
     * {@link GisDevicePullException}。</p>
     *
     * @param context 拉取上下文
     * @return 各站点读数；平台正常但无数据时返回空列表
     */
    List<GisDevicePullReading> fetch(GisDevicePullContext context);
}

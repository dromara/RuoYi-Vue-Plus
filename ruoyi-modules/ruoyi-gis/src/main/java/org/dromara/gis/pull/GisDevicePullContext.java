package org.dromara.gis.pull;

import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

import java.util.List;

/**
 * 设备主动拉取上下文。
 *
 * <p>一次抓取的所有入参：接入配置（地址、凭据、超时、重试）与本轮涉及的监测设备。
 * 设备列表用于让适配器按需构造请求（例如只拉取关心的企业），
 * 但**不要求**适配器逐个设备请求——约束是同一接入配置在一轮内只抓一次。</p>
 *
 * @param accessConfig 接入配置
 * @param devices      本轮涉及的监测设备
 * @author Liu Hao
 */
public record GisDevicePullContext(GisDeviceAccessConfigVo accessConfig, List<GisMonitorDeviceVo> devices) {

    /**
     * 构造拉取上下文。
     *
     * @param accessConfig 接入配置
     * @param devices 本轮涉及的监测设备
     */
    public GisDevicePullContext {
        devices = devices == null ? List.of() : List.copyOf(devices);
    }

    /**
     * 读取接入配置超时时间。
     *
     * @param defaultSeconds 配置为空时的兜底秒数
     * @return 超时秒数
     */
    public int timeoutSeconds(int defaultSeconds) {
        Integer timeout = accessConfig == null ? null : accessConfig.getTimeoutSeconds();
        return timeout == null || timeout <= 0 ? defaultSeconds : timeout;
    }

    /**
     * 读取接入配置重试次数。
     *
     * @param defaultCount 配置为空时的兜底次数
     * @return 重试次数
     */
    public int retryCount(int defaultCount) {
        Integer retry = accessConfig == null ? null : accessConfig.getRetryCount();
        return retry == null || retry < 0 ? defaultCount : retry;
    }
}

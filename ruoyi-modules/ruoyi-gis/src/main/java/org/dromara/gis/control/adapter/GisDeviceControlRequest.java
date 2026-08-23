package org.dromara.gis.control.adapter;

import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

/**
 * GIS设备控制协议请求。
 *
 * @param device 目标设备
 * @param actionCode 动作编码
 * @param adapterCode 适配器编码
 * @param actionParams 动作参数JSON
 * @param correlationId 请求关联ID
 * @param endpoint 请求端点
 * @param requestMeta 请求元数据
 * @param requestPayload 请求载荷
 * @param timeoutSeconds 超时时间
 * @author Liu Hao
 */
public record GisDeviceControlRequest(GisMonitorDeviceVo device, String actionCode, String adapterCode,
                                      String actionParams, String correlationId, String endpoint,
                                      String requestMeta, String requestPayload, Integer timeoutSeconds) {

    /**
     * 复制请求传输字段。
     *
     * @param endpoint 请求端点
     * @param requestMeta 请求元数据
     * @param requestPayload 请求载荷
     * @return 新请求
     */
    public GisDeviceControlRequest withTransport(String endpoint, String requestMeta, String requestPayload) {
        return new GisDeviceControlRequest(device, actionCode, adapterCode, actionParams, correlationId,
            endpoint, requestMeta, requestPayload, timeoutSeconds);
    }

    /**
     * 从动作配置创建统一请求。
     *
     * @param device 目标设备
     * @param action 动作配置
     * @param actionParams 动作参数JSON
     * @param correlationId 请求关联ID
     * @return 统一请求
     */
    public static GisDeviceControlRequest of(GisMonitorDeviceVo device, GisDeviceControlActionVo action,
                                             String actionParams, String correlationId) {
        return new GisDeviceControlRequest(device, action.getActionCode(), action.getAdapterCode(), actionParams,
            correlationId, action.getEndpointTemplate(), action.getRequestMeta(), action.getRequestTemplate(),
            action.getTimeoutSeconds());
    }
}

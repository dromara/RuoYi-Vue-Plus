package org.dromara.gis.control.adapter;

/**
 * GIS设备控制协议适配器。
 *
 * @author Liu Hao
 */
public interface IGisDeviceControlAdapter {

    /**
     * 获取适配器编码。
     *
     * @return 适配器编码
     */
    String code();

    /**
     * 根据动作配置准备协议请求。
     *
     * @param request 统一控制请求
     * @return 协议控制请求
     */
    GisDeviceControlRequest prepare(GisDeviceControlRequest request);

    /**
     * 发送协议请求。
     *
     * @param request 协议控制请求
     * @return 发送结果
     */
    GisDeviceControlResult send(GisDeviceControlRequest request);

    /**
     * 解析协议回执；具体协议未实现回执解析时必须返回明确的不支持结果。
     *
     * @param payload 原始回执载荷
     * @return 统一回执
     */
    default GisDeviceControlReply parseReply(String payload) {
        return new GisDeviceControlReply(null, false, false, "协议适配器未实现回执解析");
    }
}

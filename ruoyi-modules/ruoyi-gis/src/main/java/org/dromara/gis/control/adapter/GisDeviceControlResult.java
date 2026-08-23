package org.dromara.gis.control.adapter;

/**
 * GIS设备控制发送结果。
 *
 * @param accepted 是否被传输层接受
 * @param finalSuccess 是否已确认设备最终执行成功
 * @param status 结果状态
 * @param correlationId 请求关联ID
 * @param reason 结果说明
 * @author Liu Hao
 */
public record GisDeviceControlResult(boolean accepted, boolean finalSuccess, String status,
                                     String correlationId, String reason) {

    /**
     * 创建已被传输层接受但尚未确认设备执行结果的结果。
     *
     * @param correlationId 请求关联ID
     * @return 发送结果
     */
    public static GisDeviceControlResult accepted(String correlationId) {
        return new GisDeviceControlResult(true, false, "ACCEPTED", correlationId, null);
    }

    /**
     * 创建明确失败的结果。
     *
     * @param correlationId 请求关联ID
     * @param reason 失败原因
     * @return 发送结果
     */
    public static GisDeviceControlResult failed(String correlationId, String reason) {
        return new GisDeviceControlResult(false, false, "FAILED", correlationId, reason);
    }
}

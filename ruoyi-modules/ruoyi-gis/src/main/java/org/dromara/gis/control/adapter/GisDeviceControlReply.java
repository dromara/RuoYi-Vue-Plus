package org.dromara.gis.control.adapter;

/**
 * GIS设备控制协议回执统一结果。
 *
 * @param correlationId 请求关联ID
 * @param success 传输或设备是否报告成功
 * @param finalSuccess 是否已确认设备最终执行成功
 * @param reason 回执说明
 * @author Liu Hao
 */
public record GisDeviceControlReply(String correlationId, Boolean success, boolean finalSuccess, String reason) {
}

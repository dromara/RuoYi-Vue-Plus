package org.dromara.gis.service.query;

/**
 * GIS设备控制动作解析作用域。
 *
 * @param deviceId 设备ID
 * @param accessConfigId 接入配置ID
 * @param deviceType 设备类型
 * @param deviceBrand 设备品牌
 * @param deviceModel 设备型号
 * @author Liu Hao
 */
public record GisDeviceControlActionScope(Long deviceId, Long accessConfigId, String deviceType,
                                          String deviceBrand, String deviceModel) {
}

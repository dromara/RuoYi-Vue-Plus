package org.dromara.gis.service;

import org.dromara.gis.domain.GisMonitorDevice;

import java.time.LocalDateTime;

/**
 * GIS设备状态预警评估服务。
 *
 * @author Liu Hao
 */
public interface IGisDeviceStatusWarningEvaluateService {

    /**
     * 设备变为离线时按规则创建离线预警。
     *
     * @param device 监测设备
     * @param triggerTime 触发时间
     * @return 新增预警数量
     */
    int handleDeviceOffline(GisMonitorDevice device, LocalDateTime triggerTime);

    /**
     * 设备恢复在线后关闭未闭环离线预警。
     *
     * @param deviceId 设备ID
     * @param recoverTime 恢复时间
     * @return 关闭数量
     */
    int handleDeviceOnline(Long deviceId, LocalDateTime recoverTime);
}

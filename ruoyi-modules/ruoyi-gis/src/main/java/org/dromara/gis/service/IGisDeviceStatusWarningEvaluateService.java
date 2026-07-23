package org.dromara.gis.service;

import java.time.LocalDateTime;

/**
 * GIS设备状态预警评估服务。
 *
 * @author Liu Hao
 */
public interface IGisDeviceStatusWarningEvaluateService {

    /**
     * 评估设备离线预警规则。
     *
     * @param now 当前时间
     * @return 新增或更新的预警数量
     */
    int evaluateOfflineRules(LocalDateTime now);

    /**
     * 设备恢复在线后关闭未闭环离线预警。
     *
     * @param deviceId 设备ID
     * @param recoverTime 恢复时间
     * @return 关闭数量
     */
    int handleDeviceOnline(Long deviceId, LocalDateTime recoverTime);
}

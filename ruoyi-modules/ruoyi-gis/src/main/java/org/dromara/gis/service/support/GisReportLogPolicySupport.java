package org.dromara.gis.service.support;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

/**
 * GIS设备上报记录留存策略支持。
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GisReportLogPolicySupport {

    /**
     * 判断是否记录设备上报原始数据。
     *
     * @param device 监测设备，未匹配设备时为空
     * @param accessConfig 接入配置
     * @return true 表示需要记录
     */
    public static boolean shouldRecord(GisMonitorDeviceVo device, GisDeviceAccessConfigVo accessConfig) {
        if (device == null) {
            return true;
        }
        if ("1".equals(device.getReportLogEnabled())) {
            return false;
        }
        return accessConfig == null || !"1".equals(accessConfig.getReportLogEnabled());
    }
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 监测指标场景精简设备视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorDeviceBriefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID。 */
    private Long deviceId;

    /** 设备编号。 */
    private String deviceCode;

    /** 设备名称。 */
    private String deviceName;

    /** 设备类型。 */
    private String deviceType;

    /** 健康状态。 */
    private String healthStatus;

    /** 最新采集时间。 */
    private LocalDateTime lastCollectTime;

    /** 经度。 */
    private Double longitude;

    /** 纬度。 */
    private Double latitude;

    /**
     * 从完整设备对象构建精简响应。
     *
     * @param device 完整设备对象
     * @return 精简设备对象，设备为空时返回空
     */
    public static GisMonitorDeviceBriefVo from(GisMonitorDeviceVo device) {
        if (device == null) {
            return null;
        }
        GisMonitorDeviceBriefVo brief = new GisMonitorDeviceBriefVo();
        brief.setDeviceId(device.getDeviceId());
        brief.setDeviceCode(device.getDeviceCode());
        brief.setDeviceName(device.getDeviceName());
        brief.setDeviceType(device.getDeviceType());
        brief.setHealthStatus(device.getHealthStatus());
        brief.setLastCollectTime(device.getLastCollectTime());
        brief.setLongitude(device.getLongitude());
        brief.setLatitude(device.getLatitude());
        return brief;
    }
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 单设备最新监测指标分组响应。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorDeviceLatestGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID。 */
    private Long deviceId;

    /** 设备编号。 */
    private String deviceCode;

    /** 设备精简对象。 */
    private GisMonitorDeviceBriefVo device;

    /** 设备最新指标列表。 */
    private List<GisMonitorDataLatestVo> metrics = List.of();
}

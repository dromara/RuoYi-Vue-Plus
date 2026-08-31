package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 水利设施关联设备及最新指标视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisHydraulicFacilityDeviceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 关联监测设备精简对象。 */
    private GisMonitorDeviceBriefVo device;

    /** 设备当前最新指标列表。 */
    private List<GisMonitorMetricBriefVo> metrics = List.of();
}

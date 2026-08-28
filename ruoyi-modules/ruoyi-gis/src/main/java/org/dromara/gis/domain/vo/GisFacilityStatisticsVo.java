package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS设施统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisFacilityStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 雨水井总数。 */
    private Long rainWellTotal;

    /** 雨水篦总数。 */
    private Long rainGrateTotal;

    /** 污水井总数。 */
    private Long sewageWellTotal;

    /** 泵站总数。 */
    private Long pumpStationTotal;

    /** 节制闸（闸门）总数。 */
    private Long checkGateTotal;

    /** 监测设备总数。 */
    private Long monitorDeviceTotal;
}

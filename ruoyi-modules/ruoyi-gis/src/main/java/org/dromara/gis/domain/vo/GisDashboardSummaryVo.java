package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS监测看板核心指标视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisDashboardSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备总数。 */
    private Long deviceTotal;
    /** 在线设备数。 */
    private Long deviceOnline;
    /** 设备在线率。 */
    private Double deviceOnlineRate;
    /** 异常设备数。 */
    private Long deviceAbnormal;
    /** 预警总数。 */
    private Long warningTotal;
    /** 今日预警数。 */
    private Long warningToday;
    /** 未处置预警数。 */
    private Long warningUnhandled;
    /** 今日排水总量。 */
    private Double todayDrainageTotal;
    /** 今日超标次数。 */
    private Long todayExceededCount;
    /** 应急池可用容量。 */
    private Double emergencyPoolAvailableCapacity;
}

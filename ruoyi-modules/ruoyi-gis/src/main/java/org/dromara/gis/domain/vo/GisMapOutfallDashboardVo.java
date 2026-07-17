package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 地图排口弹窗聚合视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapOutfallDashboardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口地图详情。
     */
    private GisMapFeatureDetailVo detail;

    /**
     * 排口业务详情。
     */
    private GisOutfallVo outfall;

    /**
     * 最新监测读数。
     */
    private List<GisMonitorDataLatestVo> latestReadings;

    /**
     * 当前实时流量。
     */
    private String currentRealtimeFlow;

    /**
     * 在线状态。
     */
    private String onlineStatus;

    /**
     * 预警状态，NORMAL 表示无未闭环预警，WARNING 表示存在未闭环预警。
     */
    private String warningStatus;

    /**
     * 历史排放总量。
     */
    private Double historicalDischargeTotal;

    /**
     * 历史超标次数。
     */
    private Long exceedCount;

    /**
     * 预警总数。
     */
    private Long warningCount;

    /**
     * 未闭环预警数。
     */
    private Long openWarningCount;
}

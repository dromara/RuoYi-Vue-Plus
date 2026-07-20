package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图检索结果项。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 地图要素ID。
     */
    private String featureId;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务ID。
     */
    private Long bizId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 名称。
     */
    private String name;

    /**
     * 编码。
     */
    private String code;

    /**
     * 状态。
     */
    private String status;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 几何数据。
     */
    private String geometry;

    /**
     * 是否可定位。
     */
    private Boolean located;

    /**
     * 所属园区ID。
     */
    private Long deptId;

    /**
     * 所属园区名称。
     */
    private String deptName;

    /**
     * 行业类型。
     */
    private String industry;

    /**
     * 企业名称。
     */
    private String enterpriseName;

    /**
     * 企业编号。
     */
    private String enterpriseCode;

    /**
     * 排口数量。
     */
    private Long outfallCount;

    /**
     * 应急池数量。
     */
    private Long emergencyPoolCount;

    /**
     * 排口名称。
     */
    private String outfallName;

    /**
     * 排口编号。
     */
    private String outfallCode;

    /**
     * 排口类型。
     */
    private String outfallType;

    /**
     * 河道名称。
     */
    private String riverName;

    /**
     * 排放类型。
     */
    private String dischargeType;

    /**
     * 排放去向。
     */
    private String dischargeDestination;

    /**
     * 设计排放量。
     */
    private Double designDischarge;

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
     * 预警状态。
     */
    private String warningStatus;

    /**
     * 历史排放总量。
     */
    private Double historicalDischargeTotal;

    /**
     * 超标次数。
     */
    private Long exceedCount;

    /**
     * 预警数量。
     */
    private Long warningCount;

    /**
     * 未关闭预警数量。
     */
    private Long openWarningCount;

    /**
     * 应急池名称。
     */
    private String poolName;

    /**
     * 应急池编号。
     */
    private String poolCode;

    /**
     * 位置描述。
     */
    private String address;

    /**
     * 总容量。
     */
    private Double totalCapacity;

    /**
     * 可用容量。
     */
    private Double availableCapacity;

    /**
     * 可用状态。
     */
    private String availableStatus;

    /**
     * 河道编号。
     */
    private String riverCode;

    /**
     * 水利设施名称。
     */
    private String facilityName;

    /**
     * 水利设施编号。
     */
    private String facilityCode;

    /**
     * 管网名称。
     */
    private String pipelineName;

    /**
     * 管网编号。
     */
    private String pipelineCode;

    /**
     * 起点经度。
     */
    private Double startLongitude;

    /**
     * 起点纬度。
     */
    private Double startLatitude;

    /**
     * 终点经度。
     */
    private Double endLongitude;

    /**
     * 终点纬度。
     */
    private Double endLatitude;

    /**
     * 节点名称。
     */
    private String pipelineNodeName;

    /**
     * 节点编号。
     */
    private String nodeCode;

    /**
     * 节点类型。
     */
    private String nodeType;

    /**
     * 井深。
     */
    private Double wellDepth;

    /**
     * 管径。
     */
    private Double pipeDiameter;

    /**
     * 接入管数量。
     */
    private Integer inletCount;

    /**
     * 接出管数量。
     */
    private Integer outletCount;

    /**
     * 接入管信息。
     */
    private List<String> nodeInletPipelines;

    /**
     * 接出管信息。
     */
    private List<String> nodeOutletPipelines;

    /**
     * 设备名称。
     */
    private String deviceName;

    /**
     * 设备编号。
     */
    private String deviceCode;

    /**
     * 标注类型。
     */
    private String markerType;

    /**
     * 处理状态。
     */
    private String processStatus;

    /**
     * 可见范围。
     */
    private String visibilityScope;

    /**
     * 描述。
     */
    private String description;
}

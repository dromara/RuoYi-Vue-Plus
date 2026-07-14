package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图周边设施查询业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapNearbyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 源业务对象类型。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    private String bizType;

    /**
     * 源业务对象ID。
     */
    private Long bizId;

    /**
     * 中心点经度。
     */
    private Double longitude;

    /**
     * 中心点纬度。
     */
    private Double latitude;

    /**
     * 查询半径米数。
     */
    private Integer radiusMeters;

    /**
     * 周边结果业务类型过滤。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    private List<String> bizTypes;

    /**
     * 是否包含禁用数据。
     */
    private Boolean includeDisabled;

    /**
     * 总结果数量上限。
     */
    private Integer limit;
}

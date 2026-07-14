package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图关联设施查询业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapRelationBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务对象类型。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;
}

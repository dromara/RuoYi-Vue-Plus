package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapFavorite;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图收藏业务对象。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapFavorite.class, reverseConvertGenerate = false)
public class GisMapFavoriteBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 收藏ID。
     */
    private Long favoriteId;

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

    /**
     * 收藏名称。
     */
    private String favoriteName;

    /**
     * 备注。
     */
    private String remark;
}

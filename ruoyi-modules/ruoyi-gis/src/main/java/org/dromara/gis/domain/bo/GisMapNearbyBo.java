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

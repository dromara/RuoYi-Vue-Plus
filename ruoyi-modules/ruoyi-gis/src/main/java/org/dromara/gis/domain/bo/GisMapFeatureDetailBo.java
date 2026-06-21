package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图要素详情查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapFeatureDetailBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;
}

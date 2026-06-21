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
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;
}

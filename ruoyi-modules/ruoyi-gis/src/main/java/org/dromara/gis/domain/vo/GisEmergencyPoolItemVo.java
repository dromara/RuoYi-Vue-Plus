package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS应急池明细项视图对象，用于统计折线图渲染。
 *
 * @author Liu Hao
 */
@Data
public class GisEmergencyPoolItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 应急池名称。 */
    private String poolName;

    /** 应急池归属类型。 */
    private String ownerType;

    /** 总容量。 */
    private Double totalCapacity;

    /** 可用容量。 */
    private Double availableCapacity;
}

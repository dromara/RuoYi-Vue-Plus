package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS应急池归属类型统计项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisEmergencyPoolOwnerTypeStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 应急池归属类型。 */
    private String ownerType;

    /** 应急池数量。 */
    private Long poolTotal;

    /** 总容量合计。 */
    private Double totalCapacity;

    /** 可用容量合计。 */
    private Double availableCapacity;
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS河道排口统计项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisRiverOutfallStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 河道ID。 */
    private Long riverId;

    /** 河道名称。 */
    private String riverName;

    /** 河道长度。 */
    private Double length;

    /** 排口总数。 */
    private Long outfallTotal;
}

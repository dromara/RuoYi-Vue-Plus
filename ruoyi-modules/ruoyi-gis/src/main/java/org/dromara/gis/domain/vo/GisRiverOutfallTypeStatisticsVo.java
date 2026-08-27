package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS河道排口类型统计项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisRiverOutfallTypeStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 排口类型。 */
    private String outfallType;

    /** 排口类型名称。 */
    private String outfallTypeName;

    /** 排口数量。 */
    private Long outfallTotal;
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS河道统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisRiverStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 河道总数。 */
    private Long riverTotal;

    /** 河道排口总数。 */
    private Long riverOutfallTotal;

    /** 各河道排口总数列表。 */
    private List<GisRiverOutfallStatisticsVo> riverOutfallList;
}

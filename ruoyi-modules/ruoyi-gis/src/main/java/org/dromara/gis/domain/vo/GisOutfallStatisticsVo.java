package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS排口统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisOutfallStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 排口总数。 */
    private Long outfallTotal;

    /** 企业排口总数。 */
    private Long enterpriseOutfallTotal;

    /** 河道排口总数。 */
    private Long riverOutfallTotal;

    /** 污水排口总数。 */
    private Long sewageOutfallTotal;

    /** 雨水排口总数。 */
    private Long rainOutfallTotal;

    /** 各河道排口类型总数列表。 */
    private List<GisRiverOutfallTypeStatisticsVo> riverOutfallTypeList;
}

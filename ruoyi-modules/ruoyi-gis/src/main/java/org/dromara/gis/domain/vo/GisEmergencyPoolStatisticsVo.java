package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * GIS应急池统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisEmergencyPoolStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 公共应急池数量。 */
    private Long publicPoolTotal = 0L;

    /** 公共应急池总容量合计。 */
    private Double publicTotalCapacity = 0D;

    /** 公共应急池可用容量合计。 */
    private Double publicAvailableCapacity = 0D;

    /** 排水户应急池数量。 */
    private Long enterprisePoolTotal = 0L;

    /** 排水户应急池总容量合计。 */
    private Double enterpriseTotalCapacity = 0D;

    /** 排水户应急池可用容量合计。 */
    private Double enterpriseAvailableCapacity = 0D;

    /** 各应急池名称与容量明细，用于折线图渲染。 */
    private List<GisEmergencyPoolItemVo> pools = new ArrayList<>();
}

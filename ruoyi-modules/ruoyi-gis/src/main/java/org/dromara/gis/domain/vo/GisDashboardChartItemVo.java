package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS监测看板图表项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisDashboardChartItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 项编码。 */
    private String code;
    /** 项名称。 */
    private String name;
    /** 数值。 */
    private Double value;
    /** 单位。 */
    private String unit;
}

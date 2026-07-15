package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS监测看板趋势点视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisDashboardTrendPointVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 趋势时间。 */
    private String time;
    /** 指标名称。 */
    private String name;
    /** 数值。 */
    private Double value;
    /** 单位。 */
    private String unit;
}

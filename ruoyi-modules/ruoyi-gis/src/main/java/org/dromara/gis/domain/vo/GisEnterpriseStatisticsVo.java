package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS企业/排水户统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisEnterpriseStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 企业总数。 */
    private Long enterpriseTotal;

    /** 排水户总数。 */
    private Long drainageUserTotal;

    /** 一般排水户数量。 */
    private Long normalDrainageUserTotal;

    /** 重点排水户数量。 */
    private Long keyDrainageUserTotal;

    /** 各园区企业总数列表。 */
    private List<GisParkEnterpriseStatisticsVo> parkEnterpriseList;
}

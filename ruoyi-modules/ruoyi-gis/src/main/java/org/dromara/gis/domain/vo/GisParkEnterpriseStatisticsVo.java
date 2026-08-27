package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS园区企业统计项视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisParkEnterpriseStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 园区ID（部门ID）。 */
    private Long deptId;

    /** 园区名称。 */
    private String deptName;

    /** 企业总数。 */
    private Long enterpriseTotal;
}

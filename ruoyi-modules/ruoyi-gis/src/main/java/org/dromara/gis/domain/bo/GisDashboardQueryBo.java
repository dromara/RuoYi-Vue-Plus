package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS监测看板查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisDashboardQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 开始时间。 */
    private LocalDateTime beginTime;
    /** 结束时间。 */
    private LocalDateTime endTime;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 预警等级。 */
    private String warningLevel;
    /** 设备类型。 */
    private String deviceType;
}

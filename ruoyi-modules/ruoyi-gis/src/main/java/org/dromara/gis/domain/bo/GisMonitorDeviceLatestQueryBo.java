package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 多设备最新监测指标查询业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorDeviceLatestQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID列表。 */
    private List<Long> deviceIds;

    /** 设备编号列表。 */
    private List<String> deviceCodes;

    /** 指标编码。 */
    private String metricCode;

    /** 时间粒度。 */
    private String type;
}

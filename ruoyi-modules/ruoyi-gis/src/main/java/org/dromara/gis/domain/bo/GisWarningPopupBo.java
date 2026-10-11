package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报警提示窗查询与确认业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisWarningPopupBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 提示窗ID。 */
    private Long popupId;
    /** 设备ID（点位）。 */
    private Long deviceId;
    /** 设备名称，模糊匹配。 */
    private String deviceName;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 提示窗状态。 */
    private String popupStatus;
    /** 当前报警级别。 */
    private String warningLevel;
    /** 点位状态。 */
    private String pointStatus;
    /** 开始时间，按最后更新时间过滤。 */
    private LocalDateTime beginTime;
    /** 结束时间，按最后更新时间过滤。 */
    private LocalDateTime endTime;
    /** 确认备注。 */
    private String confirmRemark;
}

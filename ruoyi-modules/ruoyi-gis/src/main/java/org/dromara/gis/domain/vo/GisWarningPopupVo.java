package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.enums.GisWarningPointStatusEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报警提示窗视图对象 gis_warning_popup。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningPopup.class)
public class GisWarningPopupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 提示窗ID。 */
    private Long popupId;
    /** 提示窗编号。 */
    private String popupCode;
    /** 设备ID（点位）。 */
    private Long deviceId;
    /** 设备编号。 */
    private String deviceCode;
    /** 设备名称。 */
    private String deviceName;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 设备经度。 */
    private Double longitude;
    /** 设备纬度。 */
    private Double latitude;
    /** 轮次。 */
    private Integer roundNo;
    /** 触发预警记录ID（本轮开窗的那条）。 */
    private Long triggerWarningId;
    /** 触发预警记录编号。 */
    private String triggerWarningCode;
    /** 触发预警记录标题。 */
    private String triggerWarningTitle;
    /** 最近关联预警记录ID（本轮最近一次触发或升级的来源）。 */
    private Long latestWarningId;
    /** 最近关联预警记录编号。 */
    private String latestWarningCode;
    /** 提示窗状态。 */
    private String popupStatus;
    /** 提示窗状态说明。 */
    private String popupStatusInfo;
    /** 当前报警级别。 */
    private String warningLevel;
    /** 本轮最高级别。 */
    private String maxLevel;
    /** 当前报警名称。 */
    private String warningName;
    /** 本轮涉及指标编码。 */
    private String metricCodes;
    /** 各指标明细JSON。 */
    private String metricDetails;
    /** 本轮首次触发时间。 */
    private LocalDateTime firstTriggerTime;
    /** 最后更新时间。 */
    private LocalDateTime latestUpdateTime;
    /** 推送次数。 */
    private Integer pushCount;
    /** 最后推送时间。 */
    private LocalDateTime lastPushTime;
    /** 是否已确认，0否，1是。 */
    private String confirmed;
    /** 确认人ID。 */
    private Long confirmUserId;
    /** 确认人名称。 */
    private String confirmUserName;
    /** 确认时间。 */
    private LocalDateTime confirmTime;
    /** 点位状态。 */
    private String pointStatus;
    /** 点位状态说明。 */
    private String pointStatusInfo;
    /** 备注。 */
    private String remark;

    /**
     * 补全派生展示字段（状态说明），供列表直接消费。
     */
    public void fillDisplayInfo() {
        this.popupStatusInfo = popupStatusInfoOf(this.popupStatus);
        this.pointStatusInfo = pointStatusInfoOf(this.pointStatus);
    }

    /**
     * 取提示窗状态说明。
     *
     * @param code 状态编码
     * @return 状态说明，未知时返回原编码
     */
    private static String popupStatusInfoOf(String code) {
        for (GisWarningPopupStatusEnum item : GisWarningPopupStatusEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }

    /**
     * 取点位状态说明。
     *
     * @param code 点位状态编码
     * @return 点位状态说明，未知时返回原编码
     */
    private static String pointStatusInfoOf(String code) {
        for (GisWarningPointStatusEnum item : GisWarningPointStatusEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }
}

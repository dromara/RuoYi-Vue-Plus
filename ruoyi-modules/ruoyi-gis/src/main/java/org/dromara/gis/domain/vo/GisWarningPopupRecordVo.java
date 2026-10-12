package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWarningPopupRecord;
import org.dromara.gis.enums.GisWarningPopupLinkTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 提示窗本轮触发过的预警记录视图对象。
 *
 * <p>由「关联表 + 预警记录」拼装而成：关联侧提供 {@code linkType} 与触发顺序，
 * 记录侧提供预警编号、标题、级别、指标与处置状态。</p>
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningPopupRecord.class)
public class GisWarningPopupRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 提示窗ID。 */
    private Long popupId;
    /** 预警记录ID。 */
    private Long warningId;
    /** 关联类型，取 {@code GisWarningPopupLinkTypeEnum}。 */
    private String linkType;
    /** 关联类型说明。 */
    private String linkTypeInfo;
    /** 预警编号。 */
    private String warningCode;
    /** 预警标题。 */
    private String warningTitle;
    /** 预警等级。 */
    private String warningLevel;
    /** 预警类型。 */
    private String warningType;
    /** 指标编码。 */
    private String metricCode;
    /** 触发值。 */
    private String metricValue;
    /** 最新值。 */
    private String latestMetricValue;
    /** 阈值描述。 */
    private String thresholdDesc;
    /** 触发时间。 */
    private LocalDateTime triggerTime;
    /** 处置状态。 */
    private String warningStatus;

    /**
     * 补全关联类型说明。
     */
    public void fillDisplayInfo() {
        for (GisWarningPopupLinkTypeEnum item : GisWarningPopupLinkTypeEnum.values()) {
            if (item.getCode().equals(this.linkType)) {
                this.linkTypeInfo = item.getInfo();
                return;
            }
        }
        this.linkTypeInfo = this.linkType;
    }
}

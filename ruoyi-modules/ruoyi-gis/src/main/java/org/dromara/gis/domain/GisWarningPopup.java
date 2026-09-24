package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 报警提示窗对象 gis_warning_popup。
 *
 * <p>一个提示窗对应一个点位（监测设备）的一轮报警，把该点位的一/二/三级风险报警聚合到一个窗内。
 * 同一设备同一时刻至多一个 {@code ACTIVE} 行；确认或跨重置周期后置终态，其后风险再次触发时
 * 以新的 {@code round_no} 另起一行。</p>
 *
 * <p>本表<b>不做逻辑删除</b>：不使用 {@code @TableLogic}、不设 {@code del_flag} 列，
 * 删除一律走物理 {@code DELETE}（本表本次新建、无历史逻辑删除数据需清理）。</p>

 * <p>COD 与电导率合并进同一个窗：{@code metricCodes} 记录本轮涉及指标，
 * {@code metricDetails} 以 JSON 记录各指标的级别、读数与最近更新时间。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_warning_popup")
public class GisWarningPopup extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 提示窗ID。 */
    @TableId(value = "popup_id")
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
    /** 轮次，同点位自增，从1开始。 */
    private Integer roundNo;
    /** 触发预警记录ID：本轮开窗的那条预警记录的ID。 */
    private Long triggerWarningId;
    /** 最近关联预警记录ID：本轮最近一次触发或升级的来源预警记录ID。 */
    private Long latestWarningId;
    /** 提示窗状态，取 {@code GisWarningPopupStatusEnum}。 */
    private String popupStatus;
    /** 当前报警级别，取 {@code GisWarningLevelEnum}。 */
    private String warningLevel;
    /** 本轮最高级别，只升不降，直到本轮结束。 */
    private String maxLevel;
    /** 当前报警名称。 */
    private String warningName;
    /** 本轮涉及指标编码，逗号分隔。 */
    private String metricCodes;
    /** 各指标明细JSON，记录级别、读数与最近更新时间。 */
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
    /** 确认时间。 */
    private LocalDateTime confirmTime;
    /** 点位状态，取 {@code GisWarningPointStatusEnum}。 */
    private String pointStatus;
    /** 备注。 */
    private String remark;
}

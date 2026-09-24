package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS预警记录对象 gis_warning_record。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_warning_record")
public class GisWarningRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 预警ID。 */
    @TableId(value = "warning_id")
    private Long warningId;
    /** 预警编号。 */
    private String warningCode;
    /** 预警标题。 */
    private String warningTitle;
    /** 预警内容。 */
    private String warningContent;
    /** 预警等级。 */
    private String warningLevel;
    /** 预警类型。 */
    private String warningType;
    /** 预警规则ID。 */
    private Long ruleId;
    /** 所属报警提示窗ID；一/二/三级风险报警由提示窗接管时写入，其余为空。 */
    private Long popupId;
    /** 设备ID。 */
    private Long deviceId;
    /** 业务对象类型。 */
    private String targetType;
    /** 业务对象ID。 */
    private Long targetId;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 指标编码。 */
    private String metricCode;
    /**
     * 触发值：首次触发时的读数，写入后不再改写。
     *
     * <p>报警期间「最近一次读数」由 {@code latestMetricValue} 承载，
     * 两者不可合并——否则列表上的「触发值」会变成末次值，
     * 出现低于阈值却显示为「触发」的矛盾。</p>
     */
    private String metricValue;
    /** 最新值：报警期间最近一次的读数。 */
    private String latestMetricValue;
    /** 阈值描述。 */
    private String thresholdDesc;
    /** 触发时间。 */
    private LocalDateTime triggerTime;
    /** 最近触发时间。 */
    private LocalDateTime latestTriggerTime;
    /** 触发次数。 */
    private Integer triggerCount;
    /** 处置状态。 */
    private String warningStatus;
    /** 关闭时间。 */
    private LocalDateTime closeTime;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}

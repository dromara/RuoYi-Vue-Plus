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
 * GIS历史监测数据对象 gis_monitor_data_history。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_monitor_data_history")
public class GisMonitorDataHistory extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 历史数据ID。
     */
    @TableId(value = "history_id")
    private Long historyId;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 所属园区ID。
     */
    private Long deptId;

    /**
     * 所属企业ID。
     */
    private Long enterpriseId;

    /**
     * 绑定对象类型。
     */
    private String targetType;

    /**
     * 绑定对象ID。
     */
    private Long targetId;

    /**
     * 指标编码。
     */
    private String metricCode;

    /**
     * 指标名称。
     */
    private String metricName;

    /**
     * 指标值。
     */
    private String metricValue;

    /**
     * 指标单位。
     */
    private String metricUnit;

    /**
     * 采集时间。
     */
    private LocalDateTime collectTime;

    /**
     * 数据状态。
     */
    private String dataStatus;

    /**
     * 数据来源。
     */
    private String sourceType;

    /**
     * 原始数据ID。
     */
    private Long rawDataId;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}

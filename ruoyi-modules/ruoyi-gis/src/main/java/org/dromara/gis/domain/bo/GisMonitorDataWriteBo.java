package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS监测数据统一写入业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorDataWriteBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 指标编码。
     */
    private String metricCode;

    /**
     * 指标配置ID。
     */
    private Long metricConfigId;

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
     * 数据来源。
     */
    private String sourceType;

    /**
     * 原始数据ID。
     */
    private Long rawDataId;

    /**
     * 原始内容。
     */
    private String rawContent;

    /**
     * 备注。
     */
    private String remark;
}

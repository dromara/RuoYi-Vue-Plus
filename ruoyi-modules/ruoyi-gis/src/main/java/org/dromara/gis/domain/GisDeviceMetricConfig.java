package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS设备指标配置对象 gis_device_metric_config。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_device_metric_config")
public class GisDeviceMetricConfig extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 指标配置ID。
     */
    @TableId(value = "metric_config_id")
    private Long metricConfigId;

    /**
     * 设备类型。
     */
    private String deviceType;

    /**
     * 设备ID。
     */
    private Long deviceId;

    /**
     * 接入配置ID。
     */
    private Long accessConfigId;

    /**
     * 设备品牌。
     */
    private String deviceBrand;

    /**
     * 设备型号。
     */
    private String deviceModel;

    /**
     * 指标编码。
     */
    private String metricCode;

    /**
     * 指标名称。
     */
    private String metricName;

    /**
     * 来源字段。
     */
    private String sourceField;

    /**
     * 指标单位。
     */
    private String unit;

    /**
     * 数据类型。
     */
    private String dataType;

    /**
     * 最小合法值。
     */
    private Double minValue;

    /**
     * 最大合法值。
     */
    private Double maxValue;

    /**
     * 展示顺序。
     */
    private Integer displayOrder;

    /**
     * 是否参与预警，0是，1否。
     */
    private String warningEnabled;

    /**
     * 是否在弹窗展示，0是，1否。
     */
    private String popupVisible;

    /**
     * 是否在看板展示，0是，1否。
     */
    private String dashboardVisible;

    /**
     * 状态，0启用，1禁用。
     */
    private String status;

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

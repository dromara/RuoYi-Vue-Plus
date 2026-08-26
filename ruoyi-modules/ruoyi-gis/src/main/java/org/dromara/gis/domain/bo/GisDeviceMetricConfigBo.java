package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisDeviceMetricConfig;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS设备指标配置业务对象 gis_device_metric_config。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisDeviceMetricConfig.class, reverseConvertGenerate = false)
public class GisDeviceMetricConfigBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 指标配置ID。 */
    @NotNull(message = "指标配置ID不能为空", groups = {EditGroup.class})
    private Long metricConfigId;

    /** 设备品牌。 */
    @NotBlank(message = "设备品牌不能为空", groups = {AddGroup.class, EditGroup.class})
    private String deviceBrand;

    /** 设备型号。 */
    @NotBlank(message = "设备型号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String deviceModel;

    /** 指标编码。 */
    @NotBlank(message = "指标编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String metricCode;

    /** 指标名称。 */
    @NotBlank(message = "指标名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String metricName;

    /** 来源字段。 */
    private String sourceField;

    /** 指标单位。 */
    private String unit;

    /** 数据类型。 */
    private String dataType;

    /** 指标值换算表达式(SpEL)，变量value为原始值。 */
    private String convertExpr;

    /** 最小合法值。 */
    private Double minValue;

    /** 最大合法值。 */
    private Double maxValue;

    /** 展示顺序。 */
    private Integer displayOrder;

    /** 是否参与预警，0是，1否。 */
    private String warningEnabled;

    /** 是否在弹窗展示，0是，1否。 */
    private String popupVisible;

    /** 是否在看板展示，0是，1否。 */
    private String dashboardVisible;

    /** 是否记录历史数据，0是，1否。 */
    private String historyEnabled;

    /** 状态，0启用，1禁用。 */
    private String status;

    /** 备注。 */
    private String remark;
}

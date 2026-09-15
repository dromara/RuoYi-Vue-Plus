package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWaterQualityWarningParam;

import java.io.Serial;
import java.io.Serializable;

/**
 * 水质报警规则算法参数视图对象 gis_water_quality_warning_param。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWaterQualityWarningParam.class)
public class GisWaterQualityWarningParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 参数ID。 */
    private Long paramId;
    /** 指标编码，{@code *} 表示全局参数。 */
    private String metricCode;
    /** 指标名称（非表字段，由 Service 回填）。 */
    private String metricName;
    /** 参数键。 */
    private String paramKey;
    /** 参数中文名。 */
    private String paramName;
    /** 参数值。 */
    private String paramValue;
    /** 值类型：DOUBLE / INT。 */
    private String valueType;
    /**
     * 出厂默认值（非表字段，由 Service 按键回填）。
     *
     * <p>列表里展示默认值，运维才能一眼看出哪些参数被改过、偏离了多少。</p>
     */
    private Double defaultValue;
    /** 是否与出厂默认值不同（非表字段）。 */
    private Boolean customized;
    /** 备注。 */
    private String remark;
}

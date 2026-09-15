package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisWaterQualityWarningParam;

import java.io.Serial;
import java.io.Serializable;

/**
 * 水质报警规则算法参数业务对象 gis_water_quality_warning_param。
 *
 * <p>只允许修改参数值：键、指标作用域与值类型是算法的结构，改它们等于换了一套算法，
 * 应由开发侧通过增量脚本处理，不开放给运维在界面上改。</p>
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWaterQualityWarningParam.class, reverseConvertGenerate = false)
public class GisWaterQualityWarningParamBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 参数ID。 */
    @NotNull(message = "参数ID不能为空", groups = {EditGroup.class})
    private Long paramId;
    /** 参数值。 */
    @NotBlank(message = "参数值不能为空", groups = {EditGroup.class})
    private String paramValue;
    /** 备注。 */
    private String remark;
}

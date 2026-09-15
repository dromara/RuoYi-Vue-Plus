package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 水质报警规则算法参数对象 gis_water_quality_warning_param。
 *
 * <p>《水质报警规则》里的标定值改由本表承载，表值覆盖
 * {@code GisWaterQualityAlgorithmParams} 的出厂默认值，改参数不需要改代码也不需要重启。</p>
 *
 * <p><b>为什么用「一参数一行」而不是「一列一参数」</b>：规则文档后续很可能再补口径
 * （例如给电导率单独加一个回看点），一参数一行意味着新增参数只需插一行数据，
 * 不必改表结构、不必改实体、不必改管理端表单。代价是取值时要做一次类型转换，
 * 由 {@link #getParamValue()} 与 {@code value_type} 共同约束。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_water_quality_warning_param")
public class GisWaterQualityWarningParam extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 参数ID。 */
    @TableId(value = "param_id")
    private Long paramId;
    /**
     * 指标编码，{@code *} 表示全局参数。
     *
     * <p>刻意用字面量 {@code *} 而不是 NULL：MySQL 的唯一索引把多个 NULL 视为互不相同，
     * 用 NULL 会让「全局」这一作用域失去唯一约束，可以插出重复的全局参数。</p>
     */
    private String metricCode;
    /** 参数键。 */
    private String paramKey;
    /** 参数中文名，供运维界面展示。 */
    private String paramName;
    /** 参数值，以字符串承载，由 valueType 决定解析方式。 */
    private String paramValue;
    /** 值类型：DOUBLE / INT。 */
    private String valueType;
    /** 备注，写明该参数的来源与影响。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}

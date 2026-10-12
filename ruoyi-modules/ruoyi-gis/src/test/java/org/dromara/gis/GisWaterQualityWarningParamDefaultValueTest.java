package org.dromara.gis;

import org.dromara.gis.domain.GisWaterQualityWarningParam;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;
import org.dromara.gis.service.impl.GisWaterQualityWarningParamServiceImpl;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 算法参数「出厂默认值」回填测试。
 *
 * <p>守住三件容易被误判的事：</p>
 * <ol>
 *   <li>本次新增的手动计算上限与阈值剔除下界都必须在代码默认清单里注册——否则数据库里
 *       即使有值，也会被当成「未知键」忽略，页面「出厂默认值」一列显示为空白。</li>
 *   <li>参数被运维改过之后，出厂默认值仍应回填，用于展示偏离量。</li>
 *   <li>{@code customized} 判定要能区分「默认」与「已调整」。</li>
 * </ol>
 *
 * <p>⚠️ 该行为依赖后端重启后重新加载 {@link GisWaterQualityAlgorithmParams} 的静态默认清单；
 * 只重跑 SQL 不重启进程时，新键在旧 JVM 内存里不存在，页面会表现为「参数有值但无出厂默认」。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningParamDefaultValueTest {

    /**
     * 新增的四条参数都能回填出厂默认值；改过值也不影响默认值的回填。
     *
     * @throws Exception 反射调用异常
     */
    @Test
    void newParamsExposeFactoryDefaultsEvenAfterCustomized() throws Exception {
        GisWaterQualityWarningParamServiceImpl service =
            new GisWaterQualityWarningParamServiceImpl(null, null);
        Method toVo = GisWaterQualityWarningParamServiceImpl.class.getDeclaredMethod(
            "toVo", GisWaterQualityWarningParam.class, Map.class);
        toVo.setAccessible(true);

        assertThat(defaultValueOf(toVo, service, "*", "manual_calc_max_devices", "100"))
            .isEqualTo(100D);
        assertThat(defaultValueOf(toVo, service, "*", "manual_calc_max_window_days", "365"))
            .isEqualTo(365D);
        assertThat(defaultValueOf(toVo, service, "COD", "threshold_exclude_lower_bound", "0.1"))
            .isEqualTo(0.1D);
        assertThat(defaultValueOf(toVo, service, "CONDUCTIVITY", "threshold_exclude_lower_bound", "100"))
            .isEqualTo(100D);

        GisWaterQualityWarningParamVo customized = invoke(toVo, service,
            "*", "manual_calc_max_window_days", "1");
        assertThat(customized.getDefaultValue()).as("改过值也必须能看到出厂默认值").isEqualTo(365D);
        assertThat(customized.getCustomized()).as("当前值 1 ≠ 默认 365，应判为已调整").isTrue();
    }

    /**
     * 取出厂默认值。
     *
     * @param toVo 反射方法
     * @param service 被测服务
     * @param metricCode 作用域
     * @param paramKey 参数键
     * @param paramValue 当前值
     * @return 出厂默认值
     * @throws Exception 反射调用异常
     */
    private static Double defaultValueOf(Method toVo, GisWaterQualityWarningParamServiceImpl service,
                                         String metricCode, String paramKey, String paramValue)
        throws Exception {
        return invoke(toVo, service, metricCode, paramKey, paramValue).getDefaultValue();
    }

    /**
     * 构造参数记录并调用私有的视图转换方法。
     *
     * @param toVo 反射方法
     * @param service 被测服务
     * @param metricCode 作用域
     * @param paramKey 参数键
     * @param paramValue 当前值
     * @return 视图对象
     * @throws Exception 反射调用异常
     */
    private static GisWaterQualityWarningParamVo invoke(Method toVo,
                                                        GisWaterQualityWarningParamServiceImpl service,
                                                        String metricCode, String paramKey, String paramValue)
        throws Exception {
        GisWaterQualityWarningParam param = new GisWaterQualityWarningParam();
        param.setParamId(1L);
        param.setMetricCode(metricCode);
        param.setParamKey(paramKey);
        param.setParamName(paramKey);
        param.setParamValue(paramValue);
        param.setValueType("INT");
        return (GisWaterQualityWarningParamVo) toVo.invoke(service, param,
            GisWaterQualityAlgorithmParams.defaultValues());
    }
}

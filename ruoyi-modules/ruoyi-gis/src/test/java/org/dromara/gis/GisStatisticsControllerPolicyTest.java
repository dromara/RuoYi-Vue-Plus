package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.R;
import org.dromara.gis.controller.GisStatisticsController;
import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisFacilityStatisticsVo;
import org.dromara.gis.domain.vo.GisOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineLengthStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverStatisticsVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS统计控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisStatisticsControllerPolicyTest {

    /**
     * 统计接口暴露预期只读路由、权限和返回类型。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void statisticsEndpointsExposeReadOnlyQueryContract() throws Exception {
        assertThat(GisStatisticsController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/statistics");

        assertEndpoint("enterprise", "/enterprise", GisEnterpriseStatisticsVo.class, 0);
        assertEndpoint("pipelineLength", "/pipeline-length", GisPipelineLengthStatisticsVo.class, 1);
        assertEndpoint("outfall", "/outfall", GisOutfallStatisticsVo.class, 0);
        assertEndpoint("river", "/river", GisRiverStatisticsVo.class, 0);
        assertEndpoint("facility", "/facility", GisFacilityStatisticsVo.class, 0);
    }

    /**
     * 断言单个统计接口的契约。
     *
     * @param methodName 方法名
     * @param path 路由
     * @param voType 返回视图类型
     * @param paramCount 参数个数
     * @throws Exception 反射失败时抛出
     */
    private static void assertEndpoint(String methodName, String path, Class<?> voType, int paramCount) throws Exception {
        Method method = GisStatisticsController.class.getDeclaredMethod(methodName,
            paramCount == 0 ? new Class<?>[0] : new Class<?>[] { String.class });

        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly(path);
        assertThat(method.getAnnotation(PostMapping.class)).isNull();
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:statistics:query");

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        assertThat(parameterizedReturnType.getActualTypeArguments())
            .containsExactly(voType);

        assertThat(method.getParameters()).hasSize(paramCount);
        for (int i = 0; i < paramCount; i++) {
            assertThat(method.getParameters()[i].getAnnotation(RequestParam.class)).isNotNull();
            assertThat(method.getParameters()[i].getType()).isEqualTo(String.class);
        }
    }
}

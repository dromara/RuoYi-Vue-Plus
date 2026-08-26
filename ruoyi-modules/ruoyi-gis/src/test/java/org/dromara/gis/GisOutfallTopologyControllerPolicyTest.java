package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.R;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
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
 * GIS排口上游排水户拓扑分析控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOutfallTopologyControllerPolicyTest {

    /**
     * 分析接口暴露预期只读路由、权限和参数。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void drainageUsersEndpointExposesReadOnlyQueryContract() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("drainageUsers", Long.class, String.class);

        assertThat(GisOutfallController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/outfall");
        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/topology/drainage-users");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:topology:query");
        assertThat(method.getAnnotation(PostMapping.class)).isNull();

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        assertThat(parameterizedReturnType.getActualTypeArguments())
            .containsExactly(GisOutfallDrainageUserAnalysisVo.class);

        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getAnnotation(RequestParam.class))
            .allSatisfy(requestParam -> assertThat(requestParam.required()).isFalse());
        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getName())
            .containsExactly("outfallId", "outfallCode");
    }
}

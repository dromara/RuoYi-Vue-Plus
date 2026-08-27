package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.R;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS按排水户查询排口控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOutfallByDrainageUserControllerPolicyTest {

    /**
     * 按排水户查询排口接口暴露预期只读路由、权限和参数。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void listByDrainageUserEndpointExposesReadOnlyQueryContract() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("listByDrainageUser", Long.class);

        assertThat(GisOutfallController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/outfall");
        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/drainage-user/{enterpriseId}");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:outfall:list");
        assertThat(method.getAnnotation(PostMapping.class)).isNull();

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        Type actualTypeArgument = parameterizedReturnType.getActualTypeArguments()[0];
        assertThat(actualTypeArgument).isInstanceOf(ParameterizedType.class);
        ParameterizedType listType = (ParameterizedType) actualTypeArgument;
        assertThat(listType.getRawType()).isEqualTo(List.class);
        assertThat(listType.getActualTypeArguments()).containsExactly(GisOutfallVo.class);

        assertThat(method.getParameters()).hasSize(1);
        assertThat(method.getParameters()[0].getAnnotation(PathVariable.class)).isNotNull();
        assertThat(method.getParameters()[0].getName()).isEqualTo("enterpriseId");
        assertThat(method.getParameters()[0].getType()).isEqualTo(Long.class);
    }
}

package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.R;
import org.dromara.gis.domain.vo.GisStateConfirmationAdapterVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS状态确认适配器列表接口契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisStateConfirmationAdapterControllerPolicyTest {

    /**
     * 状态确认适配器列表接口暴露预期只读路由、权限和返回类型。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void listEndpointExposesReadOnlyAdapterMetadataContract() throws Exception {
        Method method = GisStateConfirmationAdapterController.class.getDeclaredMethod(
            "list", String.class, String.class);

        assertThat(GisStateConfirmationAdapterController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/state-confirmation-adapter");
        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/list");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:deviceControlAction:list");
        assertThat(method.getAnnotation(PostMapping.class)).isNull();

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        Type actualTypeArgument = parameterizedReturnType.getActualTypeArguments()[0];
        assertThat(actualTypeArgument).isInstanceOf(ParameterizedType.class);
        ParameterizedType listType = (ParameterizedType) actualTypeArgument;
        assertThat(listType.getRawType()).isEqualTo(List.class);
        assertThat(listType.getActualTypeArguments())
            .containsExactly(GisStateConfirmationAdapterVo.class);

        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getAnnotation(RequestParam.class))
            .allSatisfy(requestParam -> assertThat(requestParam.required()).isFalse());
        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getName())
            .containsExactly("name", "code");
    }
}

package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.domain.bo.GisOutfallTopologyResultBo;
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

    /**
     * 结果列表接口暴露预期只读路由、权限和分页返回类型。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void topologyResultListEndpointExpectsQueryPermissionAndPageResult() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("topologyResultList",
            GisOutfallTopologyResultBo.class, PageQuery.class);

        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/topology/result/list");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:topology:query");
        assertThat(method.getAnnotation(PostMapping.class)).isNull();

        Type returnType = method.getGenericReturnType();
        assertThat(returnType).isInstanceOf(ParameterizedType.class);
        ParameterizedType parameterizedReturnType = (ParameterizedType) returnType;
        assertThat(parameterizedReturnType.getRawType()).isEqualTo(R.class);
        assertThat(parameterizedReturnType.getActualTypeArguments()).hasSize(1);
        Type listType = parameterizedReturnType.getActualTypeArguments()[0];
        assertThat(listType).isInstanceOf(ParameterizedType.class);
        assertThat(((ParameterizedType) listType).getRawType()).isEqualTo(PageResult.class);
    }

    /**
     * 结果详情接口暴露预期只读路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void topologyResultDetailEndpointExpectsQueryPermission() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("topologyResultDetail", Long.class);

        assertThat(method.getAnnotation(GetMapping.class).value())
            .containsExactly("/topology/result/{outfallId}");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:topology:query");
        assertThat(method.getAnnotation(PostMapping.class)).isNull();
    }

    /**
     * 全量重算接口暴露预期路由、权限和入参。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void recomputeAllEndpointExpectsRecomputePermission() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("recomputeAll", Boolean.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
            .containsExactly("/topology/recompute");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:topology:recompute");
        assertThat(method.getAnnotation(GetMapping.class)).isNull();
        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getName())
            .containsExactly("force");
    }

    /**
     * 单排口重算接口暴露预期路由、权限和入参。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void recomputeOneEndpointExpectsRecomputePermissionAndOutfallId() throws Exception {
        Method method = GisOutfallController.class.getDeclaredMethod("recomputeOne", Long.class);

        assertThat(method.getAnnotation(PostMapping.class).value())
            .containsExactly("/topology/recompute/{outfallId}");
        assertThat(method.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:topology:recompute");
        assertThat(method.getAnnotation(GetMapping.class)).isNull();
        assertThat(method.getParameters())
            .extracting(parameter -> parameter.getName())
            .containsExactly("outfallId");
    }
}

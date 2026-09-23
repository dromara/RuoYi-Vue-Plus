package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.bo.GisVideoChannelBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS设备类模块状态修改接口契约测试：必须有独立的 {@code PUT /status} 且不带分组校验，
 * 否则列表开关切换会被全量修改的必填约束拦截。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisCrudStatusEndpointPolicyTest {

    @Test
    void deviceMetricConfigExposesStatusEndpointWithoutGroupValidation() throws Exception {
        assertStatusEndpoint(
            GisDeviceMetricConfigController.class,
            "status",
            "/gis/device-metric-config",
            GisDeviceMetricConfigBo.class,
            "gis:deviceMetricConfig:edit");
    }

    @Test
    void deviceAccessConfigExposesStatusEndpointWithoutGroupValidation() throws Exception {
        assertStatusEndpoint(
            GisDeviceAccessConfigController.class,
            "status",
            "/gis/device-access-config",
            GisDeviceAccessConfigBo.class,
            "gis:deviceAccessConfig:edit");
    }

    @Test
    void deviceCollectTaskExposesStatusEndpointWithoutGroupValidation() throws Exception {
        assertStatusEndpoint(
            GisDeviceCollectTaskController.class,
            "status",
            "/gis/device-collect-task",
            GisDeviceCollectTaskBo.class,
            "gis:deviceCollectTask:edit");
    }

    @Test
    void videoChannelExposesStatusEndpointWithoutGroupValidation() throws Exception {
        assertStatusEndpoint(
            GisVideoChannelController.class,
            "status",
            "/gis/video-channel",
            GisVideoChannelBo.class,
            "gis:videoChannel:edit");
    }

    /**
     * 断言状态接口采用既有形态：PUT /status、仅接收完整业务对象以便复用主键与状态字段、无分组校验。
     */
    private void assertStatusEndpoint(Class<?> controllerClass, String methodName, String rootPath,
                                      Class<?> boClass, String permission) throws Exception {
        Method method = controllerClass.getDeclaredMethod(methodName, boClass);

        assertThat(controllerClass.getAnnotation(RequestMapping.class).value()).containsExactly(rootPath);
        assertThat(method.getAnnotation(PutMapping.class).value()).containsExactly("/status");
        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly(permission);
        assertThat(method.getParameters()[0].getAnnotation(RequestBody.class)).isNotNull();
        // 带 @Validated 会套用 EditGroup 的必填约束，开关只提交主键与状态时必然被拒
        assertThat(method.getAnnotation(Validated.class)).isNull();
        assertThat(method.getParameterAnnotations()[0]).noneMatch(annotation -> annotation instanceof Validated);
    }
}

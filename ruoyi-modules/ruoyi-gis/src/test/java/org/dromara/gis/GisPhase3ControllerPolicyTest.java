package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisDeviceAccessConfigController;
import org.dromara.gis.controller.GisDeviceCollectTaskController;
import org.dromara.gis.controller.GisDeviceMetricConfigController;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期控制器契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3ControllerPolicyTest {

    /**
     * 配置类控制器暴露预期路由和权限。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void configurationControllersExposeExpectedRoutesAndPermissions() throws Exception {
        assertController(GisDeviceAccessConfigController.class, GisDeviceAccessConfigBo.class,
            "/gis/device-access-config", "gis:device-access-config:list");
        assertController(GisDeviceMetricConfigController.class, GisDeviceMetricConfigBo.class,
            "/gis/device-metric-config", "gis:device-metric-config:list");
        assertController(GisDeviceCollectTaskController.class, GisDeviceCollectTaskBo.class,
            "/gis/device-collect-task", "gis:device-collect-task:list");

        Method test = GisDeviceAccessConfigController.class.getDeclaredMethod("test", Long.class);
        assertThat(test.getAnnotation(PostMapping.class).value()).containsExactly("/{configId}/test");
        assertThat(test.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:device-access-config:test");

        Method run = GisDeviceCollectTaskController.class.getDeclaredMethod("run", Long.class);
        assertThat(run.getAnnotation(PostMapping.class).value()).containsExactly("/{taskId}/run");
        assertThat(run.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:device-collect-task:run");
    }

    /**
     * 校验控制器基础路由和列表权限。
     *
     * @param controllerClass 控制器类型
     * @param boClass BO类型
     * @param path 控制器路径
     * @param listPermission 列表权限
     * @throws Exception 反射失败时抛出
     */
    private void assertController(Class<?> controllerClass, Class<?> boClass, String path, String listPermission) throws Exception {
        assertThat(controllerClass.getAnnotation(RequestMapping.class).value()).containsExactly(path);
        Method list = controllerClass.getDeclaredMethod(
            "list",
            boClass,
            org.dromara.common.mybatis.core.page.PageQuery.class
        );
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly(listPermission);
    }
}

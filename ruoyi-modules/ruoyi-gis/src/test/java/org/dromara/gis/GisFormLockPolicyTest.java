package org.dromara.gis;

import org.dromara.gis.controller.GisDeviceBindController;
import org.dromara.gis.controller.GisEmergencyPoolController;
import org.dromara.gis.controller.GisEnterpriseController;
import org.dromara.gis.controller.GisHydraulicFacilityController;
import org.dromara.gis.controller.GisMapLayerConfigController;
import org.dromara.gis.controller.GisMarkerController;
import org.dromara.gis.controller.GisMonitorDeviceController;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.controller.GisPipelineController;
import org.dromara.gis.controller.GisPipelineNodeController;
import org.dromara.gis.controller.GisRiverController;
import org.dromara.gis.controller.GisTopologyEdgeController;
import org.dromara.system.service.ISysFormLockService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PutMapping;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 表单编辑锁接入策略测试。
 */
@Tag("local")
@Tag("dev")
class GisFormLockPolicyTest {

    private static final List<ControllerLockPolicy> CONTROLLER_POLICIES = List.of(
        new ControllerLockPolicy(GisEnterpriseController.class, "gis:enterprise", "bo.getEnterpriseId()"),
        new ControllerLockPolicy(GisRiverController.class, "gis:river", "bo.getRiverId()"),
        new ControllerLockPolicy(GisPipelineController.class, "gis:pipeline", "bo.getPipelineId()"),
        new ControllerLockPolicy(GisPipelineNodeController.class, "gis:pipeline-node", "bo.getNodeId()"),
        new ControllerLockPolicy(GisOutfallController.class, "gis:outfall", "bo.getOutfallId()"),
        new ControllerLockPolicy(GisEmergencyPoolController.class, "gis:emergency-pool", "bo.getPoolId()"),
        new ControllerLockPolicy(GisHydraulicFacilityController.class, "gis:hydraulic-facility", "bo.getFacilityId()"),
        new ControllerLockPolicy(GisMonitorDeviceController.class, "gis:monitor-device", "bo.getDeviceId()"),
        new ControllerLockPolicy(GisMarkerController.class, "gis:marker", "bo.getMarkerId()"),
        new ControllerLockPolicy(GisTopologyEdgeController.class, "gis:topology-edge", "bo.getEdgeId()"),
        new ControllerLockPolicy(GisMapLayerConfigController.class, "gis:map-layer", "bo.getLayerId()")
    );

    @Test
    void gisEditControllersDeclareFormLockServiceAndValidateOwnedLockBeforeUpdate() throws Exception {
        for (ControllerLockPolicy policy : CONTROLLER_POLICIES) {
            assertFormLockField(policy.controllerClass());
            Method editMethod = findPlainPutEditMethod(policy.controllerClass());
            assertOwnedCheckBeforeUpdate(policy, editMethod);
        }
    }

    @Test
    void deviceBindControllerDoesNotExposePlainPutEditEndpoint() {
        assertThat(findPlainPutMethod(GisDeviceBindController.class)).isNull();
    }

    private static void assertFormLockField(Class<?> controllerClass) throws NoSuchFieldException {
        Field field = controllerClass.getDeclaredField("formLockService");
        assertThat(field.getType()).isEqualTo(ISysFormLockService.class);
    }

    private static Method findPlainPutEditMethod(Class<?> controllerClass) {
        Method method = findPlainPutMethod(controllerClass);
        assertThat(method)
            .as("%s 应声明空路径 @PutMapping() 普通编辑方法", controllerClass.getSimpleName())
            .isNotNull();
        return method;
    }

    private static Method findPlainPutMethod(Class<?> controllerClass) {
        for (Method method : controllerClass.getDeclaredMethods()) {
            PutMapping putMapping = method.getAnnotation(PutMapping.class);
            if (putMapping != null && putMapping.value().length == 0) {
                return method;
            }
        }
        return null;
    }

    private static void assertOwnedCheckBeforeUpdate(ControllerLockPolicy policy, Method editMethod) throws IOException {
        String source = Files.readString(resolveSourcePath(policy.controllerClass()));
        String methodBody = extractMethodBody(source, editMethod);
        String normalizedBody = normalizeWhitespace(methodBody);
        String expectedCheck = normalizeWhitespace(
            "formLockService.checkOwned(\"" + policy.bizType() + "\", String.valueOf(" + policy.bizIdExpression() + "))"
        );
        String expectedUpdateCall = "updateByBo(bo)";

        int checkIndex = normalizedBody.indexOf(expectedCheck);
        int updateIndex = normalizedBody.indexOf(expectedUpdateCall);

        assertThat(checkIndex)
            .as("%s 普通编辑方法应调用 %s", policy.controllerClass().getSimpleName(), expectedCheck)
            .isGreaterThanOrEqualTo(0);
        assertThat(updateIndex)
            .as("%s 普通编辑方法应调用 %s", policy.controllerClass().getSimpleName(), expectedUpdateCall)
            .isGreaterThan(checkIndex);
    }

    private static Path resolveSourcePath(Class<?> controllerClass) {
        return Path.of("src/main/java")
            .resolve(controllerClass.getName().replace('.', '/') + ".java");
    }

    private static String extractMethodBody(String source, Method method) {
        String signature = "public R<Void> " + method.getName() + "(";
        int signatureIndex = source.indexOf(signature);
        assertThat(signatureIndex)
            .as("%s 源码中应存在方法签名 %s", method.getDeclaringClass().getSimpleName(), signature)
            .isGreaterThanOrEqualTo(0);

        int bodyStart = source.indexOf('{', signatureIndex);
        assertThat(bodyStart)
            .as("%s 方法体起始大括号应存在", signature)
            .isGreaterThanOrEqualTo(0);

        int depth = 0;
        for (int index = bodyStart; index < source.length(); index++) {
            char current = source.charAt(index);
            if (current == '{') {
                depth++;
            } else if (current == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(bodyStart + 1, index);
                }
            }
        }

        throw new AssertionError("未能解析方法体: " + signature);
    }

    private static String normalizeWhitespace(String value) {
        return value.replaceAll("\\s+", "");
    }

    private record ControllerLockPolicy(Class<?> controllerClass, String bizType, String bizIdExpression) {
    }
}

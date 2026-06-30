package org.dromara.gis;

import org.dromara.gis.controller.GisDeviceBindController;
import org.dromara.gis.controller.GisEmergencyPoolController;
import org.dromara.gis.controller.GisEnterpriseController;
import org.dromara.gis.controller.GisHydraulicFacilityController;
import org.dromara.gis.controller.GisMarkerController;
import org.dromara.gis.controller.GisMonitorDeviceController;
import org.dromara.gis.controller.GisOutfallController;
import org.dromara.gis.controller.GisPipelineController;
import org.dromara.gis.controller.GisPipelineNodeController;
import org.dromara.gis.controller.GisRiverController;
import org.dromara.system.service.ISysFormLockService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 表单编辑锁接入策略测试。
 */
@Tag("local")
@Tag("dev")
class GisFormLockPolicyTest {

    @Test
    void gisEditControllersInjectFormLockService() throws Exception {
        for (Class<?> controllerClass : List.of(
            GisEnterpriseController.class,
            GisRiverController.class,
            GisPipelineController.class,
            GisPipelineNodeController.class,
            GisOutfallController.class,
            GisEmergencyPoolController.class,
            GisHydraulicFacilityController.class,
            GisMonitorDeviceController.class,
            GisMarkerController.class
        )) {
            Field field = controllerClass.getDeclaredField("formLockService");
            assertThat(field.getType()).isEqualTo(ISysFormLockService.class);
        }
    }

    @Test
    void deviceBindControllerDoesNotExposePlainPutEditEndpoint() {
        boolean hasPlainPut = false;
        for (Method method : GisDeviceBindController.class.getDeclaredMethods()) {
            PutMapping putMapping = method.getAnnotation(PutMapping.class);
            if (putMapping != null && putMapping.value().length == 0) {
                hasPlainPut = true;
                break;
            }
        }
        assertThat(hasPlainPut).isFalse();
    }
}

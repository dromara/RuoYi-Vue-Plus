package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisInspectionRecordController;
import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS检测记录接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisInspectionRecordPolicyTest {

    @Test
    void controllerUsesExpectedRoutesAndPermissions() throws Exception {
        assertThat(GisInspectionRecordController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/gis/inspection-record");

        Method query = GisInspectionRecordController.class
            .getDeclaredMethod("queryByBiz", GisInspectionBizTypeEnum.class, Long.class);
        assertThat(query.getAnnotation(GetMapping.class).value())
            .containsExactly("/by-biz");
        assertThat(query.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:inspectionRecord:query");
        assertThat(query.getParameterTypes()[0]).isEqualTo(GisInspectionBizTypeEnum.class);
        assertThat(query.getParameters()[0].getAnnotation(RequestParam.class).value()).isEqualTo("bizType");
        assertThat(query.getParameters()[1].getAnnotation(RequestParam.class).value()).isEqualTo("bizId");

        Method add = GisInspectionRecordController.class.getDeclaredMethod("add", GisInspectionRecordBo.class);
        assertThat(add.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:inspectionRecord:add");
        Method edit = GisInspectionRecordController.class.getDeclaredMethod("edit", GisInspectionRecordBo.class);
        assertThat(edit.getAnnotation(SaCheckPermission.class).value())
            .containsExactly("gis:inspectionRecord:edit");
    }

    @Test
    void serviceExposesOneRecordContracts() throws Exception {
        assertThat(IGisInspectionRecordService.class
            .getDeclaredMethod("queryByBiz", String.class, Long.class).getReturnType().getSimpleName())
            .isEqualTo("GisInspectionRecordVo");
        assertThat(IGisInspectionRecordService.class
            .getDeclaredMethod("insertByBo", GisInspectionRecordBo.class).getReturnType()).isEqualTo(Boolean.class);
        assertThat(IGisInspectionRecordService.class
            .getDeclaredMethod("updateByBo", GisInspectionRecordBo.class).getReturnType()).isEqualTo(Boolean.class);
        assertThat(IGisInspectionRecordService.class
            .getDeclaredMethod("deleteByIds", Collection.class).getReturnType()).isEqualTo(Boolean.class);
    }
}

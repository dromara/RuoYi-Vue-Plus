package org.dromara.gis;

import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 导入模板列与必填标记约束测试。
 * <p>导入模板由 BO 的 {@code @ExcelProperty} 生成，必填列由 {@code @ExcelRequired} 标红并输出批注，
 * 这里保证「必填字段一定有列、必填列一定有标记、临时字段不会漏成英文列」。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisExcelTemplateRequiredPolicyTest {

    private static final Map<Class<?>, List<String>> REQUIRED_HEADERS = requiredHeaders();

    @Test
    void requiredFieldsOwnTemplateColumns() {
        REQUIRED_HEADERS.forEach((template, headers) -> {
            List<String> columns = templateColumns(template);
            assertThat(columns)
                .as("%s 的必填字段必须出现在模板列中", template.getSimpleName())
                .containsAll(headers);
        });
    }

    @Test
    void requiredColumnsAreMarked() {
        REQUIRED_HEADERS.forEach((template, headers) ->
            assertThat(requiredColumns(template))
                .as("%s 的必填列必须加 @ExcelRequired 才能在模板中体现", template.getSimpleName())
                .containsExactlyInAnyOrderElementsOf(headers));
    }

    @Test
    void noFieldFallsBackToEnglishColumn() {
        REQUIRED_HEADERS.keySet().forEach(template -> {
            for (Field field : template.getDeclaredFields()) {
                if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                assertThat(field.isAnnotationPresent(ExcelProperty.class) || field.isAnnotationPresent(ExcelIgnore.class))
                    .as("%s.%s 必须以 @ExcelProperty 声明表头或加 @ExcelIgnore 排除，否则模板会出现英文列",
                        template.getSimpleName(), field.getName())
                    .isTrue();
            }
        });
    }

    private static Map<Class<?>, List<String>> requiredHeaders() {
        Map<Class<?>, List<String>> headers = new LinkedHashMap<>();
        headers.put(GisEnterpriseBo.class, List.of("排水户名称"));
        headers.put(GisRiverBo.class, List.of("河道名称"));
        headers.put(GisOutfallBo.class, List.of("排口名称", "节点编号"));
        headers.put(GisHydraulicFacilityBo.class, List.of("设施名称"));
        headers.put(GisEmergencyPoolBo.class, List.of("应急池名称"));
        headers.put(GisMonitorDeviceBo.class, List.of("设备名称", "设备品牌", "设备型号"));
        headers.put(GisDeviceBindBo.class, List.of("设备ID", "绑定对象类型", "绑定对象ID"));
        headers.put(GisPipelineBo.class, List.of("管网名称", "起点节点编号", "终点节点编号"));
        headers.put(PipelineNodeExcelBo.class, List.of("物探点号"));
        return headers;
    }

    private static List<String> templateColumns(Class<?> template) {
        List<String> columns = new ArrayList<>();
        for (Field field : template.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            ExcelProperty property = field.getAnnotation(ExcelProperty.class);
            if (property != null && property.value().length > 0) {
                columns.add(property.value()[0]);
            }
        }
        return columns;
    }

    private static List<String> requiredColumns(Class<?> template) {
        List<String> columns = new ArrayList<>();
        for (Field field : template.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || !field.isAnnotationPresent(ExcelRequired.class)) {
                continue;
            }
            ExcelProperty property = field.getAnnotation(ExcelProperty.class);
            if (property != null && property.value().length > 0) {
                columns.add(property.value()[0]);
            }
        }
        return columns;
    }
}

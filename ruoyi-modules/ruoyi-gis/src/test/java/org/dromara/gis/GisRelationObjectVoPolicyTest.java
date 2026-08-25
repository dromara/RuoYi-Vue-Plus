package org.dromara.gis;

import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.excel.convert.GisTargetObjectExcelConverter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS关联对象响应VO字段策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisRelationObjectVoPolicyTest {

    @Test
    void relationObjectFieldsUseActualVoTypesAndAreNotExcelFields() throws NoSuchFieldException {
        assertRelationField(GisOutfallVo.class, "target", Object.class);
        assertRelationField(GisEmergencyPoolVo.class, "enterprise", GisEnterpriseVo.class);
        assertRelationField(GisHydraulicFacilityVo.class, "river", GisRiverVo.class);
        assertRelationField(GisPipelineVo.class, "startNode", GisPipelineNodeVo.class);
        assertRelationField(GisPipelineVo.class, "endNode", GisPipelineNodeVo.class);
        assertNoField(GisPipelineNodeVo.class, "pipeline");
        assertRelationField(GisDeviceBindVo.class, "device", GisMonitorDeviceVo.class);
        assertRelationField(GisDeviceBindVo.class, "target", Object.class);
    }

    @Test
    void relationExportFieldsUseNamesAndKeepImportFieldsAsIds() throws NoSuchFieldException {
        assertExportNameField(GisOutfallVo.class, "targetId", "targetName", "所属对象");
        assertExportNameField(GisEmergencyPoolVo.class, "enterpriseId", "enterpriseName", "所属排水户");
        assertExportNameField(GisHydraulicFacilityVo.class, "riverId", "riverName", "所属河道");
        assertExportNameField(GisPipelineVo.class, "startNodeId", "startNodeName", "起点节点");
        assertExportNameField(GisPipelineVo.class, "endNodeId", "endNodeName", "终点节点");
        assertNoField(GisPipelineNodeVo.class, "pipelineId");
        assertNoField(GisPipelineNodeVo.class, "pipelineName");
        assertExportNameField(GisDeviceBindVo.class, "deviceId", "deviceName", "设备");
        assertExportNameField(GisDeviceBindVo.class, "targetId", "targetName", "绑定对象");

        assertImportNameToIdField(GisOutfallBo.class, "targetId", "所属对象");
        assertImportIdField(GisEmergencyPoolBo.class, "enterpriseId", "所属排水户ID");
        assertImportIdField(GisHydraulicFacilityBo.class, "riverId", "所属河道ID");
        assertNoField(GisPipelineNodeBo.class, "pipelineId");
        assertImportIdField(GisDeviceBindBo.class, "deviceId", "设备ID");
        assertImportIdField(GisDeviceBindBo.class, "targetId", "绑定对象ID");
    }

    private static void assertNoField(Class<?> clazz, String fieldName) {
        assertThatThrownBy(() -> clazz.getDeclaredField(fieldName))
            .isInstanceOf(NoSuchFieldException.class);
    }

    private static void assertRelationField(Class<?> voClass, String fieldName, Class<?> expectedType)
            throws NoSuchFieldException {
        var field = voClass.getDeclaredField(fieldName);
        assertThat(field.getType()).isEqualTo(expectedType);
        assertThat(field.getAnnotation(ExcelProperty.class)).isNull();
        assertThat(field.getAnnotation(ExcelIgnore.class)).isNotNull();
    }

    private static void assertExportNameField(
        Class<?> voClass,
        String idFieldName,
        String nameFieldName,
        String expectedHeader
    ) throws NoSuchFieldException {
        var idField = voClass.getDeclaredField(idFieldName);
        var nameField = voClass.getDeclaredField(nameFieldName);
        assertThat(idField.getAnnotation(ExcelIgnore.class)).isNotNull();
        assertThat(idField.getAnnotation(ExcelProperty.class)).isNull();
        assertThat(nameField.getAnnotation(ExcelProperty.class).value()).containsExactly(expectedHeader);
    }

    private static void assertImportIdField(
        Class<?> boClass,
        String idFieldName,
        String expectedHeader
    ) throws NoSuchFieldException {
        var idField = boClass.getDeclaredField(idFieldName);
        assertThat(idField.getAnnotation(ExcelIgnore.class)).isNull();
        assertThat(idField.getAnnotation(ExcelProperty.class).value()).containsExactly(expectedHeader);
    }

    private static void assertImportNameToIdField(
        Class<?> boClass,
        String idFieldName,
        String expectedHeader
    ) throws NoSuchFieldException {
        var idField = boClass.getDeclaredField(idFieldName);
        assertThat(idField.getAnnotation(ExcelIgnore.class)).isNull();
        ExcelProperty property = idField.getAnnotation(ExcelProperty.class);
        assertThat(property.value()).containsExactly(expectedHeader);
        assertThat(property.converter()).isEqualTo(GisTargetObjectExcelConverter.class);
    }
}

package org.dromara.gis;

import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisDeviceBindStatusEnum;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.enums.GisDeviceProtocolTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisEmergencyPoolAvailableStatusEnum;
import org.dromara.gis.enums.GisEmergencyPoolOwnerTypeEnum;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisHydraulicFacilityTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisOutfallDischargeTypeEnum;
import org.dromara.gis.enums.GisOutfallTypeEnum;
import org.dromara.gis.enums.GisPipelineMaterialEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 枚举类型约束测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisEnumTypePolicyTest {

    @Test
    void gisEnumLikeFieldsHaveDedicatedEnums() {
        assertEnumContract(GisCommonStatusEnum.class);
        assertEnumContract(GisOutfallTypeEnum.class);
        assertEnumContract(GisOutfallDischargeTypeEnum.class);
        assertEnumContract(GisEmergencyPoolOwnerTypeEnum.class);
        assertEnumContract(GisEmergencyPoolAvailableStatusEnum.class);
        assertEnumContract(GisHydraulicFacilityTypeEnum.class);
        assertEnumContract(GisPipelineMaterialEnum.class);
        assertEnumContract(GisPipelineTypeEnum.class);
        assertEnumContract(GisPipelineNodeTypeEnum.class);
        assertEnumContract(GisAttachmentBizTypeEnum.class);
        assertEnumContract(GisMapBizTypeEnum.class);
        assertEnumContract(GisDeviceTypeEnum.class);
        assertEnumContract(GisDeviceProtocolTypeEnum.class);
        assertEnumContract(GisDeviceHealthStatusEnum.class);
        assertEnumContract(GisDeviceBindTargetTypeEnum.class);
        assertEnumContract(GisDeviceBindStatusEnum.class);
    }

    @Test
    void gisEnumsDoNotExposeStaticCodeConstants() throws IOException {
        Path enumRoot = Path.of("").toAbsolutePath().resolve("src/main/java/org/dromara/gis/enums");

        List<String> offenders = Files.walk(enumRoot)
            .filter(Files::isRegularFile)
            .filter(path -> path.toString().endsWith("Enum.java"))
            .filter(path -> contains(path, "public static final String") && contains(path, "_CODE"))
            .map(enumRoot::relativize)
            .map(Path::toString)
            .toList();

        assertThat(offenders).isEmpty();
    }

    @Test
    void gisServicesUseEnumCodesInsteadOfLocalFeatureTypeConstants() throws IOException {
        Path serviceRoot = Path.of("").toAbsolutePath().resolve("src/main/java/org/dromara/gis/service/impl");

        List<String> offenders = Files.walk(serviceRoot)
            .filter(Files::isRegularFile)
            .filter(path -> path.toString().endsWith(".java"))
            .filter(path -> contains(path, "FEATURE_TYPE_") || contains(path, "FEATURE_"))
            .map(serviceRoot::relativize)
            .map(Path::toString)
            .toList();

        assertThat(offenders).isEmpty();
    }

    private void assertEnumContract(Class<? extends Enum<?>> enumClass) {
        assertThat(enumClass.getEnumConstants()).isNotEmpty();
        assertThat(hasNoArgumentMethod(enumClass, "getCode", String.class)).isTrue();
        assertThat(hasNoArgumentMethod(enumClass, "getInfo", String.class)).isTrue();
    }

    private boolean hasNoArgumentMethod(Class<?> clazz, String methodName, Class<?> returnType) {
        try {
            Method method = clazz.getMethod(methodName);
            return method.getReturnType().equals(returnType);
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private boolean contains(Path path, String keyword) {
        try {
            return Files.readString(path).contains(keyword);
        } catch (IOException e) {
            throw new IllegalStateException("读取文件失败: " + path, e);
        }
    }
}

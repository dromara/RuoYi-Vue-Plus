package org.dromara.gis;

import org.dromara.gis.enums.GisArchiveCategoryEnum;
import org.dromara.gis.enums.GisArchiveTargetTypeEnum;
import org.dromara.gis.enums.GisArchiveVisibleScopeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisCoordinateSystemEnum;
import org.dromara.gis.enums.GisDeleteFlagEnum;
import org.dromara.gis.enums.GisEmergencyPoolAvailableStatusEnum;
import org.dromara.gis.enums.GisEmergencyPoolTypeEnum;
import org.dromara.gis.enums.GisFeatureTypeEnum;
import org.dromara.gis.enums.GisFlagEnum;
import org.dromara.gis.enums.GisLayerCategoryEnum;
import org.dromara.gis.enums.GisLegendTypeEnum;
import org.dromara.gis.enums.GisOutfallDischargeTypeEnum;
import org.dromara.gis.enums.GisOutfallTypeEnum;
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
        assertEnumContract(GisArchiveCategoryEnum.class);
        assertEnumContract(GisArchiveTargetTypeEnum.class);
        assertEnumContract(GisArchiveVisibleScopeEnum.class);
        assertEnumContract(GisCommonStatusEnum.class);
        assertEnumContract(GisCoordinateSystemEnum.class);
        assertEnumContract(GisDeleteFlagEnum.class);
        assertEnumContract(GisEmergencyPoolAvailableStatusEnum.class);
        assertEnumContract(GisEmergencyPoolTypeEnum.class);
        assertEnumContract(GisFeatureTypeEnum.class);
        assertEnumContract(GisFlagEnum.class);
        assertEnumContract(GisLayerCategoryEnum.class);
        assertEnumContract(GisLegendTypeEnum.class);
        assertEnumContract(GisOutfallDischargeTypeEnum.class);
        assertEnumContract(GisOutfallTypeEnum.class);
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

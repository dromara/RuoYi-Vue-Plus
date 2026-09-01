package org.dromara.gis;

import org.dromara.gis.enums.GisDrainageUserLevelEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排水户等级后端契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDrainageUserLevelContractTest {

    @Test
    void backendModelsAndSqlExposeDrainageUserLevel() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        String entity = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/GisEnterprise.java"));
        String bo = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java"));
        String vo = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java"));
        String mapper = Files.readString(root.resolve("src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java"));
        String statistics = Files.readString(root.resolve("src/main/java/org/dromara/gis/service/impl/GisStatisticsServiceImpl.java"));
        String gisSql = Files.readString(Path.of("").toAbsolutePath().getParent().getParent().resolve("script/sql/gis.sql"));

        assertThat(entity).contains("private String drainageUserLevel;");
        assertThat(bo).contains("@ExcelDictFormat(dictType = \"gis_drainage_user_level\")")
            .contains("private String drainageUserLevel;");
        assertThat(vo).contains("@ExcelDictFormat(dictType = \"gis_drainage_user_level\")")
            .contains("private String drainageUserLevel;");
        assertThat(mapper).contains("countByDrainageUserLevelExcludingType")
            .contains("drainage_user_level = #{drainageUserLevel}")
            .contains("enterprise_type != #{excludeType}");
        assertThat(statistics).contains("countByDrainageUserLevelExcludingType(")
            .contains("GisDrainageUserLevelEnum.NORMAL.getCode()")
            .contains("GisDrainageUserLevelEnum.KEY.getCode()");
        assertThat(gisSql).contains("drainage_user_level")
            .contains("'gis_drainage_user_level'");
    }

    @Test
    void drainageUserLevelEnumCoversNormalAndKey() {
        assertThat(GisDrainageUserLevelEnum.isValid("NORMAL")).isTrue();
        assertThat(GisDrainageUserLevelEnum.isValid("KEY")).isTrue();
        assertThat(GisDrainageUserLevelEnum.isValid("UNKNOWN")).isFalse();
        assertThat(GisDrainageUserLevelEnum.NORMAL.getInfo()).isEqualTo("一般");
        assertThat(GisDrainageUserLevelEnum.KEY.getInfo()).isEqualTo("重点");
    }
}

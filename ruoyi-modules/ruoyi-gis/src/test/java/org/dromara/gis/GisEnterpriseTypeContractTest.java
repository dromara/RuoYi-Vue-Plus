package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排水户类型后端契约测试。
 */
@Tag("local")
@Tag("dev")
class GisEnterpriseTypeContractTest {

    @Test
    void backendModelsAndServiceExposeDrainageUserType() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        String entity = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/GisEnterprise.java"));
        String bo = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java"));
        String vo = Files.readString(root.resolve("src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java"));
        String service = Files.readString(root.resolve("src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java"));

        assertThat(entity).contains("private String enterpriseType;");
        assertThat(bo).contains("@ExcelDictFormat(dictType = \"gis_enterprise_type\")")
            .contains("private String enterpriseType;");
        assertThat(vo).contains("@ExcelDictFormat(dictType = \"gis_enterprise_type\")")
            .contains("private String enterpriseType;");
        assertThat(service).contains("GisEnterprise::getEnterpriseType")
            .contains("COMPANY");
    }
}

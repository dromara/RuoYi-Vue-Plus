package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 企业 GeoJSON 导入接口契约测试。
 */
@Tag("local")
@Tag("dev")
class GisEnterpriseGeoJsonImportPolicyTest {

    @Test
    void serviceAndControllerExposeGeoJsonImportContract() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        String service = Files.readString(root.resolve("src/main/java/org/dromara/gis/service/IGisEnterpriseService.java"));
        String controller = Files.readString(root.resolve("src/main/java/org/dromara/gis/controller/GisEnterpriseController.java"));

        assertThat(service).contains("importBoundaryGeoJson(String fileName, InputStream inputStream)");
        assertThat(controller).contains("/import-geojson");
        assertThat(controller).contains("@RequestPart(\"file\") MultipartFile file");
        assertThat(controller).contains("gis:enterprise:import");
    }
}

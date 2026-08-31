package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * SHP 导入补字典 SQL 策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisShpImportDictSqlPolicyTest {

    @Test
    void shpImportDictSqlInitializesNewNodeTypesAndMaterials() throws IOException {
        var sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-31-gis-shp-import-dict.sql"));

        assertThat(sql).contains("'GIS节点类型', 'gis_pipeline_node_type'");
        for (String value : List.of("CELLAR_WELL", "SEPTIC_TANK", "RESERVED_OUTLET", "HOUSEHOLD_OUTLET",
            "PUMP_STATION", "OUTLET", "INLET", "BLIND_WELL", "DISCHARGE_OUTLET", "MAINTENANCE_WELL", "RISER")) {
            assertThat(sql).contains("'" + value + "'");
        }

        assertThat(sql).contains("'GIS管材', 'gis_pipeline_material'");
        for (String value : List.of("CAST_IRON", "IRON", "TRACTION_PIPE", "SQUARE_CHANNEL", "CHANNEL", "EMPTY_PIPE")) {
            assertThat(sql).contains("'" + value + "'");
        }
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}

package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排口所属对象类型字典与存量数据迁移契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOutfallTargetTypeSqlPolicyTest {

    @Test
    void schemaAndMigrationContainOutfallTargetTypeContract() throws Exception {
        Path root = repositoryRoot();
        String schema = Files.readString(root.resolve("script/sql/gis.sql"));
        String migration = Files.readString(root.resolve("script/sql/update/2026-08-25-gis-outfall-target-type.sql"));

        assertThat(schema).contains("'gis_outfall_target_type'");
        assertThat(schema).contains("'河道', 'RIVER', 'gis_outfall_target_type'");
        assertThat(schema).contains("'公建', 'PUBLIC', 'gis_outfall_target_type'");
        assertThat(schema).contains("'小区', 'RESIDENTIAL', 'gis_outfall_target_type'");
        assertThat(schema).contains("'企业', 'COMPANY', 'gis_outfall_target_type'");
        assertThat(schema).contains("GIS排口所属对象类型字典");

        assertThat(migration)
            .contains("'GIS排口所属对象类型'")
            .contains("'gis_outfall_target_type'")
            .contains("'河道', 'RIVER', 'gis_outfall_target_type'")
            .contains("'公建', 'PUBLIC', 'gis_outfall_target_type'")
            .contains("'小区', 'RESIDENTIAL', 'gis_outfall_target_type'")
            .contains("'企业', 'COMPANY', 'gis_outfall_target_type'")
            .contains("update gis_outfall")
            .contains("target_type = 'COMPANY'")
            .contains("target_type = 'ENTERPRISE'");
    }

    private Path repositoryRoot() {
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

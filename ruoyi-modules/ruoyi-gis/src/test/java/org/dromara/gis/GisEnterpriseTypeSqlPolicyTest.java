package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排水户类型数据库契约测试。
 */
@Tag("local")
@Tag("dev")
class GisEnterpriseTypeSqlPolicyTest {

    @Test
    void schemaAndDictionaryContainDrainageUserTypeContract() throws Exception {
        Path root = repositoryRoot();
        String schema = Files.readString(root.resolve("script/sql/gis.sql"));
        String migration = Files.readString(root.resolve("script/sql/update/2026-08-24-gis-enterprise-type.sql"));

        assertThat(schema).contains("enterprise_type")
            .contains("varchar(32)")
            .contains("default 'COMPANY'");
        assertThat(schema).contains("'gis_enterprise_type'");
        assertThat(schema).contains("'公司', 'COMPANY', 'gis_enterprise_type'");
        assertThat(schema).contains("'小区', 'RESIDENTIAL', 'gis_enterprise_type'");
        assertThat(schema).contains("'公建', 'PUBLIC', 'gis_enterprise_type'");
        assertThat(migration)
            .contains("enterprise_type")
            .contains("default ''COMPANY''")
            .contains("update gis_enterprise")
            .contains("coalesce(nullif(trim(enterprise_type), ''), 'COMPANY')")
            .contains("update sys_menu")
            .contains("gis_enterprise_type");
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

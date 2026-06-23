package org.dromara.gis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class GisDeptParkFieldPolicyTest {

    private static final Path REPO_ROOT = resolveRepoRoot();
    private static final Path GIS_MAIN = REPO_ROOT.resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
    private static final Path GIS_SQL = REPO_ROOT.resolve("script/sql/gis.sql");

    @Test
    void gisBusinessOwnershipShouldNotUseLegacyRegionFields() throws Exception {
        List<Path> files = Files.walk(GIS_MAIN)
            .filter(path -> path.toString().endsWith(".java"))
            .filter(path -> path.toString().contains("/domain/"))
            .toList();

        for (Path file : files) {
            String content = Files.readString(file);
            assertThat(content)
                .as(file.toString())
                .doesNotContain("regionName")
                .doesNotContain("RegionName")
                .doesNotContain("regionId")
                .doesNotContain("RegionId")
                .doesNotContain("所属区域");
        }
    }

    @Test
    void gisSqlShouldOnlyUseDeptIdAsParkOwnership() throws Exception {
        String sql = Files.readString(GIS_SQL);

        assertThat(sql)
            .doesNotContain("region_name")
            .doesNotContain("region_id")
            .doesNotContain("所属区域");
        assertThat(sql).contains("dept_id");
        assertThat(sql).contains("所属园区ID（部门ID）");
    }

    private static Path resolveRepoRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("script/sql/gis.sql"))
                && Files.exists(current.resolve("ruoyi-modules/ruoyi-gis"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("无法定位仓库根目录");
    }
}

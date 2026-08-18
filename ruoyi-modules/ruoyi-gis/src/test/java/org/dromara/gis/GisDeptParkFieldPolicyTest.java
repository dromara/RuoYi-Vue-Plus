package org.dromara.gis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class GisDeptParkFieldPolicyTest {

    private static final Path REPO_ROOT = resolveRepoRoot();
    private static final Path GIS_MAIN = REPO_ROOT.resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
    private static final Path GIS_VO = GIS_MAIN.resolve("domain/vo");
    private static final Path GIS_SQL = REPO_ROOT.resolve("script/sql/gis.sql");
    private static final String LEGACY_REGION_NAME_FIELD = "region" + "Name";
    private static final String LEGACY_REGION_NAME_METHOD = "Region" + "Name";
    private static final String LEGACY_REGION_ID_FIELD = "region" + "Id";
    private static final String LEGACY_REGION_ID_METHOD = "Region" + "Id";
    private static final String LEGACY_REGION_NAME_COLUMN = "region_" + "name";
    private static final String LEGACY_REGION_ID_COLUMN = "region_" + "id";
    private static final String LEGACY_REGION_LABEL = "所属" + "区域";
    private static final Set<String> BUSINESS_REGION_NAME_MODELS = Set.of(
        "domain/GisPipeline.java",
        "domain/GisPipelineNode.java",
        "domain/bo/GisPipelineBo.java"
    );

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
                .doesNotContain(LEGACY_REGION_ID_FIELD)
                .doesNotContain(LEGACY_REGION_ID_METHOD);
            String relativePath = GIS_MAIN.relativize(file).toString().replace('\\', '/');
            if (!BUSINESS_REGION_NAME_MODELS.contains(relativePath)) {
                assertThat(content)
                    .as(file.toString())
                    .doesNotContain(LEGACY_REGION_NAME_FIELD)
                    .doesNotContain(LEGACY_REGION_NAME_METHOD)
                    .doesNotContain(LEGACY_REGION_LABEL);
            }
        }
    }

    @Test
    void gisSqlShouldOnlyUseDeptIdAsParkOwnership() throws Exception {
        String sql = Files.readString(GIS_SQL);
        String sqlWithoutBusinessRegionColumns = sql
            .replace("    region_name       varchar(128) null comment '所属区域名称',\n", "")
            .replace("    region_name      varchar(128) null comment '所属区域名称',\n", "");

        assertThat(sqlWithoutBusinessRegionColumns)
            .doesNotContain(LEGACY_REGION_NAME_COLUMN)
            .doesNotContain(LEGACY_REGION_ID_COLUMN)
            .doesNotContain(LEGACY_REGION_LABEL);
        assertThat(sql).contains("dept_id");
        assertThat(sql).contains("所属园区ID（部门ID）");
    }

    @Test
    void gisVoDeptNameShouldTranslateFromDeptId() throws Exception {
        List<Path> files = Files.walk(GIS_VO)
            .filter(path -> path.toString().endsWith("Vo.java"))
            .filter(path -> {
                try {
                    return Files.readString(path).contains("private String deptName;");
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            })
            .toList();

        assertThat(files).isNotEmpty();
        for (Path file : files) {
            String content = Files.readString(file);
            assertThat(content)
                .as(file.toString())
                .contains("import org.dromara.common.translation.annotation.Translation;")
                .contains("import org.dromara.common.translation.constant.TransConstant;")
                .contains("@Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = \"deptId\")")
                .contains("private String deptName;");
        }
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

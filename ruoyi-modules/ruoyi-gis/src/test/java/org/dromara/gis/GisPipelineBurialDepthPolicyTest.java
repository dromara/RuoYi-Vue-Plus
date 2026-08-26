package org.dromara.gis;

import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineExcelBo;
import org.dromara.gis.domain.vo.GisPipelineExcelVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS管网埋深拆分策略测试：埋设深度改为起点埋深和终点埋深。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineBurialDepthPolicyTest {

    @Test
    void pipelineModelsSplitBurialDepthIntoStartAndEnd() {
        for (Class<?> clazz : new Class<?>[]{GisPipeline.class, GisPipelineBo.class, GisPipelineVo.class}) {
            assertThat(clazz).hasDeclaredFields("startBurialDepth", "endBurialDepth");
            assertThat(declaredFieldNames(clazz)).doesNotContain("buriedDepth");
        }
        assertThat(GisPipelineExcelBo.class).hasDeclaredFields("startBurialDepth", "endBurialDepth");
        assertThat(GisPipelineExcelVo.class).hasDeclaredFields("startBurialDepth", "endBurialDepth");
    }

    @Test
    void gisSqlSplitsPipelineBurialDepthColumns() throws IOException {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql")).toLowerCase();

        assertThat(sql).contains("start_burial_depth");
        assertThat(sql).contains("end_burial_depth");
        assertThat(sql).doesNotContain("buried_depth");
    }

    @Test
    void updateSqlAddsStartEndAndDropsLegacyColumn() throws IOException {
        Path updateSql = repositoryRoot().resolve("script/sql/update/2026-08-26-gis-pipeline-burial-depth.sql");
        String sql = Files.readString(updateSql).toLowerCase();

        assertThat(sql).contains("add column start_burial_depth");
        assertThat(sql).contains("add column end_burial_depth");
        assertThat(sql).contains("drop column buried_depth");
    }

    @Test
    void pipelineServiceValidatesAndImportsBothDepths() throws IOException {
        String service = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java"));

        assertThat(service).contains("validNonNegative(entity.getStartBurialDepth(), \"起点埋深\")");
        assertThat(service).contains("validNonNegative(entity.getEndBurialDepth(), \"终点埋深\")");
        assertThat(service).contains("pipeline.setStartBurialDepth(bo.getStartBurialDepth())");
        assertThat(service).contains("pipeline.setEndBurialDepth(bo.getEndBurialDepth())");
        assertThat(service).doesNotContain("getBuriedDepth");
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

    private static java.util.List<String> declaredFieldNames(Class<?> clazz) {
        return Arrays.stream(clazz.getDeclaredFields())
            .map(java.lang.reflect.Field::getName)
            .toList();
    }
}

package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 管线起终点节点占位符清理SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPipelineEmptyNodeCleanupSqlPolicyTest {

    /**
     * 清理脚本包含起终点占位符置空语句与校验查询。
     *
     * @throws Exception 读取SQL文件失败时抛出
     */
    @Test
    void cleanupScriptContainsPlaceholderNullifyStatements() throws Exception {
        Path root = repositoryRoot();
        String script = Files.readString(root.resolve("script/sql/update/2026-09-09-gis-pipeline-empty-node-cleanup.sql"));

        assertThat(script)
            .contains("update gis_pipeline")
            .contains("set end_node_id = null")
            .contains("set start_node_id = null")
            .contains("'<空>'")
            .contains("remaining_placeholder");

        // 拓扑算法必须包含节点存在性校验，防御幽灵编号再次扩散
        String service = Files.readString(root.resolve(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisOutfallTopologyAnalysisService.java"));
        assertThat(service).contains("selectExistingNodeCodes");
    }

    /**
     * 定位仓库根目录。
     *
     * @return 仓库根目录
     */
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

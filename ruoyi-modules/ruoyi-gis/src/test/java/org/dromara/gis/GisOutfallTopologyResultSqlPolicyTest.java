package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排口拓扑分析结果固化表、按钮权限与状态字典SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOutfallTopologyResultSqlPolicyTest {

    /**
     * 全量SQL与增量SQL均包含结果表、权限和字典初始化。
     *
     * @throws Exception 读取SQL文件失败时抛出
     */
    @Test
    void schemaAndMigrationContainTopologyResultContract() throws Exception {
        Path root = repositoryRoot();
        String schema = Files.readString(root.resolve("script/sql/gis.sql"));
        String migration = Files.readString(root.resolve("script/sql/update/2026-09-09-gis-outfall-topology-result.sql"));

        assertThat(schema)
            .contains("create table gis_outfall_topology_result")
            .contains("uk_gis_outfall_topology_result_outfall (outfall_id)")
            .contains("'gis:topology:recompute'")
            .contains("'GIS排口拓扑分析状态'")
            .contains("'分析中', 'ANALYZING', 'gis_topology_analyze_status'")
            .contains("'已完成', 'COMPLETED', 'gis_topology_analyze_status'")
            .contains("'失败', 'FAILED', 'gis_topology_analyze_status'");

        assertThat(migration)
            .contains("create table if not exists gis_outfall_topology_result")
            .contains("insert ignore into sys_menu")
            .contains("'gis:topology:recompute'")
            .contains("'gis_topology_analyze_status'")
            .contains("'ANALYZING'")
            .contains("'COMPLETED'")
            .contains("'FAILED'")
            .contains("where not exists");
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

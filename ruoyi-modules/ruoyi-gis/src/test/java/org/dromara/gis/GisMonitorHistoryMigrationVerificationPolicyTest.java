package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS历史监测数据迁移运维文档和校验SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryMigrationVerificationPolicyTest {

    private static final Path ROOT = repositoryRoot();

    @Test
    void runbookDefinesAppendOnlyStopWriteResumeAndRollbackPolicy() throws Exception {
        String runbook = Files.readString(ROOT.resolve(
            "docs/superpowers/gis-phase3/gis-monitor-history-tdengine-backfill-runbook.md"));

        assertThat(runbook)
            .contains("停写")
            .contains("追加")
            .contains("不清理")
            .contains("不做跨库去重")
            .contains("del_flag = '0'")
            .contains("last_history_id")
            .contains("batch-size: 5000")
            .contains("enabled: false")
            .contains("恢复设备写入");
    }

    @Test
    void verificationSqlDefinesMysqlAndTdengineComparisonTemplates() throws Exception {
        String sql = Files.readString(ROOT.resolve(
            "script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql"));

        assertThat(sql)
            .contains("source_total")
            .contains("source_max_history_id")
            .contains("min_collect_time")
            .contains("max_collect_time")
            .contains("source_type")
            .contains("device_code")
            .contains("metric_code")
            .contains("gis.gis_monitor_history")
            .contains("target_before_count")
            .contains("target_after_count")
            .contains("只读")
            .doesNotContain("insert into gis.gis_monitor_history", "delete from gis.gis_monitor_history",
                "drop table gis.gis_monitor_history", "create stable");
    }

    /** 定位仓库根目录。 */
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

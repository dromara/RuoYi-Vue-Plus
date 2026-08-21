package org.dromara.gis;

import org.dromara.gis.domain.GisMonitorHistoryMigration;
import org.dromara.gis.mapper.GisMonitorHistoryMigrationMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS历史监测数据迁移SQL和模型契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryMigrationPolicyTest {

    @Test
    void migrationStateTableDefinesSingletonCursorAndAuditFields() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String table = tableBlock(sql, "gis_monitor_history_migration");

        assertThat(table)
            .contains("create table if not exists gis_monitor_history_migration")
            .contains("migration_key")
            .contains("unique key uk_gis_monitor_history_migration_key")
            .contains("source_total")
            .contains("source_max_history_id")
            .contains("migrated_count")
            .contains("last_history_id")
            .contains("target_before_count")
            .contains("target_after_count")
            .contains("error_message")
            .contains("started_at")
            .contains("finished_at")
            .contains("comment '迁移")
            .doesNotContain("tdengine");
    }

    @Test
    void upgradeScriptContainsIdempotentMysqlStateTableOnly() throws Exception {
        String sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-21-gis-monitor-history-tdengine-backfill.sql"));

        assertThat(sql)
            .contains("gis_monitor_history_migration")
            .contains("create table if not exists")
            .contains("历史迁移状态")
            .doesNotContain("create stable", "CREATE STABLE", "jdbc:TAOS");
    }

    @Test
    void migrationModelUsesGisHistoryTableAndMapperContract() {
        assertThat(GisMonitorHistoryMigration.class).isNotNull();
        assertThat(GisMonitorHistoryMigrationMapper.class).isNotNull();
        assertThat(GisMonitorHistoryMigrationMapper.class.getDeclaredMethods())
            .extracting(java.lang.reflect.Method::getName)
            .contains("selectByMigrationKey", "insertState", "updateProgress", "markSuccess", "markFailed");
    }

    private static String tableBlock(String sql, String table) {
        int start = sql.indexOf("create table if not exists " + table);
        assertThat(start).as("SQL未定义表 %s", table).isGreaterThanOrEqualTo(0);
        int end = sql.indexOf("create table ", start + 1);
        return sql.substring(start, end < 0 ? sql.length() : end);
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

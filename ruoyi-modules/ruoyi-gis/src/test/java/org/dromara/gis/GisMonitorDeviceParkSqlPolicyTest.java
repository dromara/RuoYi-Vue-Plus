package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 监测设备所属园区 SQL 契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDeviceParkSqlPolicyTest {

    @Test
    void migrationShouldAddMonitorDeviceDeptIdAndIndexIdempotently() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve(
            "script/sql/update/2026-08-24-gis-monitor-device-dept-id.sql"));

        assertThat(sql)
            .contains("information_schema.columns")
            .contains("add column dept_id bigint null comment ''所属园区ID（部门ID）''")
            .contains("information_schema.statistics")
            .contains("add key idx_gis_monitor_device_dept_id (dept_id)")
            .doesNotContain("set dept_id = create_dept")
            .doesNotContain("update gis_monitor_device");
    }

    @Test
    void fullSqlShouldDefineMonitorDeviceDeptIdAndIndex() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String table = tableBlock(sql, "gis_monitor_device");

        assertThat(table)
            .contains("dept_id")
            .contains("comment '所属园区ID（部门ID）'")
            .contains("key idx_gis_monitor_device_dept_id (dept_id)");
    }

    private static String tableBlock(String sql, String tableName) {
        int start = sql.indexOf("create table " + tableName);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = sql.indexOf("\n-- ----------------------------", start + 1);
        return sql.substring(start, end < 0 ? sql.length() : end);
    }

    private static Path repositoryRoot() {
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

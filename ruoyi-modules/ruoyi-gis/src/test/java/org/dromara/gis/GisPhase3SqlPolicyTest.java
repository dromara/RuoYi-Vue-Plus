package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS三期SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPhase3SqlPolicyTest {

    private static final List<String> TABLES = List.of(
        "gis_device_access_config",
        "gis_device_metric_config",
        "gis_device_collect_task",
        "gis_device_raw_data",
        "gis_monitor_data_history",
        "gis_monitor_data_latest",
        "gis_device_status_log",
        "gis_warning_rule",
        "gis_warning_record",
        "gis_warning_process_record",
        "gis_notification_log",
        "gis_video_channel",
        "gis_control_command"
    );

    /**
     * 校验三期业务表结构、中文注释和唯一键。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void gisSqlDefinesAllPhase3TablesWithChineseCommentsAndNoDecimal() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        for (String table : TABLES) {
            assertThat(sql).contains("drop table if exists " + table);
            assertThat(sql).contains("create table " + table);
            assertThat(sql).containsPattern("(?s)create table " + table + ".*comment = 'GIS");
            assertThat(tableBlock(sql, table)).doesNotContain("decimal(");
        }
        assertThat(sql).contains("unique key uk_gis_monitor_data_latest_device_metric (device_id, metric_code)");
        assertThat(sql).contains("unique key uk_gis_device_metric_config_type_metric (device_type, metric_code)");
        assertThat(sql).contains("unique key uk_gis_warning_rule_code (rule_code)");
    }

    /**
     * 校验三期菜单权限和系统字典。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void gisSqlDefinesPhase3MenusAndDictionaries() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));

        assertThat(sql).contains("gis:device-access-config:list");
        assertThat(sql).contains("gis:device-metric-config:list");
        assertThat(sql).contains("gis:device-collect-task:list");
        assertThat(sql).contains("gis:monitor-data:latest");
        assertThat(sql).contains("gis:monitor-data:simulate");
        assertThat(sql).contains("gis:warning-rule:list");
        assertThat(sql).contains("gis:warning-record:list");
        assertThat(sql).contains("gis:video-channel:list");
        assertThat(sql).contains("gis:video-channel:ptz");
        assertThat(sql).contains("gis:control-command:list");
        assertThat(sql).contains("gis:control-command:send");
        assertThat(sql).contains("gis:control-command:auth");
        assertThat(sql).contains("gis:control-command:cancel");
        assertThat(sql).contains("gis:dashboard:query");
        assertThat(sql).contains("gis_warning_level");
        assertThat(sql).contains("gis_monitor_data_status");
        assertThat(sql).contains("gis_control_execute_status");
    }

    /**
     * 查找仓库根目录。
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

    /**
     * 截取指定三期表的建表SQL块。
     *
     * @param sql 完整SQL
     * @param table 表名
     * @return 建表SQL块
     */
    private String tableBlock(String sql, String table) {
        int start = sql.indexOf("create table " + table);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int end = sql.indexOf(";\n\n-- ----------------------------", start);
        assertThat(end).isGreaterThan(start);
        return sql.substring(start, end);
    }
}

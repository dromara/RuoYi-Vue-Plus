package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT领域SQL契约测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttSqlPolicyTest {

    private static final Pattern CHINESE_COLUMN_COMMENT = Pattern.compile("comment\\s+'[^']*[\\u4e00-\\u9fff][^']*'",
        Pattern.CASE_INSENSITIVE);

    private static final List<String> TABLES = List.of(
        "gis_mqtt_topic_rule",
        "gis_mqtt_command_mapping",
        "gis_mqtt_message_log",
        "gis_control_command_outbox",
        "gis_control_command_reply"
    );

    /**
     * 校验MQTT增量SQL包含完整领域表和公共审计字段。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void migrationDefinesAllMqttTablesAndAuditFields() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-18-gis-mqtt-device-access.sql"));

        for (String table : TABLES) {
            assertThat(sql).contains("create table if not exists " + table);
            assertThat(tableBlock(sql, table)).contains("del_flag");
        }
        assertThat(tableBlock(sql, "gis_mqtt_message_log")).contains("device_id", "message_id");
        assertThat(tableBlock(sql, "gis_control_command_outbox")).contains("execute_status");
        assertThat(tableBlock(sql, "gis_control_command_reply")).contains("message_id");
    }

    @Test
    void fboxMigrationInitializesDevicesTopicsMetricsAndCommands() throws Exception {
        String sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql"));
        assertThat(sql).contains("FBOX_MQTT", "FBOX_JSON", "device/{deviceCode}/osd",
            "device/{deviceCode}/server_reply", "device/{deviceCode}/server");
        assertThat(sql).contains("SN1787116630", "SN1787123452", "SN1787118957",
            "SN1787124341", "SN1787123482");
        assertThat(sql).contains("A_VOLTAGE", "A_CURRENT", "ELECTRICITY",
            "PUMP_START", "PUMP_STOP", "GATE_ASCENT", "GATE_STOP", "GATE_DESCENT");
        assertThat(sql).contains(
            "'FLEXEM', 'FLEXEM', 'gis_device_brand'",
            "'FBOX_GATE', 'FBOX_GATE', 'gis_device_model'",
            "'FBOX_PUMP', 'FBOX_PUMP', 'gis_device_model'",
            "'FBOX_CABINET', 'FBOX_CABINET', 'gis_device_model'");
        assertThat(sql).doesNotContain("dict_label = values(dict_label), dict_value = values(dict_value), status = '0'");
        assertThat(sql).contains("dict_label = values(dict_label), dict_value = values(dict_value), is_default = values(is_default)");

        String fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        assertThat(fullSql).contains(
            "'FLEXEM', 'FLEXEM', 'gis_device_brand'",
            "'FBOX_GATE', 'FBOX_GATE', 'gis_device_model'",
            "'FBOX_PUMP', 'FBOX_PUMP', 'gis_device_model'",
            "'FBOX_CABINET', 'FBOX_CABINET', 'gis_device_model'");
    }

    /**
     * 校验FBOX控制协议字段由动作配置显式声明，并提供存量升级脚本。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void fboxControlTemplatesExplicitlyConfigureCorrelationFields() throws Exception {
        Path migrationPath = repositoryRoot()
            .resolve("script/sql/update/2026-08-23-gis-fbox-control-template-fields.sql");
        assertThat(migrationPath).isRegularFile();

        String initialSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql"));
        String migrationSql = Files.readString(migrationPath);
        for (String sql : List.of(initialSql, migrationSql)) {
            assertThat(sql).contains(
                "\"flexem_message_id\":\"{uuid}\"",
                "\"flexem_timestamp\":{timestamp}",
                "PUMP_START", "PUMP_STOP", "GATE_ASCENT", "GATE_STOP", "GATE_DESCENT");
        }
    }

    /**
     * 校验消息幂等、Topic、设备和Outbox查询索引。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void migrationDefinesMqttIndexesAndInboundIdempotencyKey() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-18-gis-mqtt-device-access.sql"));

        assertThat(sql).contains("key idx_gis_mqtt_topic_rule_topic (topic_template)");
        assertThat(sql).contains("key idx_gis_mqtt_message_device_time (device_id, receive_time)");
        assertThat(sql).contains("key idx_gis_control_outbox_execute (execute_status, next_retry_time)");
        assertThat(sql).contains("unique key uk_gis_mqtt_message_device_id (device_id, message_id)");
    }

    @Test
    void outboxCarriesProtocolNeutralRequestFields() throws Exception {
        String mqttSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-18-gis-mqtt-device-access.sql"));
        String neutralSql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-23-gis-device-control-neutral-outbox.sql"));
        String fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        for (String sql : List.of(mqttSql, neutralSql, fullSql)) {
            assertThat(sql).contains("protocol_type", "adapter_code", "access_config_id", "correlation_id",
                "endpoint", "request_meta", "request_payload");
        }
        assertThat(fullSql).doesNotContain("gis_control_command_type");
    }

    @Test
    void controlExecuteStatusDictionaryIncludesReplyAndStateConfirmation() throws Exception {
        String fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String phase3Sql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql"));
        for (String sql : List.of(fullSql, phase3Sql)) {
            assertThat(sql).contains("'REPLIED', 'gis_control_execute_status'")
                .contains("'WAITING_STATE', 'gis_control_execute_status'");
        }
    }

    /**
     * 校验设备指令双阶段确认的全量与增量SQL契约：
     * 动作配置状态确认适配器编码、Outbox配置快照字段、FBOX适配器编码与中文注释。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void dualConfirmationSqlDefinesSnapshotAndAdapterColumns() throws Exception {
        Path migrationPath = repositoryRoot()
            .resolve("script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql");
        assertThat(migrationPath).isRegularFile();

        String fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String migrationSql = Files.readString(migrationPath);

        String actionBlock = tableBlock(fullSql, "gis_device_control_action");
        assertThat(actionBlock).contains("state_confirmation_adapter_code varchar(64) null comment '状态确认规则适配器编码'");

        String outboxBlock = tableBlock(fullSql, "gis_control_command_outbox");
        for (String column : List.of(
            "action_config_id", "action_code", "reply_rule", "state_confirmation_required",
            "state_confirmation_adapter_code", "state_confirmation_started_time",
            "state_confirmation_time", "state_confirmation_result")) {
            assertThat(outboxBlock).contains(column);
        }

        assertThat(fullSql).contains("state_confirmation_adapter_code");
        assertThat(migrationSql)
            .contains("state_confirmation_adapter_code")
            .contains("FBOX_STATE_CONFIRM")
            .contains("state_confirmation_started_time", "state_confirmation_time", "state_confirmation_result")
            .contains("response_code")
            .contains("升级前未保存配置快照")
            .contains("information_schema.columns")
            .contains("状态确认规则适配器编码", "动作配置ID快照", "状态确认开始时间");
    }
    /**
     * 校验设备状态确认表达式配置的全量与增量SQL契约：
     * 动作配置与Outbox快照均包含状态确认规则表达式字段与中文注释。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void stateConfirmationExpressionSqlDefinesRuleColumns() throws Exception {
        Path migrationPath = repositoryRoot()
            .resolve("script/sql/update/2026-08-27-gis-state-confirmation-expression.sql");
        assertThat(migrationPath).isRegularFile();

        String fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String migrationSql = Files.readString(migrationPath);

        String actionBlock = tableBlock(fullSql, "gis_device_control_action");
        assertThat(actionBlock).contains("state_confirmation_rule text null comment '状态确认规则表达式JSON'");

        String outboxBlock = tableBlock(fullSql, "gis_control_command_outbox");
        assertThat(outboxBlock).contains("state_confirmation_rule text null comment '状态确认规则表达式快照'");

        assertThat(migrationSql)
            .contains("state_confirmation_rule")
            .contains("状态确认规则表达式JSON")
            .contains("状态确认规则表达式快照")
            .contains("information_schema.columns")
            .contains("alter table gis_device_control_action add column state_confirmation_rule")
            .contains("alter table gis_control_command_outbox add column state_confirmation_rule");
    }


    /**
     * 校验MQTT增量SQL的每个字段均包含中文列注释。
     *
     * @throws Exception 读取SQL失败时抛出
     */
    @Test
    void migrationDefinesChineseCommentsForEveryColumn() throws Exception {
        String sql = Files.readString(repositoryRoot().resolve("script/sql/update/2026-08-18-gis-mqtt-device-access.sql"));

        for (String table : TABLES) {
            List<String> columnDefinitions = Arrays.stream(tableBlock(sql, table).split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .filter(line -> !"(".equals(line))
                .filter(line -> !line.startsWith("create table"))
                .filter(line -> !line.startsWith("primary key"))
                .filter(line -> !line.startsWith("unique key"))
                .filter(line -> !line.startsWith("key "))
                .filter(line -> !line.startsWith(")"))
                .toList();
            assertThat(columnDefinitions).as("表 %s 不应为空", table).isNotEmpty();
            for (String definition : columnDefinitions) {
                assertThat(CHINESE_COLUMN_COMMENT.matcher(definition).find())
                    .as("表 %s 字段定义缺少中文注释: %s", table, definition)
                    .isTrue();
            }
        }
    }

    /**
     * 校验六个领域实体和Mapper均已建立，避免只有SQL没有可复用的分层模型。
     *
     * @throws Exception 类不存在时抛出
     */
    @Test
    void migrationHasMatchingDomainAndMapperTypes() {
        Path javaRoot = repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis");
        for (String type : List.of(
            "GisMqttTopicRule",
            "GisMqttCommandMapping",
            "GisMqttMessageLog",
            "GisControlCommandOutbox",
            "GisControlCommandReply")) {
            assertThat(javaRoot.resolve("domain/" + type + ".java")).isRegularFile();
            assertThat(javaRoot.resolve("domain/bo/" + type + "Bo.java")).isRegularFile();
            assertThat(javaRoot.resolve("domain/vo/" + type + "Vo.java")).isRegularFile();
            assertThat(javaRoot.resolve("mapper/" + type + "Mapper.java")).isRegularFile();
        }
    }

    /**
     * 校验规则优选、Outbox行锁领取和回执关联方法存在。
     *
     * @throws Exception 反射失败时抛出
     */
    @Test
    void mappersExposeRuntimeQueryContracts() throws Exception {
        assertThat(GisMqttTopicRuleMapper.class.getMethod("selectHighestPriorityEnabled")).isNotNull();
        assertThat(GisControlCommandOutboxMapper.class
            .getMethod("selectPendingForUpdate", java.time.LocalDateTime.class, int.class)).isNotNull();
        assertThat(GisControlCommandReplyMapper.class.getMethod("selectByMessageId", String.class)).isNotNull();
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
     * 截取指定表的建表SQL块。
     *
     * @param sql 完整SQL
     * @param table 表名
     * @return 建表SQL块
     */
    private String tableBlock(String sql, String table) {
        int start = sql.indexOf("create table if not exists " + table);
        if (start < 0) {
            start = sql.indexOf("create table " + table);
        }
        assertThat(start).as("SQL未定义表 %s", table).isGreaterThanOrEqualTo(0);
        int end = sql.indexOf("create table ", start + 1);
        return sql.substring(start, end < 0 ? sql.length() : end);
    }
}

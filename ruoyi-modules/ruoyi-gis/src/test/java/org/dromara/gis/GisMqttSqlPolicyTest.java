package org.dromara.gis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("local")
@Tag("dev")
class GisMqttSqlPolicyTest {
    @Test
    void migrationContainsMqttRulesIdempotencyAndOutboxTables() throws Exception {
        String sql = Files.readString(Path.of("../../script/sql/update/2026-08-18-gis-mqtt-device-access.sql"));
        assertThat(sql).contains("gis_mqtt_topic_rule", "gis_mqtt_metric_mapping", "gis_mqtt_command_mapping",
            "gis_mqtt_message_log", "gis_control_command_outbox", "gis_control_command_reply",
            "uk_gis_mqtt_message_device_id", "execute_status", "message_id", "del_flag");
    }
}

package org.dromara.gis.config;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS历史监测数据迁移配置测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryMigrationPropertiesTest {

    @Test
    void defaultsKeepMigrationDisabledAndUseFiveThousandRowsPerBatch() {
        GisMonitorHistoryMigrationProperties properties = new GisMonitorHistoryMigrationProperties();

        assertThat(properties.isEnabled()).isFalse();
        assertThat(properties.getBatchSize()).isEqualTo(5000);
        assertThat(properties.getStartHistoryId()).isZero();
    }

    @Test
    void bindsMigrationProperties() {
        GisMonitorHistoryMigrationProperties properties = new Binder(new MapConfigurationPropertySource(Map.of(
            "gis.monitor-history-migration.enabled", "true",
            "gis.monitor-history-migration.batch-size", "2000",
            "gis.monitor-history-migration.start-history-id", "123")))
            .bind("gis.monitor-history-migration", Bindable.of(GisMonitorHistoryMigrationProperties.class))
            .get();

        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getBatchSize()).isEqualTo(2000);
        assertThat(properties.getStartHistoryId()).isEqualTo(123L);
    }
}

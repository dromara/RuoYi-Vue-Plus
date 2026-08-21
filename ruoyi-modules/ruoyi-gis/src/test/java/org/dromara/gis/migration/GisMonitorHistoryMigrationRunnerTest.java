package org.dromara.gis.migration;

import org.dromara.gis.service.GisMonitorHistoryMigrationService;
import org.dromara.gis.service.impl.GisTdengineMonitorDataHistoryStore;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * GIS历史监测数据迁移Runner测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorHistoryMigrationRunnerTest {

    private final GisMonitorHistoryMigrationService migrationService = mock(GisMonitorHistoryMigrationService.class);
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withBean(GisMonitorHistoryMigrationService.class, () -> migrationService)
        .withUserConfiguration(GisMonitorHistoryMigrationRunner.class);

    @Test
    void runnerBeanExistsOnlyWhenMigrationIsEnabled() {
        contextRunner
            .withPropertyValues("gis.monitor-history-migration.enabled=false")
            .run(context -> assertThat(context).doesNotHaveBean(GisMonitorHistoryMigrationRunner.class));

        contextRunner
            .withPropertyValues("gis.monitor-history-migration.enabled=true")
            .run(context -> assertThat(context).hasSingleBean(GisMonitorHistoryMigrationRunner.class));
    }

    @Test
    void runnerUsesLowestPrecedenceAndInvokesMigrationOnce() throws Exception {
        ConditionalOnProperty condition = GisMonitorHistoryMigrationRunner.class
            .getAnnotation(ConditionalOnProperty.class);
        Order runnerOrder = GisMonitorHistoryMigrationRunner.class.getAnnotation(Order.class);
        Order storeOrder = GisTdengineMonitorDataHistoryStore.class.getAnnotation(Order.class);

        assertThat(condition.prefix()).isEqualTo("gis.monitor-history-migration");
        assertThat(condition.name()).containsExactly("enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isFalse();
        assertThat(runnerOrder.value()).isEqualTo(Ordered.LOWEST_PRECEDENCE);
        assertThat(storeOrder.value()).isZero();

        new GisMonitorHistoryMigrationRunner(migrationService).run(null);

        verify(migrationService).execute();
    }
}

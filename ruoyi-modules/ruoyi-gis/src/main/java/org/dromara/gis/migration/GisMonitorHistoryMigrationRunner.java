package org.dromara.gis.migration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.service.GisMonitorHistoryMigrationService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * GIS历史监测数据迁移启动任务。
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.LOWEST_PRECEDENCE)
@ConditionalOnProperty(prefix = "gis.monitor-history-migration", name = "enabled", havingValue = "true")
public class GisMonitorHistoryMigrationRunner implements ApplicationRunner {

    private final GisMonitorHistoryMigrationService migrationService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("开始执行GIS历史监测数据TDengine全量迁移");
        migrationService.execute();
        log.info("GIS历史监测数据TDengine全量迁移完成");
    }
}

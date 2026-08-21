package org.dromara.gis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * GIS历史监测数据迁移配置。
 *
 * @author Liu Hao
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.monitor-history-migration")
public class GisMonitorHistoryMigrationProperties {

    /** 是否启用历史监测数据迁移。 */
    private boolean enabled = false;

    /** MySQL每批读取数量。 */
    private int batchSize = 5000;

    /** 首次迁移起始历史数据ID。 */
    private long startHistoryId = 0L;
}

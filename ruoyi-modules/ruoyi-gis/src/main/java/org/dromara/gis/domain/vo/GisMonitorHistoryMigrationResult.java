package org.dromara.gis.domain.vo;

import lombok.Builder;
import lombok.Value;

/**
 * GIS历史监测数据迁移结果。
 *
 * @author Liu Hao
 */
@Value
@Builder
public class GisMonitorHistoryMigrationResult {

    /** 迁移状态。 */
    String status;

    /** 源数据总量。 */
    long sourceTotal;

    /** 已迁移数量。 */
    long migratedCount;

    /** 最后成功迁移历史ID。 */
    long lastHistoryId;

    /** 失败原因。 */
    String errorMessage;
}

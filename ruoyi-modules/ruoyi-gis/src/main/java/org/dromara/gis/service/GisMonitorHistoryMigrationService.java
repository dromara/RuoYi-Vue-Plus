package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationResult;

/**
 * GIS历史监测数据迁移服务。
 *
 * @author Liu Hao
 */
public interface GisMonitorHistoryMigrationService {

    /**
     * 执行一次历史监测数据迁移。
     *
     * @return 迁移结果
     */
    GisMonitorHistoryMigrationResult execute();
}

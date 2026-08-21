package org.dromara.gis.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * GIS历史监测数据迁移源快照。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorHistoryMigrationSnapshot {

    /** MySQL有效历史数据总量。 */
    private Long sourceTotal;

    /** MySQL有效历史数据最大历史ID。 */
    private Long sourceMaxHistoryId;

    /** 最早采集时间。 */
    private LocalDateTime minCollectTime;

    /** 最晚采集时间。 */
    private LocalDateTime maxCollectTime;

    /** 缺少有效设备编号的数据量。 */
    private Long invalidDeviceCodeCount;
}

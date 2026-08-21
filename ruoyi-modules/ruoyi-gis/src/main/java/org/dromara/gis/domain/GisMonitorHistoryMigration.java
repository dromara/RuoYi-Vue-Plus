package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS历史监测数据迁移状态对象 gis_monitor_history_migration。
 *
 * @author Liu Hao
 */
@Data
@TableName("gis_monitor_history_migration")
public class GisMonitorHistoryMigration implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 迁移记录ID。 */
    @TableId(value = "migration_id")
    private Long migrationId;

    /** 迁移任务唯一键。 */
    private String migrationKey;

    /** 迁移状态。 */
    private String status;

    /** MySQL源数据总量。 */
    private Long sourceTotal;

    /** MySQL源数据最大历史ID。 */
    private Long sourceMaxHistoryId;

    /** 已迁移数量。 */
    private Long migratedCount;

    /** 最后成功迁移的历史ID。 */
    private Long lastHistoryId;

    /** 迁移前TDengine数据总量。 */
    private Long targetBeforeCount;

    /** 迁移后TDengine数据总量。 */
    private Long targetAfterCount;

    /** 失败原因。 */
    private String errorMessage;

    /** 开始时间。 */
    private LocalDateTime startedAt;

    /** 完成时间。 */
    private LocalDateTime finishedAt;
}

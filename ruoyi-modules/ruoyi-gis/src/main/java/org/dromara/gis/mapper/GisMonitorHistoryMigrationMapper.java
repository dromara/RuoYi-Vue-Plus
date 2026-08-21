package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.dromara.gis.domain.GisMonitorHistoryMigration;

import java.time.LocalDateTime;

/**
 * GIS历史监测数据迁移状态Mapper。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorHistoryMigrationMapper extends BaseMapper<GisMonitorHistoryMigration> {

    /**
     * 按任务唯一键查询迁移状态。
     *
     * @param migrationKey 迁移任务唯一键
     * @return 迁移状态
     */
    @Select("select * from gis_monitor_history_migration where migration_key = #{migrationKey} limit 1")
    GisMonitorHistoryMigration selectByMigrationKey(@Param("migrationKey") String migrationKey);

    /**
     * 新增迁移状态。
     *
     * @param state 迁移状态
     * @return 影响行数
     */
    @Insert("""
        insert into gis_monitor_history_migration (
            migration_id, migration_key, status, source_total, source_max_history_id,
            migrated_count, last_history_id, target_before_count, target_after_count,
            error_message, started_at, finished_at
        ) values (
            #{migrationId}, #{migrationKey}, #{status}, #{sourceTotal}, #{sourceMaxHistoryId},
            #{migratedCount}, #{lastHistoryId}, #{targetBeforeCount}, #{targetAfterCount},
            #{errorMessage}, #{startedAt}, #{finishedAt}
        )
        """)
    int insertState(GisMonitorHistoryMigration state);

    /**
     * 更新迁移进度。
     *
     * @param migrationId 迁移记录ID
     * @param migratedCount 已迁移数量
     * @param lastHistoryId 最后成功历史ID
     * @return 影响行数
     */
    @Update("""
        update gis_monitor_history_migration
        set migrated_count = #{migratedCount}, last_history_id = #{lastHistoryId},
            status = 'RUNNING', error_message = null, finished_at = null
        where migration_id = #{migrationId}
        """)
    int updateProgress(@Param("migrationId") Long migrationId,
                       @Param("migratedCount") Long migratedCount,
                       @Param("lastHistoryId") Long lastHistoryId);

    /**
     * 标记迁移成功。
     *
     * @param migrationId 迁移记录ID
     * @param targetAfterCount 迁移后TDengine总量
     * @param finishedAt 完成时间
     * @return 影响行数
     */
    @Update("""
        update gis_monitor_history_migration
        set status = 'SUCCESS', target_after_count = #{targetAfterCount},
            error_message = null, finished_at = #{finishedAt}
        where migration_id = #{migrationId}
        """)
    int markSuccess(@Param("migrationId") Long migrationId,
                    @Param("targetAfterCount") Long targetAfterCount,
                    @Param("finishedAt") LocalDateTime finishedAt);

    /**
     * 标记迁移失败。
     *
     * @param migrationId 迁移记录ID
     * @param errorMessage 失败原因
     * @param finishedAt 失败时间
     * @return 影响行数
     */
    @Update("""
        update gis_monitor_history_migration
        set status = 'FAILED', error_message = #{errorMessage}, finished_at = #{finishedAt}
        where migration_id = #{migrationId}
        """)
    int markFailed(@Param("migrationId") Long migrationId,
                   @Param("errorMessage") String errorMessage,
                   @Param("finishedAt") LocalDateTime finishedAt);
}

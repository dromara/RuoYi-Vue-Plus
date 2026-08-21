package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.gis.domain.param.GisMonitorDataHistoryMigrationRow;
import org.dromara.gis.domain.vo.GisMonitorHistoryMigrationSnapshot;

import java.util.List;

/**
 * GIS历史监测数据迁移源查询Mapper。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMonitorDataHistoryMigrationSourceMapper {

    /**
     * 查询MySQL有效历史数据源快照。
     *
     * @return 迁移源快照
     */
    GisMonitorHistoryMigrationSnapshot selectSourceSnapshot();

    /**
     * 按历史ID游标查询一个迁移批次。
     *
     * @param lastHistoryId 最后成功迁移历史ID
     * @param sourceMaxHistoryId 本次迁移源快照最大历史ID
     * @param limit 批次大小
     * @return 按历史ID升序排列的迁移源数据
     */
    List<GisMonitorDataHistoryMigrationRow> selectAfterHistoryId(
        @Param("lastHistoryId") long lastHistoryId,
        @Param("sourceMaxHistoryId") long sourceMaxHistoryId,
        @Param("limit") int limit);
}

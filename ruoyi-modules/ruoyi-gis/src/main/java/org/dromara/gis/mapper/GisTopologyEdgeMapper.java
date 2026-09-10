package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;

import java.util.List;

/**
 * GIS轻量拓扑边关系Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisTopologyEdgeMapper extends GisDeptDataPermissionMapper<GisTopologyEdge, GisTopologyEdgeVo> {

    /**
     * 按主键更新GIS轻量拓扑边关系并应用部门数据权限。
     *
     * @param entity GIS轻量拓扑边关系
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisTopologyEdge entity);

    /**
     * 判断拓扑边是否存在。
     *
     * @param sourceType    起点对象类型
     * @param sourceId      起点对象ID
     * @param targetType    终点对象类型
     * @param targetId      终点对象ID
     * @param edgeType      关系类型
     * @param excludeEdgeId 排除的拓扑边ID
     * @return true 表示存在
     */
    default boolean existsEdge(String sourceType, Long sourceId, String targetType, Long targetId, String edgeType, Long excludeEdgeId) {
        return exists(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getSourceType, sourceType)
            .eq(GisTopologyEdge::getSourceId, sourceId)
            .eq(GisTopologyEdge::getTargetType, targetType)
            .eq(GisTopologyEdge::getTargetId, targetId)
            .eq(GisTopologyEdge::getEdgeType, edgeType)
            .ne(excludeEdgeId != null, GisTopologyEdge::getEdgeId, excludeEdgeId));
    }

    /**
     * 按起点对象查询全部拓扑边（不限关系类型）。
     *
     * @param sourceType 起点对象类型
     * @param sourceId   起点对象ID
     * @return 拓扑边列表
     */
    default List<GisTopologyEdge> selectBySource(String sourceType, Long sourceId) {
        if (sourceType == null || sourceId == null) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getSourceType, sourceType)
            .eq(GisTopologyEdge::getSourceId, sourceId));
    }

    /**
     * 按终点对象查询全部拓扑边（不限关系类型，用于反向查询关联对象）。
     *
     * @param targetType 终点对象类型
     * @param targetId   终点对象ID
     * @return 拓扑边列表
     */
    default List<GisTopologyEdge> selectByTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getTargetType, targetType)
            .eq(GisTopologyEdge::getTargetId, targetId));
    }

    /**
     * 物理删除指定起点与备注标记的拓扑边。
     * <p>
     * 供 SHP 导入重导前清理本链路数据使用：表上唯一索引含 del_flag，
     * 逻辑删除的旧边会同键冲突，机器生成的数据直接物理删除。
     * </p>
     *
     * @param sourceType 起点对象类型
     * @param sourceId   起点对象ID
     * @param remark     备注标记
     * @return 删除行数
     */
    @Delete("delete from gis_topology_edge where source_type = #{sourceType} and source_id = #{sourceId} and remark = #{remark}")
    int deleteBySourceAndRemark(@Param("sourceType") String sourceType, @Param("sourceId") Long sourceId,
                                @Param("remark") String remark);
}

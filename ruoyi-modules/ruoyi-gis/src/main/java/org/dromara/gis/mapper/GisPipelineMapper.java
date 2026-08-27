package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.vo.GisPipelineMaterialLengthVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisCommonStatusEnum;

import java.util.Collection;
import java.util.List;

/**
 * 管网基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineMapper extends GisDeptDataPermissionMapper<GisPipeline, GisPipelineVo> {

    /**
     * 按主键更新管网基础信息并应用部门数据权限。
     *
     * @param entity 管网基础信息
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisPipeline entity);

    /**
     * 判断管网编号是否存在。
     *
     * @param pipelineCode 管网编号
     * @param excludeId    排除的管网ID
     * @return true 表示存在
     */
    default boolean existsByPipelineCode(String pipelineCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getPipelineCode, pipelineCode)
            .ne(excludeId != null, GisPipeline::getPipelineId, excludeId));
    }

    /**
     * 按管网名称查询管网基础信息，不受当前部门数据权限过滤。
     *
     * @param pipelineName 管网名称
     * @return 管网基础信息，未找到时返回 {@code null}
     */
    default GisPipeline selectByPipelineName(String pipelineName) {
        List<GisPipeline> records = selectList(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getPipelineName, pipelineName)
            .orderByAsc(GisPipeline::getPipelineId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按起点或终点节点编号查询管网。
     *
     * @param nodeCode 节点编号
     * @return 使用该节点作为起点或终点的管网列表
     */
    default List<GisPipelineVo> selectByEndpointNodeCode(String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
            .and(wrapper -> wrapper
                .eq(GisPipeline::getStartNodeId, nodeCode)
                .or()
                .eq(GisPipeline::getEndNodeId, nodeCode)));
    }

    /**
     * 按起点节点编号查询管网。
     *
     * @param nodeCode 节点编号
     * @return 使用该节点作为起点的管网列表
     */
    default List<GisPipelineVo> selectByStartNodeCode(String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getStartNodeId, nodeCode)
            .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisPipeline::getPipelineCode, GisPipeline::getPipelineId));
    }

    /**
     * 按终点节点编号查询管网。
     *
     * @param nodeCode 节点编号
     * @return 使用该节点作为终点的管网列表
     */
    default List<GisPipelineVo> selectByEndNodeCode(String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getEndNodeId, nodeCode)
            .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisPipeline::getPipelineCode, GisPipeline::getPipelineId));
    }

    /**
     * 按终点节点编号集合查询启用管网，用于排口上游节点追溯。
     *
     * @param nodeCodes 终点节点编号集合
     * @return 启用管网列表，按管网编号、管网ID升序
     */
    default List<GisPipelineVo> selectEnabledByEndNodeCodes(Collection<String> nodeCodes) {
        List<String> codes = nodeCodes == null ? List.of() : nodeCodes.stream()
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (codes.isEmpty()) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
            .in(GisPipeline::getEndNodeId, codes)
            .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisPipeline::getPipelineCode, GisPipeline::getPipelineId));
    }

    /**
     * 判断节点编号是否被管网起点或终点引用。
     *
     * @param nodeCode 节点编号
     * @return true 表示已被引用
     */
    default boolean existsByEndpointNodeCode(String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) {
            return false;
        }
        return exists(Wrappers.lambdaQuery(GisPipeline.class)
            .and(wrapper -> wrapper
                .eq(GisPipeline::getStartNodeId, nodeCode)
                .or()
                .eq(GisPipeline::getEndNodeId, nodeCode)));
    }

    /**
     * 按管网类型统计管网总长度（不含已删除数据）。
     *
     * @param pipelineType 管网类型
     * @return 管网总长度（米），无数据时返回 0
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select coalesce(sum(total_length), 0)
        from gis_pipeline
        where pipeline_type = #{pipelineType}
          and del_flag = '0'
        """)
    Double sumLengthByType(@Param("pipelineType") String pipelineType);

    /**
     * 按管网类型统计各管材长度（不含已删除数据）。
     *
     * @param pipelineType 管网类型
     * @return 各管材长度列表，按长度降序
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select pipe_material as material, sum(total_length) as length
        from gis_pipeline
        where pipeline_type = #{pipelineType}
          and del_flag = '0'
          and pipe_material is not null
          and trim(pipe_material) <> ''
        group by pipe_material
        order by length desc, material
        """)
    List<GisPipelineMaterialLengthVo> selectMaterialLengthByType(@Param("pipelineType") String pipelineType);
}

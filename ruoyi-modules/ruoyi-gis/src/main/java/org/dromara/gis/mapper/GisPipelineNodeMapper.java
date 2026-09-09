package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 排水节点Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineNodeMapper extends GisDeptDataPermissionMapper<GisPipelineNode, GisPipelineNodeVo> {

    /**
     * 按主键更新排水节点并应用部门数据权限。
     *
     * @param entity 排水节点
     * @return 更新行数
     */
    @Override
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    int updateById(@Param(Constants.ENTITY) GisPipelineNode entity);

    /**
     * 查询节点编号集合中真实存在于节点表的编号，不应用部门数据权限。
     * <p>用于拓扑追溯的节点存在性校验：上游节点可能属于其他园区，
     * 按数据权限过滤会导致跨园区节点被误判为不存在而截断追溯。</p>
     *
     * @param nodeCodes 节点编号集合
     * @return 真实存在的节点编号集合
     */
    default Set<String> selectExistingNodeCodes(Collection<String> nodeCodes) {
        List<String> codes = nodeCodes == null ? List.of() : nodeCodes.stream()
            .filter(code -> code != null && !code.isBlank())
            .distinct()
            .toList();
        if (codes.isEmpty()) {
            return Set.of();
        }
        return selectList(Wrappers.lambdaQuery(GisPipelineNode.class)
                .select(GisPipelineNode::getNodeCode)
                .in(GisPipelineNode::getNodeCode, codes))
            .stream()
            .map(GisPipelineNode::getNodeCode)
            .collect(Collectors.toSet());
    }

    /**
     * 统计雨水井总数（不含已删除数据）。
     * 雨水井指节点类型为 RAIN_WELL 的节点，与雨水篦（RAIN_GRATE）独立区分。
     *
     * @return 雨水井总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_pipeline_node
        where node_type = 'RAIN_WELL'
          and del_flag = '0'
        """)
    Long countRainWell();

    /**
     * 统计雨水篦总数（不含已删除数据）。
     * 雨水篦指节点类型为 RAIN_GRATE 的节点，与雨水井（RAIN_WELL）独立区分。
     *
     * @return 雨水篦总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_pipeline_node
        where node_type = 'RAIN_GRATE'
          and del_flag = '0'
        """)
    Long countRainGrate();

    /**
     * 统计污水井总数（不含已删除数据）。
     *
     * @return 污水井总数
     */
    @DataPermission({
        @DataColumn(key = "deptName", value = "dept_id")
    })
    @Select("""
        select count(*)
        from gis_pipeline_node
        where node_type = 'SEWAGE_WELL'
          and del_flag = '0'
        """)
    Long countSewageWell();

    /**
     * 判断排水节点编号是否存在。
     *
     * @param nodeCode  排水节点编号
     * @param excludeId 排除的排水节点ID
     * @return true 表示存在
     */
    default boolean existsByNodeCode(String nodeCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisPipelineNode.class)
            .eq(GisPipelineNode::getNodeCode, nodeCode)
            .ne(excludeId != null, GisPipelineNode::getNodeId, excludeId));
    }

    /**
     * 按排水节点名称查询排水节点基础信息，不受当前部门数据权限过滤。
     *
     * @param pipelineNodeName 排水节点名称
     * @return 排水节点基础信息，未找到时返回 {@code null}
     */
    default GisPipelineNode selectByPipelineNodeName(String pipelineNodeName) {
        List<GisPipelineNode> records = selectList(Wrappers.lambdaQuery(GisPipelineNode.class)
            .eq(GisPipelineNode::getPipelineNodeName, pipelineNodeName)
            .orderByAsc(GisPipelineNode::getNodeId));
        return records.isEmpty() ? null : records.get(0);
    }

    /**
     * 按节点编号查询排水节点。
     *
     * @param nodeCode 节点编号
     * @return 排水节点
     */
    default GisPipelineNodeVo selectVoByNodeCode(String nodeCode) {
        if (nodeCode == null || nodeCode.isBlank()) {
            return null;
        }
        return selectVoOne(Wrappers.lambdaQuery(GisPipelineNode.class)
            .eq(GisPipelineNode::getNodeCode, nodeCode));
    }

    /**
     * 按节点编号批量查询节点映射。
     *
     * @param nodeCodes 节点编号集合
     * @return 节点编号到节点视图对象的映射
     */
    default Map<String, GisPipelineNodeVo> selectVoMapByNodeCodes(Collection<String> nodeCodes) {
        if (nodeCodes == null || nodeCodes.isEmpty()) {
            return Map.of();
        }
        List<String> cleanCodes = nodeCodes.stream()
            .filter(item -> item != null && !item.isBlank())
            .distinct()
            .toList();
        if (cleanCodes.isEmpty()) {
            return Map.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
            .in(GisPipelineNode::getNodeCode, cleanCodes))
            .stream()
            .filter(item -> item.getNodeCode() != null)
            .collect(Collectors.toMap(GisPipelineNodeVo::getNodeCode, item -> item, (left, right) -> left));
    }
}

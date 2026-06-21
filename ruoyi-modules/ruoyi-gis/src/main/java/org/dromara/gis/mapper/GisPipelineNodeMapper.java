package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;

import java.util.List;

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
     * 按管网统计排水节点数量。
     *
     * @param pipelineId 管网ID
     * @return 排水节点数量
     */
    default Long countByPipelineId(Long pipelineId) {
        return selectCount(Wrappers.lambdaQuery(GisPipelineNode.class)
            .eq(GisPipelineNode::getPipelineId, pipelineId));
    }

    /**
     * 按管网查询排水节点列表。
     *
     * @param pipelineId 管网ID
     * @return 排水节点列表
     */
    default List<GisPipelineNodeVo> selectByPipelineId(Long pipelineId) {
        if (pipelineId == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
            .eq(GisPipelineNode::getPipelineId, pipelineId));
    }
}

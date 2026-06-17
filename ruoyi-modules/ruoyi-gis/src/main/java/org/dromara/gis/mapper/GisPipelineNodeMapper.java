package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;

/**
 * 排水节点Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineNodeMapper extends BaseMapperPlus<GisPipelineNode, GisPipelineNodeVo> {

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
}

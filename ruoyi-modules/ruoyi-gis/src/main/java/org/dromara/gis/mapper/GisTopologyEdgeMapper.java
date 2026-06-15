package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;

/**
 * GIS上下游拓扑边 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisTopologyEdgeMapper extends BaseMapperPlus<GisTopologyEdge, GisTopologyEdgeVo> {

    /**
     * 判断上下游拓扑关系是否已存在。
     *
     * @param upstreamFeatureType 上游要素类型
     * @param upstreamBusinessId 上游业务ID
     * @param downstreamFeatureType 下游要素类型
     * @param downstreamBusinessId 下游业务ID
     * @param relationType 关系类型
     * @param edgeId 排除的拓扑边ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByRelation(String upstreamFeatureType, Long upstreamBusinessId,
                                     String downstreamFeatureType, Long downstreamBusinessId,
                                     String relationType, Long edgeId) {
        return this.lambda()
            .eq(GisTopologyEdge::getUpstreamFeatureType, upstreamFeatureType)
            .eq(GisTopologyEdge::getUpstreamBusinessId, upstreamBusinessId)
            .eq(GisTopologyEdge::getDownstreamFeatureType, downstreamFeatureType)
            .eq(GisTopologyEdge::getDownstreamBusinessId, downstreamBusinessId)
            .eq(GisTopologyEdge::getRelationType, relationType)
            .ne(edgeId != null, GisTopologyEdge::getEdgeId, edgeId)
            .exists();
    }
}

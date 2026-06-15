package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyDetailVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyNodeVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisFeatureTypeEnum;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.IGisTopologyEdgeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS上下游拓扑边 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisTopologyEdgeServiceImpl implements IGisTopologyEdgeService {

    private final GisTopologyEdgeMapper topologyEdgeMapper;
    private final GisSpatialFeatureMapper spatialFeatureMapper;

    @Override
    public GisTopologyEdgeVo queryById(Long edgeId) {
        return topologyEdgeMapper.selectVoById(edgeId);
    }

    @Override
    public PageResult<GisTopologyEdgeVo> queryPageList(GisTopologyEdgeBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisTopologyEdge> lqw = buildQueryWrapper(bo);
        Page<GisTopologyEdgeVo> result = topologyEdgeMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisTopologyEdgeVo> queryList(GisTopologyEdgeBo bo) {
        LambdaQueryWrapper<GisTopologyEdge> lqw = buildQueryWrapper(bo);
        return topologyEdgeMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisTopologyEdge> buildQueryWrapper(GisTopologyEdgeBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisTopologyEdge.class)
            .eqIfText(GisTopologyEdge::getUpstreamFeatureType, bo.getUpstreamFeatureType())
            .eqIfPresent(GisTopologyEdge::getUpstreamBusinessId, bo.getUpstreamBusinessId())
            .eqIfText(GisTopologyEdge::getDownstreamFeatureType, bo.getDownstreamFeatureType())
            .eqIfPresent(GisTopologyEdge::getDownstreamBusinessId, bo.getDownstreamBusinessId())
            .eqIfText(GisTopologyEdge::getRelationType, bo.getRelationType())
            .eqIfText(GisTopologyEdge::getStatus, bo.getStatus())
            .betweenParams(GisTopologyEdge::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByAsc(GisTopologyEdge::getSortOrder)
            .orderByDesc(GisTopologyEdge::getCreateTime)
            .build();
    }

    @Override
    public GisTopologyDetailVo queryPopupTopology(String featureType, Long businessId) {
        GisSpatialFeature currentFeature = spatialFeatureMapper.selectByBusiness(featureType, businessId);
        if (currentFeature == null) {
            throw new ServiceException("GIS空间要素不存在");
        }
        List<GisTopologyEdgeVo> edges = topologyEdgeMapper.selectVoList(QueryBuilder.lambda(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .and(wrapper -> wrapper
                .eq(GisTopologyEdge::getUpstreamFeatureType, featureType)
                .eq(GisTopologyEdge::getUpstreamBusinessId, businessId)
                .or()
                .eq(GisTopologyEdge::getDownstreamFeatureType, featureType)
                .eq(GisTopologyEdge::getDownstreamBusinessId, businessId))
            .orderByAsc(GisTopologyEdge::getSortOrder)
            .orderByAsc(GisTopologyEdge::getEdgeId)
            .build());

        GisTopologyDetailVo detail = new GisTopologyDetailVo();
        detail.setCurrent(toNode(currentFeature, null, "current", 0));
        detail.setUpstreams(edges.stream()
            .filter(edge -> featureType.equals(edge.getDownstreamFeatureType()) && businessId.equals(edge.getDownstreamBusinessId()))
            .map(edge -> toNode(edge.getUpstreamFeatureType(), edge.getUpstreamBusinessId(), edge.getRelationType(), "upstream", edge.getSortOrder()))
            .toList());
        detail.setDownstreams(edges.stream()
            .filter(edge -> featureType.equals(edge.getUpstreamFeatureType()) && businessId.equals(edge.getUpstreamBusinessId()))
            .map(edge -> toNode(edge.getDownstreamFeatureType(), edge.getDownstreamBusinessId(), edge.getRelationType(), "downstream", edge.getSortOrder()))
            .toList());
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisTopologyEdgeBo bo) {
        GisTopologyEdge edge = MapstructUtils.convert(bo, GisTopologyEdge.class);
        validEntityBeforeSave(edge);
        return topologyEdgeMapper.insert(edge) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisTopologyEdgeBo bo) {
        GisTopologyEdge edge = MapstructUtils.convert(bo, GisTopologyEdge.class);
        validEntityBeforeSave(edge);
        return topologyEdgeMapper.updateById(edge) > 0;
    }

    private void validEntityBeforeSave(GisTopologyEdge edge) {
        validFeatureType(edge.getUpstreamFeatureType());
        validFeatureType(edge.getDownstreamFeatureType());
        if (edge.getUpstreamFeatureType().equals(edge.getDownstreamFeatureType())
            && edge.getUpstreamBusinessId().equals(edge.getDownstreamBusinessId())) {
            throw new ServiceException("上下游对象不能相同");
        }
        if (edge.getSortOrder() == null) {
            edge.setSortOrder(0);
        }
        if (edge.getStatus() == null) {
            edge.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        }
        if (topologyEdgeMapper.existsByRelation(edge.getUpstreamFeatureType(), edge.getUpstreamBusinessId(),
            edge.getDownstreamFeatureType(), edge.getDownstreamBusinessId(), edge.getRelationType(), edge.getEdgeId())) {
            throw new ServiceException("上下游拓扑关系已存在");
        }
    }

    private void validFeatureType(String featureType) {
        boolean supported = Arrays.stream(GisFeatureTypeEnum.values())
            .anyMatch(item -> item.getCode().equals(featureType));
        if (!supported) {
            throw new ServiceException("不支持的GIS要素类型");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return topologyEdgeMapper.deleteByIds(ids) > 0;
    }

    private GisTopologyNodeVo toNode(String featureType, Long businessId, String relationType,
                                     String direction, Integer sortOrder) {
        GisSpatialFeature feature = spatialFeatureMapper.selectByBusiness(featureType, businessId);
        if (feature == null) {
            GisTopologyNodeVo node = new GisTopologyNodeVo();
            node.setFeatureType(featureType);
            node.setBusinessId(businessId);
            node.setRelationType(relationType);
            node.setDirection(direction);
            node.setSortOrder(sortOrder);
            return node;
        }
        return toNode(feature, relationType, direction, sortOrder);
    }

    private GisTopologyNodeVo toNode(GisSpatialFeature feature, String relationType,
                                     String direction, Integer sortOrder) {
        GisTopologyNodeVo node = new GisTopologyNodeVo();
        node.setFeatureType(feature.getFeatureType());
        node.setBusinessId(feature.getBusinessId());
        node.setFeatureCode(feature.getFeatureCode());
        node.setFeatureName(feature.getFeatureName());
        node.setLongitude(feature.getLongitude());
        node.setLatitude(feature.getLatitude());
        node.setRelationType(relationType);
        node.setDirection(direction);
        node.setSortOrder(sortOrder);
        return node;
    }
}

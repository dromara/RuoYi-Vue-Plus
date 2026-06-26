package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisTopologyEdge;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisTopologyDirectionEnum;
import org.dromara.gis.enums.GisTopologyEdgeTypeEnum;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.IGisTopologyService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * GIS轻量拓扑查询Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisTopologyServiceImpl implements IGisTopologyService {

    private final GisTopologyEdgeMapper topologyEdgeMapper;

    private final GisOutfallMapper outfallMapper;

    private final GisPipelineMapper pipelineMapper;

    private final GisPipelineNodeMapper pipelineNodeMapper;

    /**
     * 创建GIS轻量拓扑查询服务。
     *
     * @param topologyEdgeMapper 拓扑边Mapper
     * @param outfallMapper      排口Mapper
     * @param pipelineMapper     管网Mapper
     * @param pipelineNodeMapper 排水节点Mapper
     */
    public GisTopologyServiceImpl(GisTopologyEdgeMapper topologyEdgeMapper,
                                  GisOutfallMapper outfallMapper,
                                  GisPipelineMapper pipelineMapper,
                                  GisPipelineNodeMapper pipelineNodeMapper) {
        this.topologyEdgeMapper = topologyEdgeMapper;
        this.outfallMapper = outfallMapper;
        this.pipelineMapper = pipelineMapper;
        this.pipelineNodeMapper = pipelineNodeMapper;
    }

    /**
     * 查询指定业务对象拓扑关系。
     *
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 拓扑查询结果
     */
    @Override
    public GisTopologyResultVo queryTopology(String bizType, Long bizId) {
        validTopologyObjectType(bizType);
        if (bizId == null) {
            throw new ServiceException("业务对象ID不能为空");
        }
        List<GisTopologyEdgeVo> outgoing = topologyEdgeMapper.selectVoList(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getSourceType, bizType)
            .eq(GisTopologyEdge::getSourceId, bizId)
            .eq(GisTopologyEdge::getStatus, GisCommonStatusEnum.ENABLED.getCode()));
        List<GisTopologyEdgeVo> incoming = topologyEdgeMapper.selectVoList(Wrappers.lambdaQuery(GisTopologyEdge.class)
            .eq(GisTopologyEdge::getTargetType, bizType)
            .eq(GisTopologyEdge::getTargetId, bizId)
            .eq(GisTopologyEdge::getStatus, GisCommonStatusEnum.ENABLED.getCode()));
        List<GroupedEdge> edges = new ArrayList<>();
        outgoing.stream()
            .filter(this::isEnabled)
            .map(this::fillDisplayFields)
            .map(edge -> new GroupedEdge(GisTopologyDirectionEnum.OUTGOING, edge))
            .forEach(edges::add);
        incoming.stream()
            .filter(this::isEnabled)
            .map(this::fillDisplayFields)
            .map(edge -> new GroupedEdge(GisTopologyDirectionEnum.INCOMING, edge))
            .forEach(edges::add);

        GisTopologyResultVo result = new GisTopologyResultVo();
        result.setSource(resolveSource(bizType, bizId));
        result.setGroups(groupEdges(edges));
        result.setTotal((long) edges.size());
        return result;
    }

    /**
     * 判断拓扑边是否启用。
     *
     * @param edge 拓扑边
     * @return true 表示启用
     */
    private boolean isEnabled(GisTopologyEdgeVo edge) {
        return edge != null && GisCommonStatusEnum.ENABLED.getCode().equals(edge.getStatus());
    }

    /**
     * 按方向和关系类型分组。
     *
     * @param edges 拓扑边
     * @return 拓扑分组
     */
    private List<GisTopologyGroupVo> groupEdges(List<GroupedEdge> edges) {
        Map<String, List<GroupedEdge>> grouped = new LinkedHashMap<>();
        for (GroupedEdge edge : edges) {
            grouped.computeIfAbsent(edge.direction().getCode() + ":" + edge.edge().getEdgeType(), key -> new ArrayList<>()).add(edge);
        }
        return grouped.values().stream()
            .map(this::toGroup)
            .toList();
    }

    /**
     * 转换拓扑分组。
     *
     * @param edges 同组拓扑边
     * @return 拓扑分组
     */
    private GisTopologyGroupVo toGroup(List<GroupedEdge> edges) {
        GroupedEdge first = edges.getFirst();
        GisTopologyGroupVo group = new GisTopologyGroupVo();
        group.setDirection(first.direction().getCode());
        group.setDirectionName(first.direction().getInfo());
        group.setEdgeType(first.edge().getEdgeType());
        group.setEdgeTypeName(GisTopologyEdgeTypeEnum.getInfoByCode(first.edge().getEdgeType()));
        group.setItems(edges.stream().map(GroupedEdge::edge).toList());
        group.setTotal((long) edges.size());
        return group;
    }

    /**
     * 补全起点和终点展示字段。
     *
     * @param edge 拓扑边
     * @return 拓扑边
     */
    private GisTopologyEdgeVo fillDisplayFields(GisTopologyEdgeVo edge) {
        TopologyObjectInfo source = resolveObject(edge.getSourceType(), edge.getSourceId());
        edge.setSourceName(source.name());
        edge.setSourceCode(source.code());
        edge.setSourceLocated(source.located());
        TopologyObjectInfo target = resolveObject(edge.getTargetType(), edge.getTargetId());
        edge.setTargetName(target.name());
        edge.setTargetCode(target.code());
        edge.setTargetLocated(target.located());
        return edge;
    }

    /**
     * 查询源对象地图摘要。
     *
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 地图摘要
     */
    private GisMapSearchItemVo resolveSource(String bizType, Long bizId) {
        TopologyObjectInfo object = resolveObject(bizType, bizId);
        GisMapSearchItemVo item = new GisMapSearchItemVo();
        item.setFeatureId(bizType + ":" + bizId);
        item.setBizType(bizType);
        item.setBizId(bizId);
        item.setLayerCode(GisMapBizTypeEnum.fromCode(bizType).map(GisMapBizTypeEnum::getLayerCode).orElse(null));
        item.setName(object.name());
        item.setCode(object.code());
        item.setStatus(object.status());
        item.setLongitude(object.longitude());
        item.setLatitude(object.latitude());
        item.setGeometryType(object.geometryType());
        item.setGeometry(object.geometry());
        item.setLocated(object.located());
        return item;
    }

    /**
     * 查询拓扑对象基础信息。
     *
     * @param objectType 对象类型
     * @param objectId   对象ID
     * @return 对象基础信息
     */
    private TopologyObjectInfo resolveObject(String objectType, Long objectId) {
        if (GisMapBizTypeEnum.OUTFALL.getCode().equals(objectType)) {
            GisOutfallVo outfall = outfallMapper.selectVoById(objectId);
            return outfall == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(outfall.getOutfallName(), outfall.getOutfallCode(), outfall.getStatus(),
                    outfall.getLongitude(), outfall.getLatitude(), null, null, outfall.getLongitude() != null && outfall.getLatitude() != null);
        }
        if (GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(objectType)) {
            GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(objectId);
            return node == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(node.getPipelineNodeName(), node.getNodeCode(), node.getStatus(),
                    node.getLongitude(), node.getLatitude(), null, null, node.getLongitude() != null && node.getLatitude() != null);
        }
        if (GisMapBizTypeEnum.PIPELINE.getCode().equals(objectType)) {
            GisPipelineVo pipeline = pipelineMapper.selectVoById(objectId);
            return pipeline == null
                ? TopologyObjectInfo.missing(objectId)
                : new TopologyObjectInfo(pipeline.getPipelineName(), pipeline.getPipelineCode(), pipeline.getStatus(),
                    null, null, StringUtils.isBlank(pipeline.getLineJson()) ? null : "LineString", pipeline.getLineJson(),
                    StringUtils.isNotBlank(pipeline.getLineJson()));
        }
        return TopologyObjectInfo.missing(objectId);
    }

    /**
     * 校验拓扑对象类型。
     *
     * @param objectType 拓扑对象类型
     */
    private void validTopologyObjectType(String objectType) {
        if (!GisMapBizTypeEnum.OUTFALL.getCode().equals(objectType)
            && !GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(objectType)
            && !GisMapBizTypeEnum.PIPELINE.getCode().equals(objectType)) {
            throw new ServiceException("拓扑对象类型不正确");
        }
    }

    /**
     * 分组拓扑边。
     *
     * @param direction 当前对象视角方向
     * @param edge      拓扑边
     */
    private record GroupedEdge(GisTopologyDirectionEnum direction, GisTopologyEdgeVo edge) {
    }

    /**
     * 拓扑对象基础信息。
     */
    private record TopologyObjectInfo(String name, String code, String status, Double longitude, Double latitude,
                                      String geometryType, String geometry, Boolean located) {

        /**
         * 构造缺失对象信息。
         *
         * @param objectId 对象ID
         * @return 缺失对象信息
         */
        private static TopologyObjectInfo missing(Long objectId) {
            String fallback = Objects.toString(objectId, null);
            return new TopologyObjectInfo(fallback, fallback, null, null, null, null, null, false);
        }
    }
}

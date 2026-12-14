package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;
import org.dromara.gis.domain.vo.GisTopologyGroupVo;
import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisTopologyService;
import org.dromara.gis.util.GisGeoJsonUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * GIS轻量拓扑查询Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisTopologyServiceImpl implements IGisTopologyService {

    private static final int MAX_DEPTH = 5;

    private final GisOutfallMapper outfallMapper;

    private final GisEnterpriseMapper enterpriseMapper;

    private final GisRiverMapper riverMapper;

    private final GisPipelineMapper pipelineMapper;

    private final GisPipelineNodeMapper pipelineNodeMapper;

    /**
     * 创建GIS轻量拓扑查询服务。
     *
     * @param outfallMapper      排口Mapper
     * @param enterpriseMapper   企业Mapper
     * @param riverMapper        河道Mapper
     * @param pipelineMapper     管网Mapper
     * @param pipelineNodeMapper 排水节点Mapper
     */
    public GisTopologyServiceImpl(GisOutfallMapper outfallMapper,
                                  GisEnterpriseMapper enterpriseMapper,
                                  GisRiverMapper riverMapper,
                                  GisPipelineMapper pipelineMapper,
                                  GisPipelineNodeMapper pipelineNodeMapper) {
        this.outfallMapper = outfallMapper;
        this.enterpriseMapper = enterpriseMapper;
        this.riverMapper = riverMapper;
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
        GisMapBizTypeEnum type = validTopologyObjectType(bizType);
        if (bizId == null) {
            throw new ServiceException("业务对象ID不能为空");
        }
        return switch (type) {
            case PIPELINE_NODE -> queryPipelineNodeTopology(bizId);
            case PIPELINE -> queryPipelineTopology(bizId);
            case OUTFALL -> queryOutfallTopology(bizId);
            case RIVER -> queryRiverTopology(bizId);
            default -> throw new ServiceException("拓扑对象类型不正确");
        };
    }

    /**
     * 查询排水节点上下游管网。
     *
     * @param nodeId 节点ID
     * @return 拓扑查询结果
     */
    private GisTopologyResultVo queryPipelineNodeTopology(Long nodeId) {
        GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(nodeId);
        ensureExists(node);
        GisMapSearchItemVo source = pipelineNodeSearchItem(node);
        List<GisTopologyEdgeVo> inlet = inletPipelines(node.getNodeCode(), node, new HashSet<>(), 1,
            "PIPELINE_INLET", "上游管网接入节点");
        List<GisTopologyEdgeVo> outlet = outletPipelines(node.getNodeCode(), node, new HashSet<>(), 1,
            "PIPELINE_OUTLET", "节点接出下游管网");
        return result(source, nonEmptyGroups(
            group("UPSTREAM", "上游接入", "PIPELINE_INLET", "接入管网", inlet),
            group("DOWNSTREAM", "下游接出", "PIPELINE_OUTLET", "接出管网", outlet)
        ));
    }

    /**
     * 查询管网上下游链路和端点节点。
     *
     * @param pipelineId 管网ID
     * @return 拓扑查询结果
     */
    private GisTopologyResultVo queryPipelineTopology(Long pipelineId) {
        GisPipelineVo pipeline = pipelineMapper.selectVoById(pipelineId);
        ensureExists(pipeline);
        GisMapSearchItemVo source = pipelineSearchItem(pipeline);
        GisPipelineNodeVo startNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId());
        GisPipelineNodeVo endNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId());
        Set<String> upstreamVisited = new HashSet<>();
        upstreamVisited.add(pipelineKey(pipeline));
        Set<String> downstreamVisited = new HashSet<>();
        downstreamVisited.add(pipelineKey(pipeline));
        return result(source, nonEmptyGroups(
            group("RELATED", "端点节点", "PIPELINE_ENDPOINT", "起终点节点", endpointEdges(pipeline, startNode, endNode)),
            group("UPSTREAM", "上游管网", "PIPELINE_UPSTREAM", "上游管网",
                inletPipelines(pipeline.getStartNodeId(), startNode, upstreamVisited, 1, "PIPELINE_UPSTREAM", "上游管网接入")),
            group("DOWNSTREAM", "下游管网", "PIPELINE_DOWNSTREAM", "下游管网",
                outletPipelines(pipeline.getEndNodeId(), endNode, downstreamVisited, 1, "PIPELINE_DOWNSTREAM", "下游管网接出"))
        ));
    }

    /**
     * 查询排口关联企业、河道和同河道排口。
     *
     * @param outfallId 排口ID
     * @return 拓扑查询结果
     */
    private GisTopologyResultVo queryOutfallTopology(Long outfallId) {
        GisOutfallVo outfall = outfallMapper.selectVoById(outfallId);
        ensureExists(outfall);
        GisMapSearchItemVo source = outfallSearchItem(outfall);
        if (GisOutfallTargetTypeEnum.isEnterpriseType(outfall.getTargetType())) {
            return result(source, nonEmptyGroups(
                group("UPSTREAM", "关联企业", "OUTFALL_ENTERPRISE", "所属企业", outfallOwnerEdges(source, outfall)),
                group("RELATED", "同企业排口", "SAME_ENTERPRISE_OUTFALL", "同企业排口", sameOwnerOutfallEdges(source, outfall))
            ));
        }
        if (GisOutfallTargetTypeEnum.RIVER.getCode().equals(outfall.getTargetType())) {
            return result(source, nonEmptyGroups(
                group("UPSTREAM", "关联河道", "OUTFALL_RIVER", "接入河道", outfallOwnerEdges(source, outfall)),
                group("RELATED", "同河道排口", "SAME_RIVER_OUTFALL", "同河道排口", sameOwnerOutfallEdges(source, outfall))
            ));
        }
        return result(source, nonEmptyGroups(
            group("UPSTREAM", "所属对象", "OUTFALL_OWNER", "所属对象", outfallOwnerEdges(source, outfall)),
            group("RELATED", "同对象排口", "SAME_OWNER_OUTFALL", "同对象排口", sameOwnerOutfallEdges(source, outfall))
        ));
    }

    /**
     * 查询河道接入排口。
     *
     * @param riverId 河道ID
     * @return 拓扑查询结果
     */
    private GisTopologyResultVo queryRiverTopology(Long riverId) {
        GisRiverVo river = riverMapper.selectVoById(riverId);
        ensureExists(river);
        GisMapSearchItemVo source = riverSearchItem(river);
        List<GisTopologyEdgeVo> inlets = safeList(outfallMapper.selectEnabledByTarget(
            GisOutfallTargetTypeEnum.RIVER.getCode(), riverId)).stream()
            .map(this::outfallSearchItem)
            .map(outfall -> edge(outfall, source, "RIVER_INLET_OUTFALL", "排口接入河道"))
            .toList();
        return result(source, nonEmptyGroups(
            group("UPSTREAM", "接入排口", "RIVER_INLET_OUTFALL", "接入排口", inlets)
        ));
    }

    /**
     * 递归查询接入当前节点的上游管网。
     *
     * @param nodeCode         当前节点编号
     * @param node             当前节点
     * @param visitedPipelines 已访问管网
     * @param depth            当前深度
     * @param edgeType         关系类型
     * @param flowDirection    流向描述
     * @return 拓扑边列表
     */
    private List<GisTopologyEdgeVo> inletPipelines(String nodeCode, GisPipelineNodeVo node, Set<String> visitedPipelines, int depth,
                                                   String edgeType, String flowDirection) {
        if (StringUtils.isBlank(nodeCode) || depth > MAX_DEPTH) {
            return List.of();
        }
        List<GisTopologyEdgeVo> items = new ArrayList<>();
        GisMapSearchItemVo targetNode = node == null ? pipelineNodeFallbackSearchItem(nodeCode) : pipelineNodeSearchItem(node);
        for (GisPipelineVo pipeline : safeList(pipelineMapper.selectByEndNodeCode(nodeCode))) {
            if (!visitedPipelines.add(pipelineKey(pipeline))) {
                continue;
            }
            GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
            items.add(edge(pipelineItem, targetNode, edgeType, flowDirection));
            GisPipelineNodeVo upstreamNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId());
            items.addAll(inletPipelines(pipeline.getStartNodeId(), upstreamNode, visitedPipelines, depth + 1, edgeType, flowDirection));
        }
        return items;
    }

    /**
     * 递归查询从当前节点接出的下游管网。
     *
     * @param nodeCode         当前节点编号
     * @param node             当前节点
     * @param visitedPipelines 已访问管网
     * @param depth            当前深度
     * @param edgeType         关系类型
     * @param flowDirection    流向描述
     * @return 拓扑边列表
     */
    private List<GisTopologyEdgeVo> outletPipelines(String nodeCode, GisPipelineNodeVo node, Set<String> visitedPipelines, int depth,
                                                    String edgeType, String flowDirection) {
        if (StringUtils.isBlank(nodeCode) || depth > MAX_DEPTH) {
            return List.of();
        }
        List<GisTopologyEdgeVo> items = new ArrayList<>();
        GisMapSearchItemVo sourceNode = node == null ? pipelineNodeFallbackSearchItem(nodeCode) : pipelineNodeSearchItem(node);
        for (GisPipelineVo pipeline : safeList(pipelineMapper.selectByStartNodeCode(nodeCode))) {
            if (!visitedPipelines.add(pipelineKey(pipeline))) {
                continue;
            }
            GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
            items.add(edge(sourceNode, pipelineItem, edgeType, flowDirection));
            GisPipelineNodeVo downstreamNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId());
            items.addAll(outletPipelines(pipeline.getEndNodeId(), downstreamNode, visitedPipelines, depth + 1, edgeType, flowDirection));
        }
        return items;
    }

    /**
     * 构造管网端点节点关系。
     *
     * @param pipeline  管网
     * @param startNode 起点节点
     * @param endNode   终点节点
     * @return 拓扑边列表
     */
    private List<GisTopologyEdgeVo> endpointEdges(GisPipelineVo pipeline, GisPipelineNodeVo startNode, GisPipelineNodeVo endNode) {
        List<GisTopologyEdgeVo> items = new ArrayList<>();
        GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
        if (startNode != null) {
            items.add(edge(pipelineNodeSearchItem(startNode), pipelineItem, "PIPELINE_ENDPOINT", "管网起点节点"));
        }
        if (endNode != null) {
            items.add(edge(pipelineItem, pipelineNodeSearchItem(endNode), "PIPELINE_ENDPOINT", "管网终点节点"));
        }
        return items;
    }

    /**
     * 构造排口所属对象关系。
     *
     * @param source  排口摘要
     * @param outfall 排口
     * @return 拓扑边列表
     */
    private List<GisTopologyEdgeVo> outfallOwnerEdges(GisMapSearchItemVo source, GisOutfallVo outfall) {
        if (outfall.getTargetType() == null || outfall.getTargetId() == null) {
            return List.of();
        }
        if (GisOutfallTargetTypeEnum.isEnterpriseType(outfall.getTargetType())) {
            GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(outfall.getTargetId());
            return enterprise == null ? List.of() : List.of(edge(enterpriseSearchItem(enterprise), source, "OUTFALL_ENTERPRISE", "企业排水接入排口"));
        }
        if (GisOutfallTargetTypeEnum.RIVER.getCode().equals(outfall.getTargetType())) {
            GisRiverVo river = riverMapper.selectVoById(outfall.getTargetId());
            return river == null ? List.of() : List.of(edge(source, riverSearchItem(river), "OUTFALL_RIVER", "排口接入河道"));
        }
        return List.of();
    }

    /**
     * 构造同一所属对象下的排口关系。
     *
     * @param source  排口摘要
     * @param outfall 排口
     * @return 拓扑边列表
     */
    private List<GisTopologyEdgeVo> sameOwnerOutfallEdges(GisMapSearchItemVo source, GisOutfallVo outfall) {
        if (outfall.getTargetType() == null || outfall.getTargetId() == null) {
            return List.of();
        }
        String edgeType = GisOutfallTargetTypeEnum.RIVER.getCode().equals(outfall.getTargetType())
            ? "SAME_RIVER_OUTFALL" : "SAME_OWNER_OUTFALL";
        String edgeName = GisOutfallTargetTypeEnum.RIVER.getCode().equals(outfall.getTargetType())
            ? "共享接入河道" : "共享所属对象";
        List<GisOutfallVo> siblings = GisOutfallTargetTypeEnum.isEnterpriseType(outfall.getTargetType())
            ? safeList(outfallMapper.selectByEnterpriseTarget(outfall.getTargetId()))
            : safeList(outfallMapper.selectByTarget(outfall.getTargetType(), outfall.getTargetId()));
        return siblings.stream()
            .filter(item -> !Objects.equals(item.getOutfallId(), outfall.getOutfallId()))
            .map(this::outfallSearchItem)
            .map(item -> edge(source, item, edgeType, edgeName))
            .toList();
    }

    /**
     * 构造管网地图摘要。
     *
     * @param pipeline 管网
     * @return 地图摘要
     */
    private GisMapSearchItemVo pipelineSearchItem(GisPipelineVo pipeline) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.PIPELINE, pipeline.getPipelineId(),
            pipeline.getPipelineName(), pipeline.getPipelineCode(), pipeline.getStatus());
        item.setGeometryType(StringUtils.isBlank(pipeline.getLineJson()) ? null : "LineString");
        item.setGeometry(pipeline.getLineJson());
        item.setLocated(StringUtils.isNotBlank(pipeline.getLineJson()));
        return item;
    }

    /**
     * 构造排水节点地图摘要。
     *
     * @param node 排水节点
     * @return 地图摘要
     */
    private GisMapSearchItemVo pipelineNodeSearchItem(GisPipelineNodeVo node) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.PIPELINE_NODE, node.getNodeId(),
            node.getPipelineNodeName(), node.getNodeCode(), node.getStatus());
        item.setLongitude(node.getLongitude());
        item.setLatitude(node.getLatitude());
        item.setLocated(node.getLongitude() != null && node.getLatitude() != null);
        return item;
    }

    /**
     * 构造缺失节点的地图摘要。
     *
     * @param nodeCode 节点编号
     * @return 地图摘要
     */
    private GisMapSearchItemVo pipelineNodeFallbackSearchItem(String nodeCode) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.PIPELINE_NODE, null, nodeCode, nodeCode, null);
        item.setLocated(false);
        return item;
    }

    /**
     * 构造排口地图摘要。
     *
     * @param outfall 排口
     * @return 地图摘要
     */
    private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.OUTFALL, outfall.getOutfallId(),
            outfall.getOutfallName(), outfall.getOutfallCode(), outfall.getStatus());
        item.setLongitude(outfall.getLongitude());
        item.setLatitude(outfall.getLatitude());
        item.setLocated(outfall.getLongitude() != null && outfall.getLatitude() != null);
        return item;
    }

    /**
     * 构造河道地图摘要。
     *
     * @param river 河道
     * @return 地图摘要
     */
    private GisMapSearchItemVo riverSearchItem(GisRiverVo river) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.RIVER, river.getRiverId(),
            river.getRiverName(), river.getRiverCode(), river.getStatus());
        // 河道边界可能是面（水域图斑）或线（河道中心线），按边界几何类型输出
        item.setGeometryType(StringUtils.isBlank(river.getBoundaryJson()) ? null
            : GisGeoJsonUtil.resolveGeometryType(river.getBoundaryJson()));
        item.setGeometry(river.getBoundaryJson());
        item.setLocated(StringUtils.isNotBlank(river.getBoundaryJson()));
        return item;
    }

    /**
     * 构造企业地图摘要。
     *
     * @param enterprise 企业
     * @return 地图摘要
     */
    private GisMapSearchItemVo enterpriseSearchItem(GisEnterpriseVo enterprise) {
        GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.ENTERPRISE, enterprise.getEnterpriseId(),
            enterprise.getEnterpriseName(), enterprise.getEnterpriseCode(), enterprise.getStatus());
        item.setLongitude(enterprise.getLongitude());
        item.setLatitude(enterprise.getLatitude());
        item.setLocated(enterprise.getLongitude() != null && enterprise.getLatitude() != null);
        return item;
    }

    /**
     * 构造通用地图摘要。
     *
     * @param type   业务类型
     * @param bizId  业务ID
     * @param name   名称
     * @param code   编码
     * @param status 状态
     * @return 地图摘要
     */
    private GisMapSearchItemVo baseSearchItem(GisMapBizTypeEnum type, Long bizId, String name, String code, String status) {
        GisMapSearchItemVo item = new GisMapSearchItemVo();
        item.setFeatureId(type.getCode() + ":" + bizId);
        item.setBizType(type.getCode());
        item.setBizId(bizId);
        item.setLayerCode(type.getLayerCode());
        item.setName(name);
        item.setCode(code);
        item.setStatus(status);
        return item;
    }

    /**
     * 构造查询结果。
     *
     * @param source 源要素摘要
     * @param groups 拓扑分组
     * @return 查询结果
     */
    private GisTopologyResultVo result(GisMapSearchItemVo source, List<GisTopologyGroupVo> groups) {
        GisTopologyResultVo result = new GisTopologyResultVo();
        result.setSource(source);
        result.setGroups(groups);
        result.setTotal(groups.stream()
            .map(GisTopologyGroupVo::getTotal)
            .filter(Objects::nonNull)
            .reduce(0L, Long::sum));
        return result;
    }

    /**
     * 构造拓扑分组。
     *
     * @param direction     方向
     * @param directionName 方向名称
     * @param edgeType      关系类型
     * @param edgeTypeName  关系类型名称
     * @param items         拓扑边列表
     * @return 拓扑分组
     */
    private GisTopologyGroupVo group(String direction, String directionName, String edgeType, String edgeTypeName,
                                     List<GisTopologyEdgeVo> items) {
        GisTopologyGroupVo group = new GisTopologyGroupVo();
        group.setDirection(direction);
        group.setDirectionName(directionName);
        group.setEdgeType(edgeType);
        group.setEdgeTypeName(edgeTypeName);
        group.setItems(items == null ? List.of() : items);
        group.setTotal((long) group.getItems().size());
        return group;
    }

    /**
     * 过滤空分组。
     *
     * @param groups 候选分组
     * @return 非空分组
     */
    private List<GisTopologyGroupVo> nonEmptyGroups(GisTopologyGroupVo... groups) {
        return Arrays.stream(groups)
            .filter(item -> item.getItems() != null && !item.getItems().isEmpty())
            .toList();
    }

    /**
     * 构造虚拟拓扑边。
     *
     * @param source        起点摘要
     * @param target        终点摘要
     * @param edgeType      关系类型
     * @param flowDirection 流向描述
     * @return 虚拟拓扑边
     */
    private GisTopologyEdgeVo edge(GisMapSearchItemVo source, GisMapSearchItemVo target, String edgeType, String flowDirection) {
        return edge(GisMapBizTypeEnum.fromCode(source.getBizType()).orElseThrow(),
            source.getBizId(), source.getName(), source.getCode(), source.getLocated(),
            GisMapBizTypeEnum.fromCode(target.getBizType()).orElseThrow(),
            target.getBizId(), target.getName(), target.getCode(), target.getLocated(),
            edgeType, flowDirection);
    }

    /**
     * 构造虚拟拓扑边。
     *
     * @param sourceType    起点类型
     * @param sourceId      起点ID
     * @param sourceName    起点名称
     * @param sourceCode    起点编码
     * @param sourceLocated 起点是否可定位
     * @param targetType    终点类型
     * @param targetId      终点ID
     * @param targetName    终点名称
     * @param targetCode    终点编码
     * @param targetLocated 终点是否可定位
     * @param edgeType      关系类型
     * @param flowDirection 流向描述
     * @return 虚拟拓扑边
     */
    private GisTopologyEdgeVo edge(GisMapBizTypeEnum sourceType, Long sourceId, String sourceName, String sourceCode, Boolean sourceLocated,
                                   GisMapBizTypeEnum targetType, Long targetId, String targetName, String targetCode, Boolean targetLocated,
                                   String edgeType, String flowDirection) {
        GisTopologyEdgeVo edge = new GisTopologyEdgeVo();
        edge.setSourceType(sourceType.getCode());
        edge.setSourceId(sourceId);
        edge.setSourceName(sourceName);
        edge.setSourceCode(sourceCode);
        edge.setSourceLocated(Boolean.TRUE.equals(sourceLocated));
        edge.setTargetType(targetType.getCode());
        edge.setTargetId(targetId);
        edge.setTargetName(targetName);
        edge.setTargetCode(targetCode);
        edge.setTargetLocated(Boolean.TRUE.equals(targetLocated));
        edge.setEdgeType(edgeType);
        edge.setFlowDirection(flowDirection);
        edge.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        return edge;
    }

    /**
     * 校验拓扑对象类型。
     *
     * @param objectType 拓扑对象类型
     * @return 业务类型
     */
    private GisMapBizTypeEnum validTopologyObjectType(String objectType) {
        return GisMapBizTypeEnum.fromCode(objectType)
            .filter(type -> type == GisMapBizTypeEnum.OUTFALL
                || type == GisMapBizTypeEnum.PIPELINE_NODE
                || type == GisMapBizTypeEnum.PIPELINE
                || type == GisMapBizTypeEnum.RIVER)
            .orElseThrow(() -> new ServiceException("拓扑对象类型不正确"));
    }

    /**
     * 校验业务对象是否存在。
     *
     * @param object 业务对象
     */
    private void ensureExists(Object object) {
        if (object == null) {
            throw new ServiceException("地图要素不存在或无权访问");
        }
    }

    /**
     * 构造管网访问键。
     *
     * @param pipeline 管网
     * @return 管网访问键
     */
    private String pipelineKey(GisPipelineVo pipeline) {
        if (pipeline == null) {
            return "PIPELINE:null";
        }
        if (pipeline.getPipelineId() != null) {
            return "PIPELINE:" + pipeline.getPipelineId();
        }
        return "PIPELINE_CODE:" + pipeline.getPipelineCode();
    }

    /**
     * 将可能为空的Mapper返回值转为空列表。
     *
     * @param list 原始列表
     * @param <T>  元素类型
     * @return 非空列表
     */
    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}

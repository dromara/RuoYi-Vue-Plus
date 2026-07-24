package org.dromara.gis.service.cache;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.GisMapFeatureAssembler;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * GIS地图周边候选池缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMapNearbyCandidateCacheService {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;

    /**
     * 查询周边候选点要素。
     *
     * @param bizTypes        业务类型集合
     * @param includeDisabled 是否包含禁用数据
     * @param userId          当前用户ID
     * @return 周边候选点要素
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_MAP_NEARBY_CANDIDATE,
        key = "T(org.dromara.gis.service.cache.GisMapNearbyCandidateCacheService).cacheKey(#bizTypes, #includeDisabled, #userId)")
    public GisCacheListValue<GisMapSearchItemVo> queryCandidates(List<String> bizTypes, boolean includeDisabled, Long userId) {
        List<GisMapSearchItemVo> items = new ArrayList<>();
        for (GisMapBizTypeEnum bizType : nearbyBizTypes(bizTypes)) {
            items.addAll(queryCandidates(bizType, includeDisabled));
        }
        return GisCacheListValue.of(items);
    }

    /**
     * 构建周边候选池缓存键。
     *
     * @param bizTypes        业务类型集合
     * @param includeDisabled 是否包含禁用数据
     * @param userId          当前用户ID
     * @return 缓存键
     */
    public static String cacheKey(List<String> bizTypes, boolean includeDisabled, Long userId) {
        return "userId=" + (userId == null ? 0L : userId)
            + ":includeDisabled=" + includeDisabled
            + ":bizTypes=" + normalizedBizTypes(bizTypes);
    }

    /**
     * 归一化业务类型集合。
     *
     * @param bizTypes 业务类型集合
     * @return 归一化业务类型
     */
    public static String normalizedBizTypes(List<String> bizTypes) {
        if (bizTypes == null || bizTypes.isEmpty()) {
            return "*";
        }
        return bizTypes.stream()
            .filter(StringUtils::isNotBlank)
            .map(StringUtils::trim)
            .distinct()
            .sorted()
            .collect(Collectors.joining(","));
    }

    /**
     * 按业务类型查询周边候选点要素。
     *
     * @param bizType         业务类型
     * @param includeDisabled 是否包含禁用数据
     * @return 周边候选点要素
     */
    private List<GisMapSearchItemVo> queryCandidates(GisMapBizTypeEnum bizType, boolean includeDisabled) {
        return switch (bizType) {
            case ENTERPRISE -> safeList(enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(!includeDisabled, GisEnterprise::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::enterpriseSearchItem)
                .toList();
            case OUTFALL -> safeList(outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                .eq(!includeDisabled, GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::outfallSearchItem)
                .toList();
            case EMERGENCY_POOL -> safeList(emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                .eq(!includeDisabled, GisEmergencyPool::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::emergencyPoolSearchItem)
                .toList();
            case HYDRAULIC_FACILITY -> safeList(hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                .eq(!includeDisabled, GisHydraulicFacility::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::hydraulicFacilitySearchItem)
                .toList();
            case PIPELINE -> nearbyPipelineCandidates(includeDisabled);
            case PIPELINE_NODE -> safeList(pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                .eq(!includeDisabled, GisPipelineNode::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::pipelineNodeSearchItem)
                .toList();
            case MONITOR_DEVICE -> safeList(monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                .eq(!includeDisabled, GisMonitorDevice::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::monitorDeviceSearchItem)
                .toList();
            case RIVER, MARKER -> List.of();
        };
    }

    /**
     * 解析周边查询支持的候选类型。
     *
     * @param bizTypes 业务类型集合
     * @return 支持的候选类型
     */
    private List<GisMapBizTypeEnum> nearbyBizTypes(List<String> bizTypes) {
        List<GisMapBizTypeEnum> supported = List.of(
            GisMapBizTypeEnum.ENTERPRISE,
            GisMapBizTypeEnum.OUTFALL,
            GisMapBizTypeEnum.EMERGENCY_POOL,
            GisMapBizTypeEnum.HYDRAULIC_FACILITY,
            GisMapBizTypeEnum.PIPELINE,
            GisMapBizTypeEnum.PIPELINE_NODE,
            GisMapBizTypeEnum.MONITOR_DEVICE
        );
        if (bizTypes == null || bizTypes.isEmpty()) {
            return supported;
        }
        Set<String> requested = bizTypes.stream()
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.toSet());
        return supported.stream()
            .filter(item -> requested.contains(item.getCode()))
            .toList();
    }

    /**
     * 查询周边管网候选要素。
     *
     * @param includeDisabled 是否包含禁用数据
     * @return 周边管网候选要素
     */
    private List<GisMapSearchItemVo> nearbyPipelineCandidates(boolean includeDisabled) {
        return safeList(pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(!includeDisabled, GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
            .peek(this::enrichPipelineEndpoints)
            .map(this::nearbyPipelineSearchItem)
            .filter(Objects::nonNull)
            .toList();
    }

    /**
     * 将管网转换为可参与周边距离计算的摘要。
     *
     * @param pipeline 管网
     * @return 周边候选摘要
     */
    private GisMapSearchItemVo nearbyPipelineSearchItem(GisPipelineVo pipeline) {
        List<GisPipelineNodeVo> anchors = new ArrayList<>();
        anchors.add(pipeline.getStartNode());
        anchors.add(pipeline.getEndNode());
        anchors = anchors.stream()
            .filter(Objects::nonNull)
            .filter(node -> isValidCoordinate(node.getLongitude(), node.getLatitude()))
            .toList();
        if (anchors.isEmpty()) {
            return null;
        }
        GisMapSearchItemVo item = pipelineSearchItem(pipeline);
        item.setLongitude(anchors.getFirst().getLongitude());
        item.setLatitude(anchors.getFirst().getLatitude());
        item.setLocated(true);
        return item;
    }

    /**
     * 补齐管网起终点节点。
     *
     * @param pipeline 管网
     */
    private void enrichPipelineEndpoints(GisPipelineVo pipeline) {
        if (pipeline.getStartNodeId() != null && pipeline.getStartNode() == null) {
            pipeline.setStartNode(pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId()));
        }
        if (pipeline.getEndNodeId() != null && pipeline.getEndNode() == null) {
            pipeline.setEndNode(pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId()));
        }
    }

    private GisMapSearchItemVo enterpriseSearchItem(GisEnterpriseVo enterprise) {
        return toSearchItem(GisMapBizTypeEnum.ENTERPRISE, enterprise.getEnterpriseId(), enterprise.getEnterpriseName(),
            enterprise.getEnterpriseCode(), enterprise.getStatus(), enterprise.getLongitude(), enterprise.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromEnterpriseOrNull(enterprise, GisMapBizTypeEnum.ENTERPRISE.getLayerCode()) != null, enterprise);
    }

    private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall) {
        return toSearchItem(GisMapBizTypeEnum.OUTFALL, outfall.getOutfallId(), outfall.getOutfallName(),
            outfall.getOutfallCode(), outfall.getStatus(), outfall.getLongitude(), outfall.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromOutfallOrNull(outfall, GisMapBizTypeEnum.OUTFALL.getLayerCode()) != null, outfall);
    }

    private GisMapSearchItemVo emergencyPoolSearchItem(GisEmergencyPoolVo pool) {
        return toSearchItem(GisMapBizTypeEnum.EMERGENCY_POOL, pool.getPoolId(), pool.getPoolName(),
            pool.getPoolCode(), pool.getStatus(), pool.getLongitude(), pool.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromEmergencyPoolOrNull(pool, GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode()) != null, pool);
    }

    private GisMapSearchItemVo hydraulicFacilitySearchItem(GisHydraulicFacilityVo facility) {
        return toSearchItem(GisMapBizTypeEnum.HYDRAULIC_FACILITY, facility.getFacilityId(), facility.getFacilityName(),
            facility.getFacilityCode(), facility.getStatus(), facility.getLongitude(), facility.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromHydraulicFacilityOrNull(facility, GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode()) != null, facility);
    }

    private GisMapSearchItemVo pipelineSearchItem(GisPipelineVo pipeline) {
        return toSearchItem(GisMapBizTypeEnum.PIPELINE, pipeline.getPipelineId(), pipeline.getPipelineName(),
            pipeline.getPipelineCode(), pipeline.getStatus(), null, null,
            GisMapGeometryTypeEnum.LINE.getCode(), pipeline.getLineJson(), false, pipeline);
    }

    private GisMapSearchItemVo pipelineNodeSearchItem(GisPipelineNodeVo node) {
        return toSearchItem(GisMapBizTypeEnum.PIPELINE_NODE, node.getNodeId(), node.getPipelineNodeName(),
            node.getNodeCode(), node.getStatus(), node.getLongitude(), node.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromPipelineNodeOrNull(node, GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode()) != null, node);
    }

    private GisMapSearchItemVo monitorDeviceSearchItem(GisMonitorDeviceVo device) {
        return toSearchItem(GisMapBizTypeEnum.MONITOR_DEVICE, device.getDeviceId(), device.getDeviceName(),
            device.getDeviceCode(), device.getStatus(), device.getLongitude(), device.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(), null,
            GisMapFeatureAssembler.fromMonitorDeviceOrNull(device, GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()) != null, device);
    }

    /**
     * 构造地图摘要。
     */
    private GisMapSearchItemVo toSearchItem(GisMapBizTypeEnum bizType, Long bizId, String name, String code,
                                            String status, Double longitude, Double latitude, String geometryType,
                                            String geometry, boolean located, Object detail) {
        GisMapSearchItemVo item = new GisMapSearchItemVo();
        item.setFeatureId(bizType.getCode() + ":" + bizId);
        item.setBizType(bizType.getCode());
        item.setBizId(bizId);
        item.setLayerCode(bizType.getLayerCode());
        item.setName(name);
        item.setCode(code);
        item.setStatus(status);
        item.setLongitude(longitude);
        item.setLatitude(latitude);
        item.setGeometryType(geometryType);
        item.setGeometry(geometry);
        item.setLocated(located);
        item.setDetail(detail);
        return item;
    }

    private boolean isValidCoordinate(Double longitude, Double latitude) {
        if (longitude == null || latitude == null) {
            return false;
        }
        return Double.isFinite(longitude)
            && Double.isFinite(latitude)
            && longitude >= -180D
            && longitude <= 180D
            && latitude >= -90D
            && latitude <= 90D;
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}

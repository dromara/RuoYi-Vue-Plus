package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMapFavorite;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisMapFavoriteBo;
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.GisMapNearbyBo;
import org.dromara.gis.domain.bo.GisMapRelationBo;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMapBaseLayerVo;
import org.dromara.gis.domain.vo.GisMapConfigVo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;
import org.dromara.gis.domain.vo.GisMapFeatureVo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapNearbyGroupVo;
import org.dromara.gis.domain.vo.GisMapNearbyItemVo;
import org.dromara.gis.domain.vo.GisMapNearbyResultVo;
import org.dromara.gis.domain.vo.GisMapRelationGroupVo;
import org.dromara.gis.domain.vo.GisMapRelationResultVo;
import org.dromara.gis.domain.vo.GisMapSearchGroupVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisDeviceBindStatusEnum;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;
import org.dromara.gis.enums.GisMarkerVisibilityScopeEnum;
import org.dromara.gis.enums.GisMonitorDataStatusEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMapFavoriteMapper;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisUserLayerPreferenceMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.GisMapFeatureAssembler;
import org.dromara.gis.service.GisMapFeatureCodeResolver;
import org.dromara.gis.service.IGisMapService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * GIS地图Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisMapServiceImpl implements IGisMapService {

    private static final int MAX_FEATURES_PER_LAYER = 1000;
    private static final int DEFAULT_SEARCH_LIMIT = 50;
    private static final int MAX_SEARCH_LIMIT = 100;
    private static final int DEFAULT_NEARBY_RADIUS_METERS = 500;
    private static final int MAX_NEARBY_RADIUS_METERS = 3000;
    private static final int DEFAULT_NEARBY_LIMIT = 100;
    private static final int MAX_NEARBY_LIMIT = 500;
    private static final double EARTH_RADIUS_METERS = 6371008.8D;

    /**
     * 地图高级筛选条件。
     */
    private record GisMapFilterCriteria(
        Set<String> statuses,
        Set<Long> enterpriseIds,
        Set<Long> riverIds,
        Set<String> deviceHealthStatuses,
        Set<String> markerProcessStatuses
    ) {

        private boolean hasStatuses() {
            return !statuses.isEmpty();
        }

        private boolean hasEnterpriseIds() {
            return !enterpriseIds.isEmpty();
        }

        private boolean hasRiverIds() {
            return !riverIds.isEmpty();
        }

        private boolean hasDeviceHealthStatuses() {
            return !deviceHealthStatuses.isEmpty();
        }

        private boolean hasMarkerProcessStatuses() {
            return !markerProcessStatuses.isEmpty();
        }
    }

    /**
     * 排口关联展示字段批量查询上下文。
     */
    private record OutfallRelationFieldContext(
        Map<Long, String> flowByOutfallId,
        Map<Long, String> onlineStatusByOutfallId
    ) {
    }

    private final GisMapLayerConfigMapper layerConfigMapper;
    private final GisUserLayerPreferenceMapper preferenceMapper;
    private final GisMapFavoriteMapper favoriteMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRiverMapper riverMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisMonitorDataLatestMapper monitorDataLatestMapper;
    private final GisMonitorDataHistoryMapper monitorDataHistoryMapper;
    private final GisWarningRecordMapper warningRecordMapper;
    private final GisMarkerMapper markerMapper;
    private final GisMapFeatureCodeResolver featureCodeResolver;

    /**
     * 获取地图基础配置。
     *
     * @return 地图基础配置
     */
    @Override
    public GisMapConfigVo getConfig() {
        GisMapConfigVo config = new GisMapConfigVo();
        config.setCenterLongitude(118.796877D);
        config.setCenterLatitude(32.060255D);
        config.setDefaultZoom(12);
        config.setMinZoom(1);
        config.setMaxZoom(18);
        config.setBaseLayers(List.of(baseLayer("mars3d", "三维底图", "MARS3D", true)));
        config.setDefaultLayerCodes(layerConfigMapper.selectEnabledLayers().stream()
            .filter(layer -> "1".equals(layer.getDefaultVisible()))
            .map(GisMapLayerConfigVo::getLayerCode)
            .toList());
        return config;
    }

    /**
     * 查询地图图层列表。
     *
     * @return 地图图层列表
     */
    @Override
    public List<GisMapLayerVo> queryLayers() {
        List<GisMapLayerConfigVo> layers = layerConfigMapper.selectEnabledLayers();
        Map<String, String> preferenceMap = preferenceMapper.selectByUserId(currentUserId()).stream()
            .collect(Collectors.toMap(GisUserLayerPreferenceVo::getLayerCode, GisUserLayerPreferenceVo::getVisible, (a, b) -> b));
        return layers.stream()
            .map(layer -> toLayerVo(layer, preferenceMap.getOrDefault(layer.getLayerCode(), layer.getDefaultVisible())))
            .toList();
    }

    /**
     * 查询地图图层数据。
     *
     * @param bo 查询条件
     * @return 地图图层数据列表
     */
    @Override
    public List<GisMapLayerDataVo> queryLayerData(GisMapLayerDataBo bo) {
        GisMapLayerDataBo query = bo == null ? new GisMapLayerDataBo() : bo;
        Map<String, GisMapLayerConfigVo> enabledLayerMap = layerConfigMapper.selectEnabledLayers().stream()
            .collect(Collectors.toMap(GisMapLayerConfigVo::getLayerCode, Function.identity(), (a, b) -> a, LinkedHashMap::new));
        List<String> layerCodes = query.getLayerCodes() == null || query.getLayerCodes().isEmpty()
            ? new ArrayList<>(enabledLayerMap.keySet())
            : query.getLayerCodes();
        List<GisMapLayerDataVo> result = new ArrayList<>();
        for (String layerCode : layerCodes) {
            GisMapLayerConfigVo layer = enabledLayerMap.get(layerCode);
            if (layer == null) {
                continue;
            }
            List<GisMapFeatureVo> features = queryLayerFeatures(layer, query);
            result.add(toLayerData(layerCode, features));
        }
        return result;
    }

    /**
     * 检索地图要素。
     *
     * @param bo 检索条件
     * @return 检索结果
     */
    @Override
    public GisMapSearchResultVo search(GisMapSearchBo bo) {
        GisMapSearchBo query = bo == null ? new GisMapSearchBo() : bo;
        String keyword = StringUtils.trim(query.getKeyword());
        if (StringUtils.isBlank(keyword)) {
            throw new ServiceException("检索关键词不能为空");
        }
        int limit = normalizeSearchLimit(query.getLimit());
        boolean includeDisabled = Boolean.TRUE.equals(query.getIncludeDisabled());
        GisMapFilterCriteria criteria = searchCriteria(query);
        Set<String> bizTypes = query.getBizTypes() == null || query.getBizTypes().isEmpty()
            ? Set.of()
            : query.getBizTypes().stream()
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.toSet());
        List<GisMapSearchItemVo> items = new ArrayList<>();
        addIfSupported(items, GisMapBizTypeEnum.ENTERPRISE, bizTypes, () -> searchEnterprises(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.OUTFALL, bizTypes, () -> searchOutfalls(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.EMERGENCY_POOL, bizTypes, () -> searchEmergencyPools(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.RIVER, bizTypes, () -> searchRivers(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.HYDRAULIC_FACILITY, bizTypes, () -> searchHydraulicFacilities(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.PIPELINE, bizTypes, () -> searchPipelines(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.PIPELINE_NODE, bizTypes, () -> searchPipelineNodes(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.MONITOR_DEVICE, bizTypes, () -> searchMonitorDevices(keyword, includeDisabled, criteria));
        addIfSupported(items, GisMapBizTypeEnum.MARKER, bizTypes, () -> searchMarkers(keyword, includeDisabled, criteria));
        List<GisMapSearchItemVo> capped = items.size() > limit ? items.subList(0, limit) : items;
        GisMapSearchResultVo result = new GisMapSearchResultVo();
        result.setKeyword(keyword);
        result.setTotal((long) capped.size());
        result.setGroups(groupSearchItems(capped));
        return result;
    }

    /**
     * 查询地图要素详情。
     *
     * @param bo 查询条件
     * @return 地图要素详情
     */
    @Override
    public GisMapFeatureDetailVo queryFeatureDetail(GisMapFeatureDetailBo bo) {
        String bizTypeCode = bo == null ? null : StringUtils.trim(bo.getBizType());
        GisMapBizTypeEnum bizType = GisMapBizTypeEnum.fromCode(bizTypeCode)
            .orElseThrow(() -> new ServiceException("不支持的地图业务类型"));
        String bizCode = bo == null ? null : StringUtils.trim(bo.getBizCode());
        Long bizId = bo == null ? null : bo.getBizId();
        if (StringUtils.isNotBlank(bizCode)) {
            bizId = featureCodeResolver.resolveBizId(bizType, bizCode);
            ensureFeatureExists(bizId);
        }
        if (bizId == null) {
            throw new ServiceException("业务对象编码或ID不能为空");
        }
        return switch (bizType) {
            case ENTERPRISE -> enterpriseDetail(bizId);
            case OUTFALL -> outfallDetail(bizId);
            case EMERGENCY_POOL -> emergencyPoolDetail(bizId);
            case RIVER -> riverDetail(bizId);
            case HYDRAULIC_FACILITY -> hydraulicFacilityDetail(bizId);
            case PIPELINE -> pipelineDetail(bizId);
            case PIPELINE_NODE -> pipelineNodeDetail(bizId);
            case MONITOR_DEVICE -> monitorDeviceDetail(bizId);
            case MARKER -> markerDetail(bizId);
        };
    }

    /**
     * 查询地图关联设施。
     *
     * @param bo 查询条件
     * @return 地图关联设施查询结果
     */
    @Override
    public GisMapRelationResultVo queryRelations(GisMapRelationBo bo) {
        GisMapFeatureDetailVo detail = queryFeatureDetail(featureDetailQuery(bo == null ? null : bo.getBizType(), bo == null ? null : bo.getBizId()));
        GisMapBizTypeEnum bizType = GisMapBizTypeEnum.fromCode(detail.getBizType())
            .orElseThrow(() -> new ServiceException("不支持的地图业务类型"));
        GisMapRelationResultVo result = new GisMapRelationResultVo();
        result.setSource(toSearchItem(detail));
        result.setGroups(queryRelationGroups(bizType, detail.getDetail()));
        return result;
    }

    /**
     * 查询地图周边设施。
     *
     * @param bo 查询条件
     * @return 地图周边设施查询结果
     */
    @Override
    public GisMapNearbyResultVo queryNearby(GisMapNearbyBo bo) {
        GisMapNearbyBo query = bo == null ? new GisMapNearbyBo() : bo;
        GisMapFeatureDetailVo sourceDetail = resolveNearbySource(query);
        GisMapSearchItemVo source = sourceDetail == null ? null : toSearchItem(sourceDetail);
        boolean explicitCenter = hasNearbyCenterParam(query);
        List<NearbyAnchor> anchors = resolveNearbyAnchors(query, sourceDetail, explicitCenter);
        ensureNearbyAnchors(anchors);
        NearbyAnchor primaryAnchor = anchors.getFirst();
        int radiusMeters = normalizeNearbyRadius(query.getRadiusMeters());
        int limit = normalizeNearbyLimit(query.getLimit());
        boolean includeDisabled = Boolean.TRUE.equals(query.getIncludeDisabled());
        List<GisMapNearbyItemVo> items = queryNearbyCandidates(query.getBizTypes(), includeDisabled).stream()
            .filter(item -> item.getLocated() != null && item.getLocated())
            .filter(item -> includeDisabled || GisCommonStatusEnum.ENABLED.getCode().equals(item.getStatus()))
            .filter(item -> !sameFeature(source, item))
            .map(item -> toNearbyItem(item, nearbyCandidateDistanceMeters(item, anchors)))
            .filter(item -> item.getDistanceMeters() <= radiusMeters)
            .sorted(Comparator.comparing(GisMapNearbyItemVo::getDistanceMeters)
                .thenComparing(GisMapNearbyItemVo::getBizType)
                .thenComparing(GisMapNearbyItemVo::getBizId))
            .toList();
        List<GisMapNearbyItemVo> capped = items.size() > limit ? items.subList(0, limit) : items;
        GisMapNearbyResultVo result = new GisMapNearbyResultVo();
        result.setSource(source);
        result.setCenterLongitude(primaryAnchor.longitude());
        result.setCenterLatitude(primaryAnchor.latitude());
        result.setRadiusMeters(radiusMeters);
        result.setTotal((long) capped.size());
        result.setGroups(groupNearbyItems(capped));
        return result;
    }

    /**
     * 解析周边查询源要素。
     */
    private GisMapFeatureDetailVo resolveNearbySource(GisMapNearbyBo query) {
        if (StringUtils.isBlank(query.getBizType())) {
            return null;
        }
        return queryFeatureDetail(featureDetailQuery(query.getBizType(), query.getBizId()));
    }

    /**
     * 是否显式传入周边查询中心点参数。
     */
    private boolean hasNearbyCenterParam(GisMapNearbyBo query) {
        return query.getLongitude() != null || query.getLatitude() != null;
    }

    /**
     * 解析周边查询锚点。
     */
    private List<NearbyAnchor> resolveNearbyAnchors(GisMapNearbyBo query, GisMapFeatureDetailVo sourceDetail, boolean explicitCenter) {
        if (explicitCenter || sourceDetail == null) {
            return singleNearbyAnchor(query.getLongitude(), query.getLatitude());
        }
        if (GisMapBizTypeEnum.PIPELINE.getCode().equals(sourceDetail.getBizType())
            && sourceDetail.getDetail() instanceof GisPipelineVo pipeline) {
            return pipelineNearbyAnchors(pipeline);
        }
        return singleNearbyAnchor(sourceDetail.getLongitude(), sourceDetail.getLatitude());
    }

    /**
     * 构造单个周边查询锚点。
     */
    private List<NearbyAnchor> singleNearbyAnchor(Double longitude, Double latitude) {
        List<NearbyAnchor> anchors = new ArrayList<>();
        anchors.add(new NearbyAnchor(longitude, latitude));
        return anchors;
    }

    /**
     * 解析管网起终点周边查询锚点。
     */
    private List<NearbyAnchor> pipelineNearbyAnchors(GisPipelineVo pipeline) {
        List<NearbyAnchor> anchors = new ArrayList<>();
        addPipelineNodeAnchor(anchors, pipeline.getStartNode());
        addPipelineNodeAnchor(anchors, pipeline.getEndNode());
        return anchors;
    }

    /**
     * 追加管网节点周边查询锚点。
     */
    private void addPipelineNodeAnchor(List<NearbyAnchor> anchors, GisPipelineNodeVo node) {
        if (node != null) {
            anchors.add(new NearbyAnchor(node.getLongitude(), node.getLatitude()));
        }
    }

    /**
     * 查询周边候选点要素。
     */
    private List<GisMapSearchItemVo> queryNearbyCandidates(List<String> bizTypes, boolean includeDisabled) {
        List<GisMapSearchItemVo> items = new ArrayList<>();
        for (GisMapBizTypeEnum bizType : nearbyBizTypes(bizTypes)) {
            items.addAll(queryNearbyCandidates(bizType, includeDisabled));
        }
        return items;
    }

    /**
     * 按业务类型查询周边候选点要素。
     */
    private List<GisMapSearchItemVo> queryNearbyCandidates(GisMapBizTypeEnum bizType, boolean includeDisabled) {
        return switch (bizType) {
            case ENTERPRISE -> safeList(enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(!includeDisabled, GisEnterprise::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::enterpriseSearchItem)
                .toList();
            case OUTFALL -> safeList(outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                .eq(!includeDisabled, GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::outfallSearchItem)
                .toList();
            case EMERGENCY_POOL ->
                safeList(emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                    .eq(!includeDisabled, GisEmergencyPool::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                    .map(this::emergencyPoolSearchItem)
                    .toList();
            case HYDRAULIC_FACILITY ->
                safeList(hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                    .eq(!includeDisabled, GisHydraulicFacility::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                    .map(this::hydraulicFacilitySearchItem)
                    .toList();
            case PIPELINE_NODE -> safeList(pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                .eq(!includeDisabled, GisPipelineNode::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                .map(this::pipelineNodeSearchItem)
                .toList();
            case MONITOR_DEVICE ->
                safeList(monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                    .eq(!includeDisabled, GisMonitorDevice::getStatus, GisCommonStatusEnum.ENABLED.getCode()))).stream()
                    .map(this::monitorDeviceSearchItem)
                    .toList();
            case PIPELINE -> nearbyPipelineCandidates(includeDisabled);
            case RIVER, MARKER -> List.of();
        };
    }

    /**
     * 查询周边管网候选要素。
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
     */
    private GisMapSearchItemVo nearbyPipelineSearchItem(GisPipelineVo pipeline) {
        List<NearbyAnchor> anchors = pipelineNearbyAnchors(pipeline).stream()
            .filter(this::isValidNearbyAnchor)
            .toList();
        if (anchors.isEmpty()) {
            return null;
        }
        GisMapSearchItemVo item = pipelineSearchItem(pipeline);
        item.setLongitude(anchors.getFirst().longitude());
        item.setLatitude(anchors.getFirst().latitude());
        item.setLocated(true);
        item.setStartLongitude(pipeline.getStartNode() == null ? null : pipeline.getStartNode().getLongitude());
        item.setStartLatitude(pipeline.getStartNode() == null ? null : pipeline.getStartNode().getLatitude());
        item.setEndLongitude(pipeline.getEndNode() == null ? null : pipeline.getEndNode().getLongitude());
        item.setEndLatitude(pipeline.getEndNode() == null ? null : pipeline.getEndNode().getLatitude());
        return item;
    }

    /**
     * 解析周边查询支持的点要素类型。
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
     * 校验并过滤周边查询锚点。
     */
    private void ensureNearbyAnchors(List<NearbyAnchor> anchors) {
        if (anchors == null || anchors.isEmpty()) {
            throw new ServiceException("周边查询中心点不能为空");
        }
        boolean hasCoordinate = anchors.stream().anyMatch(anchor -> anchor.longitude() != null || anchor.latitude() != null);
        anchors.removeIf(anchor -> !isValidNearbyAnchor(anchor));
        if (anchors.isEmpty()) {
            if (hasCoordinate) {
                throw new ServiceException("周边查询中心点不正确");
            }
            throw new ServiceException("周边查询中心点不能为空");
        }
    }

    /**
     * 判断周边查询锚点是否有效。
     */
    private boolean isValidNearbyAnchor(NearbyAnchor anchor) {
        if (anchor == null || anchor.longitude() == null || anchor.latitude() == null) {
            return false;
        }
        return Double.isFinite(anchor.longitude())
            && Double.isFinite(anchor.latitude())
            && anchor.longitude() >= -180D
            && anchor.longitude() <= 180D
            && anchor.latitude() >= -90D
            && anchor.latitude() <= 90D;
    }

    /**
     * 规范化周边查询半径。
     */
    private int normalizeNearbyRadius(Integer radiusMeters) {
        if (radiusMeters == null || radiusMeters <= 0) {
            return DEFAULT_NEARBY_RADIUS_METERS;
        }
        return Math.min(radiusMeters, MAX_NEARBY_RADIUS_METERS);
    }

    /**
     * 规范化周边查询数量上限。
     */
    private int normalizeNearbyLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_NEARBY_LIMIT;
        }
        return Math.min(limit, MAX_NEARBY_LIMIT);
    }

    /**
     * 判断候选要素是否为源要素自身。
     */
    private boolean sameFeature(GisMapSearchItemVo source, GisMapSearchItemVo item) {
        return source != null
            && item != null
            && StringUtils.equals(source.getBizType(), item.getBizType())
            && source.getBizId() != null
            && source.getBizId().equals(item.getBizId());
    }

    /**
     * 将地图摘要转换为周边设施结果项。
     */
    private GisMapNearbyItemVo toNearbyItem(GisMapSearchItemVo source, double distanceMeters) {
        GisMapNearbyItemVo item = new GisMapNearbyItemVo();
        item.setFeatureId(source.getFeatureId());
        item.setBizType(source.getBizType());
        item.setBizId(source.getBizId());
        item.setLayerCode(source.getLayerCode());
        item.setName(source.getName());
        item.setCode(source.getCode());
        item.setStatus(source.getStatus());
        item.setLongitude(source.getLongitude());
        item.setLatitude(source.getLatitude());
        item.setGeometryType(source.getGeometryType());
        item.setGeometry(source.getGeometry());
        item.setLocated(source.getLocated());
        applySearchItemDetailFields(item, source);
        item.setDistanceMeters(Math.round(distanceMeters * 10D) / 10D);
        return item;
    }

    /**
     * 按业务类型分组周边设施。
     */
    private List<GisMapNearbyGroupVo> groupNearbyItems(List<GisMapNearbyItemVo> items) {
        Map<String, List<GisMapNearbyItemVo>> grouped = items.stream()
            .collect(Collectors.groupingBy(GisMapNearbyItemVo::getBizType, LinkedHashMap::new, Collectors.toList()));
        List<GisMapNearbyGroupVo> result = new ArrayList<>();
        grouped.forEach((bizType, groupItems) -> {
            GisMapNearbyGroupVo group = new GisMapNearbyGroupVo();
            group.setBizType(bizType);
            group.setBizTypeName(GisMapBizTypeEnum.fromCode(bizType).map(GisMapBizTypeEnum::getInfo).orElse(bizType));
            group.setCount((long) groupItems.size());
            group.setItems(groupItems);
            result.add(group);
        });
        return result;
    }

    /**
     * 计算两个经纬度点之间的球面距离。
     */
    private double distanceMeters(Double longitude1, Double latitude1, Double longitude2, Double latitude2) {
        if (longitude2 == null || latitude2 == null) {
            return Double.MAX_VALUE;
        }
        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);
        double deltaLat = Math.toRadians(latitude2 - latitude1);
        double deltaLon = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(deltaLat / 2D) * Math.sin(deltaLat / 2D)
            + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLon / 2D) * Math.sin(deltaLon / 2D);
        double c = 2D * Math.atan2(Math.sqrt(a), Math.sqrt(1D - a));
        return EARTH_RADIUS_METERS * c;
    }

    /**
     * 计算候选点到周边查询锚点的最近距离。
     */
    private double nearestDistanceMeters(List<NearbyAnchor> anchors, Double longitude, Double latitude) {
        return anchors.stream()
            .mapToDouble(anchor -> distanceMeters(anchor.longitude(), anchor.latitude(), longitude, latitude))
            .min()
            .orElse(Double.MAX_VALUE);
    }

    /**
     * 计算候选设施到周边查询锚点的最近距离。
     */
    private double nearbyCandidateDistanceMeters(GisMapSearchItemVo item, List<NearbyAnchor> anchors) {
        if (!GisMapBizTypeEnum.PIPELINE.getCode().equals(item.getBizType())) {
            return nearestDistanceMeters(anchors, item.getLongitude(), item.getLatitude());
        }
        List<NearbyAnchor> pipelineAnchors = pipelineCandidateAnchors(item).stream()
            .filter(this::isValidNearbyAnchor)
            .toList();
        if (pipelineAnchors.isEmpty()) {
            return nearestDistanceMeters(anchors, item.getLongitude(), item.getLatitude());
        }
        return pipelineAnchors.stream()
            .mapToDouble(candidate -> nearestDistanceMeters(anchors, candidate.longitude(), candidate.latitude()))
            .min()
            .orElse(Double.MAX_VALUE);
    }

    /**
     * 从管网候选摘要中读取起终点距离锚点。
     */
    private List<NearbyAnchor> pipelineCandidateAnchors(GisMapSearchItemVo item) {
        return List.of(
            new NearbyAnchor(item.getStartLongitude(), item.getStartLatitude()),
            new NearbyAnchor(item.getEndLongitude(), item.getEndLatitude())
        );
    }

    /**
     * 周边查询距离锚点。
     */
    private record NearbyAnchor(Double longitude, Double latitude) {
    }

    /**
     * 空列表兜底。
     */
    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    /**
     * 未闭环预警状态集合。
     */
    private Set<String> openWarningStatuses() {
        return Set.of(
            GisWarningStatusEnum.PENDING.getCode(),
            GisWarningStatusEnum.PROCESSING.getCode(),
            GisWarningStatusEnum.PROCESSED.getCode()
        );
    }

    /**
     * 解析监测数值。
     */
    private double parseMetricDouble(String value) {
        if (StringUtils.isBlank(value)) {
            return 0D;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0D;
        }
    }

    /**
     * 按源要素类型查询关联分组。
     */
    private List<GisMapRelationGroupVo> queryRelationGroups(GisMapBizTypeEnum bizType, Object source) {
        return switch (bizType) {
            case ENTERPRISE -> enterpriseRelationGroups((GisEnterpriseVo) source);
            case OUTFALL -> outfallRelationGroups((GisOutfallVo) source);
            case EMERGENCY_POOL -> emergencyPoolRelationGroups((GisEmergencyPoolVo) source);
            case RIVER -> riverRelationGroups((GisRiverVo) source);
            case HYDRAULIC_FACILITY -> hydraulicFacilityRelationGroups((GisHydraulicFacilityVo) source);
            case PIPELINE -> pipelineRelationGroups((GisPipelineVo) source);
            case PIPELINE_NODE -> pipelineNodeRelationGroups((GisPipelineNodeVo) source);
            case MONITOR_DEVICE -> monitorDeviceRelationGroups((GisMonitorDeviceVo) source);
            case MARKER -> List.of();
        };
    }

    /**
     * 查询企业关联设施分组。
     */
    private List<GisMapRelationGroupVo> enterpriseRelationGroups(GisEnterpriseVo enterprise) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        Long enterpriseId = enterprise.getEnterpriseId();
        List<GisOutfallVo> outfalls = safeList(outfallMapper.selectByEnterpriseId(enterpriseId));
        OutfallRelationFieldContext outfallFieldContext = outfallRelationFieldContext(outfalls);
        addRelationGroup(groups, GisMapBizTypeEnum.OUTFALL, outfalls.stream()
            .map(outfall -> outfallRelationItem(outfall, outfallFieldContext))
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.EMERGENCY_POOL, safeList(emergencyPoolMapper.selectByEnterpriseId(enterpriseId)).stream()
            .map(this::emergencyPoolSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.ENTERPRISE, enterpriseId));
        return groups;
    }

    /**
     * 查询排口关联设施分组。
     */
    private List<GisMapRelationGroupVo> outfallRelationGroups(GisOutfallVo outfall) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        addRelationGroup(groups, GisMapBizTypeEnum.ENTERPRISE, oneOrEmpty(enterpriseMapper.selectVoById(outfall.getEnterpriseId())).stream()
            .map(this::enterpriseSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.RIVER, oneOrEmpty(riverMapper.selectVoById(outfall.getRiverId())).stream()
            .map(this::riverSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.EMERGENCY_POOL, emergencyPoolMapper.selectByEnterpriseId(outfall.getEnterpriseId()).stream()
            .map(this::emergencyPoolSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.OUTFALL, outfall.getOutfallId()));
        return groups;
    }

    /**
     * 查询应急池关联设施分组。
     */
    private List<GisMapRelationGroupVo> emergencyPoolRelationGroups(GisEmergencyPoolVo pool) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        addRelationGroup(groups, GisMapBizTypeEnum.ENTERPRISE, oneOrEmpty(enterpriseMapper.selectVoById(pool.getEnterpriseId())).stream()
            .map(this::enterpriseSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.EMERGENCY_POOL, pool.getPoolId()));
        return groups;
    }

    /**
     * 查询河道关联设施分组。
     */
    private List<GisMapRelationGroupVo> riverRelationGroups(GisRiverVo river) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        Long riverId = river.getRiverId();
        List<GisOutfallVo> outfalls = safeList(outfallMapper.selectByRiverId(riverId));
        OutfallRelationFieldContext outfallFieldContext = outfallRelationFieldContext(outfalls);
        addRelationGroup(groups, GisMapBizTypeEnum.OUTFALL, outfalls.stream()
            .map(outfall -> outfallRelationItem(outfall, outfallFieldContext))
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.HYDRAULIC_FACILITY, hydraulicFacilityMapper.selectByRiverId(riverId).stream()
            .map(this::hydraulicFacilitySearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.RIVER, riverId));
        return groups;
    }

    /**
     * 查询水利设施关联设施分组。
     */
    private List<GisMapRelationGroupVo> hydraulicFacilityRelationGroups(GisHydraulicFacilityVo facility) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        addRelationGroup(groups, GisMapBizTypeEnum.RIVER, oneOrEmpty(riverMapper.selectVoById(facility.getRiverId())).stream()
            .map(this::riverSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.HYDRAULIC_FACILITY, facility.getFacilityId()));
        return groups;
    }

    /**
     * 查询管网关联设施分组。
     */
    private List<GisMapRelationGroupVo> pipelineRelationGroups(GisPipelineVo pipeline) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        Long pipelineId = pipeline.getPipelineId();
        addRelationGroup(groups, GisMapBizTypeEnum.PIPELINE_NODE, pipelineEndpointNodes(pipeline).stream()
            .map(this::pipelineNodeSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.PIPELINE, pipelineId));
        return groups;
    }

    /**
     * 查询管网起终点节点。
     */
    private List<GisPipelineNodeVo> pipelineEndpointNodes(GisPipelineVo pipeline) {
        List<String> nodeCodes = new ArrayList<>();
        if (StringUtils.isNotBlank(pipeline.getStartNodeId())) {
            nodeCodes.add(pipeline.getStartNodeId());
        }
        if (StringUtils.isNotBlank(pipeline.getEndNodeId())) {
            nodeCodes.add(pipeline.getEndNodeId());
        }
        Map<String, GisPipelineNodeVo> nodeMap = pipelineNodeMapper.selectVoMapByNodeCodes(nodeCodes);
        return nodeCodes.stream()
            .map(nodeMap::get)
            .filter(Objects::nonNull)
            .toList();
    }

    /**
     * 查询排水节点关联设施分组。
     */
    private List<GisMapRelationGroupVo> pipelineNodeRelationGroups(GisPipelineNodeVo node) {
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        addRelationGroup(groups, GisMapBizTypeEnum.PIPELINE, pipelineMapper.selectByEndpointNodeCode(node.getNodeCode()).stream()
            .map(this::pipelineSearchItem)
            .toList());
        addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, devicesByTarget(GisMapBizTypeEnum.PIPELINE_NODE, node.getNodeId()));
        return groups;
    }

    /**
     * 查询监测设备绑定目标分组。
     */
    private List<GisMapRelationGroupVo> monitorDeviceRelationGroups(GisMonitorDeviceVo device) {
        List<GisMapSearchItemVo> items = deviceBindMapper.selectEnabledByDeviceId(device.getDeviceId()).stream()
            .map(this::targetByBind)
            .filter(Objects::nonNull)
            .toList();
        Map<String, List<GisMapSearchItemVo>> grouped = items.stream()
            .collect(Collectors.groupingBy(GisMapSearchItemVo::getBizType, LinkedHashMap::new, Collectors.toList()));
        List<GisMapRelationGroupVo> groups = new ArrayList<>();
        grouped.forEach((relationType, groupItems) -> GisMapBizTypeEnum.fromCode(relationType)
            .ifPresent(item -> addRelationGroup(groups, item, groupItems)));
        return groups;
    }

    /**
     * 查询绑定到目标对象的监测设备摘要。
     */
    private List<GisMapSearchItemVo> devicesByTarget(GisMapBizTypeEnum targetType, Long targetId) {
        return deviceBindMapper.selectEnabledByTarget(targetType.getCode(), targetId).stream()
            .map(bind -> monitorDeviceMapper.selectVoById(bind.getDeviceId()))
            .filter(Objects::nonNull)
            .map(this::monitorDeviceSearchItem)
            .toList();
    }

    /**
     * 将设备绑定关系转换为绑定目标摘要。
     */
    private GisMapSearchItemVo targetByBind(GisDeviceBindVo bind) {
        if (bind == null || GisDeviceBindTargetTypeEnum.MEASURE_POINT.getCode().equals(bind.getTargetType())) {
            return null;
        }
        return GisMapBizTypeEnum.fromCode(bind.getTargetType())
            .map(bizType -> targetSearchItem(bizType, bind.getTargetId()))
            .orElse(null);
    }

    /**
     * 查询绑定目标地图摘要。
     */
    private GisMapSearchItemVo targetSearchItem(GisMapBizTypeEnum bizType, Long targetId) {
        return switch (bizType) {
            case ENTERPRISE ->
                oneOrEmpty(enterpriseMapper.selectVoById(targetId)).stream().findFirst().map(this::enterpriseSearchItem).orElse(null);
            case OUTFALL ->
                oneOrEmpty(outfallMapper.selectVoById(targetId)).stream().findFirst().map(this::outfallSearchItem).orElse(null);
            case EMERGENCY_POOL ->
                oneOrEmpty(emergencyPoolMapper.selectVoById(targetId)).stream().findFirst().map(this::emergencyPoolSearchItem).orElse(null);
            case RIVER ->
                oneOrEmpty(riverMapper.selectVoById(targetId)).stream().findFirst().map(this::riverSearchItem).orElse(null);
            case HYDRAULIC_FACILITY ->
                oneOrEmpty(hydraulicFacilityMapper.selectVoById(targetId)).stream().findFirst().map(this::hydraulicFacilitySearchItem).orElse(null);
            case PIPELINE ->
                oneOrEmpty(pipelineMapper.selectVoById(targetId)).stream().findFirst().map(this::pipelineSearchItem).orElse(null);
            case PIPELINE_NODE ->
                oneOrEmpty(pipelineNodeMapper.selectVoById(targetId)).stream().findFirst().map(this::pipelineNodeSearchItem).orElse(null);
            case MONITOR_DEVICE ->
                oneOrEmpty(monitorDeviceMapper.selectVoById(targetId)).stream().findFirst().map(this::monitorDeviceSearchItem).orElse(null);
            case MARKER -> null;
        };
    }

    /**
     * 追加非空关联分组。
     */
    private void addRelationGroup(List<GisMapRelationGroupVo> groups, GisMapBizTypeEnum relationType, List<GisMapSearchItemVo> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        GisMapRelationGroupVo group = new GisMapRelationGroupVo();
        group.setRelationType(relationType.getCode());
        group.setRelationName(relationType.getInfo());
        group.setTotal((long) items.size());
        group.setItems(items);
        groups.add(group);
    }

    /**
     * 将单对象包装为列表。
     */
    private <T> List<T> oneOrEmpty(T item) {
        return item == null ? List.of() : List.of(item);
    }

    /**
     * 查询当前用户地图收藏列表。
     *
     * @return 当前用户地图收藏列表
     */
    @Override
    public List<GisMapFavoriteVo> queryFavorites() {
        return favoriteMapper.selectByUserId(currentUserId()).stream()
            .map(this::enrichFavorite)
            .toList();
    }

    /**
     * 新增当前用户地图收藏。
     *
     * @param bo 地图收藏
     * @return 是否新增成功
     */
    @Override
    public Boolean addFavorite(GisMapFavoriteBo bo) {
        if (bo == null) {
            throw new ServiceException("地图收藏不能为空");
        }
        GisMapBizTypeEnum bizType = GisMapBizTypeEnum.fromCode(StringUtils.trim(bo.getBizType()))
            .orElseThrow(() -> new ServiceException("不支持的地图业务类型"));
        Long bizId = bo.getBizId();
        if (bizId == null) {
            throw new ServiceException("业务对象ID不能为空");
        }
        GisMapFeatureDetailVo detail = queryFeatureDetail(featureDetailQuery(bizType.getCode(), bizId));
        Long userId = currentUserId();
        if (favoriteMapper.selectByUserIdAndBiz(userId, bizType.getCode(), bizId) != null) {
            throw new ServiceException("地图要素已收藏");
        }
        GisMapFavorite favorite = new GisMapFavorite();
        favorite.setUserId(userId);
        favorite.setBizType(bizType.getCode());
        favorite.setBizId(bizId);
        favorite.setFavoriteName(defaultFavoriteName(bo.getFavoriteName(), detail));
        favorite.setRemark(bo.getRemark());
        LocalDateTime now = LocalDateTime.now();
        favorite.setCreateTime(now);
        favorite.setUpdateTime(now);
        return favoriteMapper.insert(favorite) > 0;
    }

    /**
     * 删除当前用户地图收藏。
     *
     * @param favoriteIds 收藏ID数组
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteFavorites(Long[] favoriteIds) {
        if (favoriteIds == null || favoriteIds.length == 0) {
            throw new ServiceException("收藏ID不能为空");
        }
        favoriteMapper.deleteByUserIdAndIds(currentUserId(), List.of(favoriteIds));
        return true;
    }

    /**
     * 补全收藏地图定位摘要。
     */
    private GisMapFavoriteVo enrichFavorite(GisMapFavoriteVo favorite) {
        if (favorite == null) {
            return null;
        }
        try {
            GisMapFeatureDetailVo detail = queryFeatureDetail(featureDetailQuery(favorite.getBizType(), favorite.getBizId()));
            applyFavoriteDetail(favorite, detail);
        } catch (ServiceException ex) {
            applyUnlocatedFavorite(favorite);
        }
        return favorite;
    }

    /**
     * 构造地图详情查询对象。
     */
    private GisMapFeatureDetailBo featureDetailQuery(String bizType, Long bizId) {
        GisMapFeatureDetailBo query = new GisMapFeatureDetailBo();
        query.setBizType(bizType);
        query.setBizId(bizId);
        return query;
    }

    /**
     * 应用可定位详情到收藏记录。
     */
    private void applyFavoriteDetail(GisMapFavoriteVo favorite, GisMapFeatureDetailVo detail) {
        favorite.setFeatureId(detail.getFeatureId());
        favorite.setBizType(detail.getBizType());
        favorite.setBizTypeName(detail.getBizTypeName());
        favorite.setBizId(detail.getBizId());
        favorite.setLayerCode(detail.getLayerCode());
        favorite.setName(detail.getName());
        favorite.setCode(detail.getCode());
        favorite.setStatus(detail.getStatus());
        favorite.setLongitude(detail.getLongitude());
        favorite.setLatitude(detail.getLatitude());
        favorite.setGeometryType(detail.getGeometryType());
        favorite.setGeometry(detail.getGeometry());
        favorite.setLocated(detail.getLocated());
        applyDetailSourceFields(favorite, detail);
    }

    /**
     * 收藏对应对象不可访问时返回不可定位摘要。
     */
    private void applyUnlocatedFavorite(GisMapFavoriteVo favorite) {
        GisMapBizTypeEnum.fromCode(StringUtils.trim(favorite.getBizType())).ifPresent(item -> {
            favorite.setBizType(item.getCode());
            favorite.setBizTypeName(item.getInfo());
            favorite.setLayerCode(item.getLayerCode());
        });
        favorite.setFeatureId(StringUtils.trim(favorite.getBizType()) + ":" + favorite.getBizId());
        favorite.setName(favorite.getFavoriteName());
        favorite.setLocated(false);
    }

    /**
     * 收藏名称为空时使用地图要素名称。
     */
    private String defaultFavoriteName(String favoriteName, GisMapFeatureDetailVo detail) {
        String trimmed = StringUtils.trim(favoriteName);
        if (StringUtils.isNotBlank(trimmed)) {
            return trimmed;
        }
        if (detail != null && StringUtils.isNotBlank(detail.getName())) {
            return detail.getName();
        }
        return detail == null ? "地图收藏" : detail.getFeatureId();
    }

    /**
     * 查询企业详情。
     */
    private GisMapFeatureDetailVo enterpriseDetail(Long bizId) {
        GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(bizId);
        ensureFeatureExists(enterprise);
        enrichEnterpriseDetail(enterprise);
        return toFeatureDetail(
            GisMapBizTypeEnum.ENTERPRISE,
            bizId,
            GisMapFeatureAssembler.fromEnterpriseOrNull(enterprise, GisMapBizTypeEnum.ENTERPRISE.getLayerCode()),
            enterprise.getEnterpriseName(),
            enterprise.getEnterpriseCode(),
            enterprise.getStatus(),
            enterprise.getLongitude(),
            enterprise.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            enterprise
        );
    }

    /**
     * 补齐企业详情派生字段。
     */
    private void enrichEnterpriseDetail(GisEnterpriseVo enterprise) {
        List<GisOutfallVo> outfalls = safeList(outfallMapper.selectByEnterpriseId(enterprise.getEnterpriseId()));
        List<GisEmergencyPoolVo> pools = safeList(emergencyPoolMapper.selectByEnterpriseId(enterprise.getEnterpriseId()));
        enterprise.setOutfallCount((long) outfalls.size());
        enterprise.setEmergencyPoolCount((long) pools.size());
    }

    /**
     * 查询排口详情。
     */
    private GisMapFeatureDetailVo outfallDetail(Long bizId) {
        GisOutfallVo outfall = outfallMapper.selectVoById(bizId);
        ensureFeatureExists(outfall);
        enrichOutfallRelations(outfall);
        enrichOutfallDetail(outfall);
        return toFeatureDetail(
            GisMapBizTypeEnum.OUTFALL,
            bizId,
            GisMapFeatureAssembler.fromOutfallOrNull(outfall, GisMapBizTypeEnum.OUTFALL.getLayerCode()),
            outfall.getOutfallName(),
            outfall.getOutfallCode(),
            outfall.getStatus(),
            outfall.getLongitude(),
            outfall.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            outfall
        );
    }

    /**
     * 补齐排口详情派生字段。
     */
    private void enrichOutfallDetail(GisOutfallVo outfall) {
        Long outfallId = outfall.getOutfallId();
        List<GisMonitorDataLatestVo> latestReadings = safeList(monitorDataLatestMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(GisMonitorDataLatest::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
            .eq(GisMonitorDataLatest::getTargetId, outfallId)
            .orderByAsc(GisMonitorDataLatest::getMetricCode)
            .orderByDesc(GisMonitorDataLatest::getCollectTime)
            .orderByDesc(GisMonitorDataLatest::getLatestId)));
        List<GisMonitorDataHistoryVo> histories = safeList(monitorDataHistoryMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(GisMonitorDataHistory::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
            .eq(GisMonitorDataHistory::getTargetId, outfallId)));
        List<GisWarningRecordVo> warnings = safeList(warningRecordMapper.selectVoList(Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(GisWarningRecord::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
            .eq(GisWarningRecord::getTargetId, outfallId)
            .orderByDesc(GisWarningRecord::getTriggerTime)
            .orderByDesc(GisWarningRecord::getWarningId)));
        long openWarningCount = warnings.stream()
            .filter(warning -> openWarningStatuses().contains(warning.getWarningStatus()))
            .count();
        String currentRealtimeFlow = latestReadings.stream()
            .filter(reading -> "FLOW".equals(reading.getMetricCode()))
            .map(GisMonitorDataLatestVo::getMetricValue)
            .filter(StringUtils::isNotBlank)
            .findFirst()
            .orElse(null);
        String onlineStatus = onlineStatus(GisMapBizTypeEnum.OUTFALL, outfallId);
        outfall.setLatestReadings(latestReadings);
        outfall.setCurrentRealtimeFlow(currentRealtimeFlow);
        outfall.setOnlineStatus(onlineStatus);
        outfall.setWarningStatus(openWarningCount > 0 ? "WARNING" : "NORMAL");
        outfall.setHistoricalDischargeTotal(histories.stream()
            .filter(history -> "FLOW".equals(history.getMetricCode()))
            .mapToDouble(history -> parseMetricDouble(history.getMetricValue()))
            .sum());
        outfall.setExceedCount(histories.stream()
            .filter(history -> GisMonitorDataStatusEnum.EXCEEDED.getCode().equals(history.getDataStatus()))
            .count());
        outfall.setWarningCount((long) warnings.size());
        outfall.setOpenWarningCount(openWarningCount);
    }

    /**
     * 查询应急池详情。
     */
    private GisMapFeatureDetailVo emergencyPoolDetail(Long bizId) {
        GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(bizId);
        ensureFeatureExists(pool);
        return toFeatureDetail(
            GisMapBizTypeEnum.EMERGENCY_POOL,
            bizId,
            GisMapFeatureAssembler.fromEmergencyPoolOrNull(pool, GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode()),
            pool.getPoolName(),
            pool.getPoolCode(),
            pool.getStatus(),
            pool.getLongitude(),
            pool.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            pool
        );
    }

    /**
     * 查询河道详情。
     */
    private GisMapFeatureDetailVo riverDetail(Long bizId) {
        GisRiverVo river = riverMapper.selectVoById(bizId);
        ensureFeatureExists(river);
        return toFeatureDetail(
            GisMapBizTypeEnum.RIVER,
            bizId,
            GisMapFeatureAssembler.fromRiverOrNull(river, GisMapBizTypeEnum.RIVER.getLayerCode()),
            river.getRiverName(),
            river.getRiverCode(),
            river.getStatus(),
            null,
            null,
            GisMapGeometryTypeEnum.LINE.getCode(),
            river.getCenterlineJson(),
            river
        );
    }

    /**
     * 查询水利设施详情。
     */
    private GisMapFeatureDetailVo hydraulicFacilityDetail(Long bizId) {
        GisHydraulicFacilityVo facility = hydraulicFacilityMapper.selectVoById(bizId);
        ensureFeatureExists(facility);
        return toFeatureDetail(
            GisMapBizTypeEnum.HYDRAULIC_FACILITY,
            bizId,
            GisMapFeatureAssembler.fromHydraulicFacilityOrNull(facility, GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode()),
            facility.getFacilityName(),
            facility.getFacilityCode(),
            facility.getStatus(),
            facility.getLongitude(),
            facility.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            facility
        );
    }

    /**
     * 查询管网详情。
     */
    private GisMapFeatureDetailVo pipelineDetail(Long bizId) {
        GisPipelineVo pipeline = pipelineMapper.selectVoById(bizId);
        ensureFeatureExists(pipeline);
        enrichPipelineEndpoints(pipeline);
        return toFeatureDetail(
            GisMapBizTypeEnum.PIPELINE,
            bizId,
            GisMapFeatureAssembler.fromPipelineOrNull(pipeline, GisMapBizTypeEnum.PIPELINE.getLayerCode()),
            pipeline.getPipelineName(),
            pipeline.getPipelineCode(),
            pipeline.getStatus(),
            null,
            null,
            GisMapGeometryTypeEnum.LINE.getCode(),
            pipeline.getLineJson(),
            pipeline
        );
    }

    /**
     * 查询排水节点详情。
     */
    private GisMapFeatureDetailVo pipelineNodeDetail(Long bizId) {
        GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(bizId);
        ensureFeatureExists(node);
        enrichPipelineNodeDetail(node);
        return toFeatureDetail(
            GisMapBizTypeEnum.PIPELINE_NODE,
            bizId,
            GisMapFeatureAssembler.fromPipelineNodeOrNull(node, GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode()),
            node.getPipelineNodeName(),
            node.getNodeCode(),
            node.getStatus(),
            node.getLongitude(),
            node.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            node
        );
    }

    /**
     * 查询监测设备详情。
     */
    private GisMapFeatureDetailVo monitorDeviceDetail(Long bizId) {
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bizId);
        ensureFeatureExists(device);
        return toFeatureDetail(
            GisMapBizTypeEnum.MONITOR_DEVICE,
            bizId,
            GisMapFeatureAssembler.fromMonitorDeviceOrNull(device, GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()),
            device.getDeviceName(),
            device.getDeviceCode(),
            device.getStatus(),
            device.getLongitude(),
            device.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            device
        );
    }

    /**
     * 查询用户标注点详情。
     */
    private GisMapFeatureDetailVo markerDetail(Long bizId) {
        GisMarkerVo marker = markerMapper.selectVoById(bizId);
        ensureFeatureExists(marker);
        ensureMarkerVisible(marker);
        enrichMarkerRelation(marker);
        return toFeatureDetail(
            GisMapBizTypeEnum.MARKER,
            bizId,
            GisMapFeatureAssembler.fromMarkerOrNull(marker, GisMapBizTypeEnum.MARKER.getLayerCode()),
            marker.getMarkerName(),
            marker.getMarkerCode(),
            marker.getStatus(),
            marker.getLongitude(),
            marker.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            marker
        );
    }

    /**
     * 补齐排口详情中的关联对象展示名称。
     */
    private void enrichOutfallRelations(GisOutfallVo outfall) {
        if (outfall.getEnterpriseId() != null
            && (StringUtils.isBlank(outfall.getEnterpriseName()) || outfall.getEnterprise() == null)) {
            GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(outfall.getEnterpriseId());
            if (enterprise != null) {
                outfall.setEnterprise(enterprise);
                outfall.setEnterpriseName(enterprise.getEnterpriseName());
            }
        }
        if (outfall.getRiverId() != null
            && (StringUtils.isBlank(outfall.getRiverName()) || outfall.getRiver() == null)) {
            GisRiverVo river = riverMapper.selectVoById(outfall.getRiverId());
            if (river != null) {
                outfall.setRiver(river);
                outfall.setRiverName(river.getRiverName());
            }
        }
    }

    /**
     * 补齐管网详情中的起终点节点展示名称。
     */
    private void enrichPipelineEndpoints(GisPipelineVo pipeline) {
        if (pipeline.getStartNodeId() != null
            && (StringUtils.isBlank(pipeline.getStartNodeName()) || pipeline.getStartNode() == null)) {
            GisPipelineNodeVo startNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId());
            if (startNode != null) {
                pipeline.setStartNode(startNode);
                pipeline.setStartNodeName(startNode.getPipelineNodeName());
            }
        }
        if (pipeline.getEndNodeId() != null
            && (StringUtils.isBlank(pipeline.getEndNodeName()) || pipeline.getEndNode() == null)) {
            GisPipelineNodeVo endNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId());
            if (endNode != null) {
                pipeline.setEndNode(endNode);
                pipeline.setEndNodeName(endNode.getPipelineNodeName());
            }
        }
    }

    /**
     * 补齐标注点详情中的所属企业展示名称。
     */
    private void enrichMarkerRelation(GisMarkerVo marker) {
        if (marker.getEnterpriseId() == null
            || (StringUtils.isNotBlank(marker.getEnterpriseName()) && marker.getEnterprise() != null)) {
            return;
        }
        GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(marker.getEnterpriseId());
        if (enterprise != null) {
            marker.setEnterprise(enterprise);
            marker.setEnterpriseName(enterprise.getEnterpriseName());
        }
    }

    /**
     * 构造地图要素详情。
     */
    private GisMapFeatureDetailVo toFeatureDetail(
        GisMapBizTypeEnum bizType,
        Long bizId,
        GisMapFeatureVo feature,
        String name,
        String code,
        String status,
        Double longitude,
        Double latitude,
        String geometryType,
        String geometry,
        Object source
    ) {
        GisMapFeatureDetailVo detail = new GisMapFeatureDetailVo();
        detail.setFeatureId(feature == null ? bizType.getCode() + ":" + bizId : feature.getFeatureId());
        detail.setBizType(bizType.getCode());
        detail.setBizTypeName(bizType.getInfo());
        detail.setBizId(bizId);
        detail.setLayerCode(bizType.getLayerCode());
        detail.setName(feature == null ? name : feature.getName());
        detail.setCode(feature == null ? code : feature.getCode());
        detail.setStatus(feature == null ? status : feature.getStatus());
        detail.setLongitude(feature == null ? longitude : feature.getLongitude());
        detail.setLatitude(feature == null ? latitude : feature.getLatitude());
        detail.setGeometryType(feature == null ? geometryType : feature.getGeometryType());
        detail.setGeometry(feature == null ? geometry : feature.getGeometry());
        detail.setLocated(feature != null);
        detail.setDetail(source);
        return detail;
    }

    /**
     * 校验地图要素存在。
     */
    private void ensureFeatureExists(Object feature) {
        if (feature == null) {
            throw new ServiceException("地图要素不存在或无权访问");
        }
    }

    /**
     * 保存用户图层偏好。
     *
     * @param bo 图层偏好
     * @return 是否保存成功
     */
    @Override
    public Boolean saveLayerPreference(GisMapLayerPreferenceBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getLayerCode())) {
            throw new ServiceException("图层编码不能为空");
        }
        validVisible(bo.getVisible());
        Set<String> enabledLayerCodes = layerConfigMapper.selectEnabledLayers().stream()
            .map(GisMapLayerConfigVo::getLayerCode)
            .collect(Collectors.toSet());
        if (!enabledLayerCodes.contains(bo.getLayerCode())) {
            throw new ServiceException("图层不存在或已禁用");
        }
        Long userId = currentUserId();
        GisUserLayerPreferenceVo existing = preferenceMapper.selectByUserIdAndLayerCode(userId, bo.getLayerCode());
        GisUserLayerPreference preference = new GisUserLayerPreference();
        preference.setUserId(userId);
        preference.setLayerCode(bo.getLayerCode());
        preference.setVisible(bo.getVisible());
        preference.setUpdateTime(LocalDateTime.now());
        if (existing != null) {
            preference.setPreferenceId(existing.getPreferenceId());
            return preferenceMapper.updateById(preference) > 0;
        }
        return preferenceMapper.insert(preference) > 0;
    }

    /**
     * 查询单个图层要素。
     */
    private List<GisMapFeatureVo> queryLayerFeatures(GisMapLayerConfigVo layer, GisMapLayerDataBo query) {
        String bizType = layer.getBizType();
        String layerCode = layer.getLayerCode();
        GisMapFilterCriteria criteria = layerDataCriteria(query);
        List<GisMapFeatureVo> features;
        if (GisMapBizTypeEnum.ENTERPRISE.getCode().equals(bizType)) {
            features = enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                    .eq(!criteria.hasStatuses(), GisEnterprise::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
                .map(item -> GisMapFeatureAssembler.fromEnterpriseOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.OUTFALL.getCode().equals(bizType)) {
            features = outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                    .eq(!criteria.hasStatuses(), GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
                .filter(item -> matchesRiverFilter(item.getRiverId(), criteria))
                .map(item -> GisMapFeatureAssembler.fromOutfallOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.EMERGENCY_POOL.getCode().equals(bizType)) {
            features = emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                    .eq(!criteria.hasStatuses(), GisEmergencyPool::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
                .map(item -> GisMapFeatureAssembler.fromEmergencyPoolOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.RIVER.getCode().equals(bizType)) {
            features = riverMapper.selectVoList(Wrappers.lambdaQuery(GisRiver.class)
                    .eq(!criteria.hasStatuses(), GisRiver::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesRiverFilter(item.getRiverId(), criteria))
                .map(item -> GisMapFeatureAssembler.fromRiverOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.HYDRAULIC_FACILITY.getCode().equals(bizType)) {
            features = hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                    .eq(!criteria.hasStatuses(), GisHydraulicFacility::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesRiverFilter(item.getRiverId(), criteria))
                .map(item -> GisMapFeatureAssembler.fromHydraulicFacilityOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.PIPELINE.getCode().equals(bizType)) {
            features = pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
                    .eq(!criteria.hasStatuses(), GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .map(item -> GisMapFeatureAssembler.fromPipelineOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(bizType)) {
            features = pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                    .eq(!criteria.hasStatuses(), GisPipelineNode::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .map(item -> GisMapFeatureAssembler.fromPipelineNodeOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.MONITOR_DEVICE.getCode().equals(bizType)) {
            features = monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                    .eq(!criteria.hasStatuses(), GisMonitorDevice::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesDeviceEnterpriseFilter(item.getDeviceId(), criteria))
                .filter(item -> matchesDeviceHealth(item.getHealthStatus(), criteria))
                .map(item -> GisMapFeatureAssembler.fromMonitorDeviceOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.MARKER.getCode().equals(bizType)) {
            features = markerMapper.selectVoList(Wrappers.lambdaQuery(GisMarker.class)
                    .eq(!criteria.hasStatuses(), GisMarker::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .filter(this::canAccessMarker)
                .filter(item -> matchesCommonStatus(item.getStatus(), criteria))
                .filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
                .filter(item -> matchesMarkerProcessStatus(item.getProcessStatus(), criteria))
                .map(item -> GisMapFeatureAssembler.fromMarkerOrNull(item, layerCode))
                .toList();
        } else {
            features = List.of();
        }
        return features.stream()
            .filter(feature -> feature != null && insideViewport(feature, query))
            .toList();
    }

    /**
     * 构建搜索筛选条件。
     */
    private GisMapFilterCriteria searchCriteria(GisMapSearchBo query) {
        return new GisMapFilterCriteria(
            normalizeStringSet(query.getStatuses()),
            normalizeLongSet(query.getEnterpriseIds()),
            normalizeLongSet(query.getRiverIds()),
            normalizeStringSet(query.getDeviceHealthStatuses()),
            normalizeStringSet(query.getMarkerProcessStatuses())
        );
    }

    /**
     * 构建图层数据筛选条件。
     */
    private GisMapFilterCriteria layerDataCriteria(GisMapLayerDataBo query) {
        return new GisMapFilterCriteria(
            normalizeStringSet(query.getStatuses()),
            normalizeLongSet(query.getEnterpriseIds()),
            normalizeLongSet(query.getRiverIds()),
            normalizeStringSet(query.getDeviceHealthStatuses()),
            normalizeStringSet(query.getMarkerProcessStatuses())
        );
    }

    /**
     * 归一化字符串集合。
     */
    private Set<String> normalizeStringSet(List<String> values) {
        if (values == null || values.isEmpty()) {
            return Set.of();
        }
        return values.stream()
            .filter(StringUtils::isNotBlank)
            .map(StringUtils::trim)
            .collect(Collectors.toSet());
    }

    /**
     * 归一化长整型集合。
     */
    private Set<Long> normalizeLongSet(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return Set.of();
        }
        return values.stream()
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    /**
     * 判断通用状态是否匹配。
     */
    private boolean matchesCommonStatus(String status, GisMapFilterCriteria criteria) {
        return !criteria.hasStatuses() || criteria.statuses().contains(status);
    }

    /**
     * 判断企业筛选是否匹配。
     */
    private boolean matchesEnterpriseFilter(Long enterpriseId, GisMapFilterCriteria criteria) {
        return !criteria.hasEnterpriseIds() || (enterpriseId != null && criteria.enterpriseIds().contains(enterpriseId));
    }

    /**
     * 判断河道筛选是否匹配。
     */
    private boolean matchesRiverFilter(Long riverId, GisMapFilterCriteria criteria) {
        return !criteria.hasRiverIds() || (riverId != null && criteria.riverIds().contains(riverId));
    }

    /**
     * 判断设备所属企业筛选是否匹配。
     */
    private boolean matchesDeviceEnterpriseFilter(Long deviceId, GisMapFilterCriteria criteria) {
        if (!criteria.hasEnterpriseIds()) {
            return true;
        }
        if (deviceId == null) {
            return false;
        }
        return safeList(deviceBindMapper.selectEnabledByDeviceId(deviceId)).stream()
            .anyMatch(bind -> GisMapBizTypeEnum.ENTERPRISE.getCode().equals(bind.getTargetType())
                && criteria.enterpriseIds().contains(bind.getTargetId()));
    }

    /**
     * 判断设备健康状态是否匹配。
     */
    private boolean matchesDeviceHealth(String healthStatus, GisMapFilterCriteria criteria) {
        return !criteria.hasDeviceHealthStatuses() || criteria.deviceHealthStatuses().contains(healthStatus);
    }

    /**
     * 判断标注处理状态是否匹配。
     */
    private boolean matchesMarkerProcessStatus(String processStatus, GisMapFilterCriteria criteria) {
        return !criteria.hasMarkerProcessStatuses() || criteria.markerProcessStatuses().contains(processStatus);
    }

    /**
     * 查询企业检索结果。
     */
    private List<GisMapSearchItemVo> searchEnterprises(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisEnterprise> wrapper = Wrappers.lambdaQuery(GisEnterprise.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisEnterprise::getEnterpriseName, keyword)
                .or()
                .like(GisEnterprise::getEnterpriseCode, keyword)
                .or()
                .like(GisEnterprise::getAddress, keyword))
            .in(criteria.hasEnterpriseIds(), GisEnterprise::getEnterpriseId, criteria.enterpriseIds());
        applySearchStatus(wrapper, includeDisabled, criteria, GisEnterprise::getStatus);
        return enterpriseMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromEnterpriseOrNull(item, GisMapBizTypeEnum.ENTERPRISE.getLayerCode()),
                GisMapBizTypeEnum.ENTERPRISE,
                item.getEnterpriseId(),
                GisMapBizTypeEnum.ENTERPRISE.getLayerCode(),
                item.getEnterpriseName(),
                item.getEnterpriseCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyEnterpriseFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询排口检索结果。
     */
    private List<GisMapSearchItemVo> searchOutfalls(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisOutfall> wrapper = Wrappers.lambdaQuery(GisOutfall.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisOutfall::getOutfallName, keyword)
                .or()
                .like(GisOutfall::getOutfallCode, keyword))
            .in(criteria.hasEnterpriseIds(), GisOutfall::getEnterpriseId, criteria.enterpriseIds())
            .in(criteria.hasRiverIds(), GisOutfall::getRiverId, criteria.riverIds());
        applySearchStatus(wrapper, includeDisabled, criteria, GisOutfall::getStatus);
        return outfallMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromOutfallOrNull(item, GisMapBizTypeEnum.OUTFALL.getLayerCode()),
                GisMapBizTypeEnum.OUTFALL,
                item.getOutfallId(),
                GisMapBizTypeEnum.OUTFALL.getLayerCode(),
                item.getOutfallName(),
                item.getOutfallCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyOutfallFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询应急池检索结果。
     */
    private List<GisMapSearchItemVo> searchEmergencyPools(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisEmergencyPool> wrapper = Wrappers.lambdaQuery(GisEmergencyPool.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisEmergencyPool::getPoolName, keyword)
                .or()
                .like(GisEmergencyPool::getPoolCode, keyword))
            .in(criteria.hasEnterpriseIds(), GisEmergencyPool::getEnterpriseId, criteria.enterpriseIds());
        applySearchStatus(wrapper, includeDisabled, criteria, GisEmergencyPool::getStatus);
        return emergencyPoolMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromEmergencyPoolOrNull(item, GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode()),
                GisMapBizTypeEnum.EMERGENCY_POOL,
                item.getPoolId(),
                GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode(),
                item.getPoolName(),
                item.getPoolCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyEmergencyPoolFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询河道检索结果。
     */
    private List<GisMapSearchItemVo> searchRivers(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisRiver> wrapper = Wrappers.lambdaQuery(GisRiver.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisRiver::getRiverName, keyword)
                .or()
                .like(GisRiver::getRiverCode, keyword))
            .in(criteria.hasRiverIds(), GisRiver::getRiverId, criteria.riverIds());
        applySearchStatus(wrapper, includeDisabled, criteria, GisRiver::getStatus);
        return riverMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromRiverOrNull(item, GisMapBizTypeEnum.RIVER.getLayerCode()),
                GisMapBizTypeEnum.RIVER,
                item.getRiverId(),
                GisMapBizTypeEnum.RIVER.getLayerCode(),
                item.getRiverName(),
                item.getRiverCode(),
                item.getStatus(),
                null,
                null,
                GisMapGeometryTypeEnum.LINE.getCode(),
                item.getCenterlineJson(),
                result -> applyRiverFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询水利设施检索结果。
     */
    private List<GisMapSearchItemVo> searchHydraulicFacilities(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisHydraulicFacility> wrapper = Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisHydraulicFacility::getFacilityName, keyword)
                .or()
                .like(GisHydraulicFacility::getFacilityCode, keyword))
            .in(criteria.hasRiverIds(), GisHydraulicFacility::getRiverId, criteria.riverIds());
        applySearchStatus(wrapper, includeDisabled, criteria, GisHydraulicFacility::getStatus);
        return hydraulicFacilityMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromHydraulicFacilityOrNull(item, GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode()),
                GisMapBizTypeEnum.HYDRAULIC_FACILITY,
                item.getFacilityId(),
                GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode(),
                item.getFacilityName(),
                item.getFacilityCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyHydraulicFacilityFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询管网检索结果。
     */
    private List<GisMapSearchItemVo> searchPipelines(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisPipeline> wrapper = Wrappers.lambdaQuery(GisPipeline.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisPipeline::getPipelineName, keyword)
                .or()
                .like(GisPipeline::getPipelineCode, keyword));
        applySearchStatus(wrapper, includeDisabled, criteria, GisPipeline::getStatus);
        return pipelineMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromPipelineOrNull(item, GisMapBizTypeEnum.PIPELINE.getLayerCode()),
                GisMapBizTypeEnum.PIPELINE,
                item.getPipelineId(),
                GisMapBizTypeEnum.PIPELINE.getLayerCode(),
                item.getPipelineName(),
                item.getPipelineCode(),
                item.getStatus(),
                null,
                null,
                GisMapGeometryTypeEnum.LINE.getCode(),
                item.getLineJson(),
                result -> applyPipelineFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询排水节点检索结果。
     */
    private List<GisMapSearchItemVo> searchPipelineNodes(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisPipelineNode> wrapper = Wrappers.lambdaQuery(GisPipelineNode.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisPipelineNode::getPipelineNodeName, keyword)
                .or()
                .like(GisPipelineNode::getNodeCode, keyword));
        applySearchStatus(wrapper, includeDisabled, criteria, GisPipelineNode::getStatus);
        return pipelineNodeMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromPipelineNodeOrNull(item, GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode()),
                GisMapBizTypeEnum.PIPELINE_NODE,
                item.getNodeId(),
                GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode(),
                item.getPipelineNodeName(),
                item.getNodeCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyPipelineNodeFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询监测设备检索结果。
     */
    private List<GisMapSearchItemVo> searchMonitorDevices(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        List<Long> deviceIds = searchDeviceIdsByEnterpriseFilter(criteria);
        if (criteria.hasEnterpriseIds() && deviceIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<GisMonitorDevice> wrapper = Wrappers.lambdaQuery(GisMonitorDevice.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisMonitorDevice::getDeviceName, keyword)
                .or()
                .like(GisMonitorDevice::getDeviceCode, keyword))
            .in(criteria.hasEnterpriseIds(), GisMonitorDevice::getDeviceId, deviceIds)
            .in(criteria.hasDeviceHealthStatuses(), GisMonitorDevice::getHealthStatus, criteria.deviceHealthStatuses());
        applySearchStatus(wrapper, includeDisabled, criteria, GisMonitorDevice::getStatus);
        return monitorDeviceMapper.selectVoList(wrapper)
            .stream()
            .map(item -> toSearchItem(
                GisMapFeatureAssembler.fromMonitorDeviceOrNull(item, GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()),
                GisMapBizTypeEnum.MONITOR_DEVICE,
                item.getDeviceId(),
                GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode(),
                item.getDeviceName(),
                item.getDeviceCode(),
                item.getStatus(),
                item.getLongitude(),
                item.getLatitude(),
                GisMapGeometryTypeEnum.POINT.getCode(),
                null,
                result -> applyMonitorDeviceFields(result, item)
            ))
            .toList();
    }

    /**
     * 查询用户标注点检索结果。
     */
    private List<GisMapSearchItemVo> searchMarkers(String keyword, boolean includeDisabled, GisMapFilterCriteria criteria) {
        LambdaQueryWrapper<GisMarker> wrapper = Wrappers.lambdaQuery(GisMarker.class)
            .and(StringUtils.isNotBlank(keyword), item -> item
                .like(GisMarker::getMarkerName, keyword)
                .or()
                .like(GisMarker::getMarkerCode, keyword)
                .or()
                .like(GisMarker::getDescription, keyword)
                .or()
                .like(GisMarker::getDeptId, keyword))
            .in(criteria.hasEnterpriseIds(), GisMarker::getEnterpriseId, criteria.enterpriseIds())
            .in(criteria.hasMarkerProcessStatuses(), GisMarker::getProcessStatus, criteria.markerProcessStatuses());
        applySearchStatus(wrapper, includeDisabled, criteria, GisMarker::getStatus);
        return markerMapper.selectVoList(wrapper)
            .stream()
            .filter(this::canAccessMarker)
            .map(this::markerSearchItem)
            .toList();
    }

    /**
     * 应用检索状态条件。
     */
    private <T> void applySearchStatus(LambdaQueryWrapper<T> wrapper, boolean includeDisabled, GisMapFilterCriteria criteria, SFunction<T, String> column) {
        if (criteria.hasStatuses()) {
            wrapper.in(column, criteria.statuses());
        } else if (!includeDisabled) {
            wrapper.eq(column, GisCommonStatusEnum.ENABLED.getCode());
        }
    }

    /**
     * 按企业筛选条件查询设备ID。
     */
    private List<Long> searchDeviceIdsByEnterpriseFilter(GisMapFilterCriteria criteria) {
        if (!criteria.hasEnterpriseIds()) {
            return List.of();
        }
        return deviceBindMapper.selectVoList(Wrappers.lambdaQuery(GisDeviceBind.class)
                .eq(GisDeviceBind::getTargetType, GisMapBizTypeEnum.ENTERPRISE.getCode())
                .in(GisDeviceBind::getTargetId, criteria.enterpriseIds())
                .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode()))
            .stream()
            .map(GisDeviceBindVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    /**
     * 将详情对象转换为地图摘要。
     */
    private GisMapSearchItemVo toSearchItem(GisMapFeatureDetailVo detail) {
        GisMapSearchItemVo item = new GisMapSearchItemVo();
        item.setFeatureId(detail.getFeatureId());
        item.setBizType(detail.getBizType());
        item.setBizId(detail.getBizId());
        item.setLayerCode(detail.getLayerCode());
        item.setName(detail.getName());
        item.setCode(detail.getCode());
        item.setStatus(detail.getStatus());
        item.setLongitude(detail.getLongitude());
        item.setLatitude(detail.getLatitude());
        item.setGeometryType(detail.getGeometryType());
        item.setGeometry(detail.getGeometry());
        item.setLocated(detail.getLocated());
        applyDetailSourceFields(item, detail);
        return item;
    }

    /**
     * 将详情业务VO字段平铺到地图摘要项。
     */
    private void applyDetailSourceFields(GisMapSearchItemVo item, GisMapFeatureDetailVo detail) {
        if (detail == null || detail.getDetail() == null) {
            return;
        }
        Object source = detail.getDetail();
        if (source instanceof GisEnterpriseVo enterprise) {
            applyEnterpriseFields(item, enterprise);
            return;
        }
        if (source instanceof GisOutfallVo outfall) {
            applyOutfallFields(item, outfall);
            return;
        }
        if (source instanceof GisEmergencyPoolVo pool) {
            applyEmergencyPoolFields(item, pool);
            return;
        }
        if (source instanceof GisRiverVo river) {
            applyRiverFields(item, river);
            return;
        }
        if (source instanceof GisHydraulicFacilityVo facility) {
            applyHydraulicFacilityFields(item, facility);
            return;
        }
        if (source instanceof GisPipelineVo pipeline) {
            applyPipelineFields(item, pipeline);
            return;
        }
        if (source instanceof GisPipelineNodeVo node) {
            applyPipelineNodeFields(item, node);
            return;
        }
        if (source instanceof GisMonitorDeviceVo device) {
            applyMonitorDeviceFields(item, device);
            return;
        }
        if (source instanceof GisMarkerVo marker) {
            applyMarkerFields(item, marker);
        }
    }

    /**
     * 将企业转换为地图摘要。
     */
    private GisMapSearchItemVo enterpriseSearchItem(GisEnterpriseVo enterprise) {
        return toSearchItem(
            GisMapFeatureAssembler.fromEnterpriseOrNull(enterprise, GisMapBizTypeEnum.ENTERPRISE.getLayerCode()),
            GisMapBizTypeEnum.ENTERPRISE,
            enterprise.getEnterpriseId(),
            GisMapBizTypeEnum.ENTERPRISE.getLayerCode(),
            enterprise.getEnterpriseName(),
            enterprise.getEnterpriseCode(),
            enterprise.getStatus(),
            enterprise.getLongitude(),
            enterprise.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyEnterpriseFields(item, enterprise)
        );
    }

    /**
     * 将排口转换为地图摘要。
     */
    private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall) {
        return outfallSearchItem(outfall, false);
    }

    /**
     * 将排口转换为关联设施地图摘要。
     */
    private GisMapSearchItemVo outfallRelationItem(GisOutfallVo outfall) {
        return outfallRelationItem(outfall, outfallRelationFieldContext(List.of(outfall)));
    }

    /**
     * 将排口转换为关联设施地图摘要。
     */
    private GisMapSearchItemVo outfallRelationItem(GisOutfallVo outfall, OutfallRelationFieldContext context) {
        return outfallSearchItem(outfall, true, context);
    }

    /**
     * 将排口转换为地图摘要。
     */
    private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall, boolean includeRealtime) {
        return outfallSearchItem(outfall, includeRealtime, null);
    }

    /**
     * 将排口转换为地图摘要。
     */
    private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall, boolean includeRealtime, OutfallRelationFieldContext context) {
        return toSearchItem(
            GisMapFeatureAssembler.fromOutfallOrNull(outfall, GisMapBizTypeEnum.OUTFALL.getLayerCode()),
            GisMapBizTypeEnum.OUTFALL,
            outfall.getOutfallId(),
            GisMapBizTypeEnum.OUTFALL.getLayerCode(),
            outfall.getOutfallName(),
            outfall.getOutfallCode(),
            outfall.getStatus(),
            outfall.getLongitude(),
            outfall.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyOutfallFields(item, outfall, includeRealtime, context)
        );
    }

    /**
     * 将应急池转换为地图摘要。
     */
    private GisMapSearchItemVo emergencyPoolSearchItem(GisEmergencyPoolVo pool) {
        return toSearchItem(
            GisMapFeatureAssembler.fromEmergencyPoolOrNull(pool, GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode()),
            GisMapBizTypeEnum.EMERGENCY_POOL,
            pool.getPoolId(),
            GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode(),
            pool.getPoolName(),
            pool.getPoolCode(),
            pool.getStatus(),
            pool.getLongitude(),
            pool.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyEmergencyPoolFields(item, pool)
        );
    }

    /**
     * 将河道转换为地图摘要。
     */
    private GisMapSearchItemVo riverSearchItem(GisRiverVo river) {
        return toSearchItem(
            GisMapFeatureAssembler.fromRiverOrNull(river, GisMapBizTypeEnum.RIVER.getLayerCode()),
            GisMapBizTypeEnum.RIVER,
            river.getRiverId(),
            GisMapBizTypeEnum.RIVER.getLayerCode(),
            river.getRiverName(),
            river.getRiverCode(),
            river.getStatus(),
            null,
            null,
            GisMapGeometryTypeEnum.LINE.getCode(),
            river.getCenterlineJson(),
            item -> applyRiverFields(item, river)
        );
    }

    /**
     * 将水利设施转换为地图摘要。
     */
    private GisMapSearchItemVo hydraulicFacilitySearchItem(GisHydraulicFacilityVo facility) {
        return toSearchItem(
            GisMapFeatureAssembler.fromHydraulicFacilityOrNull(facility, GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode()),
            GisMapBizTypeEnum.HYDRAULIC_FACILITY,
            facility.getFacilityId(),
            GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode(),
            facility.getFacilityName(),
            facility.getFacilityCode(),
            facility.getStatus(),
            facility.getLongitude(),
            facility.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyHydraulicFacilityFields(item, facility)
        );
    }

    /**
     * 将管网转换为地图摘要。
     */
    private GisMapSearchItemVo pipelineSearchItem(GisPipelineVo pipeline) {
        return toSearchItem(
            GisMapFeatureAssembler.fromPipelineOrNull(pipeline, GisMapBizTypeEnum.PIPELINE.getLayerCode()),
            GisMapBizTypeEnum.PIPELINE,
            pipeline.getPipelineId(),
            GisMapBizTypeEnum.PIPELINE.getLayerCode(),
            pipeline.getPipelineName(),
            pipeline.getPipelineCode(),
            pipeline.getStatus(),
            null,
            null,
            GisMapGeometryTypeEnum.LINE.getCode(),
            pipeline.getLineJson(),
            item -> applyPipelineFields(item, pipeline)
        );
    }

    /**
     * 将排水节点转换为地图摘要。
     */
    private GisMapSearchItemVo pipelineNodeSearchItem(GisPipelineNodeVo node) {
        return toSearchItem(
            GisMapFeatureAssembler.fromPipelineNodeOrNull(node, GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode()),
            GisMapBizTypeEnum.PIPELINE_NODE,
            node.getNodeId(),
            GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode(),
            node.getPipelineNodeName(),
            node.getNodeCode(),
            node.getStatus(),
            node.getLongitude(),
            node.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyPipelineNodeFields(item, node)
        );
    }

    /**
     * 补齐管网节点详情派生字段。
     */
    private void enrichPipelineNodeDetail(GisPipelineNodeVo node) {
        List<GisPipelineVo> inletPipelines = queryNodePipelines(node.getNodeCode(), true);
        List<GisPipelineVo> outletPipelines = queryNodePipelines(node.getNodeCode(), false);
        node.setInletCount(inletPipelines.size());
        node.setOutletCount(outletPipelines.size());
        node.setNodeInletPipelines(pipelineDisplayNames(inletPipelines));
        node.setNodeOutletPipelines(pipelineDisplayNames(outletPipelines));
    }

    /**
     * 查询节点接入或接出管网。
     */
    private List<GisPipelineVo> queryNodePipelines(String nodeCode, boolean inlet) {
        if (StringUtils.isBlank(nodeCode)) {
            return List.of();
        }
        List<GisPipelineVo> pipelines = inlet
            ? pipelineMapper.selectByEndNodeCode(nodeCode)
            : pipelineMapper.selectByStartNodeCode(nodeCode);
        return pipelines == null ? List.of() : pipelines;
    }

    /**
     * 构造管网展示名称。
     */
    private List<String> pipelineDisplayNames(List<GisPipelineVo> pipelines) {
        return pipelines.stream()
            .map(this::pipelineDisplayName)
            .filter(StringUtils::isNotBlank)
            .toList();
    }

    /**
     * 构造单条管网展示名称。
     */
    private String pipelineDisplayName(GisPipelineVo pipeline) {
        if (pipeline == null) {
            return null;
        }
        String pipelineName = pipeline.getPipelineName();
        String pipelineCode = pipeline.getPipelineCode();
        if (StringUtils.isNotBlank(pipelineName) && StringUtils.isNotBlank(pipelineCode)) {
            return pipelineName + "（" + pipelineCode + "）";
        }
        if (StringUtils.isNotBlank(pipelineName)) {
            return pipelineName;
        }
        return pipelineCode;
    }

    /**
     * 将监测设备转换为地图摘要。
     */
    private GisMapSearchItemVo monitorDeviceSearchItem(GisMonitorDeviceVo device) {
        return toSearchItem(
            GisMapFeatureAssembler.fromMonitorDeviceOrNull(device, GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode()),
            GisMapBizTypeEnum.MONITOR_DEVICE,
            device.getDeviceId(),
            GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode(),
            device.getDeviceName(),
            device.getDeviceCode(),
            device.getStatus(),
            device.getLongitude(),
            device.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyMonitorDeviceFields(item, device)
        );
    }

    /**
     * 将用户标注点转换为地图摘要。
     */
    private GisMapSearchItemVo markerSearchItem(GisMarkerVo marker) {
        return toSearchItem(
            GisMapFeatureAssembler.fromMarkerOrNull(marker, GisMapBizTypeEnum.MARKER.getLayerCode()),
            GisMapBizTypeEnum.MARKER,
            marker.getMarkerId(),
            GisMapBizTypeEnum.MARKER.getLayerCode(),
            marker.getMarkerName(),
            marker.getMarkerCode(),
            marker.getStatus(),
            marker.getLongitude(),
            marker.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            item -> applyMarkerFields(item, marker)
        );
    }

    /**
     * 校验当前用户可见标注点。
     */
    private void ensureMarkerVisible(GisMarkerVo marker) {
        if (!canAccessMarker(marker)) {
            throw new ServiceException("地图要素不存在或无权访问");
        }
    }

    /**
     * 判断当前用户是否可访问标注点。
     */
    private boolean canAccessMarker(GisMarkerVo marker) {
        if (marker == null) {
            return false;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        String scope = marker.getVisibilityScope();
        if (GisMarkerVisibilityScopeEnum.PUBLIC.getCode().equals(scope)) {
            return true;
        }
        Long userId = currentUserId();
        if (userId.equals(marker.getCreateUserId())) {
            return true;
        }
        Long deptId = LoginHelper.getDeptId();
        if (GisMarkerVisibilityScopeEnum.PARK.getCode().equals(scope) && deptId != null) {
            return true;
        }
        return GisMarkerVisibilityScopeEnum.ENTERPRISE.getCode().equals(scope)
            && marker.getEnterpriseId() != null
            && currentEnterpriseIds(deptId).contains(marker.getEnterpriseId());
    }

    /**
     * 查询当前用户部门对应企业ID。
     */
    private List<Long> currentEnterpriseIds(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        return enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(GisEnterprise::getDeptId, deptId))
            .stream()
            .map(GisEnterpriseVo::getEnterpriseId)
            .filter(Objects::nonNull)
            .toList();
    }

    /**
     * 构造图层数据。
     */
    private GisMapLayerDataVo toLayerData(String layerCode, List<GisMapFeatureVo> features) {
        List<GisMapFeatureVo> capped = features.size() > MAX_FEATURES_PER_LAYER
            ? features.subList(0, MAX_FEATURES_PER_LAYER)
            : features;
        GisMapLayerDataVo data = new GisMapLayerDataVo();
        data.setLayerCode(layerCode);
        data.setFeatures(capped);
        data.setTotal((long) features.size());
        data.setTruncated(features.size() > MAX_FEATURES_PER_LAYER);
        return data;
    }

    /**
     * 按业务类型追加支持的检索结果。
     */
    private void addIfSupported(List<GisMapSearchItemVo> target, GisMapBizTypeEnum bizType, Set<String> bizTypes, Supplier<List<GisMapSearchItemVo>> supplier) {
        if (!bizTypes.isEmpty() && !bizTypes.contains(bizType.getCode())) {
            return;
        }
        target.addAll(supplier.get());
    }

    /**
     * 规范化检索数量上限。
     */
    private int normalizeSearchLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return DEFAULT_SEARCH_LIMIT;
        }
        return Math.min(limit, MAX_SEARCH_LIMIT);
    }

    /**
     * 分组检索结果。
     */
    private List<GisMapSearchGroupVo> groupSearchItems(List<GisMapSearchItemVo> items) {
        Map<String, List<GisMapSearchItemVo>> grouped = items.stream()
            .collect(Collectors.groupingBy(GisMapSearchItemVo::getBizType, LinkedHashMap::new, Collectors.toList()));
        List<GisMapSearchGroupVo> result = new ArrayList<>();
        grouped.forEach((bizType, groupItems) -> {
            GisMapSearchGroupVo group = new GisMapSearchGroupVo();
            group.setBizType(bizType);
            group.setBizTypeName(GisMapBizTypeEnum.fromCode(bizType).map(GisMapBizTypeEnum::getInfo).orElse(bizType));
            group.setCount((long) groupItems.size());
            group.setItems(groupItems);
            result.add(group);
        });
        return result;
    }

    /**
     * 判断任意字段是否匹配关键词。
     */
    private boolean matches(String keyword, String... values) {
        for (String value : values) {
            if (StringUtils.isNotBlank(value) && value.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 转换所属园区ID为检索文本。
     */
    private String deptIdToString(Long deptId) {
        return deptId == null ? null : String.valueOf(deptId);
    }

    /**
     * 查询排口当前实时流量。
     */
    private String currentRealtimeFlow(Long outfallId) {
        if (outfallId == null) {
            return null;
        }
        return safeList(monitorDataLatestMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
                .eq(GisMonitorDataLatest::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
                .eq(GisMonitorDataLatest::getTargetId, outfallId)
                .eq(GisMonitorDataLatest::getMetricCode, "FLOW")
                .isNotNull(GisMonitorDataLatest::getMetricValue)
                .orderByDesc(GisMonitorDataLatest::getCollectTime)
                .orderByDesc(GisMonitorDataLatest::getLatestId)
                .last("limit 1")))
            .stream()
            .map(GisMonitorDataLatestVo::getMetricValue)
            .filter(StringUtils::isNotBlank)
            .findFirst()
            .orElse(null);
    }

    /**
     * 构造排口关联展示字段批量查询上下文。
     */
    private OutfallRelationFieldContext outfallRelationFieldContext(List<GisOutfallVo> outfalls) {
        List<Long> outfallIds = safeList(outfalls).stream()
            .map(GisOutfallVo::getOutfallId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (outfallIds.isEmpty()) {
            return new OutfallRelationFieldContext(Map.of(), Map.of());
        }
        return new OutfallRelationFieldContext(
            currentRealtimeFlowByOutfallIds(outfallIds),
            onlineStatusByOutfallIds(outfallIds)
        );
    }

    /**
     * 批量查询排口当前实时流量。
     */
    private Map<Long, String> currentRealtimeFlowByOutfallIds(List<Long> outfallIds) {
        return safeList(monitorDataLatestMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
                .eq(GisMonitorDataLatest::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
                .in(GisMonitorDataLatest::getTargetId, outfallIds)
                .eq(GisMonitorDataLatest::getMetricCode, "FLOW")
                .isNotNull(GisMonitorDataLatest::getMetricValue)
                .orderByDesc(GisMonitorDataLatest::getCollectTime)
                .orderByDesc(GisMonitorDataLatest::getLatestId)))
            .stream()
            .filter(data -> "FLOW".equals(data.getMetricCode()))
            .filter(data -> data.getTargetId() != null)
            .filter(data -> StringUtils.isNotBlank(data.getMetricValue()))
            .collect(Collectors.toMap(
                GisMonitorDataLatestVo::getTargetId,
                GisMonitorDataLatestVo::getMetricValue,
                (first, ignored) -> first,
                LinkedHashMap::new
            ));
    }

    /**
     * 批量查询排口在线状态。
     */
    private Map<Long, String> onlineStatusByOutfallIds(List<Long> outfallIds) {
        List<GisDeviceBindVo> binds = safeList(deviceBindMapper.selectVoList(Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(GisDeviceBind::getTargetType, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())
            .in(GisDeviceBind::getTargetId, outfallIds)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode())));
        if (binds.isEmpty()) {
            return Map.of();
        }
        List<Long> deviceIds = binds.stream()
            .map(GisDeviceBindVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, GisMonitorDeviceVo> deviceMap = safeList(monitorDeviceMapper.selectVoByIds(deviceIds)).stream()
            .filter(device -> device.getDeviceId() != null)
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, Function.identity(), (a, b) -> a));
        Map<Long, List<GisMonitorDeviceVo>> devicesByOutfallId = binds.stream()
            .filter(bind -> bind.getTargetId() != null)
            .filter(bind -> deviceMap.containsKey(bind.getDeviceId()))
            .collect(Collectors.groupingBy(GisDeviceBindVo::getTargetId, LinkedHashMap::new,
                Collectors.mapping(bind -> deviceMap.get(bind.getDeviceId()), Collectors.toList())));
        Map<Long, String> result = new LinkedHashMap<>();
        devicesByOutfallId.forEach((outfallId, devices) -> result.put(outfallId, resolveOnlineStatus(devices)));
        return result;
    }

    /**
     * 按绑定设备推导目标对象在线状态。
     */
    private String onlineStatus(GisMapBizTypeEnum targetType, Long targetId) {
        List<GisMonitorDeviceVo> devices = safeList(deviceBindMapper.selectEnabledByTarget(targetType.getCode(), targetId)).stream()
            .map(bind -> monitorDeviceMapper.selectVoById(bind.getDeviceId()))
            .filter(Objects::nonNull)
            .toList();
        return resolveOnlineStatus(devices);
    }

    /**
     * 按设备健康状态推导在线状态。
     */
    private String resolveOnlineStatus(List<GisMonitorDeviceVo> devices) {
        return devices.stream()
            .map(GisMonitorDeviceVo::getHealthStatus)
            .filter(StringUtils::isNotBlank)
            .filter(GisDeviceHealthStatusEnum.ONLINE.getCode()::equals)
            .findFirst()
            .orElseGet(() -> devices.stream()
                .map(GisMonitorDeviceVo::getHealthStatus)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null));
    }

    /**
     * 复制地图摘要项的业务展示字段。
     */
    private void applySearchItemDetailFields(GisMapSearchItemVo target, GisMapSearchItemVo source) {
        target.setDeptId(source.getDeptId());
        target.setDeptName(source.getDeptName());
        target.setIndustry(source.getIndustry());
        target.setEnterpriseName(source.getEnterpriseName());
        target.setEnterpriseCode(source.getEnterpriseCode());
        target.setOutfallCount(source.getOutfallCount());
        target.setEmergencyPoolCount(source.getEmergencyPoolCount());
        target.setOutfallName(source.getOutfallName());
        target.setOutfallCode(source.getOutfallCode());
        target.setOutfallType(source.getOutfallType());
        target.setRiverName(source.getRiverName());
        target.setDischargeType(source.getDischargeType());
        target.setDischargeDestination(source.getDischargeDestination());
        target.setDesignDischarge(source.getDesignDischarge());
        target.setLatestReadings(source.getLatestReadings());
        target.setCurrentRealtimeFlow(source.getCurrentRealtimeFlow());
        target.setOnlineStatus(source.getOnlineStatus());
        target.setWarningStatus(source.getWarningStatus());
        target.setHistoricalDischargeTotal(source.getHistoricalDischargeTotal());
        target.setExceedCount(source.getExceedCount());
        target.setWarningCount(source.getWarningCount());
        target.setOpenWarningCount(source.getOpenWarningCount());
        target.setPoolName(source.getPoolName());
        target.setPoolCode(source.getPoolCode());
        target.setAddress(source.getAddress());
        target.setTotalCapacity(source.getTotalCapacity());
        target.setAvailableCapacity(source.getAvailableCapacity());
        target.setAvailableStatus(source.getAvailableStatus());
        target.setRiverCode(source.getRiverCode());
        target.setFacilityName(source.getFacilityName());
        target.setFacilityCode(source.getFacilityCode());
        target.setPipelineName(source.getPipelineName());
        target.setPipelineCode(source.getPipelineCode());
        target.setStartLongitude(source.getStartLongitude());
        target.setStartLatitude(source.getStartLatitude());
        target.setEndLongitude(source.getEndLongitude());
        target.setEndLatitude(source.getEndLatitude());
        target.setPipelineNodeName(source.getPipelineNodeName());
        target.setNodeCode(source.getNodeCode());
        target.setNodeType(source.getNodeType());
        target.setWellDepth(source.getWellDepth());
        target.setPipeDiameter(source.getPipeDiameter());
        target.setInletCount(source.getInletCount());
        target.setOutletCount(source.getOutletCount());
        target.setNodeInletPipelines(source.getNodeInletPipelines());
        target.setNodeOutletPipelines(source.getNodeOutletPipelines());
        target.setDeviceName(source.getDeviceName());
        target.setDeviceCode(source.getDeviceCode());
        target.setMarkerType(source.getMarkerType());
        target.setProcessStatus(source.getProcessStatus());
        target.setVisibilityScope(source.getVisibilityScope());
        target.setDescription(source.getDescription());
    }

    /**
     * 应用企业展示字段。
     */
    private void applyEnterpriseFields(GisMapSearchItemVo item, GisEnterpriseVo enterprise) {
        item.setDeptId(enterprise.getDeptId());
        item.setDeptName(enterprise.getDeptName());
        item.setIndustry(enterprise.getIndustry());
        item.setEnterpriseName(enterprise.getEnterpriseName());
        item.setEnterpriseCode(enterprise.getEnterpriseCode());
        item.setOutfallCount(enterprise.getOutfallCount());
        item.setEmergencyPoolCount(enterprise.getEmergencyPoolCount());
    }

    /**
     * 应用排口详情展示字段。
     */
    private void applyOutfallFields(GisMapSearchItemVo item, GisOutfallVo outfall) {
        item.setDeptName(outfall.getDeptName());
        item.setEnterpriseName(outfall.getEnterpriseName());
        item.setRiverName(outfall.getRiverName());
        item.setOutfallName(outfall.getOutfallName());
        item.setOutfallCode(outfall.getOutfallCode());
        item.setOutfallType(outfall.getOutfallType());
        item.setDischargeType(outfall.getDischargeType());
        item.setDischargeDestination(outfall.getDischargeDestination());
        item.setDesignDischarge(outfall.getDesignDischarge());
        item.setLatestReadings(outfall.getLatestReadings());
        item.setCurrentRealtimeFlow(outfall.getCurrentRealtimeFlow());
        item.setOnlineStatus(outfall.getOnlineStatus());
        item.setWarningStatus(outfall.getWarningStatus());
        item.setHistoricalDischargeTotal(outfall.getHistoricalDischargeTotal());
        item.setExceedCount(outfall.getExceedCount());
        item.setWarningCount(outfall.getWarningCount());
        item.setOpenWarningCount(outfall.getOpenWarningCount());
    }

    /**
     * 应用排口关联展示字段。
     */
    private void applyOutfallFields(GisMapSearchItemVo item, GisOutfallVo outfall, boolean includeRealtime, OutfallRelationFieldContext context) {
        applyOutfallFields(item, outfall);
        if (!includeRealtime) {
            return;
        }
        if (context == null) {
            item.setCurrentRealtimeFlow(currentRealtimeFlow(outfall.getOutfallId()));
            item.setOnlineStatus(onlineStatus(GisMapBizTypeEnum.OUTFALL, outfall.getOutfallId()));
            return;
        }
        item.setCurrentRealtimeFlow(context.flowByOutfallId().get(outfall.getOutfallId()));
        item.setOnlineStatus(context.onlineStatusByOutfallId().get(outfall.getOutfallId()));
    }

    /**
     * 应用应急池展示字段。
     */
    private void applyEmergencyPoolFields(GisMapSearchItemVo item, GisEmergencyPoolVo pool) {
        item.setDeptId(pool.getDeptId());
        item.setDeptName(pool.getDeptName());
        item.setEnterpriseName(pool.getEnterpriseName());
        item.setPoolName(pool.getPoolName());
        item.setPoolCode(pool.getPoolCode());
        item.setAddress(pool.getAddress());
        item.setTotalCapacity(pool.getTotalCapacity());
        item.setAvailableCapacity(pool.getAvailableCapacity());
        item.setAvailableStatus(pool.getAvailableStatus());
    }

    /**
     * 应用河道展示字段。
     */
    private void applyRiverFields(GisMapSearchItemVo item, GisRiverVo river) {
        item.setRiverName(river.getRiverName());
        item.setRiverCode(river.getRiverCode());
    }

    /**
     * 应用水利设施展示字段。
     */
    private void applyHydraulicFacilityFields(GisMapSearchItemVo item, GisHydraulicFacilityVo facility) {
        item.setFacilityName(facility.getFacilityName());
        item.setFacilityCode(facility.getFacilityCode());
    }

    /**
     * 应用管网展示字段。
     */
    private void applyPipelineFields(GisMapSearchItemVo item, GisPipelineVo pipeline) {
        item.setPipelineName(pipeline.getPipelineName());
        item.setPipelineCode(pipeline.getPipelineCode());
    }

    /**
     * 应用排水节点展示字段。
     */
    private void applyPipelineNodeFields(GisMapSearchItemVo item, GisPipelineNodeVo node) {
        item.setDeptId(node.getDeptId());
        item.setDeptName(node.getDeptName());
        item.setPipelineNodeName(node.getPipelineNodeName());
        item.setNodeCode(node.getNodeCode());
        item.setNodeType(node.getNodeType());
        item.setWellDepth(node.getWellDepth());
        item.setPipeDiameter(node.getPipeDiameter());
        item.setInletCount(node.getInletCount());
        item.setOutletCount(node.getOutletCount());
        item.setNodeInletPipelines(node.getNodeInletPipelines());
        item.setNodeOutletPipelines(node.getNodeOutletPipelines());
    }

    /**
     * 应用监测设备展示字段。
     */
    private void applyMonitorDeviceFields(GisMapSearchItemVo item, GisMonitorDeviceVo device) {
        item.setDeviceName(device.getDeviceName());
        item.setDeviceCode(device.getDeviceCode());
    }

    /**
     * 应用标注点展示字段。
     */
    private void applyMarkerFields(GisMapSearchItemVo item, GisMarkerVo marker) {
        item.setDeptId(marker.getDeptId());
        item.setDeptName(marker.getDeptName());
        item.setMarkerType(marker.getMarkerType());
        item.setProcessStatus(marker.getProcessStatus());
        item.setVisibilityScope(marker.getVisibilityScope());
        item.setDescription(marker.getDescription());
    }

    /**
     * 构造检索结果项。
     */
    private GisMapSearchItemVo toSearchItem(
        GisMapFeatureVo feature,
        GisMapBizTypeEnum bizType,
        Long bizId,
        String layerCode,
        String name,
        String code,
        String status,
        Double longitude,
        Double latitude,
        String geometryType,
        String geometry,
        Consumer<GisMapSearchItemVo> fieldCustomizer
    ) {
        GisMapSearchItemVo item = new GisMapSearchItemVo();
        item.setFeatureId(feature == null ? bizType.getCode() + ":" + bizId : feature.getFeatureId());
        item.setBizType(bizType.getCode());
        item.setBizId(bizId);
        item.setLayerCode(layerCode);
        item.setName(name);
        item.setCode(code);
        item.setStatus(status);
        item.setLongitude(feature == null ? longitude : feature.getLongitude());
        item.setLatitude(feature == null ? latitude : feature.getLatitude());
        item.setGeometryType(feature == null ? geometryType : feature.getGeometryType());
        item.setGeometry(feature == null ? geometry : feature.getGeometry());
        item.setLocated(feature != null);
        if (fieldCustomizer != null) {
            fieldCustomizer.accept(item);
        }
        return item;
    }

    /**
     * 判断要素是否在视窗内。
     */
    private boolean insideViewport(GisMapFeatureVo feature, GisMapLayerDataBo query) {
        if (!GisMapGeometryTypeEnum.POINT.getCode().equals(feature.getGeometryType())) {
            return StringUtils.isNotBlank(feature.getGeometry());
        }
        if (query.getMinLongitude() == null || query.getMaxLongitude() == null
            || query.getMinLatitude() == null || query.getMaxLatitude() == null) {
            return true;
        }
        return feature.getLongitude() != null
            && feature.getLatitude() != null
            && feature.getLongitude() >= query.getMinLongitude()
            && feature.getLongitude() <= query.getMaxLongitude()
            && feature.getLatitude() >= query.getMinLatitude()
            && feature.getLatitude() <= query.getMaxLatitude();
    }

    /**
     * 转换图层视图对象。
     */
    private GisMapLayerVo toLayerVo(GisMapLayerConfigVo layer, String visible) {
        GisMapLayerVo vo = new GisMapLayerVo();
        vo.setLayerId(layer.getLayerId());
        vo.setLayerCode(layer.getLayerCode());
        vo.setLayerName(layer.getLayerName());
        vo.setLayerType(layer.getLayerType());
        vo.setBizType(layer.getBizType());
        vo.setVisible(visible);
        vo.setIconUrl(layer.getIconUrl());
        vo.setColor(layer.getColor());
        vo.setSortOrder(layer.getSortOrder());
        vo.setStatus(layer.getStatus());
        vo.setRemark(layer.getRemark());
        return vo;
    }

    /**
     * 构造底图配置。
     */
    private GisMapBaseLayerVo baseLayer(String code, String name, String type, Boolean defaultLayer) {
        GisMapBaseLayerVo layer = new GisMapBaseLayerVo();
        layer.setCode(code);
        layer.setName(name);
        layer.setType(type);
        layer.setDefaultLayer(defaultLayer);
        return layer;
    }

    /**
     * 获取当前用户ID，测试上下文无登录时使用0。
     */
    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        return userId == null ? 0L : userId;
    }

    /**
     * 校验显示状态。
     */
    private void validVisible(String visible) {
        if (!"0".equals(visible) && !"1".equals(visible)) {
            throw new ServiceException("显示状态不正确");
        }
    }
}

package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.vo.GisMapBaseLayerVo;
import org.dromara.gis.domain.vo.GisMapConfigVo;
import org.dromara.gis.domain.vo.GisMapFeatureVo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;
import org.dromara.gis.domain.vo.GisMapLayerDataVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisUserLayerPreferenceMapper;
import org.dromara.gis.service.GisMapFeatureAssembler;
import org.dromara.gis.service.IGisMapService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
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

    private final GisMapLayerConfigMapper layerConfigMapper;
    private final GisUserLayerPreferenceMapper preferenceMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRiverMapper riverMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;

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
        List<GisMapFeatureVo> features;
        if (GisMapBizTypeEnum.ENTERPRISE.getCode().equals(bizType)) {
            features = enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                    .eq(GisEnterprise::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromEnterpriseOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.OUTFALL.getCode().equals(bizType)) {
            features = outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                    .eq(GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromOutfallOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.EMERGENCY_POOL.getCode().equals(bizType)) {
            features = emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                    .eq(GisEmergencyPool::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromEmergencyPoolOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.RIVER.getCode().equals(bizType)) {
            features = riverMapper.selectVoList(Wrappers.lambdaQuery(GisRiver.class)
                    .eq(GisRiver::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromRiverOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.HYDRAULIC_FACILITY.getCode().equals(bizType)) {
            features = hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                    .eq(GisHydraulicFacility::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromHydraulicFacilityOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.PIPELINE.getCode().equals(bizType)) {
            features = pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
                    .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromPipelineOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.PIPELINE_NODE.getCode().equals(bizType)) {
            features = pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                    .eq(GisPipelineNode::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromPipelineNodeOrNull(item, layerCode))
                .toList();
        } else if (GisMapBizTypeEnum.MONITOR_DEVICE.getCode().equals(bizType)) {
            features = monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                    .eq(GisMonitorDevice::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
                .stream()
                .map(item -> GisMapFeatureAssembler.fromMonitorDeviceOrNull(item, layerCode))
                .toList();
        } else {
            features = List.of();
        }
        return features.stream()
            .filter(feature -> feature != null && insideViewport(feature, query))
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

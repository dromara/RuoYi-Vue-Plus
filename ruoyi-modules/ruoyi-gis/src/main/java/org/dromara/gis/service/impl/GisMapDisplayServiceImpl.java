package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisMapLayer;
import org.dromara.gis.domain.GisMapLegend;
import org.dromara.gis.domain.vo.GisEmergencyFacilityVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMapLayerVo;
import org.dromara.gis.domain.vo.GisMapLegendVo;
import org.dromara.gis.domain.vo.GisPopupDetailVo;
import org.dromara.gis.domain.vo.GisPopupSummaryItemVo;
import org.dromara.gis.domain.vo.GisPopupTabVo;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisEnterpriseOutfallMapper;
import org.dromara.gis.mapper.GisMapLayerMapper;
import org.dromara.gis.mapper.GisMapLegendMapper;
import org.dromara.gis.service.IGisMapDisplayService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS地图基础展示 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMapDisplayServiceImpl implements IGisMapDisplayService {

    private static final String ENABLED = "0";
    private static final String VISIBLE = "1";
    private static final long ROOT_PARENT_ID = 0L;
    private static final String FEATURE_ENTERPRISE = "enterprise";
    private static final String FEATURE_OUTFALL = "outfall";
    private static final String FEATURE_EMERGENCY_POOL = "emergency_pool";
    private static final double EARTH_RADIUS_METERS = 6371000D;

    private final GisMapLayerMapper layerMapper;
    private final GisMapLegendMapper legendMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisEnterpriseOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisEnterpriseArchiveMapper archiveMapper;

    @Override
    public List<GisMapLayerVo> queryLayers() {
        LambdaQueryWrapper<GisMapLayer> lqw = QueryBuilder.lambda(GisMapLayer.class)
            .eq(GisMapLayer::getVisibleFlag, VISIBLE)
            .eq(GisMapLayer::getStatus, ENABLED)
            .orderByAsc(GisMapLayer::getLayerCategory)
            .orderByAsc(GisMapLayer::getParentId)
            .orderByAsc(GisMapLayer::getLayerLevel)
            .orderByAsc(GisMapLayer::getSortOrder)
            .build();
        return layerMapper.selectVoList(lqw);
    }

    @Override
    public List<GisMapLayerVo> queryLayerTree() {
        List<GisMapLayerVo> layers = queryLayers();
        layers.forEach(layer -> layer.setChildren(new ArrayList<>()));
        Map<Long, GisMapLayerVo> layerMap = new LinkedHashMap<>();
        for (GisMapLayerVo layer : layers) {
            layerMap.put(layer.getLayerId(), layer);
        }

        List<GisMapLayerVo> roots = new ArrayList<>();
        for (GisMapLayerVo layer : layers) {
            Long parentId = layer.getParentId();
            if (parentId == null || ROOT_PARENT_ID == parentId || !layerMap.containsKey(parentId)) {
                roots.add(layer);
                continue;
            }
            layerMap.get(parentId).getChildren().add(layer);
        }
        sortLayerTree(roots);
        return roots;
    }

    @Override
    public List<GisMapLegendVo> queryLegends(List<String> layerCodes) {
        LambdaQueryWrapper<GisMapLegend> lqw = QueryBuilder.lambda(GisMapLegend.class)
            .eq(GisMapLegend::getVisibleFlag, VISIBLE)
            .eq(GisMapLegend::getStatus, ENABLED)
            .orderByAsc(GisMapLegend::getLayerCode)
            .orderByAsc(GisMapLegend::getSortOrder)
            .build();
        if (layerCodes != null && !layerCodes.isEmpty()) {
            lqw.in(GisMapLegend::getLayerCode, layerCodes);
        }
        return legendMapper.selectVoList(lqw);
    }

    @Override
    public GisPopupDetailVo queryPopupDetail(String featureType, Long businessId) {
        return switch (featureType) {
            case FEATURE_ENTERPRISE -> buildEnterprisePopup(businessId);
            case FEATURE_OUTFALL -> buildOutfallPopup(businessId);
            case FEATURE_EMERGENCY_POOL -> buildEmergencyPoolPopup(businessId);
            default -> throw new ServiceException("不支持的GIS要素类型");
        };
    }

    @Override
    public List<GisEmergencyFacilityVo> queryEmergencyFacilities(String featureType, Long businessId) {
        Coordinate source = resolveCoordinate(featureType, businessId);
        if (source == null || source.longitude() == null || source.latitude() == null) {
            return List.of();
        }
        LambdaQueryWrapper<GisEmergencyPool> lqw = QueryBuilder.lambda(GisEmergencyPool.class)
            .eq(GisEmergencyPool::getStatus, ENABLED)
            .build();
        List<GisEmergencyPoolVo> pools = emergencyPoolMapper.selectVoList(lqw);
        return pools.stream()
            .filter(pool -> pool.getLongitude() != null && pool.getLatitude() != null)
            .map(pool -> toEmergencyFacility(pool, source))
            .sorted(Comparator
                .comparing((GisEmergencyFacilityVo facility) -> !isAvailable(facility))
                .thenComparing(GisEmergencyFacilityVo::getDistanceMeters))
            .toList();
    }

    private void sortLayerTree(List<GisMapLayerVo> layers) {
        layers.sort(Comparator
            .comparing(GisMapLayerVo::getSortOrder, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(GisMapLayerVo::getLayerId, Comparator.nullsLast(Long::compareTo)));
        for (GisMapLayerVo layer : layers) {
            if (layer.getChildren() != null && !layer.getChildren().isEmpty()) {
                sortLayerTree(layer.getChildren());
            }
        }
    }

    private GisPopupDetailVo buildEnterprisePopup(Long enterpriseId) {
        GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(enterpriseId);
        if (enterprise == null) {
            throw new ServiceException("GIS企业不存在");
        }
        GisPopupDetailVo detail = baseDetail(FEATURE_ENTERPRISE, enterpriseId, enterprise.getEnterpriseName(),
            enterprise.getEnterpriseCode(), enterprise.getStatus(), enterprise.getAddress(),
            enterprise.getLongitude(), enterprise.getLatitude());
        detail.setBasicInfo(linkedMap(
            "所属行业", enterprise.getIndustry(),
            "所属区域", enterprise.getRegionName(),
            "排水许可编号", enterprise.getDrainageLicenseNo(),
            "联系人", enterprise.getContactPerson(),
            "联系电话", enterprise.getContactPhone()
        ));
        detail.setSummaryItems(List.of(
            summary("所属行业", enterprise.getIndustry(), null, null),
            summary("排口数", outfallMapper.countByEnterpriseId(enterpriseId), "个", null),
            summary("应急池数", emergencyPoolMapper.countByEnterpriseId(enterpriseId), "个", null),
            summary("资料数", archiveMapper.countByEnterpriseId(enterpriseId), "份", null)
        ));
        detail.setTabs(List.of(
            tab("basic", "基础信息", null),
            tab("outfalls", "排口信息", "/gis/enterprise/outfalls?enterpriseId=" + enterpriseId),
            tab("emergencyFacilities", "关联设施", "/gis/popup/enterprise/" + enterpriseId + "/emergency-facilities"),
            tab("archives", "附件资料", "/gis/archive/list?enterpriseId=" + enterpriseId)
        ));
        return detail;
    }

    private GisPopupDetailVo buildOutfallPopup(Long outfallId) {
        GisEnterpriseOutfallVo outfall = outfallMapper.selectVoById(outfallId);
        if (outfall == null) {
            throw new ServiceException("GIS排口不存在");
        }
        GisPopupDetailVo detail = baseDetail(FEATURE_OUTFALL, outfallId, outfall.getOutfallName(),
            outfall.getOutfallCode(), outfall.getStatus(), outfall.getDischargeDirection(),
            outfall.getLongitude(), outfall.getLatitude());
        detail.setBasicInfo(linkedMap(
            "排口类型", outfall.getOutfallType(),
            "排放类型", outfall.getDischargeType(),
            "排放去向", outfall.getDischargeDirection(),
            "联系人", outfall.getContactPerson(),
            "联系电话", outfall.getContactPhone()
        ));
        detail.setSummaryItems(List.of(
            summary("排口类型", outfall.getOutfallType(), null, null),
            summary("排放类型", outfall.getDischargeType(), null, null),
            summary("管径", outfall.getPipeDiameter(), "mm", null)
        ));
        detail.setTabs(List.of(
            tab("basic", "基础信息", null),
            tab("emergencyFacilities", "关联设施", "/gis/popup/outfall/" + outfallId + "/emergency-facilities"),
            tab("topology", "上下游拓扑", null),
            tab("archives", "附件资料", "/gis/archive/list?targetType=outfall&targetId=" + outfallId)
        ));
        return detail;
    }

    private GisPopupDetailVo buildEmergencyPoolPopup(Long poolId) {
        GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(poolId);
        if (pool == null) {
            throw new ServiceException("GIS应急池不存在");
        }
        GisPopupDetailVo detail = baseDetail(FEATURE_EMERGENCY_POOL, poolId, pool.getPoolName(),
            pool.getPoolCode(), pool.getStatus(), pool.getLocationDesc(), pool.getLongitude(), pool.getLatitude());
        detail.setBasicInfo(linkedMap(
            "应急池类型", pool.getPoolType(),
            "可用状态", pool.getAvailableStatus(),
            "运维单位", pool.getOperationUnit(),
            "联系人", pool.getContactPerson(),
            "联系电话", pool.getContactPhone()
        ));
        detail.setSummaryItems(List.of(
            summary("可用状态", pool.getAvailableStatus(), null, pool.getAvailableStatus()),
            summary("可用容量", pool.getAvailableCapacity(), "m³", null),
            summary("总容量", pool.getTotalCapacity(), "m³", null)
        ));
        detail.setTabs(List.of(
            tab("basic", "基础信息", null),
            tab("archives", "附件资料", "/gis/archive/list?targetType=emergency_pool&targetId=" + poolId)
        ));
        return detail;
    }

    private Coordinate resolveCoordinate(String featureType, Long businessId) {
        return switch (featureType) {
            case FEATURE_ENTERPRISE -> {
                GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(businessId);
                yield enterprise == null ? null : new Coordinate(enterprise.getLongitude(), enterprise.getLatitude());
            }
            case FEATURE_OUTFALL -> {
                GisEnterpriseOutfallVo outfall = outfallMapper.selectVoById(businessId);
                yield outfall == null ? null : new Coordinate(outfall.getLongitude(), outfall.getLatitude());
            }
            case FEATURE_EMERGENCY_POOL -> {
                GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(businessId);
                yield pool == null ? null : new Coordinate(pool.getLongitude(), pool.getLatitude());
            }
            default -> throw new ServiceException("不支持的GIS要素类型");
        };
    }

    private GisEmergencyFacilityVo toEmergencyFacility(GisEmergencyPoolVo pool, Coordinate source) {
        GisEmergencyFacilityVo facility = new GisEmergencyFacilityVo();
        facility.setFacilityType(FEATURE_EMERGENCY_POOL);
        facility.setFacilityId(pool.getPoolId());
        facility.setFacilityCode(pool.getPoolCode());
        facility.setFacilityName(pool.getPoolName());
        facility.setLongitude(pool.getLongitude());
        facility.setLatitude(pool.getLatitude());
        facility.setAvailableStatus(pool.getAvailableStatus());
        facility.setAvailableCapacity(pool.getAvailableCapacity());
        facility.setTotalCapacity(pool.getTotalCapacity());
        facility.setDistanceMeters(distanceMeters(source.longitude(), source.latitude(), pool.getLongitude(), pool.getLatitude()));
        return facility;
    }

    private GisPopupDetailVo baseDetail(String featureType, Long businessId, String title, String code,
                                        String status, String address, Double longitude, Double latitude) {
        GisPopupDetailVo detail = new GisPopupDetailVo();
        detail.setFeatureType(featureType);
        detail.setBusinessId(businessId);
        detail.setTitle(title);
        detail.setFeatureCode(code);
        detail.setStatus(status);
        detail.setAddress(address);
        detail.setLongitude(longitude);
        detail.setLatitude(latitude);
        detail.setSummaryItems(new ArrayList<>());
        detail.setTabs(new ArrayList<>());
        detail.setBasicInfo(new LinkedHashMap<>());
        return detail;
    }

    private GisPopupSummaryItemVo summary(String label, Object value, String unit, String status) {
        GisPopupSummaryItemVo item = new GisPopupSummaryItemVo();
        item.setLabel(label);
        item.setValue(value);
        item.setUnit(unit);
        item.setStatus(status);
        return item;
    }

    private GisPopupTabVo tab(String key, String name, String lazyUrl) {
        GisPopupTabVo tab = new GisPopupTabVo();
        tab.setTabKey(key);
        tab.setTabName(name);
        tab.setLazyUrl(lazyUrl);
        return tab;
    }

    private Map<String, Object> linkedMap(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return map;
    }

    private boolean isAvailable(GisEmergencyFacilityVo facility) {
        return "available".equals(facility.getAvailableStatus());
    }

    private double distanceMeters(Double lng1, Double lat1, Double lng2, Double lat2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_METERS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private record Coordinate(Double longitude, Double latitude) {
    }
}

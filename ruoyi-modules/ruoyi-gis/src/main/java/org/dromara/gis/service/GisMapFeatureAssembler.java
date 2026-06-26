package org.dromara.gis.service;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMapFeatureVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapGeometryTypeEnum;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * GIS地图要素组装器。
 *
 * @author Liu Hao
 */
public final class GisMapFeatureAssembler {

    private GisMapFeatureAssembler() {
    }

    /**
     * 将企业转换为地图点要素。
     *
     * @param enterprise 企业信息
     * @param layerCode  图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromEnterprise(GisEnterpriseVo enterprise, String layerCode) {
        return Objects.requireNonNull(fromEnterpriseOrNull(enterprise, layerCode), "企业坐标不能为空");
    }

    /**
     * 将企业转换为地图点要素，缺坐标时返回空。
     *
     * @param enterprise 企业信息
     * @param layerCode  图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromEnterpriseOrNull(GisEnterpriseVo enterprise, String layerCode) {
        if (enterprise == null || !hasCoordinate(enterprise.getLongitude(), enterprise.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "企业名称", enterprise.getEnterpriseName(),
            "所属园区", displayDept(enterprise.getDeptName(), enterprise.getDeptId()),
            "所属行业", enterprise.getIndustry()
        );
        return point(
            GisMapBizTypeEnum.ENTERPRISE,
            enterprise.getEnterpriseId(),
            layerCode,
            enterprise.getEnterpriseName(),
            enterprise.getEnterpriseCode(),
            enterprise.getStatus(),
            enterprise.getLongitude(),
            enterprise.getLatitude(),
            summary
        );
    }

    /**
     * 将排口转换为地图点要素，缺坐标时返回空。
     *
     * @param outfall   排口信息
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromOutfallOrNull(GisOutfallVo outfall, String layerCode) {
        if (outfall == null || !hasCoordinate(outfall.getLongitude(), outfall.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "排口名称", outfall.getOutfallName(),
            "所属企业", outfall.getEnterpriseName(),
            "接入河道", outfall.getRiverName()
        );
        return point(
            GisMapBizTypeEnum.OUTFALL,
            outfall.getOutfallId(),
            layerCode,
            outfall.getOutfallName(),
            outfall.getOutfallCode(),
            outfall.getStatus(),
            outfall.getLongitude(),
            outfall.getLatitude(),
            summary
        );
    }

    /**
     * 将应急池转换为地图点要素，缺坐标时返回空。
     *
     * @param pool      应急池信息
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromEmergencyPoolOrNull(GisEmergencyPoolVo pool, String layerCode) {
        if (pool == null || !hasCoordinate(pool.getLongitude(), pool.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "应急池名称", pool.getPoolName(),
            "所属企业", pool.getEnterpriseName(),
            "总容量", pool.getTotalCapacity()
        );
        return point(
            GisMapBizTypeEnum.EMERGENCY_POOL,
            pool.getPoolId(),
            layerCode,
            pool.getPoolName(),
            pool.getPoolCode(),
            pool.getStatus(),
            pool.getLongitude(),
            pool.getLatitude(),
            summary
        );
    }

    /**
     * 将河道转换为地图线要素，缺中心线时返回空。
     *
     * @param river     河道信息
     * @param layerCode 图层编码
     * @return 地图线要素
     */
    public static GisMapFeatureVo fromRiverOrNull(GisRiverVo river, String layerCode) {
        if (river == null || StringUtils.isBlank(river.getCenterlineJson())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "河道名称", river.getRiverName(),
            "所属园区", displayDept(river.getDeptName(), river.getDeptId()),
            "河道长度", river.getLength()
        );
        return line(
            GisMapBizTypeEnum.RIVER,
            river.getRiverId(),
            layerCode,
            river.getRiverName(),
            river.getRiverCode(),
            river.getStatus(),
            river.getCenterlineJson(),
            summary
        );
    }

    /**
     * 将水利设施转换为地图点要素，缺坐标时返回空。
     *
     * @param facility  水利设施信息
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromHydraulicFacilityOrNull(GisHydraulicFacilityVo facility, String layerCode) {
        if (facility == null || !hasCoordinate(facility.getLongitude(), facility.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "设施名称", facility.getFacilityName(),
            "所属河道", facility.getRiverName(),
            "设施类型", facility.getFacilityType()
        );
        return point(
            GisMapBizTypeEnum.HYDRAULIC_FACILITY,
            facility.getFacilityId(),
            layerCode,
            facility.getFacilityName(),
            facility.getFacilityCode(),
            facility.getStatus(),
            facility.getLongitude(),
            facility.getLatitude(),
            summary
        );
    }

    /**
     * 将管网转换为地图线要素，缺管线JSON时返回空。
     *
     * @param pipeline  管网信息
     * @param layerCode 图层编码
     * @return 地图线要素
     */
    public static GisMapFeatureVo fromPipelineOrNull(GisPipelineVo pipeline, String layerCode) {
        if (pipeline == null || StringUtils.isBlank(pipeline.getLineJson())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "管网名称", pipeline.getPipelineName(),
            "管网类型", pipeline.getPipelineType(),
            "总长度", pipeline.getTotalLength()
        );
        return line(
            GisMapBizTypeEnum.PIPELINE,
            pipeline.getPipelineId(),
            layerCode,
            pipeline.getPipelineName(),
            pipeline.getPipelineCode(),
            pipeline.getStatus(),
            pipeline.getLineJson(),
            summary
        );
    }

    /**
     * 将排水节点转换为地图点要素，缺坐标时返回空。
     *
     * @param node      排水节点信息
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromPipelineNodeOrNull(GisPipelineNodeVo node, String layerCode) {
        if (node == null || !hasCoordinate(node.getLongitude(), node.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "节点名称", node.getPipelineNodeName(),
            "所属管网", node.getPipelineName(),
            "节点类型", node.getNodeType()
        );
        return point(
            GisMapBizTypeEnum.PIPELINE_NODE,
            node.getNodeId(),
            layerCode,
            node.getPipelineNodeName(),
            node.getNodeCode(),
            node.getStatus(),
            node.getLongitude(),
            node.getLatitude(),
            summary
        );
    }

    /**
     * 将监测设备转换为地图点要素，缺坐标时返回空。
     *
     * @param device    监测设备信息
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromMonitorDeviceOrNull(GisMonitorDeviceVo device, String layerCode) {
        if (device == null || !hasCoordinate(device.getLongitude(), device.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "设备名称", device.getDeviceName(),
            "设备类型", device.getDeviceType(),
            "健康状态", device.getHealthStatus()
        );
        return point(
            GisMapBizTypeEnum.MONITOR_DEVICE,
            device.getDeviceId(),
            layerCode,
            device.getDeviceName(),
            device.getDeviceCode(),
            device.getStatus(),
            device.getLongitude(),
            device.getLatitude(),
            summary
        );
    }

    /**
     * 将用户标注点转换为地图点要素，缺坐标时返回空。
     *
     * @param marker    用户标注点
     * @param layerCode 图层编码
     * @return 地图点要素
     */
    public static GisMapFeatureVo fromMarkerOrNull(GisMarkerVo marker, String layerCode) {
        if (marker == null || !hasCoordinate(marker.getLongitude(), marker.getLatitude())) {
            return null;
        }
        Map<String, Object> summary = summary(
            "标注名称", marker.getMarkerName(),
            "标注类型", marker.getMarkerType(),
            "处理状态", marker.getProcessStatus(),
            "可见范围", marker.getVisibilityScope(),
            "所属园区", displayDept(marker.getDeptName(), marker.getDeptId())
        );
        return point(
            GisMapBizTypeEnum.MARKER,
            marker.getMarkerId(),
            layerCode,
            marker.getMarkerName(),
            marker.getMarkerCode(),
            marker.getStatus(),
            marker.getLongitude(),
            marker.getLatitude(),
            summary
        );
    }

    /**
     * 构造点要素。
     */
    private static GisMapFeatureVo point(
        GisMapBizTypeEnum bizType,
        Long bizId,
        String layerCode,
        String name,
        String code,
        String status,
        Double longitude,
        Double latitude,
        Map<String, Object> summary
    ) {
        GisMapFeatureVo feature = base(bizType, bizId, layerCode, name, code, status, summary);
        feature.setGeometryType(GisMapGeometryTypeEnum.POINT.getCode());
        feature.setLongitude(longitude);
        feature.setLatitude(latitude);
        return feature;
    }

    /**
     * 构造线要素。
     */
    private static GisMapFeatureVo line(
        GisMapBizTypeEnum bizType,
        Long bizId,
        String layerCode,
        String name,
        String code,
        String status,
        String geometry,
        Map<String, Object> summary
    ) {
        GisMapFeatureVo feature = base(bizType, bizId, layerCode, name, code, status, summary);
        feature.setGeometryType(GisMapGeometryTypeEnum.LINE.getCode());
        feature.setGeometry(geometry);
        return feature;
    }

    /**
     * 构造通用要素字段。
     */
    private static GisMapFeatureVo base(
        GisMapBizTypeEnum bizType,
        Long bizId,
        String layerCode,
        String name,
        String code,
        String status,
        Map<String, Object> summary
    ) {
        GisMapFeatureVo feature = new GisMapFeatureVo();
        feature.setFeatureId(bizType.getCode() + ":" + bizId);
        feature.setBizType(bizType.getCode());
        feature.setBizId(bizId);
        feature.setLayerCode(layerCode);
        feature.setName(name);
        feature.setCode(code);
        feature.setStatus(status);
        feature.setStyleKey(layerCode);
        feature.setSummary(summary);
        return feature;
    }

    /**
     * 判断坐标是否完整。
     */
    private static boolean hasCoordinate(Double longitude, Double latitude) {
        return longitude != null && latitude != null;
    }

    /**
     * 显示所属园区。
     */
    private static String displayDept(String deptName, Long deptId) {
        if (StringUtils.isNotBlank(deptName)) {
            return deptName;
        }
        return deptId == null ? null : String.valueOf(deptId);
    }

    /**
     * 构造摘要Map。
     */
    private static Map<String, Object> summary(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return result;
    }
}

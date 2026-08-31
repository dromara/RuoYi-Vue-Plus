package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityDeviceVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityDetailVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisMonitorMetricBriefVo;
import org.dromara.gis.domain.vo.GisRiverBriefVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisHydraulicFacilityService;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 水利设施关联设备详情查询服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisHydraulicFacilityDetailService {

    private static final String ENABLED_STATUS = "0";

    private final IGisHydraulicFacilityService hydraulicFacilityService;
    private final GisDeviceBindMapper deviceBindMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final IGisMonitorDataLatestService latestService;

    /**
     * 查询水利设施及关联设备详情。
     *
     * @param facilityId 水利设施ID
     * @return 聚合详情
     */
    public GisHydraulicFacilityDetailVo queryDetail(Long facilityId) {
        GisHydraulicFacilityVo facility = hydraulicFacilityService.queryById(facilityId);
        if (facility == null) {
            throw new ServiceException("水利设施不存在");
        }
        List<GisDeviceBindVo> binds = deviceBindMapper.selectEnabledByTarget(
            GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode(), facilityId);
        List<Long> deviceIds = (binds == null ? List.<GisDeviceBindVo>of() : binds)
            .stream()
            .map(GisDeviceBindVo::getDeviceId)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(java.util.LinkedHashSet::new))
            .stream()
            .toList();
        List<GisMonitorDeviceVo> devices = deviceIds.isEmpty() ? List.of() : monitorDeviceMapper.selectVoByIds(deviceIds);
        List<GisMonitorDeviceVo> enabledDevices = devices == null ? List.of() : devices.stream()
            .filter(device -> ENABLED_STATUS.equals(device.getStatus()))
            .filter(device -> device.getDeviceId() != null)
            .sorted(Comparator.comparing(GisMonitorDeviceVo::getDeviceId))
            .toList();
        List<GisHydraulicFacilityDeviceVo> facilityDevices = enabledDevices.stream()
            .map(this::toFacilityDevice)
            .toList();

        GisHydraulicFacilityDetailVo result = new GisHydraulicFacilityDetailVo();
        result.setFacility(toFacilityBrief(facility));
        result.setPumps(filterByType(facilityDevices, GisDeviceTypeEnum.PUMP_STATION.getCode()));
        result.setElectricCabinets(filterByType(facilityDevices, GisDeviceTypeEnum.ELECTRIC_CABINET.getCode()));
        result.setVideos(filterByType(facilityDevices, GisDeviceTypeEnum.VIDEO.getCode()));
        result.setGates(filterByType(facilityDevices, GisDeviceTypeEnum.GATE.getCode()));
        return result;
    }

    /**
     * 按设备类型筛选设备。
     *
     * @param devices 关联设备列表
     * @param type 设备类型
     * @return 类型匹配设备
     */
    private List<GisHydraulicFacilityDeviceVo> filterByType(List<GisHydraulicFacilityDeviceVo> devices, String type) {
        return devices.stream()
            .filter(item -> splitTypes(item.getDevice().getDeviceType()).contains(type))
            .toList();
    }

    /**
     * 收口水利设施详情响应中的河道对象。
     *
     * @param facility 水利设施响应
     * @return 河道已精简的水利设施响应
     */
    private GisHydraulicFacilityVo toFacilityBrief(GisHydraulicFacilityVo facility) {
        GisRiverBriefVo riverBrief = GisRiverBriefVo.from(facility.getRiver());
        facility.setRiver(null);
        facility.setRiverBrief(riverBrief);
        return facility;
    }

    /**
     * 组装关联设备及其当前最新指标。
     *
     * @param device 监测设备
     * @return 设施关联设备响应
     */
    private GisHydraulicFacilityDeviceVo toFacilityDevice(GisMonitorDeviceVo device) {
        GisHydraulicFacilityDeviceVo result = new GisHydraulicFacilityDeviceVo();
        result.setDevice(GisMonitorDeviceBriefVo.from(device));
        List<GisMonitorMetricBriefVo> metrics = latestService.queryDeviceLatest(
            device.getDeviceId(), null, GisMonitorDataTimeTypeEnum.MINUTE.getCode())
            .stream()
            .filter(Objects::nonNull)
            .map(GisMonitorMetricBriefVo::from)
            .toList();
        result.setMetrics(metrics);
        return result;
    }

    /**
     * 拆分设备类型字段。
     *
     * @param deviceType 设备类型字段
     * @return 类型集合
     */
    private Set<String> splitTypes(String deviceType) {
        if (deviceType == null || deviceType.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(deviceType.split(","))
            .map(String::trim)
            .filter(Predicate.not(String::isBlank))
            .collect(Collectors.toSet());
    }
}

package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS响应关联对象批量补全组件。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Component
public class GisRelationResponseAssembler {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisRiverMapper riverMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final DeptService deptService;

    /**
     * 补全排口响应中的所属对象。
     *
     * @param records 排口响应列表
     */
    public void enrichOutfalls(List<GisOutfallVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, String> deptNames = selectDeptNameMap(records.stream()
            .map(GisOutfallVo::getDeptId)
            .collect(Collectors.toSet()));
        records.forEach(item -> fillDeptName(item, deptNames));
        enrichOutfallTargets(records);
    }

    private void enrichOutfallTargets(List<GisOutfallVo> records) {
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode(),
            selectEnterpriseMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode())));
        setOutfallTargets(records, GisOutfallTargetTypeEnum.COMPANY.getCode(),
            selectEnterpriseMap(outfallTargetIds(records, GisOutfallTargetTypeEnum.COMPANY.getCode())));
        setOutfallTargets(records, GisOutfallTargetTypeEnum.PUBLIC.getCode(),
            selectEnterpriseMap(outfallTargetIds(records, GisOutfallTargetTypeEnum.PUBLIC.getCode())));
        setOutfallTargets(records, GisOutfallTargetTypeEnum.RESIDENTIAL.getCode(),
            selectEnterpriseMap(outfallTargetIds(records, GisOutfallTargetTypeEnum.RESIDENTIAL.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.RIVER.getCode(),
            selectRiverMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.RIVER.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode(),
            selectPipelineMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode(),
            selectOutfallMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode(),
            selectEmergencyPoolMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode(),
            selectHydraulicFacilityMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode())));
        setOutfallTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode(),
            selectPipelineNodeMap(outfallTargetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode())));
        records.forEach(item -> {
            if (item.getTarget() == null && item.getTargetId() != null) {
                item.setTargetName(nameOrId(null, item.getTargetId()));
            }
        });
    }

    private Set<Long> outfallTargetIds(List<GisOutfallVo> records, String targetType) {
        return records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .map(GisOutfallVo::getTargetId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    private <T> void setOutfallTargets(List<GisOutfallVo> records, String targetType, Map<Long, T> targetMap) {
        if (targetMap.isEmpty()) {
            return;
        }
        records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .forEach(item -> {
                T target = targetMap.get(item.getTargetId());
                item.setTarget(target);
                item.setTargetName(targetNameOrId(target, item.getTargetId()));
            });
    }

    /**
     * 补全应急池响应中的企业对象。
     *
     * @param records 应急池响应列表
     */
    public void enrichEmergencyPools(List<GisEmergencyPoolVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisEnterpriseVo> enterprises = selectEnterpriseMap(records.stream()
            .map(GisEmergencyPoolVo::getEnterpriseId)
            .collect(Collectors.toSet()));
        Map<Long, String> deptNames = selectDeptNameMap(records.stream()
            .map(GisEmergencyPoolVo::getDeptId)
            .collect(Collectors.toSet()));
        records.forEach(item -> {
            GisEnterpriseVo enterprise = enterprises.get(item.getEnterpriseId());
            fillDeptName(item, deptNames);
            item.setEnterprise(enterprise);
            item.setEnterpriseName(nameOrId(enterprise == null ? null : enterprise.getEnterpriseName(), item.getEnterpriseId()));
        });
    }

    /**
     * 补全标注点响应中的企业对象。
     *
     * @param records 标注点响应列表
     */
    public void enrichMarkers(List<GisMarkerVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisEnterpriseVo> enterprises = selectEnterpriseMap(records.stream()
            .map(GisMarkerVo::getEnterpriseId)
            .collect(Collectors.toSet()));
        Map<Long, String> deptNames = selectDeptNameMap(records.stream()
            .map(GisMarkerVo::getDeptId)
            .collect(Collectors.toSet()));
        records.forEach(item -> {
            GisEnterpriseVo enterprise = enterprises.get(item.getEnterpriseId());
            fillDeptName(item, deptNames);
            item.setEnterprise(enterprise);
            item.setEnterpriseName(nameOrId(enterprise == null ? null : enterprise.getEnterpriseName(), item.getEnterpriseId()));
        });
    }

    /**
     * 补全水利设施响应中的河道对象。
     *
     * @param records 水利设施响应列表
     */
    public void enrichHydraulicFacilities(List<GisHydraulicFacilityVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisRiverVo> rivers = selectRiverMap(records.stream()
            .map(GisHydraulicFacilityVo::getRiverId)
            .collect(Collectors.toSet()));
        Map<Long, String> deptNames = selectDeptNameMap(records.stream()
            .map(GisHydraulicFacilityVo::getDeptId)
            .collect(Collectors.toSet()));
        records.forEach(item -> {
            GisRiverVo river = rivers.get(item.getRiverId());
            fillDeptName(item, deptNames);
            item.setRiver(river);
            item.setRiverName(nameOrId(river == null ? null : river.getRiverName(), item.getRiverId()));
        });
    }

    /**
     * 补全排水节点响应中的园区名称。
     *
     * @param records 排水节点响应列表
     */
    public void enrichPipelineNodes(List<GisPipelineNodeVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, String> deptNames = selectDeptNameMap(records.stream()
            .map(GisPipelineNodeVo::getDeptId)
            .collect(Collectors.toSet()));
        records.forEach(item -> fillDeptName(item, deptNames));
    }

    /**
     * 补全设备绑定响应中的设备对象和动态目标对象。
     *
     * @param records 设备绑定响应列表
     */
    public void enrichDeviceBinds(List<GisDeviceBindVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceVo> devices = selectMonitorDeviceMap(records.stream()
            .map(GisDeviceBindVo::getDeviceId)
            .collect(Collectors.toSet()));
        records.forEach(item -> {
            GisMonitorDeviceVo device = devices.get(item.getDeviceId());
            item.setDevice(device);
            item.setDeviceName(nameOrId(device == null ? null : device.getDeviceName(), item.getDeviceId()));
            item.setTargetName(nameOrId(null, item.getTargetId()));
        });
        enrichDeviceBindTargets(records);
    }

    private void enrichDeviceBindTargets(List<GisDeviceBindVo> records) {
        setTargets(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode(),
            selectEnterpriseMap(targetIds(records, GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.RIVER.getCode(),
            selectRiverMap(targetIds(records, GisDeviceBindTargetTypeEnum.RIVER.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode(),
            selectPipelineMap(targetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode(),
            selectOutfallMap(targetIds(records, GisDeviceBindTargetTypeEnum.OUTFALL.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode(),
            selectEmergencyPoolMap(targetIds(records, GisDeviceBindTargetTypeEnum.EMERGENCY_POOL.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode(),
            selectHydraulicFacilityMap(targetIds(records, GisDeviceBindTargetTypeEnum.HYDRAULIC_FACILITY.getCode())));
        setTargets(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode(),
            selectPipelineNodeMap(targetIds(records, GisDeviceBindTargetTypeEnum.PIPELINE_NODE.getCode())));
    }

    private Set<Long> targetIds(List<GisDeviceBindVo> records, String targetType) {
        return records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .map(GisDeviceBindVo::getTargetId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    }

    private <T> void setTargets(List<GisDeviceBindVo> records, String targetType, Map<Long, T> targetMap) {
        if (targetMap.isEmpty()) {
            return;
        }
        records.stream()
            .filter(item -> targetType.equals(item.getTargetType()))
            .forEach(item -> {
                T target = targetMap.get(item.getTargetId());
                item.setTarget(target);
                item.setTargetName(targetNameOrId(target, item.getTargetId()));
                item.setTargetCode(targetCodeOf(target));
            });
    }

    /**
     * 解析绑定目标对象的业务编码。
     *
     * @param target 绑定目标对象
     * @return 业务编码，无法解析时返回 null
     */
    private static String targetCodeOf(Object target) {
        if (target instanceof GisEnterpriseVo enterprise) {
            return enterprise.getEnterpriseCode();
        }
        if (target instanceof GisRiverVo river) {
            return river.getRiverCode();
        }
        if (target instanceof GisPipelineVo pipeline) {
            return pipeline.getPipelineCode();
        }
        if (target instanceof GisOutfallVo outfall) {
            return outfall.getOutfallCode();
        }
        if (target instanceof GisEmergencyPoolVo pool) {
            return pool.getPoolCode();
        }
        if (target instanceof GisHydraulicFacilityVo facility) {
            return facility.getFacilityCode();
        }
        if (target instanceof GisPipelineNodeVo node) {
            return node.getNodeCode();
        }
        return null;
    }

    private Map<Long, GisEnterpriseVo> selectEnterpriseMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(enterpriseMapper.selectVoByIds(cleanIds), GisEnterpriseVo::getEnterpriseId);
    }

    private Map<Long, GisRiverVo> selectRiverMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(riverMapper.selectVoByIds(cleanIds), GisRiverVo::getRiverId);
    }

    private Map<Long, GisPipelineVo> selectPipelineMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(pipelineMapper.selectVoByIds(cleanIds), GisPipelineVo::getPipelineId);
    }

    private Map<Long, GisMonitorDeviceVo> selectMonitorDeviceMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(monitorDeviceMapper.selectVoByIds(cleanIds), GisMonitorDeviceVo::getDeviceId);
    }

    private Map<Long, GisOutfallVo> selectOutfallMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(outfallMapper.selectVoByIds(cleanIds), GisOutfallVo::getOutfallId);
    }

    private Map<Long, GisEmergencyPoolVo> selectEmergencyPoolMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(emergencyPoolMapper.selectVoByIds(cleanIds), GisEmergencyPoolVo::getPoolId);
    }

    private Map<Long, GisHydraulicFacilityVo> selectHydraulicFacilityMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(hydraulicFacilityMapper.selectVoByIds(cleanIds), GisHydraulicFacilityVo::getFacilityId);
    }

    private Map<Long, GisPipelineNodeVo> selectPipelineNodeMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return toMap(pipelineNodeMapper.selectVoByIds(cleanIds), GisPipelineNodeVo::getNodeId);
    }

    private Map<Long, String> selectDeptNameMap(Collection<Long> ids) {
        List<Long> cleanIds = cleanIds(ids);
        if (cleanIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<DeptDTO> records = deptService.selectDeptDtoByIds(cleanIds);
        if (records == null || records.isEmpty()) {
            return Collections.emptyMap();
        }
        return records.stream()
            .filter(Objects::nonNull)
            .filter(item -> item.getDeptId() != null)
            .collect(Collectors.toMap(DeptDTO::getDeptId, DeptDTO::getDeptName, (left, right) -> left));
    }

    private static void fillDeptName(GisOutfallVo vo, Map<Long, String> deptNames) {
        if (vo != null && vo.getDeptId() != null) {
            vo.setDeptName(deptNames.get(vo.getDeptId()));
        }
    }

    private static void fillDeptName(GisEmergencyPoolVo vo, Map<Long, String> deptNames) {
        if (vo != null && vo.getDeptId() != null) {
            vo.setDeptName(deptNames.get(vo.getDeptId()));
        }
    }

    private static void fillDeptName(GisMarkerVo vo, Map<Long, String> deptNames) {
        if (vo != null && vo.getDeptId() != null) {
            vo.setDeptName(deptNames.get(vo.getDeptId()));
        }
    }

    private static void fillDeptName(GisHydraulicFacilityVo vo, Map<Long, String> deptNames) {
        if (vo != null && vo.getDeptId() != null) {
            vo.setDeptName(deptNames.get(vo.getDeptId()));
        }
    }

    private static void fillDeptName(GisPipelineNodeVo vo, Map<Long, String> deptNames) {
        if (vo != null && vo.getDeptId() != null) {
            vo.setDeptName(deptNames.get(vo.getDeptId()));
        }
    }

    private static List<Long> cleanIds(Collection<Long> ids) {
        if (ids == null) {
            return Collections.emptyList();
        }
        return ids.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    private static <T> Map<Long, T> toMap(List<T> records, Function<T, Long> idGetter) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyMap();
        }
        return records.stream()
            .filter(Objects::nonNull)
            .filter(item -> idGetter.apply(item) != null)
            .collect(Collectors.toMap(idGetter, Function.identity(), (left, right) -> left));
    }

    private static String targetNameOrId(Object target, Long id) {
        if (target instanceof GisEnterpriseVo enterprise) {
            return nameOrId(enterprise.getEnterpriseName(), id);
        }
        if (target instanceof GisRiverVo river) {
            return nameOrId(river.getRiverName(), id);
        }
        if (target instanceof GisPipelineVo pipeline) {
            return nameOrId(pipeline.getPipelineName(), id);
        }
        if (target instanceof GisOutfallVo outfall) {
            return nameOrId(outfall.getOutfallName(), id);
        }
        if (target instanceof GisEmergencyPoolVo pool) {
            return nameOrId(pool.getPoolName(), id);
        }
        if (target instanceof GisHydraulicFacilityVo facility) {
            return nameOrId(facility.getFacilityName(), id);
        }
        if (target instanceof GisPipelineNodeVo node) {
            return nameOrId(node.getPipelineNodeName(), id);
        }
        return nameOrId(null, id);
    }

    private static String nameOrId(String name, Long id) {
        if (name != null && !name.isBlank()) {
            return name;
        }
        return id == null ? null : String.valueOf(id);
    }
}

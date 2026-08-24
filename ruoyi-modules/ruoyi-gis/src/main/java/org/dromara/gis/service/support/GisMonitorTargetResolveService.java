package org.dromara.gis.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * GIS监测设备业务归属解析服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorTargetResolveService {

    private final GisDeviceBindMapper deviceBindMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRiverMapper riverMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;

    /**
     * 按设备ID解析当前启用绑定业务归属。
     *
     * @param deviceId 设备ID
     * @return 业务归属上下文
     */
    public GisMonitorTargetContext resolveByDeviceId(Long deviceId) {
        if (deviceId == null) {
            return GisMonitorTargetContext.empty();
        }
        List<GisDeviceBindVo> binds = Optional.ofNullable(deviceBindMapper.selectEnabledByDeviceId(deviceId)).orElse(List.of());
        if (binds.isEmpty()) {
            return GisMonitorTargetContext.empty();
        }
        GisDeviceBindVo bind = binds.get(0);
        return resolveTarget(bind.getTargetType(), bind.getTargetId());
    }

    /**
     * 按业务对象类型和ID解析归属。
     *
     * @param targetType 业务对象类型
     * @param targetId 业务对象ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext resolveTarget(String targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            return GisMonitorTargetContext.empty();
        }
        return switch (targetType) {
            case "ENTERPRISE" -> enterpriseTarget(targetId);
            case "OUTFALL" -> outfallTarget(targetId);
            case "EMERGENCY_POOL" -> emergencyPoolTarget(targetId);
            case "RIVER" -> riverTarget(targetId);
            case "HYDRAULIC_FACILITY" -> hydraulicFacilityTarget(targetId);
            case "PIPELINE" -> pipelineTarget(targetId);
            case "PIPELINE_NODE" -> pipelineNodeTarget(targetId);
            default -> new GisMonitorTargetContext(targetType, targetId, null, null, null, null);
        };
    }

    /**
     * 解析企业归属。
     *
     * @param enterpriseId 企业ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext enterpriseTarget(Long enterpriseId) {
        GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(enterpriseId);
        if (enterprise == null) {
            return new GisMonitorTargetContext("ENTERPRISE", enterpriseId, null, null, enterpriseId, null);
        }
        return new GisMonitorTargetContext("ENTERPRISE", enterpriseId, enterprise.getEnterpriseCode(),
            enterprise.getEnterpriseName(), enterprise.getEnterpriseId(), enterprise.getEnterpriseName());
    }

    /**
     * 解析排口归属。
     *
     * @param outfallId 排口ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext outfallTarget(Long outfallId) {
        GisOutfallVo outfall = outfallMapper.selectVoById(outfallId);
        if (outfall == null) {
            return new GisMonitorTargetContext("OUTFALL", outfallId, null, null, null, null);
        }
        GisMonitorTargetContext base = new GisMonitorTargetContext("OUTFALL", outfallId,
            outfall.getOutfallCode(), outfall.getOutfallName(), null, null);
        if (outfall.getTargetType() == null || outfall.getTargetId() == null) {
            return base;
        }
        GisMonitorTargetContext owner = resolveTarget(outfall.getTargetType(), outfall.getTargetId());
        if (owner == null) {
            return base;
        }
        return new GisMonitorTargetContext("OUTFALL", outfallId,
            outfall.getOutfallCode(), outfall.getOutfallName(),
            owner.enterpriseId(), owner.enterpriseName());
    }

    /**
     * 解析应急池归属。
     *
     * @param poolId 应急池ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext emergencyPoolTarget(Long poolId) {
        GisEmergencyPoolVo pool = emergencyPoolMapper.selectVoById(poolId);
        if (pool == null) {
            return new GisMonitorTargetContext("EMERGENCY_POOL", poolId, null, null, null, null);
        }
        return new GisMonitorTargetContext("EMERGENCY_POOL", poolId, pool.getPoolCode(), pool.getPoolName(),
            pool.getEnterpriseId(), enterpriseName(pool.getEnterpriseId()));
    }

    /**
     * 解析河道归属。
     *
     * @param riverId 河道ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext riverTarget(Long riverId) {
        GisRiverVo river = riverMapper.selectVoById(riverId);
        return river == null
            ? new GisMonitorTargetContext("RIVER", riverId, null, null, null, null)
            : new GisMonitorTargetContext("RIVER", riverId, river.getRiverCode(), river.getRiverName(), null, null);
    }

    /**
     * 解析水利设施归属。
     *
     * @param facilityId 水利设施ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext hydraulicFacilityTarget(Long facilityId) {
        GisHydraulicFacilityVo facility = hydraulicFacilityMapper.selectVoById(facilityId);
        return facility == null
            ? new GisMonitorTargetContext("HYDRAULIC_FACILITY", facilityId, null, null, null, null)
            : new GisMonitorTargetContext("HYDRAULIC_FACILITY", facilityId, facility.getFacilityCode(), facility.getFacilityName(), null, null);
    }

    /**
     * 解析管网归属。
     *
     * @param pipelineId 管网ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext pipelineTarget(Long pipelineId) {
        GisPipelineVo pipeline = pipelineMapper.selectVoById(pipelineId);
        return pipeline == null
            ? new GisMonitorTargetContext("PIPELINE", pipelineId, null, null, null, null)
            : new GisMonitorTargetContext("PIPELINE", pipelineId, pipeline.getPipelineCode(), pipeline.getPipelineName(), null, null);
    }

    /**
     * 解析排水节点归属。
     *
     * @param nodeId 排水节点ID
     * @return 业务归属上下文
     */
    private GisMonitorTargetContext pipelineNodeTarget(Long nodeId) {
        GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(nodeId);
        return node == null
            ? new GisMonitorTargetContext("PIPELINE_NODE", nodeId, null, null, null, null)
            : new GisMonitorTargetContext("PIPELINE_NODE", nodeId, node.getNodeCode(), node.getPipelineNodeName(), null, null);
    }

    /**
     * 查询企业名称。
     *
     * @param enterpriseId 企业ID
     * @return 企业名称
     */
    private String enterpriseName(Long enterpriseId) {
        if (enterpriseId == null) {
            return null;
        }
        GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(enterpriseId);
        return enterprise == null ? null : enterprise.getEnterpriseName();
    }
}

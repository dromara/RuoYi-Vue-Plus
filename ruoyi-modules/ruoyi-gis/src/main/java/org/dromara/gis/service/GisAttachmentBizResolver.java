package org.dromara.gis.service;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisOperationRecordVo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * GIS附件关联业务对象解析器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisAttachmentBizResolver {

    /**
     * 企业服务。
     */
    private final IGisEnterpriseService enterpriseService;

    /**
     * 排口服务。
     */
    private final IGisOutfallService outfallService;

    /**
     * 应急池服务。
     */
    private final IGisEmergencyPoolService emergencyPoolService;

    /**
     * 河道服务。
     */
    private final IGisRiverService riverService;

    /**
     * 水利设施服务。
     */
    private final IGisHydraulicFacilityService hydraulicFacilityService;

    /**
     * 管网服务。
     */
    private final IGisPipelineService pipelineService;

    /**
     * 管网节点服务。
     */
    private final IGisPipelineNodeService pipelineNodeService;

    /**
     * 监测设备服务。
     */
    private final IGisMonitorDeviceService monitorDeviceService;

    /**
     * 标注点服务。
     */
    private final IGisMarkerService markerService;

    /**
     * 管网运维记录服务。
     */
    private final IGisOperationRecordService operationRecordService;

    /** 检测记录服务。 */
    private final IGisInspectionRecordService inspectionRecordService;

    /**
     * 按业务类型和业务编码或主键解析可访问对象。
     *
     * @param bizType 关联业务类型
     * @param bizId   关联业务编码或主键
     * @return 已通过权限校验的业务上下文
     */
    public GisAttachmentBizContext resolve(String bizType, String bizId) {
        GisAttachmentBizTypeEnum type = GisAttachmentBizTypeEnum.fromCode(bizType)
            .orElseThrow(() -> new ServiceException("附件业务类型不正确"));
        if (StringUtils.isBlank(bizId)) {
            throw new ServiceException("业务标识不能为空");
        }
        return switch (type) {
            case ENTERPRISE -> resolveEnterprise(bizId);
            case OUTFALL -> resolveOutfall(bizId);
            case EMERGENCY_POOL -> resolveEmergencyPool(bizId);
            case RIVER -> resolveRiver(bizId);
            case HYDRAULIC_FACILITY -> resolveHydraulicFacility(bizId);
            case PIPELINE -> resolvePipeline(bizId);
            case PIPELINE_NODE -> resolvePipelineNode(bizId);
            case MONITOR_DEVICE -> resolveMonitorDevice(bizId);
            case MARKER -> resolveMarker(bizId);
            case OPERATION_RECORD -> resolveOperationRecord(bizId);
            case INSPECTION_RECORD -> resolveInspectionRecord(bizId);
        };
    }

    /**
     * 解析企业。
     *
     * @param bizId 企业主键或编号
     * @return 企业上下文
     */
    private GisAttachmentBizContext resolveEnterprise(String bizId) {
        GisEnterpriseBo bo = new GisEnterpriseBo();
        bo.setEnterpriseCode(bizId);
        GisEnterpriseVo vo = resolveByCodeOrId(
            bizId,
            () -> enterpriseService.queryList(bo),
            enterpriseService::queryById
        );
        return context(GisAttachmentBizTypeEnum.ENTERPRISE, bizId, vo.getEnterpriseName(), null, null);
    }

    /**
     * 解析排口。
     *
     * @param bizId 排口主键或编号
     * @return 排口上下文
     */
    private GisAttachmentBizContext resolveOutfall(String bizId) {
        GisOutfallBo bo = new GisOutfallBo();
        bo.setOutfallCode(bizId);
        GisOutfallVo vo = resolveByCodeOrId(bizId, () -> outfallService.queryList(bo), outfallService::queryById);
        return context(GisAttachmentBizTypeEnum.OUTFALL, bizId, vo.getOutfallName(), null, null);
    }

    /**
     * 解析应急池。
     *
     * @param bizId 应急池主键或编号
     * @return 应急池上下文
     */
    private GisAttachmentBizContext resolveEmergencyPool(String bizId) {
        GisEmergencyPoolBo bo = new GisEmergencyPoolBo();
        bo.setPoolCode(bizId);
        GisEmergencyPoolVo vo = resolveByCodeOrId(
            bizId,
            () -> emergencyPoolService.queryList(bo),
            emergencyPoolService::queryById
        );
        return context(GisAttachmentBizTypeEnum.EMERGENCY_POOL, bizId, vo.getPoolName(), null, null);
    }

    /**
     * 解析河道。
     *
     * @param bizId 河道主键或编号
     * @return 河道上下文
     */
    private GisAttachmentBizContext resolveRiver(String bizId) {
        GisRiverBo bo = new GisRiverBo();
        bo.setRiverCode(bizId);
        GisRiverVo vo = resolveByCodeOrId(bizId, () -> riverService.queryList(bo), riverService::queryById);
        return context(GisAttachmentBizTypeEnum.RIVER, bizId, vo.getRiverName(), null, null);
    }

    /**
     * 解析水利设施。
     *
     * @param bizId 水利设施主键或编号
     * @return 水利设施上下文
     */
    private GisAttachmentBizContext resolveHydraulicFacility(String bizId) {
        GisHydraulicFacilityBo bo = new GisHydraulicFacilityBo();
        bo.setFacilityCode(bizId);
        GisHydraulicFacilityVo vo = resolveByCodeOrId(
            bizId,
            () -> hydraulicFacilityService.queryList(bo),
            hydraulicFacilityService::queryById
        );
        return context(GisAttachmentBizTypeEnum.HYDRAULIC_FACILITY, bizId, vo.getFacilityName(), null, null);
    }

    /**
     * 解析管网。
     *
     * @param bizId 管网主键或编号
     * @return 管网上下文
     */
    private GisAttachmentBizContext resolvePipeline(String bizId) {
        GisPipelineBo bo = new GisPipelineBo();
        bo.setPipelineCode(bizId);
        GisPipelineVo vo = resolveByCodeOrId(bizId, () -> pipelineService.queryList(bo), pipelineService::queryById);
        return context(GisAttachmentBizTypeEnum.PIPELINE, bizId, vo.getPipelineName(), null, null);
    }

    /**
     * 解析管网节点。
     *
     * @param bizId 节点主键或编号
     * @return 节点上下文
     */
    private GisAttachmentBizContext resolvePipelineNode(String bizId) {
        GisPipelineNodeBo bo = new GisPipelineNodeBo();
        bo.setNodeCode(bizId);
        GisPipelineNodeVo vo = resolveByCodeOrId(
            bizId,
            () -> pipelineNodeService.queryList(bo),
            pipelineNodeService::queryById
        );
        return context(GisAttachmentBizTypeEnum.PIPELINE_NODE, bizId, vo.getPipelineNodeName(), null, null);
    }

    /**
     * 解析监测设备。
     *
     * @param bizId 设备主键或编号
     * @return 设备上下文
     */
    private GisAttachmentBizContext resolveMonitorDevice(String bizId) {
        GisMonitorDeviceBo bo = new GisMonitorDeviceBo();
        bo.setDeviceCode(bizId);
        GisMonitorDeviceVo vo = resolveByCodeOrId(
            bizId,
            () -> monitorDeviceService.queryList(bo),
            monitorDeviceService::queryById
        );
        return context(GisAttachmentBizTypeEnum.MONITOR_DEVICE, bizId, vo.getDeviceName(), null, null);
    }

    /**
     * 解析用户标注点。
     *
     * @param bizId 标注主键或编号
     * @return 标注上下文
     */
    private GisAttachmentBizContext resolveMarker(String bizId) {
        GisMarkerBo bo = new GisMarkerBo();
        bo.setMarkerCode(bizId);
        GisMarkerVo vo = resolveByCodeOrId(bizId, () -> markerService.queryList(bo), markerService::queryById);
        return context(GisAttachmentBizTypeEnum.MARKER, bizId, vo.getMarkerName(), vo.getLongitude(), vo.getLatitude());
    }

    /**
     * 解析管网运维记录。
     *
     * @param bizId 运维记录ID
     * @return 运维记录上下文
     */
    private GisAttachmentBizContext resolveOperationRecord(String bizId) {
        Long recordId = parseLongBizId(bizId);
        GisOperationRecordVo vo = operationRecordService.queryById(recordId);
        if (vo == null) {
            throw new ServiceException("业务对象不存在或无权访问");
        }
        return context(GisAttachmentBizTypeEnum.OPERATION_RECORD, bizId, vo.getOperationContent(), null, null);
    }

    /**
     * 解析检测记录，并通过检测记录关联对象完成权限校验。
     *
     * @param bizId 检测记录ID
     * @return 检测记录上下文
     */
    private GisAttachmentBizContext resolveInspectionRecord(String bizId) {
        Long inspectionId = parseLongBizId(bizId);
        GisInspectionRecordVo vo = inspectionRecordService.queryById(inspectionId);
        if (vo == null) {
            throw new ServiceException("业务对象不存在或无权访问");
        }
        return context(GisAttachmentBizTypeEnum.INSPECTION_RECORD, bizId, "检测记录", null, null);
    }

    /**
     * 按业务编码优先、主键兜底解析可访问业务对象。
     *
     * @param bizId     业务主键或编码
     * @param codeQuery 编码查询
     * @param idQuery   主键查询
     * @param <T>       业务对象类型
     * @return 可访问业务对象
     */
    private <T> T resolveByCodeOrId(String bizId, Supplier<List<T>> codeQuery, Function<Long, T> idQuery) {
        List<T> records = codeQuery.get();
        if (records != null && !records.isEmpty()) {
            return records.getFirst();
        }
        Long primaryKey = tryParseLongBizId(bizId);
        if (primaryKey != null) {
            T record = idQuery.apply(primaryKey);
            if (record != null) {
                return record;
            }
        }
        throw new ServiceException("业务对象不存在或无权访问");
    }

    /**
     * 尝试解析长整型业务ID。
     *
     * @param bizId 业务ID文本
     * @return 业务ID，无法解析时返回null
     */
    private Long tryParseLongBizId(String bizId) {
        try {
            return Long.valueOf(bizId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 构造业务对象上下文。
     *
     * @param type      业务类型
     * @param bizId     业务标识
     * @param bizName   业务名称
     * @param longitude 经度
     * @param latitude  纬度
     * @return 业务对象上下文
     */
    private GisAttachmentBizContext context(GisAttachmentBizTypeEnum type, String bizId, String bizName,
                                            Double longitude, Double latitude) {
        return new GisAttachmentBizContext(type.getCode(), bizId, bizName, longitude, latitude);
    }

    /**
     * 解析长整型业务ID。
     *
     * @param bizId 业务ID文本
     * @return 业务ID
     */
    private Long parseLongBizId(String bizId) {
        try {
            return Long.valueOf(bizId);
        } catch (NumberFormatException e) {
            throw new ServiceException("业务标识不正确");
        }
    }
}

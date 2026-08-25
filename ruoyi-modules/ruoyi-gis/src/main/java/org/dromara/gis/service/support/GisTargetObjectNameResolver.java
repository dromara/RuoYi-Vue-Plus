package org.dromara.gis.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.DictService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Service;

import java.util.function.Function;

/**
 * GIS 所属对象名称解析服务。
 * <p>
 * 供 Excel 导入等场景使用：根据“所属对象类型”字典标签决定按哪张业务表查询，
 * 再按对象名称精确匹配（去除首尾空白、全库匹配）得到所属对象ID。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisTargetObjectNameResolver {

    /**
     * 所属对象类型字典。
     */
    public static final String TARGET_TYPE_DICT = "gis_device_bind_target_type";

    private final DictService dictService;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisRiverMapper riverMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;

    /**
     * 按所属对象类型标签和对象名称解析所属对象ID。
     *
     * @param targetTypeLabel 所属对象类型字典标签，如“企业”“河道”
     * @param targetName      所属对象名称
     * @return 所属对象ID
     */
    public Long resolveId(String targetTypeLabel, String targetName) {
        if (StringUtils.isBlank(targetTypeLabel) || StringUtils.isBlank(targetName)) {
            return null;
        }
        String typeLabel = targetTypeLabel.trim();
        String name = targetName.trim();
        String targetType = dictService.getDictValue(TARGET_TYPE_DICT, typeLabel, DictService.SEPARATOR);
        if (!GisDeviceBindTargetTypeEnum.isValid(targetType)) {
            // throw new ServiceException("所属对象类型不合法");
            return null;
        }
        Long id = switch (targetType) {
            case "ENTERPRISE" -> idOf(enterpriseMapper.selectByEnterpriseName(name), GisEnterprise::getEnterpriseId);
            case "RIVER" -> idOf(riverMapper.selectByRiverName(name), GisRiver::getRiverId);
            case "PIPELINE" -> idOf(pipelineMapper.selectByPipelineName(name), GisPipeline::getPipelineId);
            case "OUTFALL" -> idOf(outfallMapper.selectByOutfallName(name), GisOutfall::getOutfallId);
            case "EMERGENCY_POOL" -> idOf(emergencyPoolMapper.selectByPoolName(name), GisEmergencyPool::getPoolId);
            case "HYDRAULIC_FACILITY" -> idOf(hydraulicFacilityMapper.selectByFacilityName(name), GisHydraulicFacility::getFacilityId);
            case "PIPELINE_NODE" -> idOf(pipelineNodeMapper.selectByPipelineNodeName(name), GisPipelineNode::getNodeId);
            // default -> throw new ServiceException("暂不支持按名称导入所属对象类型：" + typeLabel);
            default -> null;
        };
        // if (id == null) {
        //     throw new ServiceException(typeLabel + "不存在：" + name);
        // }
        return id;
    }

    /**
     * 提取业务对象主键。
     *
     * @param record   业务对象
     * @param idGetter 主键提取函数
     * @param <T>     业务对象类型
     * @return 主键，未找到时返回 {@code null}
     */
    private static <T> Long idOf(T record, Function<T, Long> idGetter) {
        return record == null ? null : idGetter.apply(record);
    }
}

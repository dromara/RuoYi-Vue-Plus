package org.dromara.gis.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisEmergencyPool;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.GisMarker;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMarkerMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * GIS地图要素业务编码解析器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisMapFeatureCodeResolver {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisRiverMapper riverMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisMarkerMapper markerMapper;

    /**
     * 按业务类型和业务编码解析当前用户可见对象的主键。
     *
     * @param bizType 业务类型
     * @param bizCode 业务编码
     * @return 业务主键，查无可见对象时返回null
     */
    public Long resolveBizId(GisMapBizTypeEnum bizType, String bizCode) {
        return switch (bizType) {
            case ENTERPRISE -> firstId(enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
                .eq(GisEnterprise::getEnterpriseCode, bizCode)), GisEnterpriseVo::getEnterpriseId);
            case OUTFALL -> firstId(outfallMapper.selectVoList(Wrappers.lambdaQuery(GisOutfall.class)
                .eq(GisOutfall::getOutfallCode, bizCode)), GisOutfallVo::getOutfallId);
            case EMERGENCY_POOL -> firstId(emergencyPoolMapper.selectVoList(Wrappers.lambdaQuery(GisEmergencyPool.class)
                .eq(GisEmergencyPool::getPoolCode, bizCode)), GisEmergencyPoolVo::getPoolId);
            case RIVER -> firstId(riverMapper.selectVoList(Wrappers.lambdaQuery(GisRiver.class)
                .eq(GisRiver::getRiverCode, bizCode)), GisRiverVo::getRiverId);
            case HYDRAULIC_FACILITY -> firstId(hydraulicFacilityMapper.selectVoList(Wrappers.lambdaQuery(GisHydraulicFacility.class)
                .eq(GisHydraulicFacility::getFacilityCode, bizCode)), GisHydraulicFacilityVo::getFacilityId);
            case PIPELINE -> firstId(pipelineMapper.selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
                .eq(GisPipeline::getPipelineCode, bizCode)), GisPipelineVo::getPipelineId);
            case PIPELINE_NODE -> firstId(pipelineNodeMapper.selectVoList(Wrappers.lambdaQuery(GisPipelineNode.class)
                .eq(GisPipelineNode::getNodeCode, bizCode)), GisPipelineNodeVo::getNodeId);
            case MONITOR_DEVICE -> firstId(monitorDeviceMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDevice.class)
                .eq(GisMonitorDevice::getDeviceCode, bizCode)), GisMonitorDeviceVo::getDeviceId);
            case MARKER -> firstId(markerMapper.selectVoList(Wrappers.lambdaQuery(GisMarker.class)
                .eq(GisMarker::getMarkerCode, bizCode)), GisMarkerVo::getMarkerId);
        };
    }

    /**
     * 获取唯一编码查询结果中的业务主键。
     *
     * @param records  查询结果
     * @param idGetter 主键读取函数
     * @param <T>      视图对象类型
     * @return 业务主键，查无数据时返回null
     */
    private <T> Long firstId(List<T> records, Function<T, Long> idGetter) {
        return records == null || records.isEmpty() ? null : idGetter.apply(records.getFirst());
    }
}

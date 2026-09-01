package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisEmergencyPoolOwnerTypeStatisticsVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolStatisticsVo;
import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisFacilityStatisticsVo;
import org.dromara.gis.domain.vo.GisOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisParkEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineLengthStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineMaterialLengthVo;
import org.dromara.gis.domain.vo.GisRiverOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverOutfallTypeStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverStatisticsVo;
import org.dromara.gis.enums.GisDrainageUserLevelEnum;
import org.dromara.gis.enums.GisEmergencyPoolOwnerTypeEnum;
import org.dromara.gis.enums.GisEnterpriseTypeEnum;
import org.dromara.gis.enums.GisHydraulicFacilityTypeEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.enums.GisOutfallTypeEnum;
import org.dromara.gis.enums.GisPipelineMaterialEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisStatisticsService;
import org.dromara.system.api.DeptService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * GIS统计Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisStatisticsServiceImpl implements IGisStatisticsService {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisRiverMapper riverMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final DeptService deptService;

    /**
     * 统计企业与排水户数据。
     *
     * @return 企业与排水户统计
     */
    @Override
    public GisEnterpriseStatisticsVo enterpriseStatistics() {
        GisEnterpriseStatisticsVo vo = new GisEnterpriseStatisticsVo();
        // 企业总数仅统计公司类型排水户，排水户总数统计公司以外的全部排水户
        vo.setEnterpriseTotal(defaultLong(enterpriseMapper
            .countByEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode())));
        vo.setDrainageUserTotal(defaultLong(enterpriseMapper
            .countExcludingEnterpriseType(GisEnterpriseTypeEnum.COMPANY.getCode())));
        // 一般/重点排水户按排水户档案中的排水户等级字段统计，同样排除公司类型
        vo.setNormalDrainageUserTotal(defaultLong(enterpriseMapper
            .countByDrainageUserLevelExcludingType(
                GisDrainageUserLevelEnum.NORMAL.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode())));
        vo.setKeyDrainageUserTotal(defaultLong(enterpriseMapper
            .countByDrainageUserLevelExcludingType(
                GisDrainageUserLevelEnum.KEY.getCode(), GisEnterpriseTypeEnum.COMPANY.getCode())));
        // 各园区企业总数（与企业总数口径一致，仅统计公司类型）
        List<GisParkEnterpriseStatisticsVo> parkList = enterpriseMapper
            .selectParkEnterpriseTotals(GisEnterpriseTypeEnum.COMPANY.getCode());
        fillParkDeptName(parkList);
        vo.setParkEnterpriseList(parkList);
        return vo;
    }

    /**
     * 按管网类型统计管网长度。
     *
     * @param pipelineType 管网类型
     * @return 管网长度统计
     */
    @Override
    public GisPipelineLengthStatisticsVo pipelineLengthStatistics(String pipelineType) {
        GisPipelineTypeEnum type = GisPipelineTypeEnum.fromCode(pipelineType)
            .orElseThrow(() -> new ServiceException("管网类型不合法：" + pipelineType));
        GisPipelineLengthStatisticsVo vo = new GisPipelineLengthStatisticsVo();
        vo.setPipelineType(type.getCode());
        vo.setPipelineTypeName(type.getInfo());
        vo.setTotalLength(defaultDouble(pipelineMapper.sumLengthByType(type.getCode())));
        List<GisPipelineMaterialLengthVo> materials = pipelineMapper.selectMaterialLengthByType(type.getCode());
        for (GisPipelineMaterialLengthVo item : materials) {
            item.setLength(defaultDouble(item.getLength()));
            item.setMaterialName(materialName(item.getMaterial()));
        }
        vo.setMaterialLengthList(materials);
        return vo;
    }

    /**
     * 统计排口数据。
     *
     * @return 排口统计
     */
    @Override
    public GisOutfallStatisticsVo outfallStatistics() {
        GisOutfallStatisticsVo vo = new GisOutfallStatisticsVo();
        vo.setOutfallTotal(defaultLong(outfallMapper.countTotal()));
        // 企业排口 = 企业、公建、小区类排口之和
        long enterpriseOutfallTotal = 0L;
        for (String code : GisOutfallTargetTypeEnum.enterpriseCodes()) {
            enterpriseOutfallTotal += defaultLong(outfallMapper.countByTargetType(code));
        }
        vo.setEnterpriseOutfallTotal(enterpriseOutfallTotal);
        vo.setRiverOutfallTotal(defaultLong(outfallMapper.countByTargetType(GisOutfallTargetTypeEnum.RIVER.getCode())));
        // 污水/雨水排口按企业类排口（企业、公建、小区）统计，两者之和等于企业排口总数
        List<String> enterpriseTargetTypes = GisOutfallTargetTypeEnum.enterpriseCodes();
        vo.setSewageOutfallTotal(defaultLong(outfallMapper.countEnterpriseOutfallByType(
            GisOutfallTypeEnum.SEWAGE.getCode(), enterpriseTargetTypes)));
        vo.setRainOutfallTotal(defaultLong(outfallMapper.countEnterpriseOutfallByType(
            GisOutfallTypeEnum.RAIN.getCode(), enterpriseTargetTypes)));
        // 各河道排口的排口类型总数
        List<GisRiverOutfallTypeStatisticsVo> riverOutfallTypes = outfallMapper
            .selectOutfallTypeTotalsByTargetType(GisOutfallTargetTypeEnum.RIVER.getCode());
        for (GisRiverOutfallTypeStatisticsVo item : riverOutfallTypes) {
            item.setOutfallTotal(defaultLong(item.getOutfallTotal()));
            item.setOutfallTypeName(outfallTypeName(item.getOutfallType()));
        }
        vo.setRiverOutfallTypeList(riverOutfallTypes);
        return vo;
    }

    /**
     * 统计河道数据。
     *
     * @return 河道统计
     */
    @Override
    public GisRiverStatisticsVo riverStatistics() {
        GisRiverStatisticsVo vo = new GisRiverStatisticsVo();
        vo.setRiverTotal(defaultLong(riverMapper.countTotal()));
        vo.setRiverOutfallTotal(defaultLong(outfallMapper.countByTargetType(GisOutfallTargetTypeEnum.RIVER.getCode())));
        List<GisRiverOutfallStatisticsVo> riverOutfallList = riverMapper
            .selectRiverOutfallTotals(GisOutfallTargetTypeEnum.RIVER.getCode());
        for (GisRiverOutfallStatisticsVo item : riverOutfallList) {
            item.setLength(defaultDouble(item.getLength()));
            item.setOutfallTotal(defaultLong(item.getOutfallTotal()));
        }
        vo.setRiverOutfallList(riverOutfallList);
        return vo;
    }

    /**
     * 统计设施数据。
     * 雨水井（RAIN_WELL）与雨水篦（RAIN_GRATE）为独立节点类型，按节点类型分别统计；
     * 泵站、节制闸按水利设施类型统计；监测设备按监测设备表统计。
     *
     * @return 设施统计
     */
    @Override
    public GisFacilityStatisticsVo facilityStatistics() {
        GisFacilityStatisticsVo vo = new GisFacilityStatisticsVo();
        vo.setRainWellTotal(defaultLong(pipelineNodeMapper.countRainWell()));
        vo.setRainGrateTotal(defaultLong(pipelineNodeMapper.countRainGrate()));
        vo.setSewageWellTotal(defaultLong(pipelineNodeMapper.countSewageWell()));
        vo.setPumpStationTotal(defaultLong(hydraulicFacilityMapper
            .countByFacilityType(GisHydraulicFacilityTypeEnum.PUMP_STATION.getCode())));
        vo.setCheckGateTotal(defaultLong(hydraulicFacilityMapper
            .countByFacilityType(GisHydraulicFacilityTypeEnum.GATE.getCode())));
        vo.setMonitorDeviceTotal(defaultLong(monitorDeviceMapper.countAll()));
        return vo;
    }

    /**
     * 统计应急池数据。
     * 公共应急池与排水户应急池分别统计数量、总容量与可用容量合计。
     *
     * @return 应急池统计
     */
    @Override
    public GisEmergencyPoolStatisticsVo emergencyPoolStatistics() {
        GisEmergencyPoolStatisticsVo vo = new GisEmergencyPoolStatisticsVo();
        vo.setPools(emergencyPoolMapper.selectPoolCapacityList());
        for (GisEmergencyPoolOwnerTypeStatisticsVo row : emergencyPoolMapper.selectOwnerTypeStatistics()) {
            if (GisEmergencyPoolOwnerTypeEnum.PUBLIC.getCode().equals(row.getOwnerType())) {
                vo.setPublicPoolTotal(defaultLong(row.getPoolTotal()));
                vo.setPublicTotalCapacity(defaultDouble(row.getTotalCapacity()));
                vo.setPublicAvailableCapacity(defaultDouble(row.getAvailableCapacity()));
            } else if (GisEmergencyPoolOwnerTypeEnum.ENTERPRISE.getCode().equals(row.getOwnerType())) {
                vo.setEnterprisePoolTotal(defaultLong(row.getPoolTotal()));
                vo.setEnterpriseTotalCapacity(defaultDouble(row.getTotalCapacity()));
                vo.setEnterpriseAvailableCapacity(defaultDouble(row.getAvailableCapacity()));
            }
        }
        return vo;
    }

    /**
     * 补全园区部门名称。
     *
     * @param parkList 园区企业统计列表
     */
    private void fillParkDeptName(List<GisParkEnterpriseStatisticsVo> parkList) {
        List<Long> deptIds = parkList.stream()
            .map(GisParkEnterpriseStatisticsVo::getDeptId)
            .filter(id -> id != null)
            .toList();
        if (deptIds.isEmpty()) {
            return;
        }
        Map<Long, String> deptNames = deptService.selectDeptNamesByIds(deptIds);
        if (deptNames == null || deptNames.isEmpty()) {
            return;
        }
        for (GisParkEnterpriseStatisticsVo item : parkList) {
            if (item.getDeptId() != null) {
                item.setDeptName(deptNames.get(item.getDeptId()));
            }
            item.setEnterpriseTotal(defaultLong(item.getEnterpriseTotal()));
        }
    }

    /**
     * 根据管材编码获取管材名称，未匹配到则原样返回。
     *
     * @param code 管材编码
     * @return 管材名称
     */
    private static String materialName(String code) {
        if (code == null || code.isBlank()) {
            return code;
        }
        for (GisPipelineMaterialEnum item : GisPipelineMaterialEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }

    /**
     * 根据排口类型编码获取类型名称，未匹配到则原样返回。
     *
     * @param code 排口类型编码
     * @return 排口类型名称
     */
    private static String outfallTypeName(String code) {
        if (code == null || code.isBlank()) {
            return code;
        }
        for (GisOutfallTypeEnum item : GisOutfallTypeEnum.values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }

    /**
     * Long 空值兜底。
     *
     * @param value 原始值
     * @return 非空值，为空时返回 0
     */
    private static long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    /**
     * Double 空值兜底。
     *
     * @param value 原始值
     * @return 非空值，为空时返回 0
     */
    private static double defaultDouble(Double value) {
        return value == null ? 0D : value;
    }
}

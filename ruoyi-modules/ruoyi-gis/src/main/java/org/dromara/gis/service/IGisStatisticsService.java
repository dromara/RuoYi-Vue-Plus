package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisEmergencyPoolStatisticsVo;
import org.dromara.gis.domain.vo.GisEnterpriseStatisticsVo;
import org.dromara.gis.domain.vo.GisFacilityStatisticsVo;
import org.dromara.gis.domain.vo.GisOutfallStatisticsVo;
import org.dromara.gis.domain.vo.GisPipelineLengthStatisticsVo;
import org.dromara.gis.domain.vo.GisRiverStatisticsVo;

/**
 * GIS统计Service接口。
 *
 * @author Liu Hao
 */
public interface IGisStatisticsService {

    /**
     * 统计企业与排水户数据（企业总数、排水户总数、各园区企业总数、一般/重点排水户数量）。
     *
     * @return 企业与排水户统计
     */
    GisEnterpriseStatisticsVo enterpriseStatistics();

    /**
     * 按管网类型统计管网长度（管网总长度、各管材长度）。
     *
     * @param pipelineType 管网类型（RAIN 雨水 / SEWAGE 污水）
     * @return 管网长度统计
     */
    GisPipelineLengthStatisticsVo pipelineLengthStatistics(String pipelineType);

    /**
     * 统计排口数据（排口总数、企业/河道/污水/雨水排口总数、各河道排口类型总数）。
     *
     * @return 排口统计
     */
    GisOutfallStatisticsVo outfallStatistics();

    /**
     * 统计河道数据（河道总数、河道排口总数、各河道排口总数及长度）。
     *
     * @return 河道统计
     */
    GisRiverStatisticsVo riverStatistics();

    /**
     * 统计设施数据（雨水井、雨水篦、污水井、泵站、节制闸、监测设备数量）。
     *
     * @return 设施统计
     */
    GisFacilityStatisticsVo facilityStatistics();

    /**
     * 统计应急池数据（公共/排水户应急池数量、总容量与可用容量合计）。
     *
     * @return 应急池统计
     */
    GisEmergencyPoolStatisticsVo emergencyPoolStatistics();
}

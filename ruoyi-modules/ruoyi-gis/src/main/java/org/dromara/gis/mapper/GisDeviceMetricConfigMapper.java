package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;

import java.util.List;

/**
 * GIS设备指标配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceMetricConfigMapper extends BaseMapperPlus<GisDeviceMetricConfig, GisDeviceMetricConfigVo> {

    /**
     * 判断同一设备类型下指标编码是否存在。
     *
     * @param deviceType 设备类型
     * @param metricCode 指标编码
     * @param excludeId 排除的指标配置ID
     * @return true 表示存在
     */
    default boolean existsByDeviceTypeAndMetricCode(String deviceType, String metricCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .ne(excludeId != null, GisDeviceMetricConfig::getMetricConfigId, excludeId));
    }

    /**
     * 查询启用的设备指标配置。
     *
     * @param deviceType 设备类型
     * @param metricCode 指标编码
     * @return 设备指标配置
     */
    default GisDeviceMetricConfigVo selectEnabledByDeviceTypeAndMetricCode(String deviceType, String metricCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .eq(GisDeviceMetricConfig::getStatus, "0"));
    }

    /**
     * 查询指定设备类型下启用的指标配置。
     *
     * @param deviceType 设备类型
     * @return 指标配置列表
     */
    default List<GisDeviceMetricConfigVo> selectEnabledByDeviceType(String deviceType) {
        return selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
    }
}

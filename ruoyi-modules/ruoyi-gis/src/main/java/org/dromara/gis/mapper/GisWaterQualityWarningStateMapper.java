package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.domain.vo.GisWaterQualityWarningStateVo;

import java.util.List;

/**
 * 水质报警状态机Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWaterQualityWarningStateMapper extends BaseMapperPlus<GisWaterQualityWarningState, GisWaterQualityWarningStateVo> {

    /**
     * 按设备、指标与状态键查询状态。
     *
     * <p>唯一键 {@code (device_id, metric_code, state_key)} 保证至多一条。</p>
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param stateKey 状态键，取条件类型取值
     * @return 状态记录，不存在时返回null
     */
    default GisWaterQualityWarningState selectByKey(Long deviceId, String metricCode, String stateKey) {
        if (deviceId == null || metricCode == null || stateKey == null) {
            return null;
        }
        return selectOne(Wrappers.lambdaQuery(GisWaterQualityWarningState.class)
            .eq(GisWaterQualityWarningState::getDeviceId, deviceId)
            .eq(GisWaterQualityWarningState::getMetricCode, metricCode)
            .eq(GisWaterQualityWarningState::getStateKey, stateKey)
            .last("limit 1"));
    }

    /**
     * 按设备与指标查询全部状态。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 状态列表
     */
    default List<GisWaterQualityWarningState> selectByDeviceAndMetric(Long deviceId, String metricCode) {
        return selectList(Wrappers.lambdaQuery(GisWaterQualityWarningState.class)
            .eq(GisWaterQualityWarningState::getDeviceId, deviceId)
            .eq(GisWaterQualityWarningState::getMetricCode, metricCode)
            .orderByAsc(GisWaterQualityWarningState::getStateKey));
    }

    /**
     * 按状态键查询设备维度上的全部状态。
     *
     * @param stateKey 状态键
     * @return 状态列表
     */
    default List<GisWaterQualityWarningState> selectByStateKey(String stateKey) {
        return selectList(Wrappers.lambdaQuery(GisWaterQualityWarningState.class)
            .eq(GisWaterQualityWarningState::getStateKey, stateKey)
            .orderByAsc(GisWaterQualityWarningState::getDeviceId));
    }
}

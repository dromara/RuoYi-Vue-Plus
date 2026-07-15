package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisWarningRecordVo;

import java.util.List;

/**
 * GIS预警记录Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWarningRecordMapper extends BaseMapperPlus<GisWarningRecord, GisWarningRecordVo> {

    /**
     * 查询同规则、设备和指标下未终结的预警记录。
     *
     * @param ruleId 规则ID
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param targetType 业务对象类型
     * @param targetId 业务对象ID
     * @return 预警记录
     */
    default GisWarningRecord selectOpenByRuleAndDeviceMetric(Long ruleId, Long deviceId, String metricCode, String targetType, Long targetId) {
        return selectOne(Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(GisWarningRecord::getRuleId, ruleId)
            .eq(GisWarningRecord::getDeviceId, deviceId)
            .eq(GisWarningRecord::getMetricCode, metricCode)
            .eq(targetType != null, GisWarningRecord::getTargetType, targetType)
            .eq(targetId != null, GisWarningRecord::getTargetId, targetId)
            .in(GisWarningRecord::getWarningStatus, List.of("PENDING", "PROCESSING", "PROCESSED"))
            .last("limit 1"));
    }
}

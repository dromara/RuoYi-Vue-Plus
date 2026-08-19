package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMqttMetricMapping;
import org.dromara.gis.domain.vo.GisMqttMetricMappingVo;

import java.util.List;

/** GIS MQTT指标映射Mapper接口。 @author Liu Hao */
@Mapper
public interface GisMqttMetricMappingMapper extends BaseMapperPlus<GisMqttMetricMapping, GisMqttMetricMappingVo> {
    /** 查询规则下的启用指标映射。 */
    default List<GisMqttMetricMappingVo> selectEnabledByRuleId(Long ruleId) {
        return selectVoList(Wrappers.lambdaQuery(GisMqttMetricMapping.class)
            .eq(GisMqttMetricMapping::getRuleId, ruleId)
            .eq(GisMqttMetricMapping::getStatus, "0")
            .orderByAsc(GisMqttMetricMapping::getMappingId));
    }
}

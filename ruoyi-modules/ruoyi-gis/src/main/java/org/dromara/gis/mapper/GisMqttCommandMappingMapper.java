package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMqttCommandMapping;
import org.dromara.gis.domain.vo.GisMqttCommandMappingVo;

/** GIS MQTT控制映射Mapper接口。 @author Liu Hao */
@Mapper
public interface GisMqttCommandMappingMapper extends BaseMapperPlus<GisMqttCommandMapping, GisMqttCommandMappingVo> {
    /** 按规则和控制编码查询启用映射。 */
    default GisMqttCommandMappingVo selectEnabledByRuleAndCommand(Long ruleId, String commandCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisMqttCommandMapping.class)
            .eq(GisMqttCommandMapping::getRuleId, ruleId)
            .eq(GisMqttCommandMapping::getCommandCode, commandCode)
            .eq(GisMqttCommandMapping::getStatus, "0")
            .last("limit 1"));
    }
}

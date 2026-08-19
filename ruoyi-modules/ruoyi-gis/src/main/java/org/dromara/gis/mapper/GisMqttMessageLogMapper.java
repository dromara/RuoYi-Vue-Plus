package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.domain.vo.GisMqttMessageLogVo;

/** GIS MQTT入站消息日志Mapper接口。 @author Liu Hao */
@Mapper
public interface GisMqttMessageLogMapper extends BaseMapperPlus<GisMqttMessageLog, GisMqttMessageLogVo> {
    /** 按设备和消息ID判断重复入站消息。 */
    default boolean existsByDeviceIdAndMessageId(Long deviceId, String messageId) {
        return exists(Wrappers.lambdaQuery(GisMqttMessageLog.class)
            .eq(GisMqttMessageLog::getDeviceId, deviceId)
            .eq(GisMqttMessageLog::getMessageId, messageId));
    }
}

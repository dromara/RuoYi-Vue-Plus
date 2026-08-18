package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.gis.domain.GisMqttMessageLog;

/** GIS MQTT入站消息日志Mapper接口。 */
@Mapper
public interface GisMqttMessageLogMapper extends BaseMapper<GisMqttMessageLog> {
}

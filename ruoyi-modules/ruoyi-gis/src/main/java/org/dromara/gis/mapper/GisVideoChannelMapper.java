package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisVideoChannel;
import org.dromara.gis.domain.vo.GisVideoChannelVo;

/**
 * GIS视频通道Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisVideoChannelMapper extends BaseMapperPlus<GisVideoChannel, GisVideoChannelVo> {

    /**
     * 按通道编码判断是否存在。
     *
     * @param channelCode 通道编码
     * @param excludeId 排除的通道ID
     * @return true 表示已存在
     */
    default boolean existsByChannelCode(String channelCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisVideoChannel.class)
            .eq(GisVideoChannel::getChannelCode, channelCode)
            .ne(excludeId != null, GisVideoChannel::getChannelId, excludeId));
    }
}

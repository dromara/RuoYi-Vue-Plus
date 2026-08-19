package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisControlCommandReply;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;

/** GIS控制指令回执Mapper接口。 @author Liu Hao */
@Mapper
public interface GisControlCommandReplyMapper extends BaseMapperPlus<GisControlCommandReply, GisControlCommandReplyVo> {
    /** 按消息ID查询回执，实现回执幂等关联。 */
    default GisControlCommandReplyVo selectByMessageId(String messageId) {
        return selectVoOne(Wrappers.lambdaQuery(GisControlCommandReply.class)
            .eq(GisControlCommandReply::getMessageId, messageId)
            .last("limit 1"));
    }
}

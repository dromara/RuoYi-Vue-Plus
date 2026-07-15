package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.vo.GisControlCommandVo;

/**
 * GIS远程控制指令Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisControlCommandMapper extends BaseMapperPlus<GisControlCommand, GisControlCommandVo> {

    /**
     * 按指令编号判断是否存在。
     *
     * @param commandCode 指令编号
     * @param excludeId 排除的指令ID
     * @return true 表示已存在
     */
    default boolean existsByCommandCode(String commandCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisControlCommand.class)
            .eq(GisControlCommand::getCommandCode, commandCode)
            .ne(excludeId != null, GisControlCommand::getCommandId, excludeId));
    }
}

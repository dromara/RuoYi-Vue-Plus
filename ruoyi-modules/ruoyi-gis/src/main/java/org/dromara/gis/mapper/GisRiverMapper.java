package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.vo.GisRiverVo;

/**
 * 河道基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisRiverMapper extends BaseMapperPlus<GisRiver, GisRiverVo> {

    /**
     * 判断河道编号是否存在。
     *
     * @param riverCode 河道编号
     * @param excludeId 排除的河道ID
     * @return true 表示存在
     */
    default boolean existsByRiverCode(String riverCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisRiver.class)
            .eq(GisRiver::getRiverCode, riverCode)
            .ne(excludeId != null, GisRiver::getRiverId, excludeId));
    }
}

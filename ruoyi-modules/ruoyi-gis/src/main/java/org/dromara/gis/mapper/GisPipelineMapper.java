package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.vo.GisPipelineVo;

/**
 * 管网基础信息Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPipelineMapper extends BaseMapperPlus<GisPipeline, GisPipelineVo> {

    /**
     * 判断管网编号是否存在。
     *
     * @param pipelineCode 管网编号
     * @param excludeId    排除的管网ID
     * @return true 表示存在
     */
    default boolean existsByPipelineCode(String pipelineCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisPipeline.class)
            .eq(GisPipeline::getPipelineCode, pipelineCode)
            .ne(excludeId != null, GisPipeline::getPipelineId, excludeId));
    }
}

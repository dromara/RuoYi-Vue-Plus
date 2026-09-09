package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisOutfallTopologyResult;

import java.util.List;

/**
 * 排口拓扑分析结果固化Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisOutfallTopologyResultMapper extends BaseMapperPlus<GisOutfallTopologyResult, GisOutfallTopologyResult> {

    /**
     * 按排口ID查询结果固化记录。
     *
     * @param outfallId 排口ID
     * @return 结果固化记录，未找到时返回 {@code null}
     */
    default GisOutfallTopologyResult selectByOutfallId(Long outfallId) {
        if (outfallId == null) {
            return null;
        }
        List<GisOutfallTopologyResult> records = selectList(Wrappers.lambdaQuery(GisOutfallTopologyResult.class)
            .eq(GisOutfallTopologyResult::getOutfallId, outfallId));
        return records.isEmpty() ? null : records.get(0);
    }
}

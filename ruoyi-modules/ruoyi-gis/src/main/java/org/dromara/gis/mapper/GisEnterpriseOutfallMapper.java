package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEnterpriseOutfall;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;

/**
 * GIS企业排口 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEnterpriseOutfallMapper extends BaseMapperPlus<GisEnterpriseOutfall, GisEnterpriseOutfallVo> {

    /**
     * 判断排口编号是否已存在。
     *
     * @param outfallCode 排口编号
     * @param outfallId 排除的排口ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByOutfallCode(String outfallCode, Long outfallId) {
        return this.lambda()
            .eq(GisEnterpriseOutfall::getOutfallCode, outfallCode)
            .ne(outfallId != null, GisEnterpriseOutfall::getOutfallId, outfallId)
            .exists();
    }

    /**
     * 统计企业下排口数量。
     *
     * @param enterpriseId 企业ID
     * @return 排口数量
     */
    default long countByEnterpriseId(Long enterpriseId) {
        return this.lambda()
            .eq(GisEnterpriseOutfall::getEnterpriseId, enterpriseId)
            .count();
    }
}

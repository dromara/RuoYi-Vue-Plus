package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.vo.GisEnterpriseVo;

/**
 * GIS企业信息 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEnterpriseMapper extends BaseMapperPlus<GisEnterprise, GisEnterpriseVo> {

    /**
     * 判断企业编号是否已存在。
     *
     * @param enterpriseCode 企业编号
     * @param enterpriseId 排除的企业ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByEnterpriseCode(String enterpriseCode, Long enterpriseId) {
        return this.lambda()
            .eq(GisEnterprise::getEnterpriseCode, enterpriseCode)
            .ne(enterpriseId != null, GisEnterprise::getEnterpriseId, enterpriseId)
            .exists();
    }

    /**
     * 判断统一社会信用代码是否已存在。
     *
     * @param creditCode 统一社会信用代码
     * @param enterpriseId 排除的企业ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByCreditCode(String creditCode, Long enterpriseId) {
        return this.lambda()
            .eqIfText(GisEnterprise::getCreditCode, creditCode)
            .ne(enterpriseId != null, GisEnterprise::getEnterpriseId, enterpriseId)
            .exists();
    }

    /**
     * 统计企业关联数据数量。
     *
     * @param enterpriseId 企业ID
     * @return 关联数据数量
     */
    default long countAssociations(Long enterpriseId) {
        return 0L;
    }
}

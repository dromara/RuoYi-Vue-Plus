package org.dromara.gis.mapper;

/**
 * 企业排口Mapper接口预留。
 *
 * @author Liu Hao
 */
public interface GisEnterpriseOutfallMapper {

    /**
     * 按企业统计排口数量。
     *
     * @param enterpriseId 企业ID
     * @return 排口数量
     */
    default Long countByEnterpriseId(Long enterpriseId) {
        return 0L;
    }
}

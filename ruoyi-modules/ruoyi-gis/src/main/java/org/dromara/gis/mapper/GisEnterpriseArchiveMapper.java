package org.dromara.gis.mapper;

/**
 * 企业资料归档Mapper接口预留。
 *
 * @author Liu Hao
 */
public interface GisEnterpriseArchiveMapper {

    /**
     * 按企业统计归档资料数量。
     *
     * @param enterpriseId 企业ID
     * @return 归档资料数量
     */
    default Long countByEnterpriseId(Long enterpriseId) {
        return 0L;
    }
}

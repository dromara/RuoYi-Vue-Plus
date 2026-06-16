package org.dromara.gis.mapper;

/**
 * 应急池Mapper接口预留。
 *
 * @author Liu Hao
 */
public interface GisEmergencyPoolMapper {

    /**
     * 按企业统计应急池数量。
     *
     * @param enterpriseId 企业ID
     * @return 应急池数量
     */
    default Long countByEnterpriseId(Long enterpriseId) {
        return 0L;
    }
}

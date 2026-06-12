package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisEnterpriseArchive;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVo;

/**
 * GIS企业资料归档 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisEnterpriseArchiveMapper extends BaseMapperPlus<GisEnterpriseArchive, GisEnterpriseArchiveVo> {

    /**
     * 查询同一归档对象的最新版本号。
     *
     * @param enterpriseId 企业ID
     * @param targetType 关联对象类型
     * @param targetId 关联对象ID
     * @param archiveName 资料名称
     * @return 最新版本号
     */
    default Integer selectLatestVersion(Long enterpriseId, String targetType, Long targetId, String archiveName) {
        GisEnterpriseArchive latest = this.lambda()
            .eq(GisEnterpriseArchive::getEnterpriseId, enterpriseId)
            .eq(GisEnterpriseArchive::getTargetType, targetType)
            .eq(targetId != null, GisEnterpriseArchive::getTargetId, targetId)
            .eq(GisEnterpriseArchive::getArchiveName, archiveName)
            .orderByDesc(GisEnterpriseArchive::getVersionNo)
            .last("limit 1")
            .one();
        return latest == null ? 0 : latest.getVersionNo();
    }

    /**
     * 统计企业下归档资料数量。
     *
     * @param enterpriseId 企业ID
     * @return 归档资料数量
     */
    default long countByEnterpriseId(Long enterpriseId) {
        return this.lambda()
            .eq(GisEnterpriseArchive::getEnterpriseId, enterpriseId)
            .count();
    }
}

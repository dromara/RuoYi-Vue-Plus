package org.dromara.gis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisPopupConfig;
import org.dromara.gis.domain.vo.GisPopupConfigVo;

/**
 * GIS弹窗配置 数据层
 *
 * @author Liu Hao
 */
@Mapper
public interface GisPopupConfigMapper extends BaseMapperPlus<GisPopupConfig, GisPopupConfigVo> {

    /**
     * 统计父级下子配置数量。
     *
     * @param parentId 父配置ID
     * @return 子配置数量
     */
    default long countByParentId(Long parentId) {
        return this.lambda()
            .eq(GisPopupConfig::getParentId, parentId)
            .count();
    }

    /**
     * 判断同级配置编码是否已存在。
     *
     * @param featureType 要素类型
     * @param parentId 父配置ID
     * @param configCode 配置编码
     * @param configId 排除的配置ID
     * @return true 已存在，false 不存在
     */
    default boolean existsByConfigCode(String featureType, Long parentId, String configCode, Long configId) {
        return this.lambda()
            .eq(GisPopupConfig::getFeatureType, featureType)
            .eq(GisPopupConfig::getParentId, parentId)
            .eq(GisPopupConfig::getConfigCode, configCode)
            .ne(configId != null, GisPopupConfig::getConfigId, configId)
            .exists();
    }
}

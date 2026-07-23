package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisUserLayerPreference;
import org.dromara.gis.domain.vo.GisUserLayerPreferenceVo;

import java.util.List;
import java.util.Collection;

/**
 * GIS用户图层偏好Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisUserLayerPreferenceMapper extends BaseMapperPlus<GisUserLayerPreference, GisUserLayerPreferenceVo> {

    /**
     * 查询用户图层偏好列表。
     *
     * @param userId 用户ID
     * @return 用户图层偏好列表
     */
    default List<GisUserLayerPreferenceVo> selectByUserId(Long userId) {
        return selectVoList(Wrappers.lambdaQuery(GisUserLayerPreference.class)
            .eq(GisUserLayerPreference::getUserId, userId));
    }

    /**
     * 查询用户指定图层偏好。
     *
     * @param userId    用户ID
     * @param layerCode 图层编码
     * @return 用户图层偏好
     */
    default GisUserLayerPreferenceVo selectByUserIdAndLayerCode(Long userId, String layerCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisUserLayerPreference.class)
            .eq(GisUserLayerPreference::getUserId, userId)
            .eq(GisUserLayerPreference::getLayerCode, layerCode));
    }

    /**
     * 按图层编码删除偏好。
     *
     * @param layerCodes 图层编码集合
     * @return 删除数量
     */
    default int deleteByLayerCodes(Collection<String> layerCodes) {
        return delete(Wrappers.lambdaQuery(GisUserLayerPreference.class)
            .in(GisUserLayerPreference::getLayerCode, layerCodes));
    }
}

package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisMapFavorite;
import org.dromara.gis.domain.vo.GisMapFavoriteVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS地图收藏Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisMapFavoriteMapper extends BaseMapperPlus<GisMapFavorite, GisMapFavoriteVo> {

    /**
     * 查询用户收藏列表。
     *
     * @param userId 用户ID
     * @return 用户收藏列表
     */
    default List<GisMapFavoriteVo> selectByUserId(Long userId) {
        return selectVoList(Wrappers.lambdaQuery(GisMapFavorite.class)
            .eq(GisMapFavorite::getUserId, userId)
            .orderByDesc(GisMapFavorite::getCreateTime)
            .orderByDesc(GisMapFavorite::getFavoriteId));
    }

    /**
     * 查询用户指定业务对象收藏。
     *
     * @param userId  用户ID
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 地图收藏
     */
    default GisMapFavoriteVo selectByUserIdAndBiz(Long userId, String bizType, Long bizId) {
        return selectVoOne(Wrappers.lambdaQuery(GisMapFavorite.class)
            .eq(GisMapFavorite::getUserId, userId)
            .eq(GisMapFavorite::getBizType, bizType)
            .eq(GisMapFavorite::getBizId, bizId));
    }

    /**
     * 按用户删除收藏。
     *
     * @param userId      用户ID
     * @param favoriteIds 收藏ID集合
     * @return 删除数量
     */
    default int deleteByUserIdAndIds(Long userId, Collection<Long> favoriteIds) {
        return delete(Wrappers.lambdaQuery(GisMapFavorite.class)
            .eq(GisMapFavorite::getUserId, userId)
            .in(GisMapFavorite::getFavoriteId, favoriteIds));
    }
}

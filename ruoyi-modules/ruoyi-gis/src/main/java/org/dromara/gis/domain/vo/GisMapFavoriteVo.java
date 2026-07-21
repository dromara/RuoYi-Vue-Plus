package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.gis.domain.GisMapFavorite;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS地图收藏视图对象。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = GisMapFavorite.class)
public class GisMapFavoriteVo extends GisMapSearchItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 收藏ID。
     */
    private Long favoriteId;

    /**
     * 用户ID。
     */
    private Long userId;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

    /**
     * 收藏名称。
     */
    private String favoriteName;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

}

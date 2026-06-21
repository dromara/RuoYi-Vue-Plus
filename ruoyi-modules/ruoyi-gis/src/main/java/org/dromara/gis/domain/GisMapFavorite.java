package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS地图收藏对象 gis_map_favorite。
 *
 * @author Liu Hao
 */
@Data
@TableName("gis_map_favorite")
public class GisMapFavorite implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 收藏ID。
     */
    @TableId(value = "favorite_id")
    private Long favoriteId;

    /**
     * 用户ID。
     */
    private Long userId;

    /**
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 业务对象ID。
     */
    private Long bizId;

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

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;
}

package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapFavorite;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * GIS地图收藏视图对象。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapFavorite.class)
public class GisMapFavoriteVo implements Serializable {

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
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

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
     * 要素ID。
     */
    private String featureId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 名称。
     */
    private String name;

    /**
     * 编码。
     */
    private String code;

    /**
     * 状态。
     */
    private String status;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 几何数据。
     */
    private String geometry;

    /**
     * 是否可定位。
     */
    private Boolean located;

    /**
     * 摘要信息。
     */
    private Map<String, Object> summary;
}

package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisUserLayerPreference;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS用户图层偏好视图对象 gis_user_layer_preference。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisUserLayerPreference.class)
public class GisUserLayerPreferenceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 偏好ID。
     */
    private Long preferenceId;

    /**
     * 用户ID。
     */
    private Long userId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 是否显示。
     */
    private String visible;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;
}

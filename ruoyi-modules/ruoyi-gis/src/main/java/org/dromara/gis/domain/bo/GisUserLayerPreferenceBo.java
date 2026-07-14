package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisUserLayerPreference;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS用户图层偏好业务对象 gis_user_layer_preference。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisUserLayerPreference.class, reverseConvertGenerate = false)
public class GisUserLayerPreferenceBo implements Serializable {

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
     * 枚举值：0=隐藏，1=显示。
     */
    private String visible;
}

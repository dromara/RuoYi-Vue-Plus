package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS用户图层偏好对象 gis_user_layer_preference。
 *
 * @author Liu Hao
 */
@Data
@TableName("gis_user_layer_preference")
public class GisUserLayerPreference implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 偏好ID。
     */
    @TableId(value = "preference_id")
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

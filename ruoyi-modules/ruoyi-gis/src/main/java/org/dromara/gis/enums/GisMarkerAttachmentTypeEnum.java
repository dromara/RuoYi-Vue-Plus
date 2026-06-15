package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS标注附件类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerAttachmentTypeEnum {

    /**
     * 图片。
     */
    IMAGE("image", "图片"),

    /**
     * 视频。
     */
    VIDEO("video", "视频");

    /**
     * 附件类型编码。
     */
    private final String code;

    /**
     * 附件类型说明。
     */
    private final String info;
}

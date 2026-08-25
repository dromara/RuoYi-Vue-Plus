package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * GIS附件类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisAttachmentTypeEnum {

    /**
     * 标注图片。
     */
    MARKER_IMAGE("MARKER_IMAGE", "标注图片"),

    /**
     * 排水户附件。
     */
    ENTERPRISE_ATTACHMENT("ENTERPRISE_ATTACHMENT", "排水户附件"),

    /**
     * 设计图纸。
     */
    DESIGN_DRAWING("DESIGN_DRAWING", "设计图纸"),

    /**
     * 验收报告。
     */
    ACCEPTANCE_REPORT("ACCEPTANCE_REPORT", "验收报告"),

    /**
     * 现场图片。
     */
    SITE_IMAGE("SITE_IMAGE", "现场图片"),

    /**
     * 检测视频。
     */
    DETECTION_VIDEO("DETECTION_VIDEO", "检测视频"),

    /**
     * 检测图片。
     */
    DETECTION_IMAGE("DETECTION_IMAGE", "检测图片"),

    /**
     * 检测报告。
     */
    DETECTION_REPORT("DETECTION_REPORT", "检测报告"),

    /**
     * 对外文件。
     */
    EXTERNAL_FILE("EXTERNAL_FILE", "对外文件"),

    /**
     * 其他附件。
     */
    OTHER("OTHER", "其他附件");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断附件类型是否合法。
     *
     * @param code 附件类型编码
     * @return true表示合法
     */
    public static boolean isValid(String code) {
        return Arrays.stream(values()).anyMatch(item -> item.code.equals(code));
    }
}

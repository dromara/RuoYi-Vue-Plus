package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS节点检测缺陷类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisInspectionNodeDefectTypeEnum {

    /** 漏水。 */
    LEAK("LEAK", "漏水"),

    /** 脱落。 */
    DETACH("DETACH", "脱落");

    /** 编码。 */
    private final String code;

    /** 描述。 */
    private final String info;
}

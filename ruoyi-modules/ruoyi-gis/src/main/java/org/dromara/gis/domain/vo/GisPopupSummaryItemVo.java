package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS弹窗核心指标视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisPopupSummaryItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 指标标签
     */
    private String label;

    /**
     * 指标值
     */
    private Object value;

    /**
     * 单位
     */
    private String unit;

    /**
     * 状态
     */
    private String status;
}

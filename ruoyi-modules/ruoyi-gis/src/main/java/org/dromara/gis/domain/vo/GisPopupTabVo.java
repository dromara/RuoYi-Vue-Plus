package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS弹窗标签页视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisPopupTabVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标签页编码
     */
    private String tabKey;

    /**
     * 标签页名称
     */
    private String tabName;

    /**
     * 懒加载接口
     */
    private String lazyUrl;
}

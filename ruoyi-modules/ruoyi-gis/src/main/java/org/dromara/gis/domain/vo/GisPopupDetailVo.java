package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * GIS弹窗详情聚合视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisPopupDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 要素类型
     */
    private String featureType;

    /**
     * 业务ID
     */
    private Long businessId;

    /**
     * 标题
     */
    private String title;

    /**
     * 要素编码
     */
    private String featureCode;

    /**
     * 状态
     */
    private String status;

    /**
     * 地址
     */
    private String address;

    /**
     * 经度
     */
    private Double longitude;

    /**
     * 纬度
     */
    private Double latitude;

    /**
     * 核心指标
     */
    private List<GisPopupSummaryItemVo> summaryItems;

    /**
     * 标签页
     */
    private List<GisPopupTabVo> tabs;

    /**
     * 基础信息
     */
    private Map<String, Object> basicInfo;
}

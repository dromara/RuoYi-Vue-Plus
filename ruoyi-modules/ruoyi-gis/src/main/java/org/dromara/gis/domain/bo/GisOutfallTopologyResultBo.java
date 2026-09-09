package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 排口拓扑分析结果查询业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisOutfallTopologyResultBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID（按单个排口查看进度时使用）。
     */
    private Long outfallId;

    /**
     * 排口编号/名称关键词。
     */
    private String keyword;

    /**
     * 分析状态：ANALYZING分析中、COMPLETED已完成、FAILED失败，NONE表示未分析（无固化记录）。
     */
    private String analyzeStatus;
}

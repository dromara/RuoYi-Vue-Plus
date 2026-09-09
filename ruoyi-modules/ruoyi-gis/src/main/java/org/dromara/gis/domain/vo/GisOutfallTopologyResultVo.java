package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 排口拓扑分析结果视图对象。
 * <p>以排口为主体左连固化结果，未分析的排口 analyzeStatus 为空。</p>
 *
 * @author Liu Hao
 */
@Data
public class GisOutfallTopologyResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    private Long outfallId;

    /**
     * 排口编号。
     */
    private String outfallCode;

    /**
     * 排口名称。
     */
    private String outfallName;

    /**
     * 分析状态：ANALYZING分析中、COMPLETED已完成、FAILED失败，空表示未分析。
     */
    private String analyzeStatus;

    /**
     * 分析完成时间。
     */
    private LocalDateTime analyzeTime;

    /**
     * 失败原因。
     */
    private String errorMsg;
}

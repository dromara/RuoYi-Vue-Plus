package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 排口上游排水户拓扑分析结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisOutfallDrainageUserAnalysisVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 实际作为分析起点的排口。
     */
    private GisOutfallVo outfall;

    /**
     * 按拓扑可达的全部节点编号，包含起始节点，按首次发现顺序返回。
     */
    private List<String> nodeCodes;

    /**
     * 去重后的精简排水户对象清单。
     */
    private List<GisEnterpriseBriefVo> drainageUsers;

    /**
     * 拓扑路径涉及的启用管网线段，用于地图渲染流向线。
     */
    private List<GisPipelineFlowLineVo> flowLines;

    /**
     * 排水户清单数量。
     */
    private Long total;

    /**
     * 分析完成时间。
     */
    private LocalDateTime analyzeTime;
}

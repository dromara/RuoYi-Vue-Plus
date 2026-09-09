package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 排口拓扑分析结果固化对象 gis_outfall_topology_result。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_outfall_topology_result")
public class GisOutfallTopologyResult extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID。
     */
    @TableId(value = "topology_id")
    private Long topologyId;

    /**
     * 排口ID。
     */
    private Long outfallId;

    /**
     * 排口编号（冗余，便于排查）。
     */
    private String outfallCode;

    /**
     * 分析状态：ANALYZING分析中、COMPLETED已完成、FAILED失败。
     */
    private String analyzeStatus;

    /**
     * 分析结果JSON（GisOutfallDrainageUserAnalysisVo序列化）。
     */
    private String resultJson;

    /**
     * 失败原因。
     */
    private String errorMsg;

    /**
     * 分析完成时间。
     */
    private LocalDateTime analyzeTime;
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS管网长度统计视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisPipelineLengthStatisticsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 管网类型。 */
    private String pipelineType;

    /** 管网类型名称。 */
    private String pipelineTypeName;

    /** 管网总长度（米）。 */
    private Double totalLength;

    /** 各管材长度列表。 */
    private List<GisPipelineMaterialLengthVo> materialLengthList;
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 管网流向线视图对象，用于地图渲染管网线段。
 *
 * @author Liu Hao
 */
@Data
public class GisPipelineFlowLineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 管网ID。 */
    private Long pipelineId;

    /** 管网编号。 */
    private String pipelineCode;

    /** 总长度。 */
    private Double totalLength;

    /** 管材。 */
    private String pipeMaterial;

    /** 起点埋深。 */
    private Double startBurialDepth;

    /** 终点埋深。 */
    private Double endBurialDepth;

    /** 起点经度。 */
    private Double startLongitude;

    /** 起点纬度。 */
    private Double startLatitude;

    /** 终点经度。 */
    private Double endLongitude;

    /** 终点纬度。 */
    private Double endLatitude;

    /** 流向描述。 */
    private String flowDirection;
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 水利设施详情场景的精简河道视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisRiverBriefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 河道ID。 */
    private Long riverId;

    /** 河道编号。 */
    private String riverCode;

    /** 河道名称。 */
    private String riverName;

    /**
     * 从完整河道对象构建精简响应。
     *
     * @param river 完整河道对象
     * @return 精简河道对象，河道为空时返回空
     */
    public static GisRiverBriefVo from(GisRiverVo river) {
        if (river == null) {
            return null;
        }
        GisRiverBriefVo brief = new GisRiverBriefVo();
        brief.setRiverId(river.getRiverId());
        brief.setRiverCode(river.getRiverCode());
        brief.setRiverName(river.getRiverName());
        return brief;
    }
}

package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS监测看板实时动态视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisDashboardRealtimeEventVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 事件类型。 */
    private String eventType;
    /** 事件标题。 */
    private String eventTitle;
    /** 事件内容。 */
    private String eventContent;
    /** 事件等级。 */
    private String eventLevel;
    /** 事件时间。 */
    private LocalDateTime eventTime;
    /** 业务ID。 */
    private Long bizId;
}

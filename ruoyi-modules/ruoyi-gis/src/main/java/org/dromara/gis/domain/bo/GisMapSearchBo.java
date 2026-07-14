package org.dromara.gis.domain.bo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchBo {

    /**
     * 检索关键词。
     */
    private String keyword;

    /**
     * 业务类型列表。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    private List<String> bizTypes;

    /**
     * 结果数量上限。
     */
    private Integer limit;

    /**
     * 是否包含禁用数据。
     */
    private Boolean includeDisabled;

    /**
     * 通用业务状态列表。
     * 枚举值：0=启用，1=禁用。
     */
    private List<String> statuses;

    /**
     * 企业ID列表。
     */
    private List<Long> enterpriseIds;

    /**
     * 河道ID列表。
     */
    private List<Long> riverIds;

    /**
     * 设备健康状态列表。
     * 枚举值：ONLINE=在线，OFFLINE=离线，ABNORMAL=异常，FAULT=故障。
     */
    private List<String> deviceHealthStatuses;

    /**
     * 标注处理状态列表。
     * 枚举值：PENDING=待处理，PROCESSING=处理中，PROCESSED=已处理，CLOSED=已关闭。
     */
    private List<String> markerProcessStatuses;
}

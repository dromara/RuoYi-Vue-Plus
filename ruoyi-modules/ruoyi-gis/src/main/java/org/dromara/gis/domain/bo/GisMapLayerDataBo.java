package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图图层数据查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapLayerDataBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层编码列表。
     */
    private List<String> layerCodes;

    /**
     * 最小经度。
     */
    private Double minLongitude;

    /**
     * 最小纬度。
     */
    private Double minLatitude;

    /**
     * 最大经度。
     */
    private Double maxLongitude;

    /**
     * 最大纬度。
     */
    private Double maxLatitude;

    /**
     * 当前缩放级别。
     */
    private Integer zoom;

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

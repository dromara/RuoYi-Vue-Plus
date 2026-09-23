package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备指标配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceMetricConfigService {

    /** 查询设备指标配置。 */
    GisDeviceMetricConfigVo queryById(Long metricConfigId);

    /** 分页查询设备指标配置。 */
    PageResult<GisDeviceMetricConfigVo> queryPageList(GisDeviceMetricConfigBo bo, PageQuery pageQuery);

    /** 查询设备指标配置列表。 */
    List<GisDeviceMetricConfigVo> queryList(GisDeviceMetricConfigBo bo);

    /** 新增设备指标配置。 */
    Boolean insertByBo(GisDeviceMetricConfigBo bo);

    /** 修改设备指标配置。 */
    Boolean updateByBo(GisDeviceMetricConfigBo bo);

    /** 修改设备指标配置状态。 */
    Boolean updateStatus(Long metricConfigId, String status);

    /** 删除设备指标配置。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

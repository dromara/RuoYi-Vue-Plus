package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备接入配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceAccessConfigService {

    /** 查询设备接入配置。 */
    GisDeviceAccessConfigVo queryById(Long configId);

    /** 分页查询设备接入配置。 */
    PageResult<GisDeviceAccessConfigVo> queryPageList(GisDeviceAccessConfigBo bo, PageQuery pageQuery);

    /** 查询设备接入配置列表。 */
    List<GisDeviceAccessConfigVo> queryList(GisDeviceAccessConfigBo bo);

    /** 新增设备接入配置。 */
    Boolean insertByBo(GisDeviceAccessConfigBo bo);

    /** 修改设备接入配置。 */
    Boolean updateByBo(GisDeviceAccessConfigBo bo);

    /** 修改设备接入配置状态。 */
    Boolean updateStatus(Long configId, String status);

    /** 删除设备接入配置。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /** 测试设备接入配置。 */
    Boolean testConnection(Long configId);
}

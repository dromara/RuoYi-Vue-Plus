package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备控制动作配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceControlActionService {

    /** 查询设备控制动作配置。 */
    GisDeviceControlActionVo queryById(Long actionConfigId);

    /** 分页查询设备控制动作配置。 */
    PageResult<GisDeviceControlActionVo> queryPageList(GisDeviceControlActionBo bo, PageQuery pageQuery);

    /** 查询设备控制动作配置列表。 */
    List<GisDeviceControlActionVo> queryList(GisDeviceControlActionBo bo);

    /** 新增设备控制动作配置。 */
    Boolean insertByBo(GisDeviceControlActionBo bo);

    /** 修改设备控制动作配置。 */
    Boolean updateByBo(GisDeviceControlActionBo bo);

    /** 修改设备控制动作配置状态。 */
    Boolean updateStatus(Long actionConfigId, String status);

    /** 删除设备控制动作配置。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

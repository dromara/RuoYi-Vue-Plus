package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;

import java.util.Collection;
import java.util.List;

/**
 * 设备点位绑定关系Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceBindService {

    /**
     * 查询设备点位绑定关系。
     *
     * @param bindId 绑定ID
     * @return 设备点位绑定关系
     */
    GisDeviceBindVo queryById(Long bindId);

    /**
     * 分页查询设备点位绑定关系列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 设备点位绑定关系分页列表
     */
    PageResult<GisDeviceBindVo> queryPageList(GisDeviceBindBo bo, PageQuery pageQuery);

    /**
     * 查询设备点位绑定关系列表。
     *
     * @param bo 查询条件
     * @return 设备点位绑定关系列表
     */
    List<GisDeviceBindVo> queryList(GisDeviceBindBo bo);

    /**
     * 按设备查询绑定点位。
     *
     * @param deviceId 设备ID
     * @return 设备点位绑定关系列表
     */
    List<GisDeviceBindVo> queryByDeviceId(Long deviceId);

    /**
     * 按业务点位查询绑定设备。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     * @return 设备点位绑定关系列表
     */
    List<GisDeviceBindVo> queryByTarget(String targetType, Long targetId);

    /**
     * 新增设备点位绑定关系。
     *
     * @param bo 设备点位绑定关系
     * @return 是否新增成功
     */
    Boolean insertByBo(GisDeviceBindBo bo);

    /**
     * 修改设备点位绑定关系。
     *
     * @param bo 设备点位绑定关系
     * @return 是否修改成功
     */
    Boolean updateByBo(GisDeviceBindBo bo);

    /**
     * 修改设备点位绑定状态。
     *
     * @param bindId     绑定ID
     * @param bindStatus 绑定状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long bindId, String bindStatus);

    /**
     * 删除设备点位绑定关系。
     *
     * @param ids 绑定ID集合
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids);

}

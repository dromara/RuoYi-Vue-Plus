package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备采集任务Service接口。
 *
 * @author Liu Hao
 */
public interface IGisDeviceCollectTaskService {

    /** 查询设备采集任务。 */
    GisDeviceCollectTaskVo queryById(Long taskId);

    /** 分页查询设备采集任务。 */
    PageResult<GisDeviceCollectTaskVo> queryPageList(GisDeviceCollectTaskBo bo, PageQuery pageQuery);

    /** 查询设备采集任务列表。 */
    List<GisDeviceCollectTaskVo> queryList(GisDeviceCollectTaskBo bo);

    /** 新增设备采集任务。 */
    Boolean insertByBo(GisDeviceCollectTaskBo bo);

    /** 修改设备采集任务。 */
    Boolean updateByBo(GisDeviceCollectTaskBo bo);

    /** 修改设备采集任务状态。 */
    Boolean updateStatus(Long taskId, String status);

    /** 删除设备采集任务。 */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /** 手动执行一次采集任务。 */
    Boolean runOnce(Long taskId);
}

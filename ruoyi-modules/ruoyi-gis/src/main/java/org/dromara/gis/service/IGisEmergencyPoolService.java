package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS应急池 服务层
 *
 * @author Liu Hao
 */
public interface IGisEmergencyPoolService {

    /**
     * 查询应急池。
     *
     * @param poolId 应急池ID
     * @return 应急池
     */
    GisEmergencyPoolVo queryById(Long poolId);

    /**
     * 分页查询应急池列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 应急池分页列表
     */
    PageResult<GisEmergencyPoolVo> queryPageList(GisEmergencyPoolBo bo, PageQuery pageQuery);

    /**
     * 查询应急池列表。
     *
     * @param bo 查询条件
     * @return 应急池列表
     */
    List<GisEmergencyPoolVo> queryList(GisEmergencyPoolBo bo);

    /**
     * 新增应急池。
     *
     * @param bo 应急池
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisEmergencyPoolBo bo);

    /**
     * 修改应急池。
     *
     * @param bo 应急池
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisEmergencyPoolBo bo);

    /**
     * 校验并批量删除应急池。
     *
     * @param ids 待删除的应急池ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

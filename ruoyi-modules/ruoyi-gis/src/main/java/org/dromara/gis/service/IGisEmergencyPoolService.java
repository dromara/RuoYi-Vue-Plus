package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;

import java.util.Collection;
import java.util.List;

/**
 * 应急池信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisEmergencyPoolService {

    /**
     * 查询应急池信息。
     *
     * @param poolId 应急池ID
     * @return 应急池信息
     */
    GisEmergencyPoolVo queryById(Long poolId);

    /**
     * 分页查询应急池信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 应急池信息分页列表
     */
    PageResult<GisEmergencyPoolVo> queryPageList(GisEmergencyPoolBo bo, PageQuery pageQuery);

    /**
     * 查询应急池信息列表。
     *
     * @param bo 查询条件
     * @return 应急池信息列表
     */
    List<GisEmergencyPoolVo> queryList(GisEmergencyPoolBo bo);

    /**
     * 新增应急池信息。
     *
     * @param bo 应急池信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisEmergencyPoolBo bo);

    /**
     * 修改应急池信息。
     *
     * @param bo 应急池信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisEmergencyPoolBo bo);

    /**
     * 修改应急池状态。
     *
     * @param poolId 应急池ID
     * @param status 状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long poolId, String status);

    /**
     * 校验并批量删除应急池信息。
     *
     * @param ids     应急池ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

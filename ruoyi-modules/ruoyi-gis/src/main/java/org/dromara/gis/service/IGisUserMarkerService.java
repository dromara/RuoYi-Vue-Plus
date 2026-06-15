package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisUserMarkerBo;
import org.dromara.gis.domain.vo.GisUserMarkerVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS用户标注 服务层
 *
 * @author Liu Hao
 */
public interface IGisUserMarkerService {

    /**
     * 查询用户标注。
     *
     * @param markerId 标注ID
     * @return 用户标注
     */
    GisUserMarkerVo queryById(Long markerId);

    /**
     * 分页查询用户标注列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 用户标注分页列表
     */
    PageResult<GisUserMarkerVo> queryPageList(GisUserMarkerBo bo, PageQuery pageQuery);

    /**
     * 查询用户标注列表。
     *
     * @param bo 查询条件
     * @return 用户标注列表
     */
    List<GisUserMarkerVo> queryList(GisUserMarkerBo bo);

    /**
     * 新增用户标注。
     *
     * @param bo 用户标注
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisUserMarkerBo bo);

    /**
     * 修改用户标注。
     *
     * @param bo 用户标注
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisUserMarkerBo bo);

    /**
     * 校验并批量删除用户标注。
     *
     * @param ids 待删除的标注ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

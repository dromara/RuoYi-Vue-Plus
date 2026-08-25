package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.vo.GisOutfallVo;

import java.util.Collection;
import java.util.List;

/**
 * 排口信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisOutfallService {

    /**
     * 查询排口信息。
     *
     * @param outfallId 排口ID
     * @return 排口信息
     */
    GisOutfallVo queryById(Long outfallId);

    /**
     * 分页查询排口信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排口信息分页列表
     */
    PageResult<GisOutfallVo> queryPageList(GisOutfallBo bo, PageQuery pageQuery);

    /**
     * 查询排口信息列表。
     *
     * @param bo 查询条件
     * @return 排口信息列表
     */
    List<GisOutfallVo> queryList(GisOutfallBo bo);

    /**
     * 新增排口信息。
     *
     * @param bo 排口信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisOutfallBo bo);

    /**
     * 导入排口信息，按排口编号匹配后更新或新增。
     *
     * @param bo 排口信息
     * @return 是否保存成功
     */
    Boolean importByBo(GisOutfallBo bo);

    /**
     * 修改排口信息。
     *
     * @param bo 排口信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisOutfallBo bo);

    /**
     * 修改排口状态。
     *
     * @param outfallId 排口ID
     * @param status    状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long outfallId, String status);

    /**
     * 校验并批量删除排口信息。
     *
     * @param ids     排口ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEnterpriseOutfallBo;
import org.dromara.gis.domain.vo.GisEnterpriseOutfallVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS企业排口 服务层
 *
 * @author Liu Hao
 */
public interface IGisEnterpriseOutfallService {

    /**
     * 查询企业排口。
     *
     * @param outfallId 排口ID
     * @return 企业排口
     */
    GisEnterpriseOutfallVo queryById(Long outfallId);

    /**
     * 分页查询企业排口列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 企业排口分页列表
     */
    PageResult<GisEnterpriseOutfallVo> queryPageList(GisEnterpriseOutfallBo bo, PageQuery pageQuery);

    /**
     * 查询企业排口列表。
     *
     * @param bo 查询条件
     * @return 企业排口列表
     */
    List<GisEnterpriseOutfallVo> queryList(GisEnterpriseOutfallBo bo);

    /**
     * 新增企业排口。
     *
     * @param bo 企业排口
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisEnterpriseOutfallBo bo);

    /**
     * 修改企业排口。
     *
     * @param bo 企业排口
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisEnterpriseOutfallBo bo);

    /**
     * 校验并批量删除企业排口。
     *
     * @param ids 待删除的排口ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

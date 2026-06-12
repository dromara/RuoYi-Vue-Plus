package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS企业信息 服务层
 *
 * @author Liu Hao
 */
public interface IGisEnterpriseService {

    /**
     * 查询企业信息。
     *
     * @param enterpriseId 企业ID
     * @return 企业信息
     */
    GisEnterpriseVo queryById(Long enterpriseId);

    /**
     * 分页查询企业信息列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 企业信息分页列表
     */
    PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery);

    /**
     * 查询企业信息列表。
     *
     * @param bo 查询条件
     * @return 企业信息列表
     */
    List<GisEnterpriseVo> queryList(GisEnterpriseBo bo);

    /**
     * 新增企业信息。
     *
     * @param bo 企业信息
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisEnterpriseBo bo);

    /**
     * 修改企业信息。
     *
     * @param bo 企业信息
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisEnterpriseBo bo);

    /**
     * 校验并批量删除企业信息。
     *
     * @param ids 待删除的企业ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBo;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS企业资料归档 服务层
 *
 * @author Liu Hao
 */
public interface IGisEnterpriseArchiveService {

    /**
     * 查询企业资料归档。
     *
     * @param archiveId 归档ID
     * @return 企业资料归档
     */
    GisEnterpriseArchiveVo queryById(Long archiveId);

    /**
     * 分页查询企业资料归档列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 企业资料归档分页列表
     */
    PageResult<GisEnterpriseArchiveVo> queryPageList(GisEnterpriseArchiveBo bo, PageQuery pageQuery);

    /**
     * 查询企业资料归档列表。
     *
     * @param bo 查询条件
     * @return 企业资料归档列表
     */
    List<GisEnterpriseArchiveVo> queryList(GisEnterpriseArchiveBo bo);

    /**
     * 新增企业资料归档。
     *
     * @param bo 企业资料归档
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisEnterpriseArchiveBo bo);

    /**
     * 修改企业资料归档。
     *
     * @param bo 企业资料归档
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisEnterpriseArchiveBo bo);

    /**
     * 校验并批量删除企业资料归档。
     *
     * @param ids 待删除的归档ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

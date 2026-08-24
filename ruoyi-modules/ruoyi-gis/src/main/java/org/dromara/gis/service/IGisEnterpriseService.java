package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;

import java.io.InputStream;
import java.util.Collection;
import java.util.List;

/**
 * 排水户基础信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisEnterpriseService {

    /**
     * 查询排水户基础信息。
     *
     * @param enterpriseId 排水户ID
     * @return 排水户基础信息
     */
    GisEnterpriseVo queryById(Long enterpriseId);

    /**
     * 分页查询排水户基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排水户基础信息分页列表
     */
    PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery);

    /**
     * 查询排水户基础信息列表。
     *
     * @param bo 查询条件
     * @return 排水户基础信息列表
     */
    List<GisEnterpriseVo> queryList(GisEnterpriseBo bo);

    /**
     * 新增排水户基础信息。
     *
     * @param bo 排水户基础信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisEnterpriseBo bo);

    /**
     * 导入排水户基础信息，按排水户名称匹配后更新或新增。
     *
     * @param bo 排水户基础信息
     * @return 是否保存成功
     */
    Boolean importByBo(GisEnterpriseBo bo);

    /**
     * 修改排水户基础信息。
     *
     * @param bo 排水户基础信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisEnterpriseBo bo);

    /**
     * 修改排水户状态。
     *
     * @param enterpriseId 排水户ID
     * @param status       状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long enterpriseId, String status);

    /**
     * 导入排水户边界 GeoJSON。
     *
     * @param fileName    文件名称
     * @param inputStream GeoJSON 输入流
     * @return 导入结果摘要
     */
    String importBoundaryGeoJson(String fileName, InputStream inputStream);

    /**
     * 校验并批量删除排水户基础信息。
     *
     * @param ids     排水户ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

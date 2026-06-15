package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisPopupConfigBo;
import org.dromara.gis.domain.vo.GisPopupConfigVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS弹窗配置 服务层
 *
 * @author Liu Hao
 */
public interface IGisPopupConfigService {

    /**
     * 查询弹窗配置。
     *
     * @param configId 配置ID
     * @return 弹窗配置
     */
    GisPopupConfigVo queryById(Long configId);

    /**
     * 分页查询弹窗配置列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 弹窗配置分页列表
     */
    PageResult<GisPopupConfigVo> queryPageList(GisPopupConfigBo bo, PageQuery pageQuery);

    /**
     * 查询弹窗配置列表。
     *
     * @param bo 查询条件
     * @return 弹窗配置列表
     */
    List<GisPopupConfigVo> queryList(GisPopupConfigBo bo);

    /**
     * 查询弹窗配置树。
     *
     * @param featureType 要素类型
     * @return 弹窗配置树
     */
    List<GisPopupConfigVo> queryConfigTree(String featureType);

    /**
     * 新增弹窗配置。
     *
     * @param bo 弹窗配置
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisPopupConfigBo bo);

    /**
     * 修改弹窗配置。
     *
     * @param bo 弹窗配置
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisPopupConfigBo bo);

    /**
     * 校验并批量删除弹窗配置。
     *
     * @param ids 待删除的配置ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

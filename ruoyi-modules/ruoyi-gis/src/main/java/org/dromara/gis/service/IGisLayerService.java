package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.vo.GisLayerVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS图层发布配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisLayerService {

    /**
     * 查询GIS图层发布配置。
     *
     * @param id 主键
     * @return GIS图层发布配置
     */
    GisLayerVo queryById(Long id);

    /**
     * 分页查询GIS图层发布配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS图层发布配置分页列表
     */
    PageResult<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery);

    /**
     * 查询GIS图层发布配置列表。
     *
     * @param bo 查询条件
     * @return GIS图层发布配置列表
     */
    List<GisLayerVo> queryList(GisLayerBo bo);

    /**
     * 查询已发布的图层列表。
     *
     * @return 已发布图层列表
     */
    List<GisLayerVo> queryPublishedLayers();

    /**
     * 新增GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否新增成功
     */
    Boolean insertByBo(GisLayerBo bo);

    /**
     * 修改GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否修改成功
     */
    Boolean updateByBo(GisLayerBo bo);

    /**
     * 修改图层可见状态。
     *
     * @param id     图层ID
     * @param visible 是否可见
     * @return 是否修改成功
     */
    Boolean updateVisible(Long id, Boolean visible);

    /**
     * 修改图层发布状态。
     *
     * @param id        图层ID
     * @param published 是否已发布
     * @return 是否修改成功
     */
    Boolean updatePublished(Long id, Boolean published);

    /**
     * 校验并批量删除GIS图层发布配置。
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

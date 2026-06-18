package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMapLayerConfigBo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS地图图层配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMapLayerConfigService {

    /**
     * 查询GIS地图图层配置。
     *
     * @param layerId 图层ID
     * @return GIS地图图层配置
     */
    GisMapLayerConfigVo queryById(Long layerId);

    /**
     * 分页查询GIS地图图层配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS地图图层配置分页列表
     */
    PageResult<GisMapLayerConfigVo> queryPageList(GisMapLayerConfigBo bo, PageQuery pageQuery);

    /**
     * 查询GIS地图图层配置列表。
     *
     * @param bo 查询条件
     * @return GIS地图图层配置列表
     */
    List<GisMapLayerConfigVo> queryList(GisMapLayerConfigBo bo);

    /**
     * 新增GIS地图图层配置。
     *
     * @param bo GIS地图图层配置
     * @return 是否新增成功
     */
    Boolean insertByBo(GisMapLayerConfigBo bo);

    /**
     * 修改GIS地图图层配置。
     *
     * @param bo GIS地图图层配置
     * @return 是否修改成功
     */
    Boolean updateByBo(GisMapLayerConfigBo bo);

    /**
     * 修改GIS地图图层状态。
     *
     * @param layerId 图层ID
     * @param status  状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long layerId, String status);

    /**
     * 校验并批量删除GIS地图图层配置。
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}

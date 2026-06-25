package org.dromara.layer.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.domain.bo.GisLayerBo;
import org.dromara.layer.domain.bo.GisLayerQueryBo;
import org.dromara.layer.domain.vo.GisLayerConfigVo;
import org.dromara.layer.domain.vo.GisLayerVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/**
 * GIS 图层发布配置业务接口。
 *
 * @author gssong
 */
public interface IGisLayerService {

    /**
     * 根据主键查询图层配置。
     *
     * @param id 主键
     * @return 图层配置
     */
    GisLayerVo queryById(Long id);

    /**
     * 根据图层编码查询图层实体。
     *
     * @param layerCode 图层编码
     * @return 图层实体
     */
    GisLayer queryByLayerCode(String layerCode);

    /**
     * 分页查询图层配置。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 图层配置分页数据
     */
    PageResult<GisLayerVo> queryPageList(GisLayerQueryBo bo, PageQuery pageQuery);

    /**
     * 查询前端地图可加载图层配置。
     *
     * @return 地图图层配置列表
     */
    List<GisLayerConfigVo> listMapLayers();

    /**
     * 上传 GeoJSON 文件并新增图层配置。
     *
     * @param bo 图层配置参数
     * @param file GeoJSON 文件
     * @return 是否成功
     */
    Boolean insertByBo(GisLayerBo bo, MultipartFile file);

    /**
     * 修改图层配置。
     *
     * @param bo 图层配置参数
     * @return 是否成功
     */
    Boolean updateByBo(GisLayerBo bo);

    /**
     * 删除图层配置。
     *
     * @param ids 主键集合
     * @return 是否成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids);

}

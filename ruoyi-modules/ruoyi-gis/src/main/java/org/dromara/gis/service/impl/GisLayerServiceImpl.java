package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.mapper.GisLayerMapper;
import org.dromara.gis.service.IGisLayerService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * GIS图层发布配置Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisLayerServiceImpl implements IGisLayerService {

    private final GisLayerMapper layerMapper;

    /**
     * 查询GIS图层发布配置。
     *
     * @param id 主键
     * @return GIS图层发布配置
     */
    @Override
    public GisLayerVo queryById(Long id) {
        return layerMapper.selectVoById(id);
    }

    /**
     * 分页查询GIS图层发布配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS图层发布配置分页列表
     */
    @Override
    public PageResult<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery) {
        Page<GisLayerVo> result = layerMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询GIS图层发布配置列表。
     *
     * @param bo 查询条件
     * @return GIS图层发布配置列表
     */
    @Override
    public List<GisLayerVo> queryList(GisLayerBo bo) {
        return layerMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 查询已发布的图层列表。
     *
     * @return 已发布图层列表
     */
    @Override
    public List<GisLayerVo> queryPublishedLayers() {
        return layerMapper.selectPublishedLayers();
    }

    /**
     * 构建GIS图层发布配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisLayer> buildQueryWrapper(GisLayerBo bo) {
        GisLayerBo query = bo == null ? new GisLayerBo() : bo;
        return Wrappers.lambdaQuery(GisLayer.class)
            .eq(StringUtils.isNotBlank(query.getLayerCode()), GisLayer::getLayerCode, query.getLayerCode())
            .like(StringUtils.isNotBlank(query.getLayerName()), GisLayer::getLayerName, query.getLayerName())
            .eq(StringUtils.isNotBlank(query.getWorkspace()), GisLayer::getWorkspace, query.getWorkspace())
            .eq(StringUtils.isNotBlank(query.getGeometryType()), GisLayer::getGeometryType, query.getGeometryType())
            .eq(query.getVisible() != null, GisLayer::getVisible, query.getVisible())
            .eq(query.getPublished() != null, GisLayer::getPublished, query.getPublished())
            .orderByAsc(GisLayer::getSortOrder)
            .orderByAsc(GisLayer::getId);
    }

    /**
     * 新增GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisLayerBo bo) {
        GisLayer add = MapstructUtils.convert(bo, GisLayer.class);
        validEntityBeforeSave(add);
        // 设置默认值
        if (add.getVisible() == null) {
            add.setVisible(true);
        }
        if (add.getOpacity() == null) {
            add.setOpacity(BigDecimal.ONE);
        }
        if (add.getPublished() == null) {
            add.setPublished(false);
        }
        if (add.getVersion() == null) {
            add.setVersion(1L);
        }
        if (add.getSortOrder() == null) {
            add.setSortOrder(0);
        }
        if (StringUtils.isBlank(add.getSrs())) {
            add.setSrs("EPSG:4326");
        }
        return layerMapper.insert(add) > 0;
    }

    /**
     * 修改GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisLayerBo bo) {
        GisLayer update = MapstructUtils.convert(bo, GisLayer.class);
        validEntityBeforeSave(update);
        return layerMapper.updateById(update) > 0;
    }

    /**
     * 修改图层可见状态。
     *
     * @param id     图层ID
     * @param visible 是否可见
     * @return 是否修改成功
     */
    @Override
    public Boolean updateVisible(Long id, Boolean visible) {
        return layerMapper.lambda()
            .set(GisLayer::getVisible, visible)
            .eq(GisLayer::getId, id)
            .update();
    }

    /**
     * 修改图层发布状态。
     *
     * @param id        图层ID
     * @param published 是否已发布
     * @return 是否修改成功
     */
    @Override
    public Boolean updatePublished(Long id, Boolean published) {
        return layerMapper.lambda()
            .set(GisLayer::getPublished, published)
            .eq(GisLayer::getId, id)
            .update();
    }

    /**
     * 保存前校验GIS图层发布配置。
     *
     * @param entity GIS图层发布配置
     */
    private void validEntityBeforeSave(GisLayer entity) {
        if (entity == null) {
            throw new ServiceException("图层配置不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerCode())) {
            throw new ServiceException("图层编码不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerName())) {
            throw new ServiceException("图层名称不能为空");
        }
        if (StringUtils.isBlank(entity.getWorkspace())) {
            throw new ServiceException("工作区不能为空");
        }
        if (layerMapper.existsByLayerCode(entity.getLayerCode(), entity.getId())) {
            throw new ServiceException("图层编码已存在");
        }
        // 校验几何类型
        validGeometryType(entity.getGeometryType());
        // 校验透明度范围
        validOpacity(entity.getOpacity());
    }

    /**
     * 校验几何类型。
     *
     * @param geometryType 几何类型
     */
    private void validGeometryType(String geometryType) {
        if (StringUtils.isBlank(geometryType)) {
            return;
        }
        if (!"POINT".equals(geometryType) && !"LINESTRING".equals(geometryType) && !"POLYGON".equals(geometryType)) {
            throw new ServiceException("几何类型不正确，必须为 POINT/LINESTRING/POLYGON");
        }
    }

    /**
     * 校验透明度范围。
     *
     * @param opacity 透明度
     */
    private void validOpacity(BigDecimal opacity) {
        if (opacity != null && (opacity.compareTo(BigDecimal.ZERO) < 0 || opacity.compareTo(BigDecimal.ONE) > 0)) {
            throw new ServiceException("透明度必须在0到1之间");
        }
    }

    /**
     * 校验并批量删除GIS图层发布配置。
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("图层ID不能为空");
        }
        // TODO: 可添加关联校验逻辑
        return layerMapper.deleteByIds(ids) > 0;
    }
}

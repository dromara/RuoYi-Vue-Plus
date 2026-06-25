package org.dromara.layer.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.oss.constant.OssConstant;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.layer.domain.GisLayer;
import org.dromara.layer.domain.bo.GisLayerBo;
import org.dromara.layer.domain.bo.GisLayerQueryBo;
import org.dromara.layer.domain.vo.GisLayerConfigVo;
import org.dromara.layer.domain.vo.GisLayerVo;
import org.dromara.layer.enums.GisGeometryType;
import org.dromara.layer.mapper.GisLayerMapper;
import org.dromara.layer.properties.GeoServerProperties;
import org.dromara.layer.service.IGeoServerPublishService;
import org.dromara.layer.service.IGisGeoJsonService;
import org.dromara.layer.service.IGisLayerService;
import org.dromara.layer.service.ISysLocalFileService;
import org.dromara.system.domain.vo.SysOssVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

/**
 * GIS 图层发布配置业务实现。
 *
 * @author gssong
 */
@RequiredArgsConstructor
@Service
public class GisLayerServiceImpl implements IGisLayerService {

    private final GisLayerMapper baseMapper;
    private final GeoServerProperties geoServerProperties;
    private final ISysLocalFileService sysLocalFileService;
    private final IGisGeoJsonService gisGeoJsonService;
    private final IGeoServerPublishService geoServerPublishService;

    /**
     * 根据主键查询图层配置。
     *
     * @param id 主键
     * @return 图层配置
     */
    @Override
    public GisLayerVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    /**
     * 根据图层编码查询图层配置。
     *
     * @param layerCode 图层编码
     * @return 图层配置
     */
    @Override
    public GisLayer queryByLayerCode(String layerCode) {
        GisLayer layer = baseMapper.selectOne(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getLayerCode, layerCode));
        if (layer == null) {
            throw new ServiceException("GIS图层不存在");
        }
        return layer;
    }

    /**
     * 分页查询图层配置。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 图层配置分页数据
     */
    @Override
    public PageResult<GisLayerVo> queryPageList(GisLayerQueryBo bo, PageQuery pageQuery) {
        Page<GisLayerVo> result = baseMapper.page(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords());
    }

    /**
     * 查询前端地图可加载图层配置。
     *
     * @return 地图图层配置列表
     */
    @Override
    public List<GisLayerConfigVo> listMapLayers() {
        List<GisLayer> layers = baseMapper.selectList(Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getVisible, true)
            .eq(GisLayer::getPublished, true)
            .orderByAsc(GisLayer::getSortOrder)
            .orderByDesc(GisLayer::getId));
        return layers.stream().map(this::toConfigVo).toList();
    }

    /**
     * 上传 GeoJSON 文件并新增图层配置。
     *
     * @param bo 图层配置参数
     * @param file GeoJSON 文件
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisLayerBo bo, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("GeoJSON文件不能为空");
        }
        String layerCode = normalizeLayerCode(bo.getLayerCode());
        validateGeometryType(bo.getGeometryType());
        validateLayerCodeUnique(layerCode, null);

        SysOssVo oss = sysLocalFileService.uploadFixedPath(file, "/gis");
        GisLayer layer = MapstructUtils.convert(bo, GisLayer.class);
        layer.setLayerCode(layerCode);
        fillBaseDefaults(layer);
        layer.setOssId(oss.getOssId());
        layer.setPublishShpPath(resolvePublishShpPath(oss.getUrl(), layerCode));
        if (baseMapper.insert(layer) <= 0) {
            return false;
        }
        gisGeoJsonService.useGeoJsonVirtualPath(layer, oss.getUrl());
        return true;
    }

    /**
     * 修改图层配置。
     *
     * @param bo 图层配置参数
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisLayerBo bo) {
        GisLayer old = baseMapper.selectById(bo.getId());
        if (old == null) {
            throw new ServiceException("GIS图层不存在");
        }
        validateGeometryType(bo.getGeometryType());
        String layerCode = StringUtils.isNotBlank(bo.getLayerCode())
            ? normalizeLayerCode(bo.getLayerCode())
            : old.getLayerCode();
        validateLayerCodeUnique(layerCode, bo.getId());
        GisLayer layer = MapstructUtils.convert(bo, GisLayer.class);
        layer.setLayerCode(layerCode);
        layer.setWorkspace(old.getWorkspace());
        layer.setPublishShpPath(old.getPublishShpPath());
        layer.setOssId(old.getOssId());
        layer.setPublished(old.getPublished());
        fillNullableDefaults(layer);
        return baseMapper.updateById(layer) > 0;
    }

    /**
     * 删除图层配置。
     *
     * @param ids 主键集合
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        List<GisLayer> layers = baseMapper.selectBatchIds(ids);
        layers.forEach(geoServerPublishService::remove);
        return baseMapper.deleteBatchIds(ids) > 0;
    }

    private LambdaQueryWrapper<GisLayer> buildQueryWrapper(GisLayerQueryBo bo) {
        LambdaQueryWrapper<GisLayer> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getLayerCode()), GisLayer::getLayerCode, bo.getLayerCode());
        lqw.like(StringUtils.isNotBlank(bo.getLayerName()), GisLayer::getLayerName, bo.getLayerName());
        lqw.eq(StringUtils.isNotBlank(bo.getGeometryType()), GisLayer::getGeometryType, bo.getGeometryType());
        lqw.eq(bo.getVisible() != null, GisLayer::getVisible, bo.getVisible());
        lqw.eq(bo.getPublished() != null, GisLayer::getPublished, bo.getPublished());
        lqw.orderByAsc(GisLayer::getSortOrder);
        lqw.orderByDesc(GisLayer::getId);
        return lqw;
    }

    private GisLayerConfigVo toConfigVo(GisLayer layer) {
        GisLayerConfigVo vo = new GisLayerConfigVo();
        vo.setLayerCode(layer.getLayerCode());
        vo.setLayerName(layer.getLayerName());
        vo.setUrl(StrUtil.removeSuffix(geoServerProperties.getUrl(), "/") + "/" + layer.getWorkspace() + "/wms");
        vo.setWorkspace(layer.getWorkspace());
        vo.setPreviewUrl(layer.getPreviewUrl());
        vo.setVisible(layer.getVisible());
        vo.setSrs(layer.getSrs());
        return vo;
    }

    private void fillBaseDefaults(GisLayer layer) {
        fillNullableDefaults(layer);
        layer.setWorkspace(StringUtils.blankToDefault(layer.getWorkspace(), defaultWorkspace()));
        layer.setPublished(false);
    }

    private String defaultWorkspace() {
        Long deptId = LoginHelper.getDeptId();
        if (deptId == null) {
            return geoServerProperties.getWorkspace();
        }
        return "uav_" + deptId;
    }

    private void fillNullableDefaults(GisLayer layer) {
        layer.setGeometryType(GisGeometryType.of(layer.getGeometryType()).getCode());
        layer.setSrs(StringUtils.blankToDefault(layer.getSrs(), geoServerProperties.getDefaultSrs()));
        layer.setVisible(layer.getVisible() == null || layer.getVisible());
        layer.setSortOrder(layer.getSortOrder() == null ? 0 : layer.getSortOrder());
    }

    private String resolvePublishShpPath(String virtualPath, String layerCode) {
        String resourcePath = OssConstant.LOCAL_RESOURCE_PATH + "/";
        int index = virtualPath.indexOf(resourcePath);
        if (index < 0) {
            throw new ServiceException("GeoJSON虚拟路径不正确");
        }
        String relativePath = virtualPath.substring(index + resourcePath.length());
        return Path.of(OssConstant.LOCAL_RESOURCE_DIR, relativePath).resolveSibling(layerCode + ".shp").toString();
    }

    private String normalizeLayerCode(String layerCode) {
        String code = layerCode == null ? "" : layerCode.trim();
        if (!code.matches("^[a-zA-Z][a-zA-Z0-9_]*$")) {
            throw new ServiceException("图层编码只能包含字母、数字、下划线，且必须以字母开头");
        }
        return code;
    }

    private void validateGeometryType(String geometryType) {
        GisGeometryType.of(geometryType);
    }

    private void validateLayerCodeUnique(String layerCode, Long excludeId) {
        LambdaQueryWrapper<GisLayer> wrapper = Wrappers.lambdaQuery(GisLayer.class)
            .eq(GisLayer::getLayerCode, layerCode);
        if (excludeId != null) {
            wrapper.ne(GisLayer::getId, excludeId);
        }
        if (baseMapper.exists(wrapper)) {
            throw new ServiceException("图层编码已存在");
        }
    }
}

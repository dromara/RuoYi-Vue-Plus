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
import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.bo.GisMapLayerConfigBo;
import org.dromara.gis.domain.vo.GisMapLayerConfigVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisMapLayerTypeEnum;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.dromara.gis.service.IGisMapLayerConfigService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS地图图层配置Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisMapLayerConfigServiceImpl implements IGisMapLayerConfigService {

    private final GisMapLayerConfigMapper layerConfigMapper;

    /**
     * 查询GIS地图图层配置。
     *
     * @param layerId 图层ID
     * @return GIS地图图层配置
     */
    @Override
    public GisMapLayerConfigVo queryById(Long layerId) {
        return layerConfigMapper.selectVoById(layerId);
    }

    /**
     * 分页查询GIS地图图层配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS地图图层配置分页列表
     */
    @Override
    public PageResult<GisMapLayerConfigVo> queryPageList(GisMapLayerConfigBo bo, PageQuery pageQuery) {
        Page<GisMapLayerConfigVo> result = layerConfigMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询GIS地图图层配置列表。
     *
     * @param bo 查询条件
     * @return GIS地图图层配置列表
     */
    @Override
    public List<GisMapLayerConfigVo> queryList(GisMapLayerConfigBo bo) {
        return layerConfigMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建GIS地图图层配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMapLayerConfig> buildQueryWrapper(GisMapLayerConfigBo bo) {
        GisMapLayerConfigBo query = bo == null ? new GisMapLayerConfigBo() : bo;
        return Wrappers.lambdaQuery(GisMapLayerConfig.class)
            .eq(StringUtils.isNotBlank(query.getLayerCode()), GisMapLayerConfig::getLayerCode, query.getLayerCode())
            .like(StringUtils.isNotBlank(query.getLayerName()), GisMapLayerConfig::getLayerName, query.getLayerName())
            .eq(StringUtils.isNotBlank(query.getLayerType()), GisMapLayerConfig::getLayerType, query.getLayerType())
            .eq(StringUtils.isNotBlank(query.getBizType()), GisMapLayerConfig::getBizType, query.getBizType())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisMapLayerConfig::getStatus, query.getStatus())
            .orderByAsc(GisMapLayerConfig::getSortOrder)
            .orderByAsc(GisMapLayerConfig::getLayerId);
    }

    /**
     * 新增GIS地图图层配置。
     *
     * @param bo GIS地图图层配置
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisMapLayerConfigBo bo) {
        GisMapLayerConfig add = MapstructUtils.convert(bo, GisMapLayerConfig.class);
        validEntityBeforeSave(add);
        return layerConfigMapper.insert(add) > 0;
    }

    /**
     * 修改GIS地图图层配置。
     *
     * @param bo GIS地图图层配置
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisMapLayerConfigBo bo) {
        GisMapLayerConfig update = MapstructUtils.convert(bo, GisMapLayerConfig.class);
        validEntityBeforeSave(update);
        return layerConfigMapper.updateById(update) > 0;
    }

    /**
     * 修改GIS地图图层状态。
     *
     * @param layerId 图层ID
     * @param status  状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long layerId, String status) {
        GisValidationSupport.validStatus(status);
        return layerConfigMapper.lambda()
            .set(GisMapLayerConfig::getStatus, status)
            .eq(GisMapLayerConfig::getLayerId, layerId)
            .update();
    }

    /**
     * 保存前校验GIS地图图层配置。
     *
     * @param entity GIS地图图层配置
     */
    private void validEntityBeforeSave(GisMapLayerConfig entity) {
        if (entity == null) {
            throw new ServiceException("图层配置不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerCode())) {
            throw new ServiceException("图层编码不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerName())) {
            throw new ServiceException("图层名称不能为空");
        }
        if (layerConfigMapper.existsByLayerCode(entity.getLayerCode(), entity.getLayerId())) {
            throw new ServiceException("图层编码已存在");
        }
        validLayerType(entity.getLayerType());
        validBizType(entity.getBizType());
        validVisible(entity.getDefaultVisible());
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 校验图层类型。
     *
     * @param layerType 图层类型
     */
    private void validLayerType(String layerType) {
        if (StringUtils.isBlank(layerType)) {
            throw new ServiceException("图层类型不正确");
        }
        for (GisMapLayerTypeEnum item : GisMapLayerTypeEnum.values()) {
            if (item.getCode().equals(layerType)) {
                return;
            }
        }
        throw new ServiceException("图层类型不正确");
    }

    /**
     * 校验业务对象类型。
     *
     * @param bizType 业务对象类型
     */
    private void validBizType(String bizType) {
        if (StringUtils.isBlank(bizType)) {
            throw new ServiceException("业务对象类型不正确");
        }
        for (GisMapBizTypeEnum item : GisMapBizTypeEnum.values()) {
            if (item.getCode().equals(bizType)) {
                return;
            }
        }
        throw new ServiceException("业务对象类型不正确");
    }

    /**
     * 校验显示状态。
     *
     * @param visible 显示状态
     */
    private void validVisible(String visible) {
        if (StringUtils.isNotBlank(visible) && !"0".equals(visible) && !"1".equals(visible)) {
            throw new ServiceException("默认显示状态不正确");
        }
    }

    /**
     * 校验并批量删除GIS地图图层配置。
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return layerConfigMapper.deleteByIds(ids) > 0;
    }
}

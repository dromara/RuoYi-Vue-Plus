package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMetricDataTypeEnum;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.service.IGisDeviceMetricConfigService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备指标配置Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceMetricConfigServiceImpl implements IGisDeviceMetricConfigService {

    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisMetricValueConvertService metricValueConvertService;

    /**
     * 查询设备指标配置。
     *
     * @param metricConfigId 指标配置ID
     * @return 设备指标配置
     */
    @Override
    public GisDeviceMetricConfigVo queryById(Long metricConfigId) {
        return metricConfigMapper.selectVoById(metricConfigId);
    }

    /**
     * 分页查询设备指标配置。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备指标配置分页列表
     */
    @Override
    public PageResult<GisDeviceMetricConfigVo> queryPageList(GisDeviceMetricConfigBo bo, PageQuery pageQuery) {
        Page<GisDeviceMetricConfigVo> result = metricConfigMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备指标配置列表。
     *
     * @param bo 查询条件
     * @return 设备指标配置列表
     */
    @Override
    public List<GisDeviceMetricConfigVo> queryList(GisDeviceMetricConfigBo bo) {
        return metricConfigMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建设备指标配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceMetricConfig> buildQueryWrapper(GisDeviceMetricConfigBo bo) {
        return Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .like(StringUtils.isNotBlank(bo.getDeviceBrand()), GisDeviceMetricConfig::getDeviceBrand, bo.getDeviceBrand())
            .like(StringUtils.isNotBlank(bo.getDeviceModel()), GisDeviceMetricConfig::getDeviceModel, bo.getDeviceModel())
            .like(StringUtils.isNotBlank(bo.getMetricName()), GisDeviceMetricConfig::getMetricName, bo.getMetricName())
            .eq(StringUtils.isNotBlank(bo.getMetricCode()), GisDeviceMetricConfig::getMetricCode, bo.getMetricCode())
            .eq(StringUtils.isNotBlank(bo.getDataType()), GisDeviceMetricConfig::getDataType, bo.getDataType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisDeviceMetricConfig::getStatus, bo.getStatus())
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId);
    }

    /**
     * 新增设备指标配置。
     *
     * @param bo 设备指标配置
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisDeviceMetricConfigBo bo) {
        GisDeviceMetricConfig add = MapstructUtils.convert(bo, GisDeviceMetricConfig.class);
        validEntityBeforeSave(add);
        boolean flag = metricConfigMapper.insert(add) > 0;
        if (flag) {
            bo.setMetricConfigId(add.getMetricConfigId());
            metricConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改设备指标配置。
     *
     * @param bo 设备指标配置
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisDeviceMetricConfigBo bo) {
        GisDeviceMetricConfig update = MapstructUtils.convert(bo, GisDeviceMetricConfig.class);
        validEntityBeforeSave(update);
        boolean flag = metricConfigMapper.updateById(update) > 0;
        if (flag) {
            metricConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改设备指标配置状态。
     *
     * <p>只更新状态列并清空缓存：列表开关切换只提交主键与状态，若走全量修改会因必填校验失败；
     * 指标配置缓存按品牌型号缓存启用集合，状态变更后必须清缓存，否则写入链路仍按旧启用集合过滤。</p>
     *
     * @param metricConfigId 指标配置ID
     * @param status 新状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long metricConfigId, String status) {
        GisValidationSupport.validStatus(status);
        GisDeviceMetricConfig update = new GisDeviceMetricConfig();
        update.setMetricConfigId(metricConfigId);
        update.setStatus(status);
        boolean flag = metricConfigMapper.updateById(update) > 0;
        if (flag) {
            metricConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 删除设备指标配置。
     *
     * @param ids 指标配置ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        boolean flag = metricConfigMapper.deleteByIds(ids) > 0;
        if (flag) {
            metricConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 保存前校验设备指标配置。
     *
     * @param entity 设备指标配置
     */
    private void validEntityBeforeSave(GisDeviceMetricConfig entity) {
        if (entity == null) {
            throw new ServiceException("设备指标配置不能为空");
        }
        if (StringUtils.isBlank(entity.getMetricCode())) {
            throw new ServiceException("指标编码不能为空");
        }
        if (StringUtils.isBlank(entity.getMetricName())) {
            throw new ServiceException("指标名称不能为空");
        }
        if (StringUtils.isBlank(entity.getDeviceBrand())) {
            throw new ServiceException("设备品牌不能为空");
        }
        if (StringUtils.isBlank(entity.getDeviceModel())) {
            throw new ServiceException("设备型号不能为空");
        }
        if (entity.getMinValue() != null && entity.getMaxValue() != null && entity.getMaxValue() < entity.getMinValue()) {
            throw new ServiceException("最大合法值不能小于最小合法值");
        }
        if (StringUtils.isNotBlank(entity.getConvertExpr())) {
            try {
                metricValueConvertService.validate(entity.getConvertExpr());
            } catch (IllegalArgumentException ex) {
                throw new ServiceException(ex.getMessage());
            }
        }
        if (metricConfigMapper.existsByBrandModelAndMetricCode(
            entity.getDeviceBrand(),
            entity.getDeviceModel(),
            entity.getMetricCode(),
            entity.getMetricConfigId()
        )) {
            throw new ServiceException("同一品牌型号下指标编码已存在");
        }
        if (StringUtils.isNotBlank(entity.getDataType()) && !GisMetricDataTypeEnum.isValid(entity.getDataType())) {
            throw new ServiceException("指标数据类型不合法");
        }
        if (StringUtils.isBlank(entity.getHistoryEnabled())) {
            entity.setHistoryEnabled(GisCommonStatusEnum.ENABLED.getCode());
        }
        GisValidationSupport.validStatus(entity.getWarningEnabled());
        GisValidationSupport.validStatus(entity.getPopupVisible());
        GisValidationSupport.validStatus(entity.getDashboardVisible());
        GisValidationSupport.validStatus(entity.getHistoryEnabled());
        GisValidationSupport.validStatus(entity.getStatus());
    }
}

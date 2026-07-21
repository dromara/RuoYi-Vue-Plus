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
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisMetricDataTypeEnum;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceMetricConfigService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS设备指标配置Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceMetricConfigServiceImpl implements IGisDeviceMetricConfigService {

    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;

    /**
     * 查询设备指标配置。
     *
     * @param metricConfigId 指标配置ID
     * @return 设备指标配置
     */
    @Override
    public GisDeviceMetricConfigVo queryById(Long metricConfigId) {
        GisDeviceMetricConfigVo record = metricConfigMapper.selectVoById(metricConfigId);
        fillRelations(record == null ? List.of() : List.of(record));
        return record;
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
        fillRelations(result.getRecords());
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
        List<GisDeviceMetricConfigVo> records = metricConfigMapper.selectVoList(buildQueryWrapper(bo));
        fillRelations(records);
        return records;
    }

    /**
     * 构建设备指标配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceMetricConfig> buildQueryWrapper(GisDeviceMetricConfigBo bo) {
        return Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(StringUtils.isNotBlank(bo.getDeviceType()), GisDeviceMetricConfig::getDeviceType, bo.getDeviceType())
            .eq(bo.getDeviceId() != null, GisDeviceMetricConfig::getDeviceId, bo.getDeviceId())
            .eq(bo.getAccessConfigId() != null, GisDeviceMetricConfig::getAccessConfigId, bo.getAccessConfigId())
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
        return metricConfigMapper.updateById(update) > 0;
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
        return metricConfigMapper.deleteByIds(ids) > 0;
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
        if (entity.getMinValue() != null && entity.getMaxValue() != null && entity.getMaxValue() < entity.getMinValue()) {
            throw new ServiceException("最大合法值不能小于最小合法值");
        }
        if (metricConfigMapper.existsByDeviceTypeAndMetricCode(
            entity.getDeviceType(),
            entity.getMetricCode(),
            entity.getDeviceId(),
            entity.getAccessConfigId(),
            entity.getDeviceBrand(),
            entity.getDeviceModel(),
            entity.getMetricConfigId()
        )) {
            throw new ServiceException("同一指标作用域下指标编码已存在");
        }
        if (StringUtils.isNotBlank(entity.getDeviceType()) && !GisDeviceTypeEnum.isValid(entity.getDeviceType())) {
            throw new ServiceException("设备类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getDataType()) && !GisMetricDataTypeEnum.isValid(entity.getDataType())) {
            throw new ServiceException("指标数据类型不合法");
        }
        GisValidationSupport.validStatus(entity.getWarningEnabled());
        GisValidationSupport.validStatus(entity.getPopupVisible());
        GisValidationSupport.validStatus(entity.getDashboardVisible());
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 补齐监测设备和接入配置对象。
     *
     * @param records 指标配置列表
     */
    private void fillRelations(List<GisDeviceMetricConfigVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        fillDevices(records);
        fillAccessConfigs(records);
    }

    /**
     * 补齐监测设备对象。
     *
     * @param records 指标配置列表
     */
    private void fillDevices(List<GisDeviceMetricConfigVo> records) {
        List<Long> deviceIds = records.stream()
            .map(GisDeviceMetricConfigVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        if (devices == null || devices.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceVo> deviceMap = devices.stream()
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, Function.identity(), (left, right) -> left));
        records.forEach(item -> item.setDevice(deviceMap.get(item.getDeviceId())));
    }

    /**
     * 补齐接入配置对象。
     *
     * @param records 指标配置列表
     */
    private void fillAccessConfigs(List<GisDeviceMetricConfigVo> records) {
        List<Long> accessConfigIds = records.stream()
            .map(GisDeviceMetricConfigVo::getAccessConfigId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (accessConfigIds.isEmpty()) {
            return;
        }
        List<GisDeviceAccessConfigVo> accessConfigs = accessConfigMapper.selectVoByIds(accessConfigIds);
        if (accessConfigs == null || accessConfigs.isEmpty()) {
            return;
        }
        Map<Long, GisDeviceAccessConfigVo> accessConfigMap = accessConfigs.stream()
            .collect(Collectors.toMap(GisDeviceAccessConfigVo::getConfigId, Function.identity(), (left, right) -> left));
        records.forEach(item -> item.setAccessConfig(accessConfigMap.get(item.getAccessConfigId())));
    }
}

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
import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.enums.GisDeviceAccessModeEnum;
import org.dromara.gis.enums.GisDeviceAccessProtocolEnum;
import org.dromara.gis.enums.GisDeviceAuthTypeEnum;
import org.dromara.gis.enums.GisDeviceCollectResultStatusEnum;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.service.IGisDeviceAccessConfigService;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * GIS设备接入配置Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceAccessConfigServiceImpl implements IGisDeviceAccessConfigService {

    private final GisDeviceAccessConfigMapper accessConfigMapper;
    private final GisDeviceAccessConfigCacheService accessConfigCacheService;

    /**
     * 查询设备接入配置。
     *
     * @param configId 配置ID
     * @return 设备接入配置
     */
    @Override
    public GisDeviceAccessConfigVo queryById(Long configId) {
        return accessConfigMapper.selectVoById(configId);
    }

    /**
     * 分页查询设备接入配置。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备接入配置分页列表
     */
    @Override
    public PageResult<GisDeviceAccessConfigVo> queryPageList(GisDeviceAccessConfigBo bo, PageQuery pageQuery) {
        Page<GisDeviceAccessConfigVo> result = accessConfigMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备接入配置列表。
     *
     * @param bo 查询条件
     * @return 设备接入配置列表
     */
    @Override
    public List<GisDeviceAccessConfigVo> queryList(GisDeviceAccessConfigBo bo) {
        return accessConfigMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建设备接入配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceAccessConfig> buildQueryWrapper(GisDeviceAccessConfigBo bo) {
        return Wrappers.lambdaQuery(GisDeviceAccessConfig.class)
            .like(StringUtils.isNotBlank(bo.getConfigName()), GisDeviceAccessConfig::getConfigName, bo.getConfigName())
            .eq(StringUtils.isNotBlank(bo.getConfigCode()), GisDeviceAccessConfig::getConfigCode, bo.getConfigCode())
            .eq(StringUtils.isNotBlank(bo.getAccessMode()), GisDeviceAccessConfig::getAccessMode, bo.getAccessMode())
            .eq(StringUtils.isNotBlank(bo.getProtocolType()), GisDeviceAccessConfig::getProtocolType, bo.getProtocolType())
            .eq(StringUtils.isNotBlank(bo.getEnabled()), GisDeviceAccessConfig::getEnabled, bo.getEnabled())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisDeviceAccessConfig::getStatus, bo.getStatus())
            .orderByAsc(GisDeviceAccessConfig::getConfigId);
    }

    /**
     * 新增设备接入配置。
     *
     * @param bo 设备接入配置
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisDeviceAccessConfigBo bo) {
        GisDeviceAccessConfig add = MapstructUtils.convert(bo, GisDeviceAccessConfig.class);
        if (add != null && add.getReportLogEnabled() == null) {
            add.setReportLogEnabled("0");
        }
        validEntityBeforeSave(add);
        boolean flag = accessConfigMapper.insert(add) > 0;
        if (flag) {
            bo.setConfigId(add.getConfigId());
            accessConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改设备接入配置。
     *
     * @param bo 设备接入配置
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisDeviceAccessConfigBo bo) {
        GisDeviceAccessConfig update = MapstructUtils.convert(bo, GisDeviceAccessConfig.class);
        validEntityBeforeSave(update);
        boolean flag = accessConfigMapper.updateById(update) > 0;
        if (flag) {
            accessConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改设备接入配置状态。
     *
     * <p>只更新状态列并清空缓存：列表开关切换只提交主键与状态，若走全量修改会因必填校验失败；
     * 接入配置缓存按配置编号与协议缓存启用配置，状态变更后必须清缓存，否则上报解析仍按旧配置匹配。</p>
     *
     * @param configId 配置ID
     * @param status 新状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long configId, String status) {
        GisValidationSupport.validStatus(status);
        GisDeviceAccessConfig update = new GisDeviceAccessConfig();
        update.setConfigId(configId);
        update.setStatus(status);
        boolean flag = accessConfigMapper.updateById(update) > 0;
        if (flag) {
            accessConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 删除设备接入配置。
     *
     * @param ids 配置ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        boolean flag = accessConfigMapper.deleteByIds(ids) > 0;
        if (flag) {
            accessConfigCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 测试设备接入配置。
     *
     * @param configId 配置ID
     * @return 是否记录成功
     */
    @Override
    public Boolean testConnection(Long configId) {
        GisDeviceAccessConfig exist = accessConfigMapper.selectById(configId);
        if (exist == null) {
            throw new ServiceException("设备接入配置不存在");
        }
        GisDeviceAccessConfig update = new GisDeviceAccessConfig();
        update.setConfigId(configId);
        update.setLastTestTime(LocalDateTime.now());
        update.setLastTestResult(GisDeviceCollectResultStatusEnum.NOT_EXECUTED.getCode());
        return accessConfigMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验设备接入配置。
     *
     * @param entity 设备接入配置
     */
    private void validEntityBeforeSave(GisDeviceAccessConfig entity) {
        if (entity == null) {
            throw new ServiceException("设备接入配置不能为空");
        }
        if (StringUtils.isBlank(entity.getConfigCode())) {
            throw new ServiceException("配置编号不能为空");
        }
        if (StringUtils.isBlank(entity.getConfigName())) {
            throw new ServiceException("配置名称不能为空");
        }
        if (accessConfigMapper.existsByConfigCode(entity.getConfigCode(), entity.getConfigId())) {
            throw new ServiceException("接入配置编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getAccessMode()) && !GisDeviceAccessModeEnum.isValid(entity.getAccessMode())) {
            throw new ServiceException("接入模式不合法");
        }
        if (StringUtils.isNotBlank(entity.getProtocolType()) && !GisDeviceAccessProtocolEnum.isValid(entity.getProtocolType())) {
            throw new ServiceException("协议类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getAuthType()) && !GisDeviceAuthTypeEnum.isValid(entity.getAuthType())) {
            throw new ServiceException("认证方式不合法");
        }
        GisValidationSupport.validStatus(entity.getEnabled());
        GisValidationSupport.validStatus(entity.getReportLogEnabled());
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validNonNegative(entity.getCollectInterval(), "采集间隔");
        GisValidationSupport.validNonNegative(entity.getTimeoutSeconds(), "超时时间");
        GisValidationSupport.validNonNegative(entity.getRetryCount(), "重试次数");
    }
}

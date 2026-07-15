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
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.enums.GisDeviceProtocolTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 监测设备Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDeviceServiceImpl implements IGisMonitorDeviceService {

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final BusinessCodeService businessCodeService;
    private final GisDeviceStatusLogMapper statusLogMapper;
    private final GisDeviceCollectTaskMapper collectTaskMapper;

    /**
     * 查询监测设备。
     *
     * @param deviceId 设备ID
     * @return 监测设备
     */
    @Override
    public GisMonitorDeviceVo queryById(Long deviceId) {
        return monitorDeviceMapper.selectVoById(deviceId);
    }

    /**
     * 分页查询监测设备列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 监测设备分页列表
     */
    @Override
    public PageResult<GisMonitorDeviceVo> queryPageList(GisMonitorDeviceBo bo, PageQuery pageQuery) {
        Page<GisMonitorDeviceVo> result = monitorDeviceMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询监测设备列表。
     *
     * @param bo 查询条件
     * @return 监测设备列表
     */
    @Override
    public List<GisMonitorDeviceVo> queryList(GisMonitorDeviceBo bo) {
        return monitorDeviceMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建监测设备查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMonitorDevice> buildQueryWrapper(GisMonitorDeviceBo bo) {
        return Wrappers.lambdaQuery(GisMonitorDevice.class)
            .like(StringUtils.isNotBlank(bo.getDeviceName()), GisMonitorDevice::getDeviceName, bo.getDeviceName())
            .eq(StringUtils.isNotBlank(bo.getDeviceCode()), GisMonitorDevice::getDeviceCode, bo.getDeviceCode())
            .eq(StringUtils.isNotBlank(bo.getDeviceType()), GisMonitorDevice::getDeviceType, bo.getDeviceType())
            .eq(StringUtils.isNotBlank(bo.getProtocolType()), GisMonitorDevice::getProtocolType, bo.getProtocolType())
            .eq(bo.getDeptId() != null, GisMonitorDevice::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getHealthStatus()), GisMonitorDevice::getHealthStatus, bo.getHealthStatus())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisMonitorDevice::getStatus, bo.getStatus())
            .orderByAsc(GisMonitorDevice::getDeviceId);
    }

    /**
     * 新增监测设备。
     *
     * @param bo 监测设备
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisMonitorDeviceBo bo) {
        GisMonitorDevice add = MapstructUtils.convert(bo, GisMonitorDevice.class);
        if (add != null) {
            add.setDeviceCode(GisBusinessCodeSupport.generateWhenBlank(add.getDeviceCode(), businessCodeService,
                GisMapBizTypeEnum.MONITOR_DEVICE, code -> monitorDeviceMapper.existsByDeviceCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = monitorDeviceMapper.insert(add) > 0;
        if (flag) {
            bo.setDeviceId(add.getDeviceId());
        }
        return flag;
    }

    /**
     * 修改监测设备。
     *
     * @param bo 监测设备
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisMonitorDeviceBo bo) {
        GisMonitorDevice update = MapstructUtils.convert(bo, GisMonitorDevice.class);
        validEntityBeforeSave(update);
        return monitorDeviceMapper.updateById(update) > 0;
    }

    /**
     * 修改监测设备状态。
     *
     * @param deviceId 设备ID
     * @param status   状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long deviceId, String status) {
        GisValidationSupport.validStatus(status);
        GisMonitorDevice update = new GisMonitorDevice();
        update.setDeviceId(deviceId);
        update.setStatus(status);
        return monitorDeviceMapper.updateById(update) > 0;
    }

    /**
     * 人工标记设备健康状态。
     *
     * @param deviceId     设备ID
     * @param healthStatus 健康状态
     * @param reason       状态变更原因
     * @return 是否标记成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean markHealthStatus(Long deviceId, String healthStatus, String reason) {
        validHealthChange(healthStatus, reason);
        GisMonitorDevice device = requireDevice(deviceId);
        return updateHealthStatus(device, healthStatus, reason);
    }

    /**
     * 根据最新采集时间刷新设备健康状态。
     *
     * @param deviceId 设备ID
     * @return 是否刷新成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean refreshHealthStatus(Long deviceId) {
        GisMonitorDevice device = requireDevice(deviceId);
        Integer intervalSeconds = collectTaskMapper.selectMinEnabledIntervalByDeviceId(deviceId);
        int thresholdSeconds = intervalSeconds == null ? 600 : intervalSeconds * 3;
        boolean offline = device.getLastCollectTime() == null
            || device.getLastCollectTime().isBefore(LocalDateTime.now().minusSeconds(thresholdSeconds));
        String nextStatus = offline
            ? GisDeviceHealthStatusEnum.OFFLINE.getCode()
            : GisDeviceHealthStatusEnum.ONLINE.getCode();
        return updateHealthStatus(device, nextStatus, "系统刷新设备健康状态");
    }

    /**
     * 校验设备健康状态变更。
     *
     * @param healthStatus 健康状态
     * @param reason       状态变更原因
     */
    private void validHealthChange(String healthStatus, String reason) {
        if (!GisDeviceHealthStatusEnum.isValid(healthStatus)) {
            throw new ServiceException("设备健康状态不合法");
        }
        if (StringUtils.isBlank(reason)) {
            throw new ServiceException("状态变更原因不能为空");
        }
    }

    /**
     * 查询设备，不存在时抛出业务异常。
     *
     * @param deviceId 设备ID
     * @return 监测设备
     */
    private GisMonitorDevice requireDevice(Long deviceId) {
        if (deviceId == null) {
            throw new ServiceException("设备ID不能为空");
        }
        GisMonitorDevice device = monitorDeviceMapper.selectById(deviceId);
        if (device == null) {
            throw new ServiceException("设备不存在");
        }
        return device;
    }

    /**
     * 更新设备健康状态并写入状态日志。
     *
     * @param device     监测设备
     * @param nextStatus 目标状态
     * @param reason     状态变更原因
     * @return 是否更新成功
     */
    private Boolean updateHealthStatus(GisMonitorDevice device, String nextStatus, String reason) {
        String beforeStatus = device.getHealthStatus();
        GisMonitorDevice update = new GisMonitorDevice();
        update.setDeviceId(device.getDeviceId());
        update.setHealthStatus(nextStatus);
        boolean updated = monitorDeviceMapper.updateById(update) > 0;
        if (updated) {
            GisDeviceStatusLog log = new GisDeviceStatusLog();
            log.setDeviceId(device.getDeviceId());
            log.setBeforeStatus(beforeStatus);
            log.setAfterStatus(nextStatus);
            log.setChangeReason(reason);
            log.setChangeTime(LocalDateTime.now());
            statusLogMapper.insert(log);
        }
        return updated;
    }

    /**
     * 保存前校验监测设备。
     *
     * @param entity 监测设备
     */
    private void validEntityBeforeSave(GisMonitorDevice entity) {
        if (entity == null) {
            throw new ServiceException("设备信息不能为空");
        }
        if (StringUtils.isBlank(entity.getDeviceName())) {
            throw new ServiceException("设备名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getDeviceCode())
            && monitorDeviceMapper.existsByDeviceCode(entity.getDeviceCode(), entity.getDeviceId())) {
            throw new ServiceException("设备编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getDeviceType()) && !GisDeviceTypeEnum.isValid(entity.getDeviceType())) {
            throw new ServiceException("设备类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getProtocolType()) && !GisDeviceProtocolTypeEnum.isValid(entity.getProtocolType())) {
            throw new ServiceException("协议类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getHealthStatus()) && !GisDeviceHealthStatusEnum.isValid(entity.getHealthStatus())) {
            throw new ServiceException("设备健康状态不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
    }

    /**
     * 校验并批量删除监测设备。
     *
     * @param ids     设备ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisMonitorDevice> records = monitorDeviceMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            for (GisMonitorDevice record : records) {
                if (deviceBindMapper.countEnabledByDeviceId(record.getDeviceId()) > 0) {
                    throw new ServiceException("设备存在有效绑定，不允许删除");
                }
            }
        }
        boolean result = monitorDeviceMapper.deleteByIds(records.stream().map(GisMonitorDevice::getDeviceId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisMonitorDevice::getDeviceCode, businessCodeService,
                GisMapBizTypeEnum.MONITOR_DEVICE);
        }
        return result;
    }
}

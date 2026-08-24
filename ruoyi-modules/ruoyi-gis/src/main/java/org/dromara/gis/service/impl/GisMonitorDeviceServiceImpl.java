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
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceBindStatusEnum;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.enums.GisDeviceProtocolTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 监测设备Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDeviceServiceImpl implements IGisMonitorDeviceService {

    /**
     * 设备离线阈值秒数。
     */
    private static final long DEVICE_OFFLINE_THRESHOLD_SECONDS = 60 * 60L;

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;
    private final BusinessCodeService businessCodeService;
    private final GisDeviceStatusLogMapper statusLogMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService;

    /**
     * 查询监测设备。
     *
     * @param deviceCode 设备编号
     * @return 监测设备
     */
    @Override
    public GisMonitorDeviceVo queryById(Long deviceId) {
        GisMonitorDeviceVo vo = monitorDeviceMapper.selectVoById(deviceId);
        enrichRelations(vo == null ? List.of() : List.of(vo));
        return vo;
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
        enrichRelations(result.getRecords());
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
        List<GisMonitorDeviceVo> records = monitorDeviceMapper.selectVoList(buildQueryWrapper(bo));
        enrichRelations(records);
        return records;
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
            .apply(StringUtils.isNotBlank(bo.getDeviceType()), "find_in_set({0}, device_type)", bo.getDeviceType())
            .eq(bo.getAccessConfigId() != null, GisMonitorDevice::getAccessConfigId, bo.getAccessConfigId())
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
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisMonitorDeviceBo bo) {
        validOptionalBind(bo);
        GisMonitorDevice add = MapstructUtils.convert(bo, GisMonitorDevice.class);
        if (add != null) {
            add.setDeviceCode(GisBusinessCodeSupport.generateWhenBlank(add.getDeviceCode(), businessCodeService,
                GisMapBizTypeEnum.MONITOR_DEVICE, code -> monitorDeviceMapper.existsByDeviceCode(code, null)));
            if (add.getReportLogEnabled() == null) {
                add.setReportLogEnabled("0");
            }
        }
        validEntityBeforeSave(add);
        boolean flag = monitorDeviceMapper.insert(add) > 0;
        if (flag) {
            bo.setDeviceId(add.getDeviceId());
            syncOptionalDeviceBind(add.getDeviceId(), bo);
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
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisMonitorDeviceBo bo) {
        validOptionalBind(bo);
        GisMonitorDevice update = MapstructUtils.convert(bo, GisMonitorDevice.class);
        if (bo.getDeviceCode() != null) {
            GisMonitorDevice existing = monitorDeviceMapper.selectById(bo.getDeviceId());
            if (existing != null && StringUtils.isNotBlank(bo.getDeviceCode())
                && !StringUtils.equals(bo.getDeviceCode(), existing.getDeviceCode())) {
                throw new ServiceException("设备编号创建后不允许修改");
            }
            if (existing != null) {
                update.setDeviceCode(existing.getDeviceCode());
            }
        }
        validEntityBeforeSave(update);
        boolean flag = monitorDeviceMapper.updateById(update) > 0;
        if (flag) {
            syncOptionalDeviceBind(update.getDeviceId(), bo);
        }
        return flag;
    }

    /**
     * 补全监测设备当前启用绑定信息。
     *
     * @param records 监测设备响应列表
     */
    private void enrichCurrentBinds(List<GisMonitorDeviceVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisMonitorDeviceVo::getDeviceId)
            .filter(Objects::nonNull)
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisDeviceBindVo> binds = deviceBindMapper.selectVoList(Wrappers.lambdaQuery(GisDeviceBind.class)
            .in(GisDeviceBind::getDeviceId, deviceIds)
            .eq(GisDeviceBind::getBindStatus, GisDeviceBindStatusEnum.ENABLED.getCode())
            .orderByDesc(GisDeviceBind::getBindTime)
            .orderByDesc(GisDeviceBind::getBindId));
        relationResponseAssembler.enrichDeviceBinds(binds);
        Map<Long, GisDeviceBindVo> bindMap = binds.stream()
            .filter(item -> item.getDeviceId() != null)
            .collect(Collectors.toMap(GisDeviceBindVo::getDeviceId, Function.identity(), (first, ignored) -> first));
        records.forEach(item -> fillCurrentBind(item, bindMap.get(item.getDeviceId())));
    }

    /**
     * 补全监测设备关联信息。
     *
     * @param records 监测设备响应列表
     */
    private void enrichRelations(List<GisMonitorDeviceVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        enrichCurrentBinds(records);
        enrichAccessConfigs(records);
    }

    /**
     * 补全默认接入配置。
     *
     * @param records 监测设备响应列表
     */
    private void enrichAccessConfigs(List<GisMonitorDeviceVo> records) {
        List<Long> accessConfigIds = records.stream()
            .map(GisMonitorDeviceVo::getAccessConfigId)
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
        Map<Long, String> accessConfigNameMap = accessConfigs.stream()
            .collect(Collectors.toMap(GisDeviceAccessConfigVo::getConfigId, GisDeviceAccessConfigVo::getConfigName,
                (left, right) -> left));
        records.forEach(item -> item.setAccessConfigName(accessConfigNameMap.get(item.getAccessConfigId())));
    }

    /**
     * 填充单个监测设备当前启用绑定信息。
     *
     * @param device 监测设备响应
     * @param bind   当前启用绑定
     */
    private void fillCurrentBind(GisMonitorDeviceVo device, GisDeviceBindVo bind) {
        if (device == null || bind == null) {
            return;
        }
        device.setCurrentBindId(bind.getBindId());
        device.setBindTargetType(bind.getTargetType());
        device.setBindTargetId(bind.getTargetId());
        device.setBindTargetName(bind.getTargetName());
    }

    /**
     * 校验可选绑定字段。
     *
     * @param bo 监测设备业务对象
     */
    private void validOptionalBind(GisMonitorDeviceBo bo) {
        if (bo == null) {
            return;
        }
        boolean hasTargetType = StringUtils.isNotBlank(bo.getBindTargetType());
        boolean hasTargetId = bo.getBindTargetId() != null;
        if (!hasTargetType && !hasTargetId) {
            return;
        }
        if (!hasTargetType || !hasTargetId) {
            throw new ServiceException("绑定对象类型和绑定对象ID必须同时填写");
        }
        if (!GisDeviceBindTargetTypeEnum.isValid(bo.getBindTargetType())) {
            throw new ServiceException("绑定对象类型不合法");
        }
    }

    /**
     * 根据设备新增/修改请求同步当前启用绑定。
     *
     * @param deviceCode 设备编号
     * @param bo       监测设备业务对象
     */
    private void syncOptionalDeviceBind(Long deviceId, GisMonitorDeviceBo bo) {
        if (StringUtils.isBlank(bo.getBindTargetType()) && bo.getBindTargetId() == null) {
            return;
        }
        List<GisDeviceBindVo> enabledBinds = deviceBindMapper.selectEnabledByDeviceId(deviceId);
        LocalDateTime now = LocalDateTime.now();
        if (enabledBinds.isEmpty()) {
            GisDeviceBind bind = new GisDeviceBind();
            bind.setDeviceId(deviceId);
            bind.setTargetType(bo.getBindTargetType());
            bind.setTargetId(bo.getBindTargetId());
            bind.setBindStatus(GisDeviceBindStatusEnum.ENABLED.getCode());
            bind.setBindTime(now);
            deviceBindMapper.insert(bind);
            return;
        }
        GisDeviceBindVo current = enabledBinds.getFirst();
        if (bo.getBindTargetType().equals(current.getTargetType())
            && bo.getBindTargetId().equals(current.getTargetId())) {
            return;
        }
        GisDeviceBind update = new GisDeviceBind();
        update.setBindId(current.getBindId());
        update.setTargetType(bo.getBindTargetType());
        update.setTargetId(bo.getBindTargetId());
        update.setBindStatus(GisDeviceBindStatusEnum.ENABLED.getCode());
        update.setBindTime(now);
        deviceBindMapper.updateById(update);
    }

    /**
     * 修改监测设备状态。
     *
     * @param deviceCode 设备编号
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
     * @param deviceCode 设备编号
     * @return 是否刷新成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean refreshHealthStatus(Long deviceId) {
        GisMonitorDevice device = requireDevice(deviceId);
        String nextStatus = resolveHealthStatus(device, LocalDateTime.now());
        return updateHealthStatus(device, nextStatus, "系统刷新设备健康状态");
    }

    /**
     * 处理外部设备状态事件。
     *
     * @param deviceCode 设备编号
     * @param healthStatus 健康状态
     * @param eventTime 事件时间
     * @param source 事件来源
     * @return 是否更新成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateHealthStatusFromExternalEvent(String deviceCode, String healthStatus,
                                                       LocalDateTime eventTime, String source) {
        validHealthChange(healthStatus, source);
        if (StringUtils.isBlank(deviceCode)) {
            throw new ServiceException("设备编号不能为空");
        }
        GisMonitorDeviceVo deviceVo = monitorDeviceMapper.selectByDeviceCode(deviceCode);
        if (deviceVo == null) {
            throw new ServiceException("设备不存在");
        }
        GisMonitorDevice device = requireDevice(deviceVo.getDeviceId());
        Long deviceId = device.getDeviceId();
        String beforeStatus = device.getHealthStatus();
        if (Objects.equals(beforeStatus, healthStatus)) {
            return true;
        }
        boolean updated = monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(deviceId, healthStatus) > 0;
        if (updated) {
            insertStatusLog(deviceId, beforeStatus, healthStatus, source + "设备状态事件", eventTime);
            if (GisDeviceHealthStatusEnum.ONLINE.getCode().equals(healthStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOnline(deviceId, eventTime);
            } else if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(healthStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOffline(device, eventTime);
            }
        }
        return updated;
    }

    /**
     * 批量刷新所有设备健康状态。
     *
     * @return 状态发生变化的设备数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int refreshAllHealthStatus() {
        LocalDateTime now = LocalDateTime.now();
        int changedCount = 0;
        for (GisMonitorDevice device : monitorDeviceMapper.selectAllForHealthStatusRefresh()) {
            String nextStatus = resolveHealthStatus(device, now);
            if (updateHealthStatusWithoutDataPermission(device, nextStatus, "系统定时刷新设备健康状态")) {
                changedCount++;
            }
        }
        return changedCount;
    }

    /**
     * 按最新采集时间解析设备健康状态。
     *
     * @param device 监测设备
     * @param now 当前时间
     * @return 健康状态
     */
    private String resolveHealthStatus(GisMonitorDevice device, LocalDateTime now) {
        boolean offline = device.getLastCollectTime() == null
            || device.getLastCollectTime().isBefore(now.minusSeconds(DEVICE_OFFLINE_THRESHOLD_SECONDS));
        return offline
            ? GisDeviceHealthStatusEnum.OFFLINE.getCode()
            : GisDeviceHealthStatusEnum.ONLINE.getCode();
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
        if (Objects.equals(beforeStatus, nextStatus)) {
            return true;
        }
        GisMonitorDevice update = new GisMonitorDevice();
        update.setDeviceId(device.getDeviceId());
        update.setHealthStatus(nextStatus);
        boolean updated = monitorDeviceMapper.updateById(update) > 0;
        if (updated) {
            insertStatusLog(device.getDeviceId(), beforeStatus, nextStatus, reason);
            if (GisDeviceHealthStatusEnum.ONLINE.getCode().equals(nextStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOnline(device.getDeviceId(), LocalDateTime.now());
            } else if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(nextStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOffline(device, LocalDateTime.now());
            }
        }
        return updated;
    }

    /**
     * 无数据权限上下文更新设备健康状态并写入日志。
     *
     * @param device 监测设备
     * @param nextStatus 目标状态
     * @param reason 状态变更原因
     * @return true 表示状态发生变化并更新成功
     */
    private boolean updateHealthStatusWithoutDataPermission(GisMonitorDevice device, String nextStatus, String reason) {
        String beforeStatus = device.getHealthStatus();
        if (Objects.equals(beforeStatus, nextStatus)) {
            return false;
        }
        boolean updated = monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(device.getDeviceId(), nextStatus) > 0;
        if (updated) {
            insertStatusLog(device.getDeviceId(), beforeStatus, nextStatus, reason);
            if (GisDeviceHealthStatusEnum.ONLINE.getCode().equals(nextStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOnline(device.getDeviceId(), LocalDateTime.now());
            } else if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(nextStatus)) {
                deviceStatusWarningEvaluateService.handleDeviceOffline(device, LocalDateTime.now());
            }
        }
        return updated;
    }

    /**
     * 写入设备状态变更日志。
     *
     * @param deviceId 设备ID
     * @param beforeStatus 变更前状态
     * @param nextStatus 变更后状态
     * @param reason 状态变更原因
     */
    private void insertStatusLog(Long deviceId, String beforeStatus, String nextStatus, String reason) {
        insertStatusLog(deviceId, beforeStatus, nextStatus, reason, LocalDateTime.now());
    }

    /**
     * 使用指定事件时间写入设备状态变更日志。
     *
     * @param deviceId 设备ID
     * @param beforeStatus 变更前状态
     * @param nextStatus 目标状态
     * @param reason 变更原因
     * @param changeTime 事件时间
     */
    private void insertStatusLog(Long deviceId, String beforeStatus, String nextStatus,
                                 String reason, LocalDateTime changeTime) {
        GisDeviceStatusLog log = new GisDeviceStatusLog();
        log.setDeviceId(deviceId);
        log.setBeforeStatus(beforeStatus);
        log.setAfterStatus(nextStatus);
        log.setChangeReason(reason);
        log.setChangeTime(changeTime == null ? LocalDateTime.now() : changeTime);
        statusLogMapper.insert(log);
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
        if (StringUtils.isBlank(entity.getDeviceBrand())) {
            throw new ServiceException("设备品牌不能为空");
        }
        if (StringUtils.isBlank(entity.getDeviceModel())) {
            throw new ServiceException("设备型号不能为空");
        }
        if (StringUtils.isNotBlank(entity.getDeviceCode())
            && monitorDeviceMapper.existsByDeviceCode(entity.getDeviceCode(), entity.getDeviceId())) {
            throw new ServiceException("设备编号已存在");
        }
        if (!validDeviceTypes(entity.getDeviceType())) {
            throw new ServiceException("设备类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getProtocolType()) && !GisDeviceProtocolTypeEnum.isValid(entity.getProtocolType())) {
            throw new ServiceException("协议类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getHealthStatus()) && !GisDeviceHealthStatusEnum.isValid(entity.getHealthStatus())) {
            throw new ServiceException("设备健康状态不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validStatus(entity.getReportLogEnabled());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
    }

    /**
     * 校验逗号分隔的设备类型集合。
     *
     * @param deviceType 设备类型
     * @return true表示合法
     */
    private boolean validDeviceTypes(String deviceType) {
        if (StringUtils.isBlank(deviceType)) {
            return true;
        }
        String[] types = deviceType.split(",");
        for (String type : types) {
            if (StringUtils.isBlank(type) || !GisDeviceTypeEnum.isValid(type.trim())) {
                return false;
            }
        }
        return true;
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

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
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.enums.GisDeviceProtocolTypeEnum;
import org.dromara.gis.enums.GisDeviceTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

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

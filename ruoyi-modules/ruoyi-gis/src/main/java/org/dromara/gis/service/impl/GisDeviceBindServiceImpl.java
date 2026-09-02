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
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.enums.GisDeviceBindStatusEnum;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.service.IGisDeviceBindService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 设备点位绑定关系Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceBindServiceImpl implements IGisDeviceBindService {

    private final GisDeviceBindMapper deviceBindMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;

    /**
     * 查询设备点位绑定关系。
     *
     * @param bindId 绑定ID
     * @return 设备点位绑定关系
     */
    @Override
    public GisDeviceBindVo queryById(Long bindId) {
        GisDeviceBindVo vo = deviceBindMapper.selectVoById(bindId);
        relationResponseAssembler.enrichDeviceBinds(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询设备点位绑定关系列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 设备点位绑定关系分页列表
     */
    @Override
    public PageResult<GisDeviceBindVo> queryPageList(GisDeviceBindBo bo, PageQuery pageQuery) {
        Page<GisDeviceBindVo> result = deviceBindMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichDeviceBinds(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备点位绑定关系列表。
     *
     * @param bo 查询条件
     * @return 设备点位绑定关系列表
     */
    @Override
    public List<GisDeviceBindVo> queryList(GisDeviceBindBo bo) {
        List<GisDeviceBindVo> records = deviceBindMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichDeviceBinds(records);
        return records;
    }

    /**
     * 按设备查询绑定点位。
     *
     * @param deviceId 设备ID
     * @return 设备点位绑定关系列表
     */
    @Override
    public List<GisDeviceBindVo> queryByDeviceId(Long deviceId) {
        GisDeviceBindBo bo = new GisDeviceBindBo();
        bo.setDeviceId(deviceId);
        return queryList(bo);
    }

    /**
     * 按业务点位查询绑定设备。
     *
     * @param targetType 绑定对象类型
     * @param targetId   绑定对象ID
     * @return 设备点位绑定关系列表
     */
    @Override
    public List<GisDeviceBindVo> queryByTarget(String targetType, Long targetId) {
        GisDeviceBindBo bo = new GisDeviceBindBo();
        bo.setTargetType(targetType);
        bo.setTargetId(targetId);
        return queryList(bo);
    }

    /**
     * 构建设备点位绑定关系查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceBind> buildQueryWrapper(GisDeviceBindBo bo) {
        return Wrappers.lambdaQuery(GisDeviceBind.class)
            .eq(bo.getDeviceId() != null, GisDeviceBind::getDeviceId, bo.getDeviceId())
            .in(bo.getDeviceId() == null && bo.getDeviceIds() != null && !bo.getDeviceIds().isEmpty(),
                GisDeviceBind::getDeviceId, bo.getDeviceIds())
            .eq(StringUtils.isNotBlank(bo.getTargetType()), GisDeviceBind::getTargetType, bo.getTargetType())
            .eq(bo.getTargetId() != null, GisDeviceBind::getTargetId, bo.getTargetId())
            .in(bo.getTargetId() == null && bo.getTargetIds() != null && !bo.getTargetIds().isEmpty(),
                GisDeviceBind::getTargetId, bo.getTargetIds())
            .eq(StringUtils.isNotBlank(bo.getBindStatus()), GisDeviceBind::getBindStatus, bo.getBindStatus())
            .orderByAsc(GisDeviceBind::getBindId);
    }

    /**
     * 新增设备点位绑定关系。
     *
     * @param bo 设备点位绑定关系
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisDeviceBindBo bo) {
        GisDeviceBind add = MapstructUtils.convert(bo, GisDeviceBind.class);
        // 新增默认值：绑定状态缺省为启用，绑定时间缺省为当前时间。
        if (StringUtils.isBlank(add.getBindStatus())) {
            add.setBindStatus(GisDeviceBindStatusEnum.ENABLED.getCode());
        }
        if (add.getBindTime() == null) {
            add.setBindTime(LocalDateTime.now());
        }
        validEntityBeforeSave(add);
        boolean flag = deviceBindMapper.insert(add) > 0;
        if (flag) {
            bo.setBindId(add.getBindId());
        }
        return flag;
    }

    /**
     * 修改设备点位绑定关系。
     *
     * @param bo 设备点位绑定关系
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisDeviceBindBo bo) {
        GisDeviceBind update = MapstructUtils.convert(bo, GisDeviceBind.class);
        validEntityBeforeSave(update);
        // updateById 会忽略 null 字段，未提交的字段不会被改动。
        return deviceBindMapper.updateById(update) > 0;
    }

    /**
     * 修改设备点位绑定状态。
     *
     * @param bindId     绑定ID
     * @param bindStatus 绑定状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long bindId, String bindStatus) {
        if (bindId == null) {
            throw new ServiceException("绑定ID不能为空");
        }
        if (!GisDeviceBindStatusEnum.isValid(bindStatus)) {
            throw new ServiceException("绑定状态不合法");
        }
        GisDeviceBind current = deviceBindMapper.selectById(bindId);
        if (current == null) {
            throw new ServiceException("设备绑定信息不存在");
        }
        if (GisDeviceBindStatusEnum.ENABLED.getCode().equals(bindStatus)
            && deviceBindMapper.existsEnabledBind(current.getDeviceId(), current.getTargetType(), current.getTargetId(), bindId)) {
            throw new ServiceException("设备与业务点位已存在有效绑定");
        }
        LocalDateTime unbindTime = GisDeviceBindStatusEnum.UNBOUND.getCode().equals(bindStatus)
            ? LocalDateTime.now() : null;
        // updateById 会忽略 null 字段，启用时必须显式 set null 才能清空解绑时间。
        return deviceBindMapper.update(null, Wrappers.lambdaUpdate(GisDeviceBind.class)
            .eq(GisDeviceBind::getBindId, bindId)
            .set(GisDeviceBind::getBindStatus, bindStatus)
            .set(GisDeviceBind::getUnbindTime, unbindTime)) > 0;
    }

    /**
     * 删除设备点位绑定关系。
     *
     * @param ids 绑定ID集合
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("绑定ID不能为空");
        }
        return deviceBindMapper.deleteBatchIds(ids) > 0;
    }

    /**
     * 保存前校验设备点位绑定关系（新增与修改共用）。
     *
     * @param entity 设备点位绑定关系
     */
    private void validEntityBeforeSave(GisDeviceBind entity) {
        if (entity == null) {
            throw new ServiceException("设备绑定信息不能为空");
        }
        if (entity.getDeviceId() == null) {
            throw new ServiceException("设备ID不能为空");
        }
        if (StringUtils.isBlank(entity.getTargetType())) {
            throw new ServiceException("绑定对象类型不能为空");
        }
        if (entity.getTargetId() == null) {
            throw new ServiceException("绑定对象ID不能为空");
        }
        if (!GisDeviceBindTargetTypeEnum.isValid(entity.getTargetType())) {
            throw new ServiceException("绑定对象类型不合法");
        }
        if (StringUtils.isBlank(entity.getBindStatus())) {
            throw new ServiceException("绑定状态不能为空");
        }
        if (!GisDeviceBindStatusEnum.isValid(entity.getBindStatus())) {
            throw new ServiceException("绑定状态不合法");
        }
        if (GisDeviceBindStatusEnum.ENABLED.getCode().equals(entity.getBindStatus())
            && deviceBindMapper.existsEnabledBind(entity.getDeviceId(), entity.getTargetType(), entity.getTargetId(), entity.getBindId())) {
            throw new ServiceException("设备与业务点位已存在有效绑定");
        }
    }

}

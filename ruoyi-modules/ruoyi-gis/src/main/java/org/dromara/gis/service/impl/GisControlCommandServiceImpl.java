package org.dromara.gis.service.impl;

import cn.dev33.satoken.exception.NotLoginException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlCommandTypeEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisDeviceBrandEnum;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.command.GisFboxMqttCommandFactory;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.service.IGisControlCommandService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Collection;
import java.util.List;

/**
 * GIS远程控制指令Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisControlCommandServiceImpl implements IGisControlCommandService {

    private final GisControlCommandMapper controlCommandMapper;
    private final GisControlCommandOutboxMapper controlCommandOutboxMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisFboxMqttCommandFactory fboxCommandFactory;
    private final GisMqttProperties mqttProperties;

    /**
     * 创建控制指令服务。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令发件箱Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param fboxCommandFactory FBOX指令工厂
     * @param mqttProperties MQTT配置
     */
    @Autowired
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        GisFboxMqttCommandFactory fboxCommandFactory,
                                        GisMqttProperties mqttProperties) {
        this.controlCommandMapper = controlCommandMapper;
        this.controlCommandOutboxMapper = controlCommandOutboxMapper;
        this.monitorDeviceMapper = monitorDeviceMapper;
        this.fboxCommandFactory = fboxCommandFactory;
        this.mqttProperties = mqttProperties;
    }

    /**
     * 保持旧测试和非MQTT调用方兼容的构造器。
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper) {
        this(controlCommandMapper, controlCommandOutboxMapper, monitorDeviceMapper, null, null);
    }

    /**
     * 查询远程控制指令。
     *
     * @param commandId 指令ID
     * @return 远程控制指令
     */
    @Override
    public GisControlCommandVo queryById(Long commandId) {
        return controlCommandMapper.selectVoById(commandId);
    }

    /**
     * 分页查询远程控制指令。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 远程控制指令分页列表
     */
    @Override
    public PageResult<GisControlCommandVo> queryPageList(GisControlCommandBo bo, PageQuery pageQuery) {
        Page<GisControlCommandVo> result = controlCommandMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询远程控制指令列表。
     *
     * @param bo 查询条件
     * @return 远程控制指令列表
     */
    @Override
    public List<GisControlCommandVo> queryList(GisControlCommandBo bo) {
        return controlCommandMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建远程控制指令查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisControlCommand> buildQueryWrapper(GisControlCommandBo bo) {
        GisControlCommandBo query = bo == null ? new GisControlCommandBo() : bo;
        return Wrappers.lambdaQuery(GisControlCommand.class)
            .eq(query.getDeviceId() != null, GisControlCommand::getDeviceId, query.getDeviceId())
            .eq(StringUtils.isNotBlank(query.getCommandCode()), GisControlCommand::getCommandCode, query.getCommandCode())
            .eq(StringUtils.isNotBlank(query.getCommandType()), GisControlCommand::getCommandType, query.getCommandType())
            .eq(StringUtils.isNotBlank(query.getAuthStatus()), GisControlCommand::getAuthStatus, query.getAuthStatus())
            .eq(StringUtils.isNotBlank(query.getExecuteStatus()), GisControlCommand::getExecuteStatus, query.getExecuteStatus())
            .orderByDesc(GisControlCommand::getRequestTime)
            .orderByDesc(GisControlCommand::getCommandId);
    }

    /**
     * 新增远程控制指令。
     *
     * @param bo 远程控制指令
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisControlCommandBo bo) {
        GisControlCommand add = MapstructUtils.convert(bo, GisControlCommand.class);
        if (add == null) {
            throw new ServiceException("远程控制指令不能为空");
        }
        if (StringUtils.isBlank(add.getCommandCode())) {
            add.setCommandCode(generateCommandCode());
        }
        if (add.getRequestTime() == null) {
            add.setRequestTime(LocalDateTime.now());
        }
        if (StringUtils.isBlank(add.getAuthStatus())) {
            add.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        }
        if (StringUtils.isBlank(add.getExecuteStatus())) {
            add.setExecuteStatus(GisControlExecuteStatusEnum.PENDING.getCode());
        }
        validEntityBeforeSave(add);
        boolean flag = controlCommandMapper.insert(add) > 0;
        if (flag) {
            bo.setCommandId(add.getCommandId());
        }
        return flag;
    }

    /**
     * 修改远程控制指令。
     *
     * @param bo 远程控制指令
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisControlCommandBo bo) {
        GisControlCommand update = MapstructUtils.convert(bo, GisControlCommand.class);
        validEntityBeforeSave(update);
        return controlCommandMapper.updateById(update) > 0;
    }

    /**
     * 将待认证控制指令标记为认证通过。
     *
     * @param bo 指令标识
     * @return 是否认证成功
     */
    @Override
    public Boolean auth(GisControlCommandBo bo) {
        if (bo == null || bo.getCommandId() == null) {
            throw new ServiceException("指令ID不能为空");
        }
        GisControlCommand command = controlCommandMapper.selectById(bo.getCommandId());
        if (command == null) {
            throw new ServiceException("远程控制指令不存在");
        }
        if (!GisControlAuthStatusEnum.PENDING.getCode().equals(command.getAuthStatus())) {
            throw new ServiceException("仅待认证指令允许认证");
        }
        GisControlCommand update = new GisControlCommand();
        update.setCommandId(command.getCommandId());
        update.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
        return controlCommandMapper.updateById(update) > 0;
    }

    /**
     * 删除远程控制指令。
     *
     * @param ids 指令ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return controlCommandMapper.deleteByIds(ids) > 0;
    }

    /**
     * 远程控制前置校验。
     *
     * @param bo 控制指令
     * @return true 表示允许记录控制请求
     */
    @Override
    public Boolean precheck(GisControlCommandBo bo) {
        if (bo == null || bo.getDeviceId() == null) {
            throw new ServiceException("设备不存在");
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bo.getDeviceId());
        if (device == null) {
            throw new ServiceException("设备不存在");
        }
        if (!GisCommonStatusEnum.ENABLED.getCode().equals(device.getStatus())) {
            throw new ServiceException("禁用设备不允许远程控制");
        }
        if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(device.getHealthStatus())
            || GisDeviceHealthStatusEnum.FAULT.getCode().equals(device.getHealthStatus())) {
            throw new ServiceException("离线或故障设备不允许远程控制");
        }
        return true;
    }

    /**
     * 发送远程控制指令。
     *
     * @param bo 控制指令
     * @return 已记录的控制指令
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisControlCommandVo send(GisControlCommandBo bo) {
        precheck(bo);
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bo.getDeviceId());
        String messageId = UUID.randomUUID().toString();
        String topic = "gis/control/" + bo.getDeviceId();
        String payload = bo.getCommandPayload();
        if (fboxCommandFactory != null && device != null
            && GisDeviceBrandEnum.FLEXEM.getCode().equalsIgnoreCase(device.getDeviceBrand())
            && StringUtils.isNotBlank(device.getDeviceCode())) {
            GisMqttCommandMessage mqttCommand = fboxCommandFactory.create(device, bo.getCommandType(), messageId);
            messageId = mqttCommand.messageId();
            topic = mqttCommand.topic();
            payload = mqttCommand.payload();
        }
        GisControlCommand command = new GisControlCommand();
        command.setCommandCode(StringUtils.isBlank(bo.getCommandCode()) ? generateCommandCode() : bo.getCommandCode());
        command.setDeviceId(bo.getDeviceId());
        command.setTargetType(bo.getTargetType());
        command.setTargetId(bo.getTargetId());
        command.setCommandType(bo.getCommandType());
        command.setCommandPayload(payload);
        command.setRequestUserId(currentUserId());
        command.setRequestTime(LocalDateTime.now());
        command.setAuthStatus(GisControlAuthStatusEnum.PENDING.getCode());
        command.setExecuteStatus(GisControlExecuteStatusEnum.PENDING.getCode());
        command.setRemark(bo.getRemark());
        validEntityBeforeSave(command);
        controlCommandMapper.insert(command);
        org.dromara.gis.domain.GisControlCommandOutbox outbox = new org.dromara.gis.domain.GisControlCommandOutbox();
        outbox.setCommandId(command.getCommandId());
        outbox.setDeviceId(command.getDeviceId());
        outbox.setMessageId(messageId);
        outbox.setTopic(topic);
        outbox.setPayload(payload);
        outbox.setQos(1);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        outbox.setRetryCount(0);
        int timeoutSeconds = mqttProperties == null ? 30 : mqttProperties.getCommandTimeoutSeconds();
        outbox.setTimeoutTime(LocalDateTime.now().plusSeconds(timeoutSeconds));
        if (controlCommandOutboxMapper != null) {
            controlCommandOutboxMapper.insert(outbox);
        }
        return toVo(command);
    }

    /**
     * 撤销远程控制指令。
     *
     * @param commandId 指令ID
     * @return 是否撤销成功
     */
    @Override
    public Boolean cancel(Long commandId) {
        GisControlCommand command = controlCommandMapper.selectById(commandId);
        if (command == null) {
            throw new ServiceException("远程控制指令不存在");
        }
        if (!GisControlExecuteStatusEnum.PENDING.getCode().equals(command.getExecuteStatus())) {
            throw new ServiceException("仅待执行指令允许撤销");
        }
        GisControlCommand update = new GisControlCommand();
        update.setCommandId(commandId);
        update.setExecuteStatus(GisControlExecuteStatusEnum.CANCELED.getCode());
        update.setFeedbackTime(LocalDateTime.now());
        org.dromara.gis.domain.GisControlCommandOutbox outboxUpdate = new org.dromara.gis.domain.GisControlCommandOutbox();
        outboxUpdate.setExecuteStatus(GisControlOutboxStatusEnum.CANCELED.getCode());
        if (controlCommandOutboxMapper != null) {
            controlCommandOutboxMapper.update(outboxUpdate, Wrappers.lambdaUpdate(org.dromara.gis.domain.GisControlCommandOutbox.class)
                .eq(org.dromara.gis.domain.GisControlCommandOutbox::getCommandId, commandId)
                .eq(org.dromara.gis.domain.GisControlCommandOutbox::getExecuteStatus,
                    GisControlOutboxStatusEnum.PENDING.getCode()));
        }
        return controlCommandMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验远程控制指令。
     *
     * @param entity 远程控制指令
     */
    private void validEntityBeforeSave(GisControlCommand entity) {
        if (entity == null) {
            throw new ServiceException("远程控制指令不能为空");
        }
        if (StringUtils.isBlank(entity.getCommandCode())) {
            throw new ServiceException("指令编号不能为空");
        }
        if (StringUtils.isBlank(entity.getCommandType())) {
            throw new ServiceException("指令类型不能为空");
        }
        if (controlCommandMapper.existsByCommandCode(entity.getCommandCode(), entity.getCommandId())) {
            throw new ServiceException("远程控制指令编号已存在");
        }
        if (!GisControlCommandTypeEnum.isValid(entity.getCommandType())) {
            throw new ServiceException("指令类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getAuthStatus()) && !GisControlAuthStatusEnum.isValid(entity.getAuthStatus())) {
            throw new ServiceException("认证状态不合法");
        }
        if (StringUtils.isNotBlank(entity.getExecuteStatus()) && !GisControlExecuteStatusEnum.isValid(entity.getExecuteStatus())) {
            throw new ServiceException("执行状态不合法");
        }
    }

    /**
     * 生成本地控制指令编号。
     *
     * @return 指令编号
     */
    private String generateCommandCode() {
        return "CTRL" + System.currentTimeMillis();
    }

    /**
     * 获取当前用户ID。
     *
     * @return 用户ID
     */
    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (NotLoginException e) {
            return null;
        }
    }

    /**
     * 转换控制指令视图对象。
     *
     * @param command 控制指令
     * @return 视图对象
     */
    private GisControlCommandVo toVo(GisControlCommand command) {
        GisControlCommandVo vo = new GisControlCommandVo();
        vo.setCommandId(command.getCommandId());
        vo.setCommandCode(command.getCommandCode());
        vo.setDeviceId(command.getDeviceId());
        vo.setTargetType(command.getTargetType());
        vo.setTargetId(command.getTargetId());
        vo.setCommandType(command.getCommandType());
        vo.setCommandPayload(command.getCommandPayload());
        vo.setRequestUserId(command.getRequestUserId());
        vo.setRequestTime(command.getRequestTime());
        vo.setAuthStatus(command.getAuthStatus());
        vo.setExecuteStatus(command.getExecuteStatus());
        vo.setExecuteResult(command.getExecuteResult());
        vo.setFeedbackTime(command.getFeedbackTime());
        vo.setRemark(command.getRemark());
        return vo;
    }
}

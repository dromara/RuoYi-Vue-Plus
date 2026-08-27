package org.dromara.gis.service.impl;

import cn.dev33.satoken.exception.NotLoginException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotNull;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisControlCommandOutbox;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.bo.GisControlCommandExecuteBo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteLogVo;
import org.dromara.gis.domain.vo.GisControlCommandExecuteResultVo;
import org.dromara.gis.domain.vo.GisControlCommandOutboxVo;
import org.dromara.gis.domain.vo.GisControlCommandReplyVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.control.GisDeviceControlActionParameterValidator;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.enums.GisControlAuthStatusEnum;
import org.dromara.gis.enums.GisControlExecuteStatusEnum;
import org.dromara.gis.enums.GisControlOutboxStatusEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisControlCommandReplyMapper;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.command.GisMqttCommandPublisher;
import org.dromara.gis.mqtt.command.GisMqttCommandReplyWaiter;
import org.dromara.gis.service.IGisControlCommandService;
import org.dromara.gis.service.GisDeviceControlActionResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * GIS远程控制指令Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisControlCommandServiceImpl implements IGisControlCommandService {

    private static final Set<String> TERMINAL_STATUSES = Set.of(
        GisControlExecuteStatusEnum.SUCCESS.getCode(),
        GisControlExecuteStatusEnum.FAILED.getCode(),
        GisControlExecuteStatusEnum.TIMEOUT.getCode(),
        GisControlExecuteStatusEnum.CANCELED.getCode());

    /**
     * 同步执行指令等待设备回执的超时秒数。
     */
    private static final long EXECUTE_WAIT_SECONDS = 10;

    private final GisControlCommandMapper controlCommandMapper;
    private final GisControlCommandOutboxMapper controlCommandOutboxMapper;
    private final GisControlCommandReplyMapper controlCommandReplyMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceControlActionResolver actionResolver;
    private final GisDeviceControlAdapterRegistry controlAdapterRegistry;
    private final GisDeviceControlActionParameterValidator actionParameterValidator;
    private final GisDeviceControlActionMapper deviceControlActionMapper;
    private final ObjectProvider<GisMqttCommandPublisher> commandPublisherProvider;
    private final GisMqttCommandReplyWaiter replyWaiter;

    /**
     * 创建控制指令服务。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令发件箱Mapper
     * @param controlCommandReplyMapper 控制指令回执Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param actionResolver 动作配置解析器
     * @param controlAdapterRegistry 控制协议适配器注册表
     * @param actionParameterValidator 动作参数校验器
     * @param deviceControlActionMapper 设备控制动作配置Mapper
     * @param commandPublisherProvider MQTT控制指令发布器提供者
     * @param replyWaiter 回执同步等待器
     */
    @Autowired
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisControlCommandReplyMapper controlCommandReplyMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        GisDeviceControlActionResolver actionResolver,
                                        GisDeviceControlAdapterRegistry controlAdapterRegistry,
                                        GisDeviceControlActionParameterValidator actionParameterValidator,
                                        GisDeviceControlActionMapper deviceControlActionMapper,
                                        ObjectProvider<GisMqttCommandPublisher> commandPublisherProvider,
                                        GisMqttCommandReplyWaiter replyWaiter) {
        this.controlCommandMapper = controlCommandMapper;
        this.controlCommandOutboxMapper = controlCommandOutboxMapper;
        this.controlCommandReplyMapper = controlCommandReplyMapper;
        this.monitorDeviceMapper = monitorDeviceMapper;
        this.actionResolver = actionResolver;
        this.controlAdapterRegistry = controlAdapterRegistry;
        this.actionParameterValidator = actionParameterValidator;
        this.deviceControlActionMapper = deviceControlActionMapper;
        this.commandPublisherProvider = commandPublisherProvider;
        this.replyWaiter = replyWaiter;
    }

    /**
     * 保持测试兼容的控制指令服务构造器，不启用动作名称回填与同步执行能力。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令发件箱Mapper
     * @param controlCommandReplyMapper 控制指令回执Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param actionResolver 动作配置解析器
     * @param controlAdapterRegistry 控制协议适配器注册表
     * @param actionParameterValidator 动作参数校验器
     * @param commandPublisherProvider MQTT控制指令发布器提供者
     * @param replyWaiter 回执同步等待器
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisControlCommandReplyMapper controlCommandReplyMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        GisDeviceControlActionResolver actionResolver,
                                        GisDeviceControlAdapterRegistry controlAdapterRegistry,
                                        GisDeviceControlActionParameterValidator actionParameterValidator,
                                        ObjectProvider<GisMqttCommandPublisher> commandPublisherProvider,
                                        GisMqttCommandReplyWaiter replyWaiter) {
        this(controlCommandMapper, controlCommandOutboxMapper, controlCommandReplyMapper, monitorDeviceMapper,
            actionResolver, controlAdapterRegistry, actionParameterValidator, null, commandPublisherProvider,
            replyWaiter);
    }

    /**
     * 保持测试兼容的控制指令服务构造器，不启用同步执行能力。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令发件箱Mapper
     * @param controlCommandReplyMapper 控制指令回执Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param actionResolver 动作配置解析器
     * @param controlAdapterRegistry 控制协议适配器注册表
     * @param actionParameterValidator 动作参数校验器
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisControlCommandReplyMapper controlCommandReplyMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        GisDeviceControlActionResolver actionResolver,
                                        GisDeviceControlAdapterRegistry controlAdapterRegistry,
                                        GisDeviceControlActionParameterValidator actionParameterValidator) {
        this(controlCommandMapper, controlCommandOutboxMapper, controlCommandReplyMapper, monitorDeviceMapper,
            actionResolver, controlAdapterRegistry, actionParameterValidator, null, null);
    }

    /**
     * 保持旧控制服务构造签名兼容。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令发件箱Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param actionResolver 动作配置解析器
     * @param controlAdapterRegistry 控制协议适配器注册表
     * @param actionParameterValidator 动作参数校验器
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        GisDeviceControlActionResolver actionResolver,
                                        GisDeviceControlAdapterRegistry controlAdapterRegistry,
                                        GisDeviceControlActionParameterValidator actionParameterValidator) {
        this(controlCommandMapper, controlCommandOutboxMapper, null, monitorDeviceMapper, actionResolver,
            controlAdapterRegistry, actionParameterValidator, null, null);
    }

    /**
     * 保持旧测试和非MQTT调用方兼容的构造器。
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper) {
        this(controlCommandMapper, controlCommandOutboxMapper, null, monitorDeviceMapper, null, null, null, null, null);
    }

    /**
     * 兼容旧测试构造签名；旧FBOX工厂和MQTT配置不再参与控制发送。
     *
     * @param controlCommandMapper 控制指令Mapper
     * @param controlCommandOutboxMapper 控制指令Outbox Mapper
     * @param monitorDeviceMapper 监测设备Mapper
     * @param ignoredFactory 已废弃的协议工厂
     * @param ignoredProperties 已废弃的协议配置
     */
    public GisControlCommandServiceImpl(GisControlCommandMapper controlCommandMapper,
                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                        GisMonitorDeviceMapper monitorDeviceMapper,
                                        Object ignoredFactory,
                                        Object ignoredProperties) {
        this(controlCommandMapper, controlCommandOutboxMapper, null, monitorDeviceMapper, null, null, null, null, null);
    }

    /**
     * 查询远程控制指令。
     *
     * @param commandId 指令ID
     * @return 远程控制指令
     */
    @Override
    public GisControlCommandVo queryById(Long commandId) {
        GisControlCommandVo record = controlCommandMapper.selectVoById(commandId);
        enrichDeviceInfo(record == null ? List.of() : List.of(record));
        return record;
    }

    /**
     * 分页查询远程控制指令执行日志，一次执行为一条日志。
     *
     * @param commandId 指令ID
     * @param pageQuery 分页参数
     * @return 控制指令执行日志分页结果
     */
    @Override
    public PageResult<GisControlCommandExecuteLogVo> queryExecuteLogs(Long commandId, PageQuery pageQuery) {
        if (commandId == null) {
            throw new ServiceException("指令ID不能为空");
        }
        if (controlCommandMapper.selectVoById(commandId) == null) {
            throw new ServiceException("远程控制指令不存在");
        }
        Page<GisControlCommandOutboxVo> page = controlCommandOutboxMapper == null
            ? new Page<>(pageQuery == null ? 1 : pageQuery.getPageNum(),
            pageQuery == null ? 10 : pageQuery.getPageSize())
            : controlCommandOutboxMapper.selectVoPage(
                (pageQuery == null ? new PageQuery() : pageQuery).build(),
                Wrappers.lambdaQuery(GisControlCommandOutbox.class)
                    .eq(GisControlCommandOutbox::getCommandId, commandId)
                    .orderByDesc(GisControlCommandOutbox::getOutboxId));
        List<GisControlCommandExecuteLogVo> logs = page.getRecords().stream()
            .map(outbox -> {
                GisControlCommandExecuteLogVo log = new GisControlCommandExecuteLogVo();
                log.setOutbox(outbox);
                log.setReply(controlCommandReplyMapper == null || StringUtils.isBlank(outbox.getMessageId())
                    ? null : controlCommandReplyMapper.selectByMessageId(outbox.getMessageId()));
                return log;
            })
            .collect(Collectors.toList());
        return PageResult.build(logs, page.getTotal());
    }

    private boolean isTerminal(String status) {
        return StringUtils.isNotBlank(status) && TERMINAL_STATUSES.contains(status);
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
        enrichDeviceInfo(result.getRecords());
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
        List<GisControlCommandVo> records = controlCommandMapper.selectVoList(buildQueryWrapper(bo));
        enrichDeviceInfo(records);
        return records;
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
        GisControlCommand add = toEntity(bo);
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
        GisControlCommand update = toEntity(bo);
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
    @Transactional(rollbackFor = Exception.class)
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
        boolean updated = controlCommandMapper.updateById(update) > 0;
        if (updated && controlCommandOutboxMapper != null) {
            GisControlCommandOutbox outboxUpdate = new GisControlCommandOutbox();
            outboxUpdate.setAuthStatus(GisControlAuthStatusEnum.PASSED.getCode());
            controlCommandOutboxMapper.update(outboxUpdate, Wrappers.lambdaUpdate(GisControlCommandOutbox.class)
                .eq(GisControlCommandOutbox::getCommandId, command.getCommandId())
                .eq(GisControlCommandOutbox::getAuthStatus, GisControlAuthStatusEnum.PENDING.getCode())
                .eq(GisControlCommandOutbox::getExecuteStatus, GisControlOutboxStatusEnum.PENDING.getCode()));
        }
        return updated;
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
        validateControlDevice(device);
        return true;
    }

    /**
     * 校验设备是否允许远程控制。
     *
     * @param device 监测设备
     */
    private void validateControlDevice(GisMonitorDeviceVo device) {
        if (!GisCommonStatusEnum.ENABLED.getCode().equals(device.getStatus())) {
            throw new ServiceException("禁用设备不允许远程控制");
        }
        if (GisDeviceHealthStatusEnum.OFFLINE.getCode().equals(device.getHealthStatus())
            || GisDeviceHealthStatusEnum.FAULT.getCode().equals(device.getHealthStatus())) {
            throw new ServiceException("离线或故障设备不允许远程控制");
        }
    }

    /**
     * 发送远程控制指令。
     *
     * @param bo 控制指令
     * @return 已记录的控制指令
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisControlCommandVo send(@NotNull GisControlCommandBo bo) {
        GisControlCommand existing = bo == null || bo.getCommandId() == null
            ? null : controlCommandMapper.selectById(bo.getCommandId());
        if (bo != null && bo.getCommandId() != null && existing == null) {
            throw new ServiceException("远程控制指令不存在");
        }
        if (existing != null) {
            bo.setDeviceId(existing.getDeviceId());
            if (controlCommandOutboxMapper != null
                && controlCommandOutboxMapper.selectActiveByCommandId(existing.getCommandId()) != null) {
                throw new ServiceException("远程控制指令已提交发送，请勿重复发送");
            }
        }
        precheck(bo);
        if (controlCommandOutboxMapper != null
            && controlCommandOutboxMapper.selectActiveStateConfirmationByDeviceId(bo.getDeviceId()) != null) {
            throw new ServiceException("同一设备存在等待状态确认的指令，请勿并发发送");
        }
        String sendAuthStatus = existing != null && StringUtils.isNotBlank(existing.getAuthStatus())
            ? existing.getAuthStatus() : bo.getAuthStatus();
        if (!GisControlAuthStatusEnum.PASSED.getCode().equals(sendAuthStatus)) {
            throw new ServiceException("指令未认证通过，禁止发送");
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bo.getDeviceId());
        String actionCode = StringUtils.isNotBlank(bo.getActionCode()) ? bo.getActionCode()
            : (existing != null && StringUtils.isNotBlank(existing.getActionCode())
            ? existing.getActionCode() : bo.getCommandType());
        if (actionResolver == null || controlAdapterRegistry == null) {
            throw new ServiceException("设备控制动作配置能力未启用");
        }
        GisDeviceControlActionVo action = actionResolver.resolve(device, actionCode);
        if (SystemConstants.NORMAL.equals(action.getStateConfirmationRequired())
            && StringUtils.isBlank(action.getStateConfirmationAdapterCode())) {
            throw new ServiceException("状态确认适配器编码不能为空");
        }
        String actionParams = StringUtils.isNotBlank(bo.getActionParams()) ? bo.getActionParams()
            : (existing != null && StringUtils.isNotBlank(existing.getActionParams())
            ? existing.getActionParams() : bo.getCommandPayload());
        if (actionParameterValidator != null) {
            actionParameterValidator.validate(action, actionParams);
        }
        String initialMessageId = UUID.randomUUID().toString();
        GisDeviceControlRequest request = controlAdapterRegistry.prepare(action.getAdapterCode(), device, action,
            actionParams, initialMessageId);
        if (StringUtils.isBlank(request.endpoint()) || StringUtils.isBlank(request.requestPayload())) {
            throw new ServiceException("控制动作请求模板不完整: " + actionCode);
        }
        String messageId = StringUtils.isNotBlank(request.correlationId())
            ? request.correlationId() : UUID.randomUUID().toString();
        GisControlCommand command = new GisControlCommand();
        command.setCommandId(existing == null ? null : existing.getCommandId());
        command.setCommandCode(existing != null ? existing.getCommandCode()
            : (StringUtils.isBlank(bo.getCommandCode()) ? generateCommandCode() : bo.getCommandCode()));
        command.setDeviceId(bo.getDeviceId());
        command.setTargetType(StringUtils.isNotBlank(bo.getTargetType()) ? bo.getTargetType()
            : (existing == null ? null : existing.getTargetType()));
        command.setTargetId(bo.getTargetId() != null ? bo.getTargetId()
            : (existing == null ? null : existing.getTargetId()));
        command.setCommandType(actionCode);
        command.setActionCode(actionCode);
        command.setActionParams(actionParams);
        command.setCommandPayload(request.requestPayload());
        command.setRequestUserId(existing != null && existing.getRequestUserId() != null
            ? existing.getRequestUserId() : currentUserId());
        command.setRequestTime(existing != null && existing.getRequestTime() != null
            ? existing.getRequestTime() : LocalDateTime.now());
        command.setAuthStatus(existing != null && StringUtils.isNotBlank(existing.getAuthStatus())
            ? existing.getAuthStatus()
            : (StringUtils.isNotBlank(bo.getAuthStatus()) ? bo.getAuthStatus()
            : GisControlAuthStatusEnum.PENDING.getCode()));
        command.setExecuteStatus(GisControlExecuteStatusEnum.PENDING.getCode());
        command.setRemark(StringUtils.isNotBlank(bo.getRemark()) ? bo.getRemark()
            : (existing == null ? null : existing.getRemark()));
        validEntityBeforeSave(command);
        if (existing == null) {
            controlCommandMapper.insert(command);
        } else {
            controlCommandMapper.updateById(command);
        }
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(command.getCommandId());
        outbox.setDeviceId(command.getDeviceId());
        outbox.setProtocolType(device.getProtocolType());
        outbox.setAdapterCode(action.getAdapterCode());
        outbox.setActionConfigId(action.getActionConfigId());
        outbox.setActionCode(action.getActionCode());
        outbox.setReplyRule(action.getReplyRule());
        outbox.setStateConfirmationRequired(action.getStateConfirmationRequired());
        outbox.setStateConfirmationAdapterCode(action.getStateConfirmationAdapterCode());
        outbox.setAccessConfigId(device.getAccessConfigId());
        outbox.setAuthStatus(command.getAuthStatus());
        outbox.setMessageId(messageId);
        outbox.setCorrelationId(messageId);
        outbox.setEndpoint(request.endpoint());
        outbox.setRequestMeta(request.requestMeta());
        outbox.setRequestPayload(request.requestPayload());
        outbox.setTopic(request.endpoint());
        outbox.setPayload(request.requestPayload());
        outbox.setQos(1);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        outbox.setRetryCount(0);
        int timeoutSeconds = action.getTimeoutSeconds() == null ? 30 : action.getTimeoutSeconds();
        outbox.setTimeoutTime(LocalDateTime.now().plusSeconds(timeoutSeconds));
        if (controlCommandOutboxMapper != null) {
            controlCommandOutboxMapper.insert(outbox);
        }
        return toVo(command);
    }

    /**
     * 按设备SN同步执行远程控制指令，发送后等待设备回执，超过10秒返回超时。
     *
     * @param bo 执行指令请求
     * @return 同步执行结果
     */
    @Override
    public GisControlCommandExecuteResultVo execute(GisControlCommandExecuteBo bo) {
        if (bo == null) {
            throw new ServiceException("执行指令请求不能为空");
        }
        if (StringUtils.isBlank(bo.getDeviceSN())) {
            throw new ServiceException("设备SN不能为空");
        }
        if (StringUtils.isBlank(bo.getActionCode())) {
            throw new ServiceException("动作编码不能为空");
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(bo.getDeviceSN().trim());
        if (device == null) {
            throw new ServiceException("设备不存在");
        }
        validateControlDevice(device);
        List<GisControlCommand> commands = controlCommandMapper.selectList(Wrappers.lambdaQuery(GisControlCommand.class)
            .eq(GisControlCommand::getDeviceId, device.getDeviceId())
            .eq(GisControlCommand::getActionCode, bo.getActionCode()));
        if (commands.isEmpty()) {
            throw new ServiceException("未配置设备SN与动作编码对应的执行指令");
        }
        if (commands.size() > 1) {
            throw new ServiceException("设备SN与动作编码对应的执行指令不唯一");
        }
        GisControlCommand command = commands.get(0);
        if (!GisControlAuthStatusEnum.PASSED.getCode().equals(command.getAuthStatus())) {
            throw new ServiceException("指令未认证通过，禁止执行");
        }
        GisMqttCommandPublisher commandPublisher = commandPublisherProvider == null
            ? null : commandPublisherProvider.getIfAvailable();
        if (actionResolver == null || controlAdapterRegistry == null || commandPublisher == null) {
            throw new ServiceException("设备控制动作配置能力未启用");
        }
        GisDeviceControlActionVo action = actionResolver.resolve(device, bo.getActionCode());
        if (controlCommandOutboxMapper.selectActiveStateConfirmationByDeviceId(device.getDeviceId()) != null) {
            throw new ServiceException("同一设备存在等待状态确认的指令，请勿并发执行");
        }
        if ("0".equals(action.getStateConfirmationRequired())
            && StringUtils.isBlank(action.getStateConfirmationAdapterCode())) {
            throw new ServiceException("状态确认适配器编码不能为空");
        }
        String actionParams = StringUtils.isNotBlank(bo.getActionParams()) ? bo.getActionParams()
            : command.getActionParams();
        if (actionParameterValidator != null) {
            actionParameterValidator.validate(action, actionParams);
        }
        String messageId = UUID.randomUUID().toString();
        GisDeviceControlRequest request = controlAdapterRegistry.prepare(action.getAdapterCode(), device, action,
            actionParams, messageId);
        if (StringUtils.isBlank(request.endpoint()) || StringUtils.isBlank(request.requestPayload())) {
            throw new ServiceException("控制动作请求模板不完整: " + bo.getActionCode());
        }
        GisControlCommandOutbox outbox = new GisControlCommandOutbox();
        outbox.setCommandId(command.getCommandId());
        outbox.setDeviceId(device.getDeviceId());
        outbox.setProtocolType(device.getProtocolType());
        outbox.setAdapterCode(action.getAdapterCode());
        outbox.setActionConfigId(action.getActionConfigId());
        outbox.setActionCode(action.getActionCode());
        outbox.setReplyRule(action.getReplyRule());
        outbox.setStateConfirmationRequired(action.getStateConfirmationRequired());
        outbox.setStateConfirmationAdapterCode(action.getStateConfirmationAdapterCode());
        outbox.setAccessConfigId(device.getAccessConfigId());
        outbox.setAuthStatus(command.getAuthStatus());
        outbox.setMessageId(messageId);
        outbox.setCorrelationId(messageId);
        outbox.setEndpoint(request.endpoint());
        outbox.setRequestMeta(request.requestMeta());
        outbox.setRequestPayload(request.requestPayload());
        outbox.setTopic(request.endpoint());
        outbox.setPayload(request.requestPayload());
        outbox.setQos(1);
        outbox.setExecuteStatus(GisControlOutboxStatusEnum.PENDING.getCode());
        outbox.setRetryCount(0);
        outbox.setTimeoutTime(LocalDateTime.now().plusSeconds(EXECUTE_WAIT_SECONDS));
        // 同步执行不开启事务：等待回执期间不能让Outbox行锁被本事务持有，否则回执消费者无法更新。
        controlCommandOutboxMapper.insert(outbox);
        boolean published = commandPublisher.publish(outbox);
        if (!published) {
            throw new ServiceException("执行指令发布失败: " + outbox.getLastError());
        }
        GisControlCommandReplyVo reply = replyWaiter == null
            ? null : replyWaiter.awaitReply(messageId, EXECUTE_WAIT_SECONDS);
        if (reply == null) {
            markExecuteTimeout(command, outbox);
            throw new ServiceException("执行指令超时");
        }
        if (GisControlExecuteStatusEnum.REPLIED.getCode().equals(reply.getExecuteStatus())) {
            GisControlCommandExecuteResultVo finalResult = replyWaiter == null
                ? null : replyWaiter.awaitFinal(messageId, EXECUTE_WAIT_SECONDS);
            if (finalResult == null) {
                markExecuteTimeout(command, outbox);
                throw new ServiceException("执行指令状态确认超时");
            }
            if (!Boolean.TRUE.equals(finalResult.getSuccess())) {
                throw new ServiceException("执行指令失败: " + finalResult.getReason());
            }
            GisControlCommandExecuteResultVo result = new GisControlCommandExecuteResultVo();
            result.setSuccess(true);
            result.setMessageId(finalResult.getMessageId());
            result.setExecuteStatus(finalResult.getExecuteStatus());
            result.setReason(finalResult.getReason());
            result.setReplyPayload(reply.getPayload());
            result.setReplyTime(reply.getReplyTime());
            return result;
        }
        if (!StringUtils.equals(reply.getExecuteStatus(), GisControlExecuteStatusEnum.SUCCESS.getCode())) {
            throw new ServiceException("执行指令失败: " + reply.getReason());
        }
        GisControlCommandExecuteResultVo result = new GisControlCommandExecuteResultVo();
        result.setSuccess(true);
        result.setMessageId(reply.getMessageId());
        result.setExecuteStatus(reply.getExecuteStatus());
        result.setReason(reply.getReason());
        result.setReplyPayload(reply.getPayload());
        result.setReplyTime(reply.getReplyTime());
        return result;
    }

    /**
     * 同步执行超时时回写指令与Outbox超时状态。
     *
     * @param command 控制指令
     * @param outbox 本次执行Outbox记录
     */
    private void markExecuteTimeout(GisControlCommand command, GisControlCommandOutbox outbox) {
        int rows = controlCommandOutboxMapper.markTimedOutIfActive(outbox.getOutboxId(), "执行指令超时");
        if (rows == 0) {
            return;
        }
        GisControlCommand commandUpdate = new GisControlCommand();
        commandUpdate.setCommandId(command.getCommandId());
        commandUpdate.setExecuteStatus(GisControlExecuteStatusEnum.TIMEOUT.getCode());
        commandUpdate.setExecuteResult("执行指令超时");
        commandUpdate.setFeedbackTime(LocalDateTime.now());
        controlCommandMapper.updateById(commandUpdate);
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
        GisControlCommandOutbox outboxUpdate = new GisControlCommandOutbox();
        outboxUpdate.setExecuteStatus(GisControlOutboxStatusEnum.CANCELED.getCode());
        if (controlCommandOutboxMapper != null) {
            controlCommandOutboxMapper.update(outboxUpdate, Wrappers.lambdaUpdate(GisControlCommandOutbox.class)
                .eq(GisControlCommandOutbox::getCommandId, commandId)
                .eq(GisControlCommandOutbox::getExecuteStatus,
                    GisControlOutboxStatusEnum.PENDING.getCode()));
        }
        return controlCommandMapper.updateById(update) > 0;
    }

    /**
     * 撤销指定执行日志（Outbox）记录。
     *
     * @param outboxId 执行日志ID
     * @return 是否撤销成功
     */
    @Override
    public Boolean cancelOutbox(Long outboxId) {
        if (outboxId == null) {
            throw new ServiceException("执行日志ID不能为空");
        }
        GisControlCommandOutbox outbox = controlCommandOutboxMapper.selectById(outboxId);
        if (outbox == null) {
            throw new ServiceException("执行日志不存在");
        }
        if (!GisControlOutboxStatusEnum.PENDING.getCode().equals(outbox.getExecuteStatus())
            && !GisControlOutboxStatusEnum.SENT.getCode().equals(outbox.getExecuteStatus())) {
            throw new ServiceException("仅待发布或已发布未完成的执行允许撤销");
        }
        GisControlCommandOutbox outboxUpdate = new GisControlCommandOutbox();
        outboxUpdate.setOutboxId(outboxId);
        outboxUpdate.setExecuteStatus(GisControlOutboxStatusEnum.CANCELED.getCode());
        outboxUpdate.setLastError("操作撤销");
        controlCommandOutboxMapper.updateById(outboxUpdate);
        if (controlCommandOutboxMapper.selectActiveByCommandId(outbox.getCommandId()) == null) {
            GisControlCommand command = controlCommandMapper.selectById(outbox.getCommandId());
            if (command != null && !isTerminal(command.getExecuteStatus())) {
                GisControlCommand commandUpdate = new GisControlCommand();
                commandUpdate.setCommandId(command.getCommandId());
                commandUpdate.setExecuteStatus(GisControlExecuteStatusEnum.CANCELED.getCode());
                commandUpdate.setFeedbackTime(LocalDateTime.now());
                controlCommandMapper.updateById(commandUpdate);
            }
        }
        return true;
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
        if (StringUtils.isBlank(entity.getActionCode()) && StringUtils.isBlank(entity.getCommandType())) {
            throw new ServiceException("控制动作编码不能为空");
        }
        if (controlCommandMapper.existsByCommandCode(entity.getCommandCode(), entity.getCommandId())) {
            throw new ServiceException("远程控制指令编号已存在");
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
        return "CTRL" + System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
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
        vo.setActionCode(command.getActionCode());
        vo.setActionParams(command.getActionParams());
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

    /**
     * 批量回填控制指令关联设备名称、设备SN与动作名称。
     *
     * @param records 控制指令列表
     */
    private void enrichDeviceInfo(List<GisControlCommandVo> records) {
        if (records == null || records.isEmpty() || monitorDeviceMapper == null) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisControlCommandVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds).stream()
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, device -> device,
                (left, right) -> left));
        records.forEach(record -> {
            GisMonitorDeviceVo device = devices.get(record.getDeviceId());
            if (device != null) {
                record.setDeviceName(device.getDeviceName());
                record.setDeviceCode(device.getDeviceCode());
            }
        });
        enrichActionNames(records);
    }

    /**
     * 批量回填控制指令关联动作名称。
     *
     * @param records 控制指令列表
     */
    private void enrichActionNames(List<GisControlCommandVo> records) {
        if (deviceControlActionMapper == null) {
            return;
        }
        List<String> actionCodes = records.stream()
            .map(GisControlCommandVo::getActionCode)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (actionCodes.isEmpty()) {
            return;
        }
        Map<String, String> actionNames = deviceControlActionMapper.selectVoList(
                Wrappers.lambdaQuery(org.dromara.gis.domain.GisDeviceControlAction.class)
                    .in(org.dromara.gis.domain.GisDeviceControlAction::getActionCode, actionCodes))
            .stream()
            .collect(Collectors.toMap(GisDeviceControlActionVo::getActionCode,
                GisDeviceControlActionVo::getActionName, (left, right) -> left));
        records.forEach(record -> record.setActionName(actionNames.get(record.getActionCode())));
    }

    /**
     * 显式转换控制指令请求，避免服务单测依赖未初始化的静态转换器。
     *
     * @param bo 控制指令请求
     * @return 控制指令实体
     */
    private GisControlCommand toEntity(GisControlCommandBo bo) {
        if (bo == null) {
            return null;
        }
        GisControlCommand entity = new GisControlCommand();
        entity.setCommandId(bo.getCommandId());
        entity.setCommandCode(bo.getCommandCode());
        entity.setDeviceId(bo.getDeviceId());
        entity.setTargetType(bo.getTargetType());
        entity.setTargetId(bo.getTargetId());
        entity.setCommandType(bo.getCommandType());
        entity.setActionCode(bo.getActionCode());
        // 兼容字段 commandType 与 actionCode 保持一致，新增/修改只传 actionCode 时也满足非空约束。
        if (StringUtils.isBlank(entity.getCommandType()) && StringUtils.isNotBlank(entity.getActionCode())) {
            entity.setCommandType(entity.getActionCode());
        }
        entity.setActionParams(bo.getActionParams());
        entity.setCommandPayload(bo.getCommandPayload());
        entity.setRequestUserId(bo.getRequestUserId());
        entity.setRequestTime(bo.getRequestTime());
        entity.setAuthStatus(bo.getAuthStatus());
        entity.setExecuteStatus(bo.getExecuteStatus());
        entity.setExecuteResult(bo.getExecuteResult());
        entity.setFeedbackTime(bo.getFeedbackTime());
        entity.setRemark(bo.getRemark());
        return entity;
    }
}

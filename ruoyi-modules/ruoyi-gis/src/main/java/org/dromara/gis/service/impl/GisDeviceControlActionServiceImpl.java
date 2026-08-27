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
import org.dromara.gis.control.state.GisDeviceStateConfirmationAdapterRegistry;
import org.dromara.gis.control.state.GisStateConfirmationRuleEvaluator;
import org.dromara.gis.control.state.MetricExpressionStateConfirmationAdapter;
import org.dromara.gis.control.reply.GisControlReplyRuleEvaluator;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.bo.GisDeviceControlActionBo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.service.IGisDeviceControlActionService;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collection;
import java.util.List;

/**
 * GIS设备控制动作配置Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceControlActionServiceImpl implements IGisDeviceControlActionService {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final GisDeviceControlActionMapper actionMapper;
    private final GisDeviceStateConfirmationAdapterRegistry stateConfirmationAdapterRegistry;

    /** {@inheritDoc} */
    @Override
    public GisDeviceControlActionVo queryById(Long actionConfigId) {
        return actionMapper.selectVoById(actionConfigId);
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<GisDeviceControlActionVo> queryPageList(GisDeviceControlActionBo bo, PageQuery pageQuery) {
        Page<GisDeviceControlActionVo> result = actionMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /** {@inheritDoc} */
    @Override
    public List<GisDeviceControlActionVo> queryList(GisDeviceControlActionBo bo) {
        return actionMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建设备控制动作配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceControlAction> buildQueryWrapper(GisDeviceControlActionBo bo) {
        GisDeviceControlActionBo query = bo == null ? new GisDeviceControlActionBo() : bo;
        return Wrappers.lambdaQuery(GisDeviceControlAction.class)
            .like(StringUtils.isNotBlank(query.getActionCode()), GisDeviceControlAction::getActionCode, query.getActionCode())
            .like(StringUtils.isNotBlank(query.getActionName()), GisDeviceControlAction::getActionName, query.getActionName())
            .eq(StringUtils.isNotBlank(query.getAdapterCode()), GisDeviceControlAction::getAdapterCode, query.getAdapterCode())
            .eq(StringUtils.isNotBlank(query.getDeviceType()), GisDeviceControlAction::getDeviceType, query.getDeviceType())
            .eq(query.getDeviceId() != null, GisDeviceControlAction::getDeviceId, query.getDeviceId())
            .eq(query.getAccessConfigId() != null, GisDeviceControlAction::getAccessConfigId, query.getAccessConfigId())
            .eq(StringUtils.isNotBlank(query.getDeviceBrand()), GisDeviceControlAction::getDeviceBrand, query.getDeviceBrand())
            .eq(StringUtils.isNotBlank(query.getDeviceModel()), GisDeviceControlAction::getDeviceModel, query.getDeviceModel())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisDeviceControlAction::getStatus, query.getStatus())
            .orderByDesc(GisDeviceControlAction::getPriority)
            .orderByAsc(GisDeviceControlAction::getActionConfigId);
    }

    /** {@inheritDoc} */
    @Override
    public Boolean insertByBo(GisDeviceControlActionBo bo) {
        GisDeviceControlAction add = MapstructUtils.convert(bo, GisDeviceControlAction.class);
        validEntityBeforeSave(add);
        boolean flag = actionMapper.insert(add) > 0;
        if (flag) {
            bo.setActionConfigId(add.getActionConfigId());
        }
        return flag;
    }

    /** {@inheritDoc} */
    @Override
    public Boolean updateByBo(GisDeviceControlActionBo bo) {
        GisDeviceControlAction update = MapstructUtils.convert(bo, GisDeviceControlAction.class);
        validEntityBeforeSave(update);
        return actionMapper.updateById(update) > 0;
    }

    /** {@inheritDoc} */
    @Override
    public Boolean updateStatus(Long actionConfigId, String status) {
        GisValidationSupport.validStatus(status);
        GisDeviceControlAction update = new GisDeviceControlAction();
        update.setActionConfigId(actionConfigId);
        update.setStatus(status);
        return actionMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验设备控制动作配置。
     *
     * @param entity 设备控制动作配置
     */
    private void validEntityBeforeSave(GisDeviceControlAction entity) {
        if (entity == null) {
            throw new ServiceException("设备控制动作配置不能为空");
        }
        if (StringUtils.isBlank(entity.getActionCode())) {
            throw new ServiceException("控制动作编码不能为空");
        }
        if (actionMapper.existsByActionCode(entity.getActionCode(), entity.getActionConfigId())) {
            throw new ServiceException("控制动作编码已存在");
        }
        if (StringUtils.isBlank(entity.getActionName())) {
            throw new ServiceException("控制动作名称不能为空");
        }
        if (StringUtils.isBlank(entity.getAdapterCode())) {
            throw new ServiceException("协议适配器编码不能为空");
        }
        if (StringUtils.isBlank(entity.getRequestTemplate())) {
            throw new ServiceException("请求载荷模板不能为空");
        }
        if (entity.getPriority() == null) {
            entity.setPriority(0);
        }
        if (entity.getTimeoutSeconds() != null && entity.getTimeoutSeconds() <= 0) {
            throw new ServiceException("超时时间必须大于0");
        }
        if (entity.getRetryCount() != null && entity.getRetryCount() < 0) {
            throw new ServiceException("重试次数不能小于0");
        }
        if (StringUtils.isBlank(entity.getStateConfirmationRequired())) {
            entity.setStateConfirmationRequired("1");
        }
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus("0");
        }
        validJson(entity.getParameterSchema(), "请求参数Schema");
        validJson(entity.getRequestMeta(), "请求元数据");
        validJson(entity.getReplyRule(), "回执规则");
        if (!GisControlReplyRuleEvaluator.validate(entity.getReplyRule())) {
            throw new ServiceException("回执规则格式不合法");
        }
        GisValidationSupport.validStatus(entity.getStateConfirmationRequired());
        if ("0".equals(entity.getStateConfirmationRequired())
            && StringUtils.isBlank(entity.getStateConfirmationAdapterCode())) {
            throw new ServiceException("状态确认适配器编码不能为空");
        }
        if ("0".equals(entity.getStateConfirmationRequired())
            && StringUtils.isNotBlank(entity.getStateConfirmationAdapterCode())) {
            stateConfirmationAdapterRegistry.getRequired(entity.getStateConfirmationAdapterCode());
        }
        if ("0".equals(entity.getStateConfirmationRequired())
            && MetricExpressionStateConfirmationAdapter.CODE.equals(entity.getStateConfirmationAdapterCode())
            && !GisStateConfirmationRuleEvaluator.validate(entity.getStateConfirmationRule())) {
            throw new ServiceException("状态确认规则表达式格式不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 校验可选JSON配置。
     *
     * @param content JSON内容
     * @param fieldName 字段名称
     */
    private void validJson(String content, String fieldName) {
        if (StringUtils.isBlank(content)) {
            return;
        }
        try {
            JSON_MAPPER.readTree(content);
        } catch (RuntimeException e) {
            throw new ServiceException(fieldName + "必须是合法JSON");
        }
    }

    /** {@inheritDoc} */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return actionMapper.deleteByIds(ids) > 0;
    }
}

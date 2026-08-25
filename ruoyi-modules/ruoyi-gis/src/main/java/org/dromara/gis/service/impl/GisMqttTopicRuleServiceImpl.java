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
import org.dromara.gis.domain.GisMqttTopicRule;
import org.dromara.gis.domain.bo.GisMqttTopicRuleBo;
import org.dromara.gis.domain.vo.GisMqttTopicRuleVo;
import org.dromara.gis.enums.GisMqttMessageTypeEnum;
import org.dromara.gis.mapper.GisMqttTopicRuleMapper;
import org.dromara.gis.mqtt.router.GisMqttTopicMatcher;
import org.dromara.gis.service.IGisMqttTopicRuleService;
import org.dromara.gis.service.cache.GisMqttTopicRuleCacheService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS MQTT Topic规则Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMqttTopicRuleServiceImpl implements IGisMqttTopicRuleService {

    private final GisMqttTopicRuleMapper topicRuleMapper;
    private final GisMqttTopicRuleCacheService topicRuleCacheService;

    /** {@inheritDoc} */
    @Override
    public GisMqttTopicRuleVo queryById(Long ruleId) {
        return topicRuleMapper.selectVoById(ruleId);
    }

    /** {@inheritDoc} */
    @Override
    public PageResult<GisMqttTopicRuleVo> queryPageList(GisMqttTopicRuleBo bo, PageQuery pageQuery) {
        Page<GisMqttTopicRuleVo> result = topicRuleMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /** {@inheritDoc} */
    @Override
    public List<GisMqttTopicRuleVo> queryList(GisMqttTopicRuleBo bo) {
        return topicRuleMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建MQTT Topic规则查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMqttTopicRule> buildQueryWrapper(GisMqttTopicRuleBo bo) {
        GisMqttTopicRuleBo query = bo == null ? new GisMqttTopicRuleBo() : bo;
        return Wrappers.lambdaQuery(GisMqttTopicRule.class)
            .like(StringUtils.isNotBlank(query.getRuleName()), GisMqttTopicRule::getRuleName, query.getRuleName())
            .like(StringUtils.isNotBlank(query.getTopicTemplate()), GisMqttTopicRule::getTopicTemplate, query.getTopicTemplate())
            .eq(StringUtils.isNotBlank(query.getMessageType()), GisMqttTopicRule::getMessageType, query.getMessageType())
            .eq(StringUtils.isNotBlank(query.getAdapterCode()), GisMqttTopicRule::getAdapterCode, query.getAdapterCode())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisMqttTopicRule::getStatus, query.getStatus())
            .orderByAsc(GisMqttTopicRule::getPriority)
            .orderByAsc(GisMqttTopicRule::getRuleId);
    }

    /** {@inheritDoc} */
    @Override
    public Boolean insertByBo(GisMqttTopicRuleBo bo) {
        GisMqttTopicRule add = MapstructUtils.convert(bo, GisMqttTopicRule.class);
        validEntityBeforeSave(add);
        boolean flag = topicRuleMapper.insert(add) > 0;
        if (flag) {
            bo.setRuleId(add.getRuleId());
            topicRuleCacheService.clearAll();
        }
        return flag;
    }

    /** {@inheritDoc} */
    @Override
    public Boolean updateByBo(GisMqttTopicRuleBo bo) {
        GisMqttTopicRule update = MapstructUtils.convert(bo, GisMqttTopicRule.class);
        validEntityBeforeSave(update);
        boolean flag = topicRuleMapper.updateById(update) > 0;
        if (flag) {
            topicRuleCacheService.clearAll();
        }
        return flag;
    }

    /** {@inheritDoc} */
    @Override
    public Boolean updateStatus(Long ruleId, String status) {
        GisValidationSupport.validStatus(status);
        GisMqttTopicRule update = new GisMqttTopicRule();
        update.setRuleId(ruleId);
        update.setStatus(status);
        boolean flag = topicRuleMapper.updateById(update) > 0;
        if (flag) {
            topicRuleCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 保存前校验MQTT Topic规则。
     *
     * @param entity MQTT Topic规则
     */
    private void validEntityBeforeSave(GisMqttTopicRule entity) {
        if (entity == null) {
            throw new ServiceException("MQTT Topic规则不能为空");
        }
        if (StringUtils.isBlank(entity.getRuleName())) {
            throw new ServiceException("规则名称不能为空");
        }
        if (StringUtils.isBlank(entity.getTopicTemplate())) {
            throw new ServiceException("Topic模板不能为空");
        }
        if (StringUtils.isBlank(entity.getMessageType())) {
            throw new ServiceException("消息类型不能为空");
        }
        if (!GisMqttMessageTypeEnum.isValid(entity.getMessageType())) {
            throw new ServiceException("消息类型不合法");
        }
        if (StringUtils.isBlank(entity.getAdapterCode())) {
            throw new ServiceException("适配器编码不能为空");
        }
        try {
            new GisMqttTopicMatcher(List.of(new GisMqttTopicMatcher.Rule(
                entity.getTopicTemplate(), entity.getMessageType(), entity.getAdapterCode())));
        } catch (IllegalArgumentException e) {
            throw new ServiceException(e.getMessage());
        }
        if (entity.getPriority() == null) {
            entity.setPriority(100);
        }
        if (StringUtils.isBlank(entity.getStatus())) {
            entity.setStatus("0");
        }
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /** {@inheritDoc} */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        boolean flag = topicRuleMapper.deleteByIds(ids) > 0;
        if (flag) {
            topicRuleCacheService.clearAll();
        }
        return flag;
    }
}

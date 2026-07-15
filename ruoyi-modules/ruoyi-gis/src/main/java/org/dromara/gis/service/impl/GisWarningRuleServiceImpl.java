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
import org.dromara.gis.domain.GisWarningRule;
import org.dromara.gis.domain.bo.GisWarningRuleBo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningLevelEnum;
import org.dromara.gis.enums.GisWarningTypeEnum;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisWarningRuleService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * GIS预警规则Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningRuleServiceImpl implements IGisWarningRuleService {

    private final GisWarningRuleMapper ruleMapper;

    @Override
    public GisWarningRuleVo queryById(Long ruleId) {
        return ruleMapper.selectVoById(ruleId);
    }

    @Override
    public PageResult<GisWarningRuleVo> queryPageList(GisWarningRuleBo bo, PageQuery pageQuery) {
        Page<GisWarningRuleVo> result = ruleMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisWarningRuleVo> queryList(GisWarningRuleBo bo) {
        return ruleMapper.selectVoList(buildQueryWrapper(bo));
    }

    private LambdaQueryWrapper<GisWarningRule> buildQueryWrapper(GisWarningRuleBo bo) {
        GisWarningRuleBo query = bo == null ? new GisWarningRuleBo() : bo;
        return Wrappers.lambdaQuery(GisWarningRule.class)
            .like(StringUtils.isNotBlank(query.getRuleName()), GisWarningRule::getRuleName, query.getRuleName())
            .eq(StringUtils.isNotBlank(query.getRuleCode()), GisWarningRule::getRuleCode, query.getRuleCode())
            .eq(StringUtils.isNotBlank(query.getDeviceType()), GisWarningRule::getDeviceType, query.getDeviceType())
            .eq(StringUtils.isNotBlank(query.getMetricCode()), GisWarningRule::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getWarningLevel()), GisWarningRule::getWarningLevel, query.getWarningLevel())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisWarningRule::getStatus, query.getStatus())
            .orderByAsc(GisWarningRule::getRuleId);
    }

    @Override
    public Boolean insertByBo(GisWarningRuleBo bo) {
        GisWarningRule add = MapstructUtils.convert(bo, GisWarningRule.class);
        validEntityBeforeSave(add);
        boolean flag = ruleMapper.insert(add) > 0;
        if (flag) {
            bo.setRuleId(add.getRuleId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(GisWarningRuleBo bo) {
        GisWarningRule update = MapstructUtils.convert(bo, GisWarningRule.class);
        validEntityBeforeSave(update);
        return ruleMapper.updateById(update) > 0;
    }

    @Override
    public Boolean updateStatus(Long ruleId, String status) {
        GisValidationSupport.validStatus(status);
        GisWarningRule update = new GisWarningRule();
        update.setRuleId(ruleId);
        update.setStatus(status);
        return ruleMapper.updateById(update) > 0;
    }

    private void validEntityBeforeSave(GisWarningRule entity) {
        if (entity == null) {
            throw new ServiceException("预警规则不能为空");
        }
        if (StringUtils.isBlank(entity.getRuleName())) {
            throw new ServiceException("规则名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getRuleCode()) && ruleMapper.existsByRuleCode(entity.getRuleCode(), entity.getRuleId())) {
            throw new ServiceException("规则编号已存在");
        }
        if (!GisWarningConditionTypeEnum.isValid(entity.getConditionType())) {
            throw new ServiceException("预警条件类型不合法");
        }
        if (!GisWarningLevelEnum.isValid(entity.getWarningLevel())) {
            throw new ServiceException("预警等级不合法");
        }
        if (!GisWarningTypeEnum.isValid(entity.getWarningType())) {
            throw new ServiceException("预警类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return ruleMapper.deleteByIds(ids) > 0;
    }
}

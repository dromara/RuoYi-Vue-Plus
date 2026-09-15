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
import org.dromara.gis.enums.GisWarningRuleScopeEnum;
import org.dromara.gis.enums.GisWarningTypeEnum;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisWarningRuleService;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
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
    private final GisWarningRuleCacheService ruleCacheService;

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
            .eq(StringUtils.isNotBlank(query.getRuleScope()), GisWarningRule::getRuleScope, query.getRuleScope())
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
            ruleCacheService.clearAll();
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(GisWarningRuleBo bo) {
        GisWarningRule update = MapstructUtils.convert(bo, GisWarningRule.class);
        validEntityBeforeSave(update);
        boolean flag = ruleMapper.updateById(update) > 0;
        if (flag) {
            ruleCacheService.clearAll();
        }
        return flag;
    }

    @Override
    public Boolean updateStatus(Long ruleId, String status) {
        GisValidationSupport.validStatus(status);
        GisWarningRule update = new GisWarningRule();
        update.setRuleId(ruleId);
        update.setStatus(status);
        boolean flag = ruleMapper.updateById(update) > 0;
        if (flag) {
            ruleCacheService.clearAll();
        }
        return flag;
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
        if (StringUtils.isBlank(entity.getRuleScope())) {
            entity.setRuleScope(GisWarningRuleScopeEnum.METRIC_DATA.getCode());
        }
        if (!GisWarningRuleScopeEnum.isValid(entity.getRuleScope())) {
            throw new ServiceException("预警规则范围不合法");
        }
        if (GisWarningRuleScopeEnum.METRIC_DATA.getCode().equals(entity.getRuleScope())
            && StringUtils.isBlank(entity.getMetricCode())) {
            throw new ServiceException("指标数据预警规则必须选择指标编码");
        }
        if (GisWarningRuleScopeEnum.DEVICE_STATUS.getCode().equals(entity.getRuleScope())) {
            entity.setMetricCode(null);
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
        validConditionFields(entity);
        GisValidationSupport.validStatus(entity.getStatus());
    }

    /**
     * 校验并清理条件类型关联字段。
     *
     * @param entity 预警规则
     */
    private void validConditionFields(GisWarningRule entity) {
        switch (entity.getConditionType()) {
            case "GT", "LT" -> {
                if (entity.getThresholdValue() == null) {
                    throw new ServiceException("当前条件类型必须填写阈值");
                }
                entity.setThresholdMin(null);
                entity.setThresholdMax(null);
                entity.setDurationMinutes(null);
            }
            case "OUT_OF_RANGE" -> {
                if (entity.getThresholdMin() == null || entity.getThresholdMax() == null) {
                    throw new ServiceException("区间外条件必须填写最小阈值和最大阈值");
                }
                entity.setThresholdValue(null);
                entity.setDurationMinutes(null);
            }
            case "CONTINUOUS_EXCEEDED", "DURATION_EXCEEDED" -> {
                if (entity.getThresholdValue() == null) {
                    throw new ServiceException("当前条件类型必须填写阈值");
                }
                if (entity.getDurationMinutes() == null || entity.getDurationMinutes() <= 0) {
                    throw new ServiceException("当前条件类型必须填写大于0的持续分钟");
                }
                entity.setThresholdMin(null);
                entity.setThresholdMax(null);
            }
            case "CONTINUOUS_RISING" -> {
                if (entity.getDurationMinutes() == null || entity.getDurationMinutes() <= 0) {
                    throw new ServiceException("连续上升规则必须填写大于0的持续分钟");
                }
                if (entity.getRiseValue() == null || entity.getRiseValue() <= 0) {
                    throw new ServiceException("连续上升规则必须填写大于0的最小升幅");
                }
                entity.setThresholdMin(null);
                entity.setThresholdMax(null);
            }
            case "OFFLINE" -> {
                if (entity.getDurationMinutes() == null || entity.getDurationMinutes() <= 0) {
                    throw new ServiceException("设备离线规则必须填写大于0的持续分钟");
                }
                entity.setThresholdValue(null);
                entity.setThresholdMin(null);
                entity.setThresholdMax(null);
            }
            case "FAULT", "DATA_ABNORMAL" -> {
                entity.setThresholdValue(null);
                entity.setThresholdMin(null);
                entity.setThresholdMax(null);
                entity.setDurationMinutes(null);
            }
            default -> {
            }
        }
    }

    /**
     * 删除预警规则。
     *
     * <p>物理删除：{@link GisWarningRule} 上没有 {@code @TableLogic}，
     * {@code deleteByIds} 直接发 DELETE。删除后必须清缓存，否则判定链还会按
     * 旧规则继续报警——缓存是按整表缓存的，漏清就等于规则没删。</p>
     *
     * @param ids 规则ID集合
     * @param isValid 逻辑删除标志，预警规则不使用（保留签名以兼容基类用法）
     * @return true 表示删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        boolean flag = ruleMapper.deleteByIds(ids) > 0;
        if (flag) {
            ruleCacheService.clearAll();
        }
        return flag;
    }
}

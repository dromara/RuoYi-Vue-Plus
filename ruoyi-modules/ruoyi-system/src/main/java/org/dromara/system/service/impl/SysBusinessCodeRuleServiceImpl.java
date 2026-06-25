package org.dromara.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.system.domain.SysBusinessCodeRule;
import org.dromara.system.domain.SysBusinessCodeSegment;
import org.dromara.system.domain.SysBusinessCodeSequence;
import org.dromara.system.domain.SysBusinessCodeSequenceGap;
import org.dromara.system.domain.bo.SysBusinessCodeGenerateBo;
import org.dromara.system.domain.bo.SysBusinessCodePreviewBo;
import org.dromara.system.domain.bo.SysBusinessCodeRuleBo;
import org.dromara.system.domain.bo.SysBusinessCodeSegmentBo;
import org.dromara.system.domain.vo.SysBusinessCodeRuleVo;
import org.dromara.system.domain.vo.SysBusinessCodeSegmentVo;
import org.dromara.system.enums.SysBusinessCodeDateFormatEnum;
import org.dromara.system.enums.SysBusinessCodeSegmentTypeEnum;
import org.dromara.system.mapper.SysBusinessCodeRuleMapper;
import org.dromara.system.mapper.SysBusinessCodeSegmentMapper;
import org.dromara.system.mapper.SysBusinessCodeSequenceGapMapper;
import org.dromara.system.mapper.SysBusinessCodeSequenceMapper;
import org.dromara.system.service.ISysBusinessCodeRuleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 系统业务编码规则服务实现。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class SysBusinessCodeRuleServiceImpl implements ISysBusinessCodeRuleService {

    private static final String DEFAULT_SEPARATOR = "-";

    private static final String DEFAULT_SEQUENCE_KEY = "DEFAULT";

    private static final String RANDOM_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private final SysBusinessCodeRuleMapper ruleMapper;

    private final SysBusinessCodeSegmentMapper segmentMapper;

    private final SysBusinessCodeSequenceMapper sequenceMapper;

    private final SysBusinessCodeSequenceGapMapper sequenceGapMapper;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 查询业务编码规则详情。
     *
     * @param ruleId 规则ID
     * @return 规则详情
     */
    @Override
    public SysBusinessCodeRuleVo queryById(Long ruleId) {
        SysBusinessCodeRuleVo rule = ruleMapper.selectVoById(ruleId);
        fillSegments(rule);
        return rule;
    }

    /**
     * 分页查询业务编码规则。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    @Override
    public PageResult<SysBusinessCodeRuleVo> queryPageList(SysBusinessCodeRuleBo bo, PageQuery pageQuery) {
        Page<SysBusinessCodeRuleVo> page = ruleMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        page.getRecords().forEach(this::fillSegments);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    /**
     * 查询业务编码规则列表。
     *
     * @param bo 查询条件
     * @return 规则列表
     */
    @Override
    public List<SysBusinessCodeRuleVo> queryList(SysBusinessCodeRuleBo bo) {
        List<SysBusinessCodeRuleVo> list = ruleMapper.selectVoList(buildQueryWrapper(bo));
        list.forEach(this::fillSegments);
        return list;
    }

    /**
     * 构建查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<SysBusinessCodeRule> buildQueryWrapper(SysBusinessCodeRuleBo bo) {
        SysBusinessCodeRuleBo query = bo == null ? new SysBusinessCodeRuleBo() : bo;
        Map<String, Object> params = query.getParams();
        return QueryBuilder.lambda(SysBusinessCodeRule.class)
            .likeIfText(SysBusinessCodeRule::getBusinessType, query.getBusinessType())
            .likeIfText(SysBusinessCodeRule::getRuleCode, query.getRuleCode())
            .likeIfText(SysBusinessCodeRule::getRuleName, query.getRuleName())
            .eqIfText(SysBusinessCodeRule::getStatus, query.getStatus())
            .betweenParams(SysBusinessCodeRule::getCreateTime, params, "beginTime", "endTime")
            .orderByDesc(SysBusinessCodeRule::getUpdateTime)
            .orderByDesc(SysBusinessCodeRule::getRuleId)
            .build();
    }

    /**
     * 新增业务编码规则。
     *
     * @param bo 规则
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(SysBusinessCodeRuleBo bo) {
        fillRuleDefaults(bo);
        validateRule(bo);
        validEntityBeforeSave(bo);
        SysBusinessCodeRule entity = MapstructUtils.convert(bo, SysBusinessCodeRule.class);
        boolean result = ruleMapper.insert(entity) > 0;
        if (result && bo != null) {
            bo.setRuleId(entity.getRuleId());
            saveSegments(entity.getRuleId(), bo.getSegments());
        }
        return result;
    }

    /**
     * 修改业务编码规则。
     *
     * @param bo 规则
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(SysBusinessCodeRuleBo bo) {
        fillRuleDefaults(bo);
        validateRule(bo);
        validEntityBeforeSave(bo);
        SysBusinessCodeRule entity = MapstructUtils.convert(bo, SysBusinessCodeRule.class);
        boolean result = ruleMapper.updateById(entity) > 0;
        if (result) {
            segmentMapper.delete(Wrappers.lambdaQuery(SysBusinessCodeSegment.class)
                .eq(SysBusinessCodeSegment::getRuleId, entity.getRuleId()));
            saveSegments(entity.getRuleId(), bo.getSegments());
        }
        return result;
    }

    /**
     * 修改业务编码规则状态。
     *
     * @param ruleId 规则ID
     * @param status 状态
     * @return 是否成功
     */
    @Override
    public Boolean updateStatus(Long ruleId, String status) {
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new ServiceException("使用状态不正确");
        }
        SysBusinessCodeRule entity = new SysBusinessCodeRule();
        entity.setRuleId(ruleId);
        entity.setStatus(status);
        return ruleMapper.updateById(entity) > 0;
    }

    /**
     * 删除业务编码规则。
     *
     * @param ids     规则ID集合
     * @param isValid 是否校验
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        ids.forEach(id -> {
            segmentMapper.delete(Wrappers.lambdaQuery(SysBusinessCodeSegment.class)
                .eq(SysBusinessCodeSegment::getRuleId, id));
            sequenceMapper.delete(Wrappers.lambdaQuery(SysBusinessCodeSequence.class)
                .eq(SysBusinessCodeSequence::getRuleId, id));
            sequenceGapMapper.delete(Wrappers.lambdaQuery(SysBusinessCodeSequenceGap.class)
                .eq(SysBusinessCodeSequenceGap::getRuleId, id));
        });
        return ruleMapper.deleteByIds(ids) > 0;
    }

    /**
     * 通过业务类型预览编码。
     *
     * @param businessType 业务类型
     * @param fieldValues  业务字段值
     * @return 编码示例
     */
    @Override
    public String previewCode(String businessType, Map<String, Object> fieldValues) {
        SysBusinessCodePreviewBo bo = new SysBusinessCodePreviewBo();
        bo.setBusinessType(businessType);
        bo.setFieldValues(fieldValues);
        return previewCode(bo);
    }

    /**
     * 通过业务类型正式取号。
     *
     * @param businessType 业务类型
     * @param fieldValues  业务字段值
     * @return 业务编码
     */
    @Override
    public String generateCode(String businessType, Map<String, Object> fieldValues) {
        SysBusinessCodeGenerateBo bo = new SysBusinessCodeGenerateBo();
        bo.setBusinessType(businessType);
        bo.setFieldValues(fieldValues);
        return generateCode(bo);
    }

    /**
     * 回收业务编码。
     *
     * @param businessType 业务类型
     * @param code         业务编码
     * @return 是否回收成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean recycleCode(String businessType, String code) {
        SysBusinessCodeRuleBo rule = loadRuleBoOrNull(businessType);
        if (rule == null || StringUtils.isBlank(code)) {
            return false;
        }
        fillRuleDefaults(rule);
        List<SysBusinessCodeSegmentBo> segments = normalizeSegments(rule.getSegments());
        SysBusinessCodeSegmentBo sequenceSegment = sequenceSegmentOrNull(segments);
        if (sequenceSegment == null || !SystemConstants.YES.equals(sequenceSegment.getGapFillEnabled())) {
            return false;
        }
        Long sequenceValue = extractSequenceValue(rule, segments, code);
        if (sequenceValue == null
            || sequenceGapMapper.existsByRuleIdAndSequenceValue(rule.getRuleId(), DEFAULT_SEQUENCE_KEY, sequenceValue)) {
            return false;
        }
        SysBusinessCodeSequenceGap gap = new SysBusinessCodeSequenceGap();
        gap.setRuleId(rule.getRuleId());
        gap.setSequenceKey(DEFAULT_SEQUENCE_KEY);
        gap.setSequenceValue(sequenceValue);
        return sequenceGapMapper.insert(gap) > 0;
    }

    /**
     * 预览业务编码。
     *
     * @param bo 预览请求
     * @return 编码示例
     */
    @Override
    public String previewCode(SysBusinessCodePreviewBo bo) {
        SysBusinessCodeRuleBo rule = bo == null ? null : bo.getRule();
        if (rule == null) {
            rule = loadRuleBoOrNull(bo == null ? null : bo.getBusinessType());
        }
        if (rule == null || !SystemConstants.NORMAL.equals(rule.getStatus())) {
            return null;
        }
        fillRuleDefaults(rule);
        return buildCode(rule, bo == null ? Map.of() : bo.getFieldValues(), false);
    }

    /**
     * 正式生成业务编码。
     *
     * @param bo 取号请求
     * @return 业务编码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateCode(SysBusinessCodeGenerateBo bo) {
        SysBusinessCodeRuleBo rule = loadRuleBoOrNull(bo == null ? null : bo.getBusinessType());
        if (rule == null || !SystemConstants.NORMAL.equals(rule.getStatus())) {
            return null;
        }
        return buildCode(rule, bo == null ? Map.of() : bo.getFieldValues(), true);
    }

    /**
     * 生成编码。
     *
     * @param rule            规则
     * @param fieldValues     业务字段值
     * @param advanceSequence 是否推进流水号
     * @return 编码
     */
    private String buildCode(SysBusinessCodeRuleBo rule, Map<String, Object> fieldValues, boolean advanceSequence) {
        validateRule(rule);
        List<SysBusinessCodeSegmentBo> segments = normalizeSegments(rule.getSegments());
        StringBuilder builder = new StringBuilder();
        for (SysBusinessCodeSegmentBo segment : segments) {
            if (segment.getSegmentOrder() != null && segment.getSegmentOrder() > 1) {
                builder.append(StringUtils.defaultIfBlank(segment.getCurSeparator(), rule.getDefaultSeparator()));
            }
            builder.append(resolveSegment(rule, segment, fieldValues == null ? Map.of() : fieldValues, advanceSequence));
        }
        return builder.toString();
    }

    /**
     * 解析单个编码段。
     *
     * @param rule            规则
     * @param segment         编码段
     * @param fieldValues     业务字段值
     * @param advanceSequence 是否推进流水号
     * @return 编码段值
     */
    private String resolveSegment(SysBusinessCodeRuleBo rule, SysBusinessCodeSegmentBo segment, Map<String, Object> fieldValues,
                                  boolean advanceSequence) {
        return switch (segment.getSegmentType()) {
            case "RANDOM" -> randomCode(segment.getRandomLength());
            case "CONSTANT" -> segment.getConstantValue();
            case "SYSTEM_DATE" -> DateTimeFormatter.ofPattern(segment.getDateFormat()).format(LocalDateTime.now());
            case "BUSINESS_FIELD" -> resolveField(segment.getFieldKey(), fieldValues);
            case "SEQUENCE" -> resolveSequence(rule, segment, advanceSequence);
            default -> throw new ServiceException("编码段类型不正确");
        };
    }

    /**
     * 解析业务字段段。
     *
     * @param fieldKey    字段名
     * @param fieldValues 字段值
     * @return 字段值字符串
     */
    private String resolveField(String fieldKey, Map<String, Object> fieldValues) {
        Object value = fieldValues.get(fieldKey);
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            throw new ServiceException("业务对象字段不能为空: " + fieldKey);
        }
        return String.valueOf(value);
    }

    /**
     * 解析流水号段。
     *
     * @param rule            规则
     * @param segment         流水号段
     * @param advanceSequence 是否推进流水号
     * @return 流水号
     */
    private String resolveSequence(SysBusinessCodeRuleBo rule, SysBusinessCodeSegmentBo segment, boolean advanceSequence) {
        Long gapValue = resolveGapSequenceValue(rule, segment, advanceSequence);
        if (gapValue != null) {
            return padSequence(gapValue, segment.getSequenceLength());
        }
        Long nextValue = segment.getSequenceStart();
        SysBusinessCodeSequence sequence = sequenceMapper.selectByRuleIdForUpdate(rule.getRuleId(), DEFAULT_SEQUENCE_KEY);
        if (sequence != null) {
            nextValue = sequence.getCurrentValue() + segment.getSequenceStep();
        }
        if (advanceSequence) {
            if (sequence == null) {
                sequence = new SysBusinessCodeSequence();
                sequence.setRuleId(rule.getRuleId());
                sequence.setSequenceKey(DEFAULT_SEQUENCE_KEY);
                sequence.setCurrentValue(nextValue);
                sequenceMapper.insert(sequence);
            } else {
                sequence.setCurrentValue(nextValue);
                sequenceMapper.updateById(sequence);
            }
        }
        return padSequence(nextValue, segment.getSequenceLength());
    }

    /**
     * 解析断号补偿流水值。
     *
     * @param rule            规则
     * @param segment         流水号段
     * @param advanceSequence 是否正式取号
     * @return 断号流水值
     */
    private Long resolveGapSequenceValue(SysBusinessCodeRuleBo rule, SysBusinessCodeSegmentBo segment, boolean advanceSequence) {
        if (!SystemConstants.YES.equals(segment.getGapFillEnabled())) {
            return null;
        }
        SysBusinessCodeSequenceGap gap = advanceSequence
            ? sequenceGapMapper.selectFirstByRuleIdForUpdate(rule.getRuleId(), DEFAULT_SEQUENCE_KEY)
            : sequenceGapMapper.selectOne(Wrappers.lambdaQuery(SysBusinessCodeSequenceGap.class)
                .eq(SysBusinessCodeSequenceGap::getRuleId, rule.getRuleId())
                .eq(SysBusinessCodeSequenceGap::getSequenceKey, DEFAULT_SEQUENCE_KEY)
                .orderByAsc(SysBusinessCodeSequenceGap::getSequenceValue)
                .last("limit 1"));
        if (gap == null) {
            return null;
        }
        if (advanceSequence) {
            sequenceGapMapper.deleteById(gap.getGapId());
        }
        return gap.getSequenceValue();
    }

    /**
     * 左侧补零格式化流水号。
     *
     * @param value  流水值
     * @param length 输出长度
     * @return 流水号
     */
    private String padSequence(Long value, Integer length) {
        String text = String.valueOf(value);
        if (text.length() >= length) {
            return text;
        }
        return "0".repeat(length - text.length()) + text;
    }

    /**
     * 生成随机码。
     *
     * @param length 随机码长度
     * @return 随机码
     */
    private String randomCode(Integer length) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            builder.append(RANDOM_CHARS.charAt(secureRandom.nextInt(RANDOM_CHARS.length())));
        }
        return builder.toString();
    }

    /**
     * 校验规则。
     *
     * @param rule 规则
     */
    private void validateRule(SysBusinessCodeRuleBo rule) {
        if (rule == null) {
            throw new ServiceException("编码规则不能为空");
        }
        if (StringUtils.isBlank(rule.getBusinessType())) {
            throw new ServiceException("业务类型不能为空");
        }
        if (StringUtils.isBlank(rule.getRuleCode())) {
            throw new ServiceException("规则编码不能为空");
        }
        List<SysBusinessCodeSegmentBo> segments = normalizeSegments(rule.getSegments());
        if (segments.isEmpty()) {
            throw new ServiceException("编码段不能为空");
        }
        long randomCount = segments.stream()
            .filter(segment -> SysBusinessCodeSegmentTypeEnum.RANDOM.getCode().equals(segment.getSegmentType()))
            .count();
        if (randomCount > 1) {
            throw new ServiceException("随机码段最多只能配置一个");
        }
        segments.forEach(this::validateSegment);
    }

    /**
     * 保存前校验编码规则。
     *
     * @param rule 规则
     */
    private void validEntityBeforeSave(SysBusinessCodeRuleBo rule) {
        if (ruleMapper.existsByRuleCode(rule.getRuleCode(), rule.getRuleId())) {
            throw new ServiceException("规则编码已存在");
        }
        if (ruleMapper.existsByBusinessType(rule.getBusinessType(), rule.getRuleId())) {
            throw new ServiceException("业务类型已存在");
        }
    }

    /**
     * 校验编码段。
     *
     * @param segment 编码段
     */
    private void validateSegment(SysBusinessCodeSegmentBo segment) {
        if (segment == null || StringUtils.isBlank(segment.getSegmentType())
            || !SysBusinessCodeSegmentTypeEnum.isValid(segment.getSegmentType())) {
            throw new ServiceException("编码段类型不正确");
        }
        switch (segment.getSegmentType()) {
            case "RANDOM" -> requirePositive(segment.getRandomLength(), "随机码长度不能为空");
            case "CONSTANT" -> {
                if (StringUtils.isBlank(segment.getConstantValue())) {
                    throw new ServiceException("常量值不能为空");
                }
            }
            case "SYSTEM_DATE" -> {
                if (StringUtils.isBlank(segment.getDateFormat())
                    || !SysBusinessCodeDateFormatEnum.isValid(segment.getDateFormat())) {
                    throw new ServiceException("日期格式不正确");
                }
            }
            case "BUSINESS_FIELD" -> {
                if (StringUtils.isBlank(segment.getFieldKey())) {
                    throw new ServiceException("业务对象字段名不能为空");
                }
            }
            case "SEQUENCE" -> {
                requirePositive(segment.getSequenceLength(), "流水号长度不能为空");
                requirePositive(segment.getSequenceStart(), "流水号起始值不能为空");
                requirePositive(segment.getSequenceStep(), "流水号步长不能为空");
            }
            default -> throw new ServiceException("编码段类型不正确");
        }
    }

    /**
     * 校验正整数。
     *
     * @param value   数值
     * @param message 错误消息
     */
    private void requirePositive(Number value, String message) {
        if (value == null || value.longValue() <= 0) {
            throw new ServiceException(message);
        }
    }

    /**
     * 归一化编码段顺序。
     *
     * @param segments 编码段
     * @return 编码段
     */
    private List<SysBusinessCodeSegmentBo> normalizeSegments(List<SysBusinessCodeSegmentBo> segments) {
        if (segments == null) {
            return List.of();
        }
        List<SysBusinessCodeSegmentBo> list = segments.stream()
            .sorted(Comparator.comparing(segment -> segment.getSegmentOrder() == null ? Integer.MAX_VALUE : segment.getSegmentOrder()))
            .toList();
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setSegmentOrder(i + 1);
        }
        return list;
    }

    /**
     * 查询第一个流水号段。
     *
     * @param segments 编码段
     * @return 流水号段
     */
    private SysBusinessCodeSegmentBo sequenceSegmentOrNull(List<SysBusinessCodeSegmentBo> segments) {
        return segments.stream()
            .filter(segment -> SysBusinessCodeSegmentTypeEnum.SEQUENCE.getCode().equals(segment.getSegmentType()))
            .findFirst()
            .orElse(null);
    }

    /**
     * 从业务编码中提取流水值。
     *
     * @param rule     规则
     * @param segments 编码段
     * @param code     业务编码
     * @return 流水值
     */
    private Long extractSequenceValue(SysBusinessCodeRuleBo rule, List<SysBusinessCodeSegmentBo> segments, String code) {
        StringBuilder regex = new StringBuilder("^");
        int sequenceGroupIndex = 0;
        int groupIndex = 0;
        for (SysBusinessCodeSegmentBo segment : segments) {
            if (segment.getSegmentOrder() != null && segment.getSegmentOrder() > 1) {
                regex.append(Pattern.quote(StringUtils.defaultIfBlank(segment.getCurSeparator(), rule.getDefaultSeparator())));
            }
            switch (segment.getSegmentType()) {
                case "RANDOM" -> regex.append("[A-Z0-9]{").append(segment.getRandomLength()).append('}');
                case "CONSTANT" -> regex.append(Pattern.quote(segment.getConstantValue()));
                case "SYSTEM_DATE" -> regex.append(dateFormatRegex(segment.getDateFormat()));
                case "BUSINESS_FIELD" -> regex.append(".+?");
                case "SEQUENCE" -> {
                    groupIndex++;
                    sequenceGroupIndex = groupIndex;
                    regex.append("(\\d+)");
                }
                default -> throw new ServiceException("编码段类型不正确");
            }
        }
        regex.append('$');
        Matcher matcher = Pattern.compile(regex.toString()).matcher(code);
        if (!matcher.matches() || sequenceGroupIndex == 0) {
            return null;
        }
        return Long.parseLong(matcher.group(sequenceGroupIndex));
    }

    /**
     * 将日期格式转换为编码匹配正则。
     *
     * @param dateFormat 日期格式
     * @return 日期正则
     */
    private String dateFormatRegex(String dateFormat) {
        StringBuilder regex = new StringBuilder();
        int index = 0;
        while (index < dateFormat.length()) {
            char current = dateFormat.charAt(index);
            int next = index + 1;
            while (next < dateFormat.length() && dateFormat.charAt(next) == current) {
                next++;
            }
            if (Character.isLetter(current)) {
                regex.append("\\d{").append(next - index).append('}');
            } else {
                regex.append(Pattern.quote(dateFormat.substring(index, next)));
            }
            index = next;
        }
        return regex.toString();
    }

    /**
     * 填充规则默认值。
     *
     * @param rule 规则
     */
    private void fillRuleDefaults(SysBusinessCodeRuleBo rule) {
        if (rule == null) {
            return;
        }
        if (StringUtils.isBlank(rule.getDefaultSeparator())) {
            rule.setDefaultSeparator(DEFAULT_SEPARATOR);
        }
        if (StringUtils.isBlank(rule.getShowOnAdd())) {
            rule.setShowOnAdd(SystemConstants.YES);
        }
        if (StringUtils.isBlank(rule.getAllowEdit())) {
            rule.setAllowEdit(SystemConstants.YES);
        }
        if (StringUtils.isBlank(rule.getStatus())) {
            rule.setStatus("0");
        }
    }

    /**
     * 保存编码段。
     *
     * @param ruleId   规则ID
     * @param segments 编码段
     */
    private void saveSegments(Long ruleId, List<SysBusinessCodeSegmentBo> segments) {
        for (SysBusinessCodeSegmentBo segmentBo : normalizeSegments(segments)) {
            segmentBo.setRuleId(ruleId);
            SysBusinessCodeSegment segment = MapstructUtils.convert(segmentBo, SysBusinessCodeSegment.class);
            segmentMapper.insert(segment);
        }
    }

    /**
     * 加载规则业务对象。
     *
     * @param businessType 业务类型
     * @return 规则业务对象
     */
    private SysBusinessCodeRuleBo loadRuleBo(String businessType) {
        if (StringUtils.isBlank(businessType)) {
            throw new ServiceException("业务类型不能为空");
        }
        SysBusinessCodeRuleVo rule = ruleMapper.selectOneVoByBusinessType(businessType);
        if (rule == null) {
            throw new ServiceException("编码规则不存在");
        }
        fillSegments(rule);
        SysBusinessCodeRuleBo bo = toRuleBo(rule);
        bo.setSegments(rule.getSegments().stream().map(this::toSegmentBo).toList());
        return bo;
    }

    /**
     * 加载规则业务对象，未配置时返回空。
     *
     * @param businessType 业务类型
     * @return 规则业务对象，未配置时为空
     */
    private SysBusinessCodeRuleBo loadRuleBoOrNull(String businessType) {
        if (StringUtils.isBlank(businessType)) {
            throw new ServiceException("业务类型不能为空");
        }
        SysBusinessCodeRuleVo rule = ruleMapper.selectOneVoByBusinessType(businessType);
        if (rule == null || !SystemConstants.NORMAL.equals(rule.getStatus())) {
            return null;
        }
        fillSegments(rule);
        SysBusinessCodeRuleBo bo = toRuleBo(rule);
        bo.setSegments(rule.getSegments().stream().map(this::toSegmentBo).toList());
        return bo;
    }

    /**
     * 转换编码规则业务对象。
     *
     * @param vo 规则视图对象
     * @return 规则业务对象
     */
    private SysBusinessCodeRuleBo toRuleBo(SysBusinessCodeRuleVo vo) {
        SysBusinessCodeRuleBo bo = new SysBusinessCodeRuleBo();
        bo.setRuleId(vo.getRuleId());
        bo.setBusinessType(vo.getBusinessType());
        bo.setRuleCode(vo.getRuleCode());
        bo.setRuleName(vo.getRuleName());
        bo.setDefaultSeparator(vo.getDefaultSeparator());
        bo.setShowOnAdd(vo.getShowOnAdd());
        bo.setAllowEdit(vo.getAllowEdit());
        bo.setStatus(vo.getStatus());
        bo.setRemark(vo.getRemark());
        return bo;
    }

    /**
     * 补齐编码段。
     *
     * @param rule 规则
     */
    private void fillSegments(SysBusinessCodeRuleVo rule) {
        if (rule == null || rule.getSegments() != null) {
            return;
        }
        rule.setSegments(segmentMapper.selectVoListByRuleId(rule.getRuleId()));
    }

    /**
     * 转换编码段业务对象。
     *
     * @param vo 编码段视图对象
     * @return 编码段业务对象
     */
    private SysBusinessCodeSegmentBo toSegmentBo(SysBusinessCodeSegmentVo vo) {
        SysBusinessCodeSegmentBo bo = new SysBusinessCodeSegmentBo();
        bo.setSegmentId(vo.getSegmentId());
        bo.setRuleId(vo.getRuleId());
        bo.setSegmentOrder(vo.getSegmentOrder());
        bo.setSegmentType(vo.getSegmentType());
        bo.setCurSeparator(vo.getCurSeparator());
        bo.setRandomLength(vo.getRandomLength());
        bo.setConstantValue(vo.getConstantValue());
        bo.setDateFormat(vo.getDateFormat());
        bo.setFieldKey(vo.getFieldKey());
        bo.setSequenceLength(vo.getSequenceLength());
        bo.setSequenceStart(vo.getSequenceStart());
        bo.setSequenceStep(vo.getSequenceStep());
        bo.setGapFillEnabled(vo.getGapFillEnabled());
        return bo;
    }
}

package org.dromara.system.service;

import org.dromara.common.core.exception.ServiceException;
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
import org.dromara.system.mapper.SysBusinessCodeRuleMapper;
import org.dromara.system.mapper.SysBusinessCodeSegmentMapper;
import org.dromara.system.mapper.SysBusinessCodeSequenceGapMapper;
import org.dromara.system.mapper.SysBusinessCodeSequenceMapper;
import org.dromara.system.service.impl.SysBusinessCodeRuleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 系统业务编码规则服务测试。
 *
 * @author Liu Hao
 */
@ExtendWith(MockitoExtension.class)
@Tag("local")
@Tag("dev")
class SysBusinessCodeRuleServiceImplTest {

    @Mock
    private SysBusinessCodeRuleMapper ruleMapper;

    @Mock
    private SysBusinessCodeSegmentMapper segmentMapper;

    @Mock
    private SysBusinessCodeSequenceMapper sequenceMapper;

    @Mock
    private SysBusinessCodeSequenceGapMapper sequenceGapMapper;

    private SysBusinessCodeRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysBusinessCodeRuleServiceImpl(ruleMapper, segmentMapper, sequenceMapper, sequenceGapMapper);
    }

    @Test
    void previewCodeUsesDraftSegmentsWithoutAdvancingSequence() {
        SysBusinessCodePreviewBo bo = previewBo("ENTERPRISE");
        bo.setRule(ruleBo("ENTERPRISE", "ENT_RULE", "企业编号", "-",
            List.of(constant(1, "ENT"), date(2, "yyyyMMdd"), sequence(3, 4, 1L, 1L))));

        String result = service.previewCode(bo);

        assertThat(result).startsWith("ENT-");
        assertThat(result).endsWith("-0001");
        verify(sequenceMapper, never()).insert(any(SysBusinessCodeSequence.class));
    }

    @Test
    void previewCodeUsesNextSequenceWithoutAdvancingSequence() {
        savedEnabledRule("POOL", List.of(constantVo(1, "POOL"), sequenceVo(2, 3, 5L, 2L)));
        when(sequenceMapper.selectByRuleIdForUpdate(1L, "DEFAULT")).thenReturn(sequenceState(1L, 7L));

        String result = service.previewCode(previewBo("POOL"));

        assertThat(result).isEqualTo("POOL-009");
        verify(sequenceMapper, never()).updateById(any(SysBusinessCodeSequence.class));
        verify(sequenceGapMapper, never()).deleteById(any());
    }

    @Test
    void validateRejectsMultipleRandomSegments() {
        SysBusinessCodeRuleBo bo = ruleBo("MARKER", "MARKER_RULE", "标注编号", "-",
            List.of(random(1, 4), random(2, 6)));

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("随机码段最多只能配置一个");
    }

    @Test
    void generateCodeRejectsMissingBusinessField() {
        savedEnabledRule("OUTFALL", List.of(constantVo(1, "OF"), fieldVo(2, "outfallCode")));

        SysBusinessCodeGenerateBo bo = new SysBusinessCodeGenerateBo();
        bo.setBusinessType("OUTFALL");
        bo.setFieldValues(Map.of());

        assertThatThrownBy(() -> service.generateCode(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("业务对象字段不能为空");
    }

    @Test
    void generateCodeReturnsNullWhenRuleDisabled() {
        savedRule("PIPELINE", "1", List.of(constantVo(1, "PL"), sequenceVo(2, 3, 1L, 1L)));

        SysBusinessCodeGenerateBo bo = generateBo("PIPELINE", Map.of());

        String result = service.generateCode(bo);

        assertThat(result).isNull();
        verify(sequenceMapper, never()).selectByRuleIdForUpdate(any(), any());
    }

    @Test
    void generateCodeReturnsNullWhenRuleMissing() {
        SysBusinessCodeGenerateBo bo = generateBo("enterprise", Map.of());

        String result = service.generateCode(bo);

        assertThat(result).isNull();
        verify(sequenceMapper, never()).selectByRuleIdForUpdate(any(), any());
    }

    @Test
    void previewCodeReturnsNullWhenRuleMissing() {
        SysBusinessCodePreviewBo bo = previewBo("enterprise");

        String result = service.previewCode(bo);

        assertThat(result).isNull();
        verify(sequenceMapper, never()).selectByRuleIdForUpdate(any(), any());
    }

    @Test
    void previewCodeReturnsNullWhenRuleDisabled() {
        savedRule("enterprise", "1", List.of(constantVo(1, "ENT"), sequenceVo(2, 3, 1L, 1L)));

        String result = service.previewCode(previewBo("enterprise"));

        assertThat(result).isNull();
        verify(sequenceMapper, never()).selectByRuleIdForUpdate(any(), any());
    }

    @Test
    void generateCodeAdvancesSequence() {
        savedEnabledRule("POOL", List.of(constantVo(1, "POOL"), sequenceVo(2, 3, 5L, 2L)));
        when(sequenceMapper.selectByRuleIdForUpdate(1L, "DEFAULT")).thenReturn(null);
        when(sequenceMapper.insert(any(SysBusinessCodeSequence.class))).thenReturn(1);

        String result = service.generateCode(generateBo("POOL", Map.of()));

        assertThat(result).isEqualTo("POOL-005");
        verify(sequenceMapper).insert(argThat((SysBusinessCodeSequence sequence) -> sequence.getCurrentValue().equals(5L)));
    }

    @Test
    void generateCodeUsesGapBeforeAdvancingSequenceWhenGapFillEnabled() {
        savedEnabledRule("POOL", List.of(constantVo(1, "POOL"), sequenceVo(2, 3, 5L, 2L, "Y")));
        when(sequenceGapMapper.selectFirstByRuleIdForUpdate(1L, "DEFAULT"))
            .thenReturn(sequenceGap(10L, 1L, 7L));

        String result = service.generateCode(generateBo("POOL", Map.of()));

        assertThat(result).isEqualTo("POOL-007");
        verify(sequenceGapMapper).deleteById(10L);
        verify(sequenceMapper, never()).selectByRuleIdForUpdate(any(), any());
        verify(sequenceMapper, never()).updateById(any(SysBusinessCodeSequence.class));
    }

    @Test
    void recycleCodeReturnsFalseWhenRuleDisabled() {
        savedRule("POOL", "1", List.of(constantVo(1, "POOL"), sequenceVo(2, 3, 5L, 2L, "Y")));

        Boolean result = service.recycleCode("POOL", "POOL-007");

        assertThat(result).isFalse();
        verify(sequenceGapMapper, never()).insert(any(SysBusinessCodeSequenceGap.class));
    }

    @Test
    void recycleCodeStoresSequenceGapWhenGapFillEnabled() {
        savedEnabledRule("POOL", List.of(constantVo(1, "POOL"), sequenceVo(2, 3, 5L, 2L, "Y")));
        when(sequenceGapMapper.existsByRuleIdAndSequenceValue(1L, "DEFAULT", 7L)).thenReturn(false);
        when(sequenceGapMapper.insert(any(SysBusinessCodeSequenceGap.class))).thenReturn(1);

        Boolean result = service.recycleCode("POOL", "POOL-007");

        assertThat(result).isTrue();
        verify(sequenceGapMapper).insert(argThat((SysBusinessCodeSequenceGap gap) ->
            gap.getRuleId().equals(1L) && gap.getSequenceValue().equals(7L)));
    }

    @Test
    void recycleCodeMatchesDateSegmentWithLiteralSeparator() {
        savedEnabledRule("POOL", List.of(constantVo(1, "POOL"), dateVo(2, "yyyy-MM-dd"), sequenceVo(3, 3, 5L, 2L, "Y")));
        when(sequenceGapMapper.existsByRuleIdAndSequenceValue(1L, "DEFAULT", 7L)).thenReturn(false);
        when(sequenceGapMapper.insert(any(SysBusinessCodeSequenceGap.class))).thenReturn(1);

        Boolean result = service.recycleCode("POOL", "POOL-2026-06-25-007");

        assertThat(result).isTrue();
        verify(sequenceGapMapper).insert(argThat((SysBusinessCodeSequenceGap gap) -> gap.getSequenceValue().equals(7L)));
    }

    @Test
    void insertByBoRejectsDuplicateRuleCode() {
        SysBusinessCodeRuleBo bo = ruleBo("ENTERPRISE", "ENT_RULE", "企业编号", "-", List.of(constant(1, "ENT")));
        when(ruleMapper.existsByRuleCode("ENT_RULE", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("规则编码已存在");

        verify(ruleMapper, never()).insert(any(SysBusinessCodeRule.class));
    }

    @Test
    void insertByBoRejectsDuplicateBusinessType() {
        SysBusinessCodeRuleBo bo = ruleBo("ENTERPRISE", "ENT_RULE", "企业编号", "-", List.of(constant(1, "ENT")));
        when(ruleMapper.existsByRuleCode("ENT_RULE", null)).thenReturn(false);
        when(ruleMapper.existsByBusinessType("ENTERPRISE", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("业务类型已存在");

        verify(ruleMapper, never()).insert(any(SysBusinessCodeRule.class));
    }

    @Test
    void deleteWithValidByIdsDeletesSegmentsAndSequencesBeforeRules() {
        when(segmentMapper.delete(any())).thenReturn(1);
        when(sequenceMapper.delete(any())).thenReturn(1);
        when(ruleMapper.deleteByIds(List.of(1L))).thenReturn(1);

        Boolean result = service.deleteWithValidByIds(List.of(1L), true);

        assertThat(result).isTrue();
        var inOrder = inOrder(segmentMapper, sequenceMapper, ruleMapper);
        inOrder.verify(segmentMapper).delete(any());
        inOrder.verify(sequenceMapper).delete(any());
        inOrder.verify(ruleMapper).deleteByIds(List.of(1L));
    }

    private SysBusinessCodePreviewBo previewBo(String businessType) {
        SysBusinessCodePreviewBo bo = new SysBusinessCodePreviewBo();
        bo.setBusinessType(businessType);
        bo.setFieldValues(Map.of());
        return bo;
    }

    private SysBusinessCodeGenerateBo generateBo(String businessType, Map<String, Object> fieldValues) {
        SysBusinessCodeGenerateBo bo = new SysBusinessCodeGenerateBo();
        bo.setBusinessType(businessType);
        bo.setFieldValues(fieldValues);
        return bo;
    }

    private SysBusinessCodeRuleBo ruleBo(String businessType, String ruleCode, String ruleName, String separator,
                                         List<SysBusinessCodeSegmentBo> segments) {
        SysBusinessCodeRuleBo bo = new SysBusinessCodeRuleBo();
        bo.setBusinessType(businessType);
        bo.setRuleCode(ruleCode);
        bo.setRuleName(ruleName);
        bo.setDefaultSeparator(separator);
        bo.setShowOnAdd("Y");
        bo.setAllowEdit("Y");
        bo.setStatus("0");
        bo.setSegments(segments);
        return bo;
    }

    private SysBusinessCodeSegmentBo constant(int order, String value) {
        SysBusinessCodeSegmentBo bo = segment(order, "CONSTANT");
        bo.setConstantValue(value);
        return bo;
    }

    private SysBusinessCodeSegmentBo date(int order, String format) {
        SysBusinessCodeSegmentBo bo = segment(order, "SYSTEM_DATE");
        bo.setDateFormat(format);
        return bo;
    }

    private SysBusinessCodeSegmentBo field(int order, String fieldKey) {
        SysBusinessCodeSegmentBo bo = segment(order, "BUSINESS_FIELD");
        bo.setFieldKey(fieldKey);
        return bo;
    }

    private SysBusinessCodeSegmentBo random(int order, int length) {
        SysBusinessCodeSegmentBo bo = segment(order, "RANDOM");
        bo.setRandomLength(length);
        return bo;
    }

    private SysBusinessCodeSegmentBo sequence(int order, int length, Long start, Long step) {
        SysBusinessCodeSegmentBo bo = segment(order, "SEQUENCE");
        bo.setSequenceLength(length);
        bo.setSequenceStart(start);
        bo.setSequenceStep(step);
        bo.setGapFillEnabled("N");
        return bo;
    }

    private SysBusinessCodeSegmentBo segment(int order, String type) {
        SysBusinessCodeSegmentBo bo = new SysBusinessCodeSegmentBo();
        bo.setSegmentOrder(order);
        bo.setSegmentType(type);
        return bo;
    }

    private SysBusinessCodeSegmentVo constantVo(int order, String value) {
        SysBusinessCodeSegmentVo vo = segmentVo(order, "CONSTANT");
        vo.setConstantValue(value);
        return vo;
    }

    private SysBusinessCodeSegmentVo fieldVo(int order, String fieldKey) {
        SysBusinessCodeSegmentVo vo = segmentVo(order, "BUSINESS_FIELD");
        vo.setFieldKey(fieldKey);
        return vo;
    }

    private SysBusinessCodeSegmentVo dateVo(int order, String format) {
        SysBusinessCodeSegmentVo vo = segmentVo(order, "SYSTEM_DATE");
        vo.setDateFormat(format);
        return vo;
    }

    private SysBusinessCodeSegmentVo sequenceVo(int order, int length, Long start, Long step) {
        SysBusinessCodeSegmentVo vo = segmentVo(order, "SEQUENCE");
        vo.setSequenceLength(length);
        vo.setSequenceStart(start);
        vo.setSequenceStep(step);
        vo.setGapFillEnabled("N");
        return vo;
    }

    private SysBusinessCodeSegmentVo sequenceVo(int order, int length, Long start, Long step, String gapFillEnabled) {
        SysBusinessCodeSegmentVo vo = sequenceVo(order, length, start, step);
        vo.setGapFillEnabled(gapFillEnabled);
        return vo;
    }

    private SysBusinessCodeSequence sequenceState(Long ruleId, Long currentValue) {
        SysBusinessCodeSequence sequence = new SysBusinessCodeSequence();
        sequence.setSequenceId(1L);
        sequence.setRuleId(ruleId);
        sequence.setSequenceKey("DEFAULT");
        sequence.setCurrentValue(currentValue);
        return sequence;
    }

    private SysBusinessCodeSequenceGap sequenceGap(Long gapId, Long ruleId, Long sequenceValue) {
        SysBusinessCodeSequenceGap gap = new SysBusinessCodeSequenceGap();
        gap.setGapId(gapId);
        gap.setRuleId(ruleId);
        gap.setSequenceKey("DEFAULT");
        gap.setSequenceValue(sequenceValue);
        return gap;
    }

    private SysBusinessCodeSegmentVo segmentVo(int order, String type) {
        SysBusinessCodeSegmentVo vo = new SysBusinessCodeSegmentVo();
        vo.setRuleId(1L);
        vo.setSegmentOrder(order);
        vo.setSegmentType(type);
        return vo;
    }

    private void savedEnabledRule(String businessType, List<SysBusinessCodeSegmentVo> segments) {
        savedRule(businessType, "0", segments);
    }

    private void savedRule(String businessType, String status, List<SysBusinessCodeSegmentVo> segments) {
        SysBusinessCodeRuleVo rule = new SysBusinessCodeRuleVo();
        rule.setRuleId(1L);
        rule.setBusinessType(businessType);
        rule.setRuleCode(businessType + "_RULE");
        rule.setRuleName("测试规则");
        rule.setDefaultSeparator("-");
        rule.setStatus(status);
        rule.setSegments(segments);
        when(ruleMapper.selectOneVoByBusinessType(businessType)).thenReturn(rule);
    }
}

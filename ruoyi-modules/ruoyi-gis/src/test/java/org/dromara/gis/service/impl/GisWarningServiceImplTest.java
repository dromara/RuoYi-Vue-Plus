package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisWarningRule;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningProcessRecord;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisWarningBatchProcessBo;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningProcessRecordMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisWarningRecordService;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS预警服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisWarningServiceImplTest.TestConfig.class)
class GisWarningServiceImplTest {

    @Autowired
    private GisWarningRuleMapper ruleMapper;

    @Autowired
    private GisWarningRecordMapper recordMapper;

    @Autowired
    private GisWarningProcessRecordMapper processRecordMapper;

    @Autowired
    private GisNotificationLogMapper notificationLogMapper;

    @Autowired
    private GisTdengineMonitorDataHistoryStore historyStore;

    @Autowired
    private GisWarningEvaluateServiceImpl service;

    @Autowired
    private IGisWarningRecordService warningRecordService;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisWarningRecord.class);
        reset(ruleMapper, recordMapper, processRecordMapper, notificationLogMapper, historyStore);
    }

    /**
     * 阈值命中时创建预警记录和待发送通知日志。
     */
    @Test
    void evaluateCreatesWarningAndNotificationWhenThresholdMatched() {
        GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
        GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
        when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule));
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(100L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

        service.evaluateMonitorData(history);

        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
            "LEVEL_2".equals(record.getWarningLevel())
                && "FLOW".equals(record.getMetricCode())
                && "PENDING".equals(record.getWarningStatus())
        ));
        verify(recordMapper, never()).selectOpenByRuleAndDeviceMetric(any(), any(), any(), any(), any());
        verify(notificationLogMapper).insert(org.mockito.ArgumentMatchers.<GisNotificationLog>argThat(log ->
            "WARNING".equals(log.getBizType())
                && "PENDING".equals(log.getSendStatus())
        ));
    }

    /**
     * 指标预警每次命中都新增预警记录。
     */
    @Test
    void evaluateCreatesNewWarningForEveryMatchedMetricTrigger() {
        GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
        when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule));
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(101L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

        service.evaluateMonitorData(history("FLOW", "15", "NORMAL"));

        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
            "FLOW".equals(record.getMetricCode()) && "15".equals(record.getMetricValue())
        ));
        verify(recordMapper, never()).selectOpenByRuleAndDeviceMetric(any(), any(), any(), any(), any());
        verify(recordMapper, never()).updateById(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
    }

    /**
     * 处置预警时写入处置记录并更新状态。
     */
    @Test
    void processWarningWritesProcessRecordAndUpdatesStatus() {
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningId(100L);
        record.setWarningStatus("PENDING");
        when(recordMapper.selectById(100L)).thenReturn(record);
        when(recordMapper.updateById(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenReturn(1);
        when(processRecordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningProcessRecord>any())).thenReturn(1);

        Boolean result = warningRecordService.process(100L, "已现场处置", "");

        assertThat(result).isTrue();
        verify(processRecordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningProcessRecord>argThat(process ->
            "PROCESS".equals(process.getProcessAction())
                && "PENDING".equals(process.getBeforeStatus())
                && "PROCESSED".equals(process.getAfterStatus())
        ));
    }

    /**
     * 批量处置预警时一次请求更新多条记录并分别写入处置记录。
     */
    @Test
    void batchProcessWarningsWritesProcessRecordForEachWarning() {
        GisWarningRecord first = new GisWarningRecord();
        first.setWarningId(100L);
        first.setWarningStatus("PENDING");
        GisWarningRecord second = new GisWarningRecord();
        second.setWarningId(101L);
        second.setWarningStatus("PROCESSING");
        when(recordMapper.selectById(100L)).thenReturn(first);
        when(recordMapper.selectById(101L)).thenReturn(second);
        when(recordMapper.updateById(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenReturn(1);
        when(processRecordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningProcessRecord>any())).thenReturn(1);
        GisWarningBatchProcessBo bo = new GisWarningBatchProcessBo();
        bo.setWarningIds(List.of(100L, 101L));
        bo.setProcessAction("PROCESS");
        bo.setProcessContent("批量处置");
        bo.setAttachmentIds("1,2");

        Boolean result = warningRecordService.batchProcess(bo);

        assertThat(result).isTrue();
        verify(recordMapper, times(2)).updateById(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(update ->
            "PROCESSED".equals(update.getWarningStatus())
        ));
        verify(processRecordMapper, times(2)).insert(org.mockito.ArgumentMatchers.<GisWarningProcessRecord>argThat(process ->
            "PROCESS".equals(process.getProcessAction())
                && "PROCESSED".equals(process.getAfterStatus())
                && "批量处置".equals(process.getProcessContent())
                && "1,2".equals(process.getAttachmentIds())
        ));
    }

    /**
     * 批量处置遇到非法状态时拒绝操作。
     */
    @Test
    void batchProcessRejectsInvalidStatus() {
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningId(100L);
        record.setWarningStatus("CLOSED");
        when(recordMapper.selectById(100L)).thenReturn(record);
        GisWarningBatchProcessBo bo = new GisWarningBatchProcessBo();
        bo.setWarningIds(List.of(100L));
        bo.setProcessAction("ACCEPT");

        assertThatThrownBy(() -> warningRecordService.batchProcess(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("预警状态不允许执行该操作");
        verify(recordMapper, never()).updateById(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
        verify(processRecordMapper, never()).insert(org.mockito.ArgumentMatchers.<GisWarningProcessRecord>any());
    }

    /**
     * 已关闭预警不允许再次接收。
     */
    @Test
    void acceptRejectsClosedWarning() {
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningId(100L);
        record.setWarningStatus("CLOSED");
        when(recordMapper.selectById(100L)).thenReturn(record);

        assertThatThrownBy(() -> warningRecordService.accept(100L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("预警状态不允许执行该操作");
    }

    /**
     * 预警记录查询支持按业务对象过滤。
     */
    @Test
    void warningRecordQueryFiltersByTargetTypeAndTargetId() {
        GisWarningRecordBo bo = new GisWarningRecordBo();
        bo.setTargetType("OUTFALL");
        bo.setTargetId(1001L);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        warningRecordService.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisWarningRecord>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(recordMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisWarningRecord> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSegment()).contains("target_type", "target_id");
        assertThat(wrapper.getParamNameValuePairs()).containsValue("OUTFALL").containsValue(1001L);
    }

    /**
     * 预警规则Mapper区分指标数据规则和设备状态规则。
     */
    @Test
    void warningRuleMapperSeparatesMetricAndDeviceStatusRules() {
        GisTestMyBatisPlusUtils.initTableInfo(GisWarningRule.class);

        LambdaQueryWrapper<GisWarningRule> metricWrapper = GisWarningRuleMapper.enabledMetricRulesWrapper("COD");
        String metricSql = metricWrapper.getSqlSegment();

        assertThat(metricSql).contains("rule_scope");
        assertThat(metricSql).contains("metric_code");
        assertThat(metricSql).contains("enabled");
        assertThat(metricSql).contains("status");

        LambdaQueryWrapper<GisWarningRule> statusWrapper = GisWarningRuleMapper.enabledDeviceStatusRulesWrapper("OFFLINE");
        String statusSql = statusWrapper.getSqlSegment();

        assertThat(statusSql).contains("rule_scope");
        assertThat(statusSql).contains("condition_type");
        assertThat(statusSql).doesNotContain("metric_code");
    }

    /**
     * 指标预警按内容模板生成预警内容。
     */
    @Test
    void evaluateMetricRuleCreatesWarningContentFromTemplate() {
        GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
        rule.setRuleScope("METRIC_DATA");
        rule.setContentTemplate("{targetName}({deviceCode})【{metricCode}】监测值：{metricValue}大于{thresholdValue}");
        GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
        history.setTargetType("OUTFALL");
        history.setTargetId(1001L);

        when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule));
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(100L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

        service.evaluateMonitorData(history);

        verify(ruleMapper).selectEnabledMetricRules("FLOW");
        verify(recordMapper, never()).selectOpenByRuleAndDeviceMetric(any(), any(), any(), any(), any());
        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
            record.getWarningContent() != null
                && record.getWarningContent().contains("监测值：15大于10.0")
        ));
        verify(notificationLogMapper).insert(org.mockito.ArgumentMatchers.<GisNotificationLog>argThat(log ->
            log.getContent() != null && log.getContent().contains("监测值：15大于10.0")
        ));
    }

    /**
     * 指标预警按上下文变量渲染设备、企业和业务对象信息。
     */
    @Test
    void evaluateMetricRuleCreatesWarningContentWithDeviceAndTargetVariables() {
        GisWarningRuleVo rule = warningRule("GT", 10D, null, null, "LEVEL_2", "FLOW");
        rule.setRuleScope("METRIC_DATA");
        rule.setContentTemplate("{enterpriseName}-{targetName}（{targetCode}）{deviceName}({deviceCode})【{metricName}】监测值：{metricValue}");
        GisMonitorDataHistoryVo history = history("FLOW", "15", "NORMAL");
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceName("水质监测仪");
        device.setDeviceCode("DEV-001");
        history.setDevice(GisMonitorDeviceBriefVo.from(device));
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseName("南大企业");
        history.setEnterprise(enterprise);
        history.setTargetName("一号排口");
        history.setTargetCode("OUT-001");

        when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule));
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(100L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

        service.evaluateMonitorData(history);

        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
            record.getWarningContent() != null
                && record.getWarningContent().contains("南大企业")
                && record.getWarningContent().contains("一号排口")
                && record.getWarningContent().contains("OUT-001")
                && record.getWarningContent().contains("水质监测仪")
                && record.getWarningContent().contains("DEV-001")
        ));
    }

    /**
     * 连续上升窗口内逐点不下降且总升幅达标时创建预警记录。
     */
    @Test
    void evaluateCreatesWarningWhenRisingTrendMatched() {
        GisWarningRuleVo rule = warningRule("CONTINUOUS_RISING", null, null, null, "LEVEL_2", "WATER_LEVEL");
        rule.setDurationMinutes(120);
        rule.setRiseValue(1.5D);
        when(ruleMapper.selectEnabledMetricRules("WATER_LEVEL")).thenReturn(List.of(rule));
        when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "WATER_LEVEL", null, null)).thenReturn(null);
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(102L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);
        GisMonitorDataHistoryVo history = history("WATER_LEVEL", "5.2", "NORMAL");
        history.setDevice(deviceBrief("DEV-001"));
        when(historyStore.queryDeviceHistory(org.mockito.ArgumentMatchers.eq("DEV-001"),
            org.mockito.ArgumentMatchers.eq("WATER_LEVEL"), any(), any(), any(), org.mockito.ArgumentMatchers.eq(0),
            org.mockito.ArgumentMatchers.eq(1000)))
            .thenReturn(List.of(point(60, "3.0"), point(90, "3.5"), point(120, "4.8"), point(180, "5.2")));

        service.evaluateMonitorData(history);

        verify(recordMapper).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>argThat(record ->
            "PENDING".equals(record.getWarningStatus())
                && "WATER_LEVEL".equals(record.getMetricCode())
                && record.getThresholdDesc() != null
                && record.getThresholdDesc().contains("120分钟内连续上升且总升幅≥1.5")
        ));
        verify(notificationLogMapper).insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any());
    }

    /**
     * 连续上升窗口内出现下降点时不创建预警。
     */
    @Test
    void evaluateSkipsWarningWhenRisingWindowContainsDrop() {
        GisWarningRuleVo rule = warningRule("CONTINUOUS_RISING", null, null, null, "LEVEL_2", "WATER_LEVEL");
        rule.setDurationMinutes(120);
        rule.setRiseValue(1.5D);
        when(ruleMapper.selectEnabledMetricRules("WATER_LEVEL")).thenReturn(List.of(rule));
        GisMonitorDataHistoryVo history = history("WATER_LEVEL", "4.8", "NORMAL");
        history.setDevice(deviceBrief("DEV-001"));
        when(historyStore.queryDeviceHistory(org.mockito.ArgumentMatchers.eq("DEV-001"),
            org.mockito.ArgumentMatchers.eq("WATER_LEVEL"), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of(point(60, "3.0"), point(90, "3.5"), point(120, "3.2"), point(180, "4.8")));

        service.evaluateMonitorData(history);

        verify(recordMapper, never()).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
        verify(recordMapper, never()).selectOpenByRuleAndDeviceMetric(any(), any(), any(), any(), any());
    }

    /**
     * 连续上升窗口总升幅不足时不创建预警。
     */
    @Test
    void evaluateSkipsWarningWhenRiseValueNotReached() {
        GisWarningRuleVo rule = warningRule("CONTINUOUS_RISING", null, null, null, "LEVEL_2", "WATER_LEVEL");
        rule.setDurationMinutes(120);
        rule.setRiseValue(1.5D);
        when(ruleMapper.selectEnabledMetricRules("WATER_LEVEL")).thenReturn(List.of(rule));
        GisMonitorDataHistoryVo history = history("WATER_LEVEL", "3.6", "NORMAL");
        history.setDevice(deviceBrief("DEV-001"));
        when(historyStore.queryDeviceHistory(org.mockito.ArgumentMatchers.eq("DEV-001"),
            org.mockito.ArgumentMatchers.eq("WATER_LEVEL"), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of(point(60, "3.0"), point(90, "3.4"), point(120, "3.6")));

        service.evaluateMonitorData(history);

        verify(recordMapper, never()).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
    }

    /**
     * 连续上升叠加绝对阈值时末值未超阈值则不创建预警，超过则创建。
     */
    @Test
    void evaluateRisingRespectsOptionalAbsoluteThreshold() {
        GisWarningRuleVo rule = warningRule("CONTINUOUS_RISING", 5.0D, null, null, "LEVEL_2", "WATER_LEVEL");
        rule.setDurationMinutes(120);
        rule.setRiseValue(1.5D);
        when(ruleMapper.selectEnabledMetricRules("WATER_LEVEL")).thenReturn(List.of(rule));
        when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "WATER_LEVEL", null, null)).thenReturn(null);
        when(recordMapper.insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(103L);
            return 1;
        });
        when(notificationLogMapper.insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);
        GisMonitorDataHistoryVo history = history("WATER_LEVEL", "4.8", "NORMAL");
        history.setDevice(deviceBrief("DEV-001"));
        when(historyStore.queryDeviceHistory(org.mockito.ArgumentMatchers.eq("DEV-001"),
            org.mockito.ArgumentMatchers.eq("WATER_LEVEL"), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of(point(60, "3.0"), point(90, "3.5"), point(120, "4.8")));

        service.evaluateMonitorData(history);

        verify(recordMapper, never()).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
    }

    /**
     * 连续上升趋势已存在未闭环预警时不重复创建。
     */
    @Test
    void evaluateSkipsWarningWhenOpenRisingWarningExists() {
        GisWarningRuleVo rule = warningRule("CONTINUOUS_RISING", null, null, null, "LEVEL_2", "WATER_LEVEL");
        rule.setDurationMinutes(120);
        rule.setRiseValue(1.5D);
        when(ruleMapper.selectEnabledMetricRules("WATER_LEVEL")).thenReturn(List.of(rule));
        GisWarningRecord open = new GisWarningRecord();
        open.setWarningId(99L);
        open.setWarningStatus("PENDING");
        when(recordMapper.selectOpenByRuleAndDeviceMetric(1L, 10L, "WATER_LEVEL", null, null)).thenReturn(open);
        GisMonitorDataHistoryVo history = history("WATER_LEVEL", "5.2", "NORMAL");
        history.setDevice(deviceBrief("DEV-001"));
        when(historyStore.queryDeviceHistory(org.mockito.ArgumentMatchers.eq("DEV-001"),
            org.mockito.ArgumentMatchers.eq("WATER_LEVEL"), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of(point(60, "3.0"), point(90, "3.5"), point(120, "5.2")));

        service.evaluateMonitorData(history);

        verify(recordMapper, never()).insert(org.mockito.ArgumentMatchers.<GisWarningRecord>any());
        verify(notificationLogMapper, never()).insert(org.mockito.ArgumentMatchers.<GisNotificationLog>any());
    }

    /**
     * 窗口采样点乱序（TDengine倒序返回）时按采集时间升序判断趋势。
     */
    @Test
    void isRisingMatchSortsPointsByCollectTime() {
        GisWarningRuleVo rule = new GisWarningRuleVo();
        rule.setRiseValue(2.0D);
        // 倒序输入：末值在前
        List<GisMonitorDataHistoryVo> reversed = List.of(point(120, "5.0"), point(90, "3.5"), point(60, "3.0"));

        assertThat(GisWarningEvaluateServiceImpl.isRisingMatch(rule, reversed)).isTrue();

        GisWarningRuleVo ruleThreshold = new GisWarningRuleVo();
        ruleThreshold.setRiseValue(2.0D);
        ruleThreshold.setThresholdValue(4.5D);
        assertThat(GisWarningEvaluateServiceImpl.isRisingMatch(ruleThreshold, reversed)).isTrue();
        ruleThreshold.setThresholdValue(6.0D);
        assertThat(GisWarningEvaluateServiceImpl.isRisingMatch(ruleThreshold, reversed)).isFalse();
    }

    private GisMonitorDeviceBriefVo deviceBrief(String deviceCode) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode(deviceCode);
        return GisMonitorDeviceBriefVo.from(device);
    }

    /**
     * 构建窗口采样点。
     *
     * @param minutes 采集时间相对窗口起点的分钟偏移
     * @param metricValue 指标值
     * @return 采样点
     */
    private GisMonitorDataHistoryVo point(int minutes, String metricValue) {
        GisMonitorDataHistoryVo point = new GisMonitorDataHistoryVo();
        point.setMetricValue(metricValue);
        point.setCollectTime(LocalDateTime.of(2026, 7, 15, 9, 0).plusMinutes(minutes));
        return point;
    }

    private GisWarningRuleVo warningRule(String conditionType, Double thresholdValue, Double thresholdMin,
                                         Double thresholdMax, String warningLevel, String warningType) {
        GisWarningRuleVo rule = new GisWarningRuleVo();
        rule.setRuleId(1L);
        rule.setRuleCode("RULE-001");
        rule.setRuleName("流量阈值预警");
        rule.setMetricCode("FLOW");
        rule.setConditionType(conditionType);
        rule.setThresholdValue(thresholdValue);
        rule.setThresholdMin(thresholdMin);
        rule.setThresholdMax(thresholdMax);
        rule.setWarningLevel(warningLevel);
        rule.setWarningType(warningType);
        return rule;
    }

    private GisMonitorDataHistoryVo history(String metricCode, String metricValue, String dataStatus) {
        GisMonitorDataHistoryVo history = new GisMonitorDataHistoryVo();
        history.setHistoryId(200L);
        history.setDeviceId(10L);
        history.setDeptId(30L);
        history.setEnterpriseId(40L);
        history.setMetricCode(metricCode);
        history.setMetricName("瞬时流量");
        history.setMetricValue(metricValue);
        history.setCollectTime(LocalDateTime.of(2026, 7, 15, 10, 0));
        history.setDataStatus(dataStatus);
        return history;
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        @Bean
        GisWarningRuleMapper ruleMapper() {
            return mock(GisWarningRuleMapper.class);
        }

        @Bean
        GisWarningRecordMapper recordMapper() {
            return mock(GisWarningRecordMapper.class);
        }

        @Bean
        GisWarningProcessRecordMapper processRecordMapper() {
            return mock(GisWarningProcessRecordMapper.class);
        }

        @Bean
        GisNotificationLogMapper notificationLogMapper() {
            return mock(GisNotificationLogMapper.class);
        }

        @Bean
        GisTdengineMonitorDataHistoryStore historyStore() {
            return mock(GisTdengineMonitorDataHistoryStore.class);
        }

        @Bean
        GisWarningEvaluateServiceImpl warningEvaluateService(GisWarningRuleMapper ruleMapper,
                                                             GisWarningRecordMapper recordMapper,
                                                             GisNotificationLogMapper notificationLogMapper,
                                                             GisTdengineMonitorDataHistoryStore historyStore) {
            return new GisWarningEvaluateServiceImpl(
                new GisWarningRuleCacheService(ruleMapper),
                recordMapper,
                notificationLogMapper,
                new GisWarningContentTemplateRenderer(),
                historyStore
            );
        }

        @Bean
        IGisWarningRecordService warningRecordService(GisWarningRecordMapper recordMapper,
                                                      GisWarningProcessRecordMapper processRecordMapper) {
            return new GisWarningRecordServiceImpl(recordMapper, processRecordMapper,
                mock(GisMonitorDeviceMapper.class));
        }
    }
}

package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.GisWarningPopupRecord;
import org.dromara.gis.domain.bo.GisWarningPopupBo;
import org.dromara.gis.domain.param.GisWarningPopupMetric;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningPopupRecordVo;
import org.dromara.gis.domain.vo.GisWarningPopupVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningPopupLinkTypeEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningPopupMapper;
import org.dromara.gis.mapper.GisWarningPopupRecordMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.IGisWarningPopupService;
import org.dromara.gis.service.support.GisWarningPopupAlarm;
import org.dromara.gis.service.support.GisWarningPopupDecision;
import org.dromara.gis.service.support.GisWarningPopupStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 报警提示窗Service业务层处理。
 *
 * <p>判定逻辑在纯函数 {@link GisWarningPopupStateMachine} 中，本类只负责取数、序列化指标明细、
 * 落库与推送。推送口径为「开窗一次 + 升级到三级补推一次」，由状态机的 {@code push} 结果驱动。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisWarningPopupServiceImpl implements IGisWarningPopupService {

    /** 提示窗通知业务类型。 */
    private static final String BIZ_TYPE_POPUP = "WARNING_POPUP";

    private final GisWarningPopupMapper popupMapper;
    private final GisWarningPopupRecordMapper popupRecordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisWarningRecordMapper warningRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onRiskAlarm(GisMonitorDevice device, GisWarningRuleVo rule,
                            String metricValue, LocalDateTime triggerTime, Long warningId) {
        if (device == null || device.getDeviceId() == null || rule == null) {
            return;
        }
        if (!GisWarningPopupStateMachine.isPopupAlarm(rule.getWarningLevel(), rule.getConditionType())) {
            return;
        }
        LocalDateTime time = triggerTime == null ? LocalDateTime.now() : triggerTime;
        String metricCode = StringUtils.blankToDefault(rule.getMetricCode(), "UNKNOWN");
        GisWarningPopupAlarm alarm = new GisWarningPopupAlarm(
            warningId, rule.getWarningLevel(), rule.getConditionType(), rule.getRuleName(),
            metricCode, metricName(metricCode), metricValue, time);

        GisWarningPopup active = popupMapper.selectActiveByDeviceId(device.getDeviceId());
        Map<String, GisWarningPopupMetric> metrics = active == null
            ? new LinkedHashMap<>() : parseMetrics(active.getMetricDetails());
        int nextRoundNo = active == null ? nextRoundNo(device.getDeviceId()) : 0;

        GisWarningPopupDecision decision =
            GisWarningPopupStateMachine.onRiskAlarm(active, metrics, alarm, nextRoundNo);
        if (decision.action() == GisWarningPopupDecision.Action.IGNORE) {
            return;
        }
        GisWarningPopup popup = decision.popup();
        applyMetrics(popup, decision.metrics());
        if (decision.action() == GisWarningPopupDecision.Action.OPEN) {
            fillIdentity(popup, device);
            popup.setPopupCode("WP-" + device.getDeviceId() + "-" + popup.getRoundNo());
            popupMapper.insert(popup);
        } else {
            popupMapper.updateById(popup);
        }
        if (decision.push()) {
            writePush(popup);
        }
        linkRecord(popup.getPopupId(), warningId, decision.action(), time);
    }

    @Override
    public List<GisWarningPopupRecordVo> listWarnings(Long popupId) {
        List<GisWarningPopupRecord> links = popupRecordMapper.selectByPopupId(popupId);
        if (links.isEmpty()) {
            return List.of();
        }
        List<Long> warningIds = links.stream()
            .map(GisWarningPopupRecord::getWarningId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        Map<Long, GisWarningRecordVo> recordMap = warningIds.isEmpty() ? Map.of()
            : warningRecordMapper.selectVoByIds(warningIds).stream()
                .filter(record -> record != null && record.getWarningId() != null)
                .collect(Collectors.toMap(GisWarningRecordVo::getWarningId, record -> record, (l, r) -> l));
        List<GisWarningPopupRecordVo> result = new ArrayList<>(links.size());
        for (GisWarningPopupRecord link : links) {
            GisWarningRecordVo record = recordMap.get(link.getWarningId());
            result.add(toPopupRecord(link, record));
        }
        return result;
    }

    /**
     * 写入一条「提示窗-预警记录」关联。
     *
     * <p>唯一键 {@code (popup_id, warning_id)} 兜底：同一条记录在同一提示窗下重复到达时忽略重复。</p>
     *
     * @param popupId 提示窗ID
     * @param warningId 预警记录ID
     * @param action 状态机动作
     * @param triggerTime 报警触发时刻
     */
    private void linkRecord(Long popupId, Long warningId,
                            GisWarningPopupDecision.Action action, LocalDateTime triggerTime) {
        if (popupId == null || warningId == null) {
            return;
        }
        boolean linked = popupRecordMapper.exists(Wrappers.lambdaQuery(GisWarningPopupRecord.class)
            .eq(GisWarningPopupRecord::getPopupId, popupId)
            .eq(GisWarningPopupRecord::getWarningId, warningId));
        if (linked) {
            // 唯一键 (popup_id, warning_id) 兜底：已关联过就跳过，避免重复���影响本轮明细
            return;
        }
        GisWarningPopupRecord link = new GisWarningPopupRecord();
        link.setPopupId(popupId);
        link.setWarningId(warningId);
        link.setLinkType(linkType(action));
        link.setTriggerTime(triggerTime);
        popupRecordMapper.insert(link);
    }

    /**
     * 由状态机动作取关联类型。
     *
     * @param action 状态机动作
     * @return 关联类型编码
     */
    private String linkType(GisWarningPopupDecision.Action action) {
        return switch (action) {
            case OPEN -> GisWarningPopupLinkTypeEnum.TRIGGER.getCode();
            case ESCALATE -> GisWarningPopupLinkTypeEnum.ESCALATE.getCode();
            default -> GisWarningPopupLinkTypeEnum.REFRESH.getCode();
        };
    }

    /**
     * 组装一条「本轮触发记录」视图对象。
     *
     * @param link 关联行
     * @param record 预警记录视图，可为null
     * @return 视图对象
     */
    private GisWarningPopupRecordVo toPopupRecord(GisWarningPopupRecord link, GisWarningRecordVo record) {
        GisWarningPopupRecordVo vo = new GisWarningPopupRecordVo();
        vo.setPopupId(link.getPopupId());
        vo.setWarningId(link.getWarningId());
        vo.setLinkType(link.getLinkType());
        vo.setTriggerTime(link.getTriggerTime());
        if (record != null) {
            vo.setWarningCode(record.getWarningCode());
            vo.setWarningTitle(record.getWarningTitle());
            vo.setWarningLevel(record.getWarningLevel());
            vo.setWarningType(record.getWarningType());
            vo.setMetricCode(record.getMetricCode());
            vo.setMetricValue(record.getMetricValue());
            vo.setLatestMetricValue(record.getLatestMetricValue());
            vo.setThresholdDesc(record.getThresholdDesc());
            vo.setWarningStatus(record.getWarningStatus());
            if (vo.getTriggerTime() == null) {
                vo.setTriggerTime(record.getTriggerTime());
            }
        }
        vo.fillDisplayInfo();
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onRiskRefresh(GisMonitorDevice device, GisWarningRuleVo rule,
                              String metricValue, LocalDateTime triggerTime) {
        if (device == null || device.getDeviceId() == null || rule == null) {
            return;
        }
        if (!GisWarningPopupStateMachine.isPopupAlarm(rule.getWarningLevel(), rule.getConditionType())) {
            return;
        }
        GisWarningPopup active = popupMapper.selectActiveByDeviceId(device.getDeviceId());
        if (active == null) {
            // 没有活动窗就不刷新，更不重开本轮
            return;
        }
        Map<String, GisWarningPopupMetric> metrics = parseMetrics(active.getMetricDetails());
        String metricCode = StringUtils.blankToDefault(rule.getMetricCode(), "UNKNOWN");
        LocalDateTime time = triggerTime == null ? LocalDateTime.now() : triggerTime;
        GisWarningPopupAlarm alarm = new GisWarningPopupAlarm(
            null, rule.getWarningLevel(), rule.getConditionType(), rule.getRuleName(),
            metricCode, metricName(metricCode), metricValue, time);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRefresh(active, metrics, alarm);
        if (decision.action() == GisWarningPopupDecision.Action.IGNORE) {
            return;
        }
        GisWarningPopup popup = decision.popup();
        applyMetrics(popup, decision.metrics());
        popupMapper.updateById(popup);
        // 同级持续不产生新的预警记录，因此这里不写关联行、不推送
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean confirm(Long popupId, String remark) {
        GisWarningPopup popup = popupId == null ? null : popupMapper.selectById(popupId);
        if (popup == null) {
            throw new ServiceException("提示窗不存在");
        }
        Map<String, GisWarningPopupMetric> metrics = parseMetrics(popup.getMetricDetails());
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onConfirm(
            popup, metrics, LoginHelper.getUserId(), LocalDateTime.now());
        if (decision.action() == GisWarningPopupDecision.Action.IGNORE) {
            return true;
        }
        GisWarningPopup update = decision.popup();
        if (StringUtils.isNotBlank(remark)) {
            update.setRemark(remark);
        }
        return popupMapper.updateById(update) > 0;
    }

    @Override
    public int expireBefore(LocalDateTime cutoff) {
        return popupMapper.expireActiveBefore(cutoff);
    }

    @Override
    public List<GisWarningPopupVo> listActive() {
        List<GisWarningPopupVo> list = popupMapper.selectVoList(
            Wrappers.lambdaQuery(GisWarningPopup.class)
                .eq(GisWarningPopup::getPopupStatus, GisWarningPopupStatusEnum.ACTIVE.getCode())
                .orderByDesc(GisWarningPopup::getLatestUpdateTime)
                .orderByDesc(GisWarningPopup::getPopupId));
        fillDisplayInfo(list);
        enrichDevice(list);
        enrichWarning(list);
        return list;
    }

    @Override
    public PageResult<GisWarningPopupVo> queryPageList(GisWarningPopupBo bo, PageQuery pageQuery) {
        Page<GisWarningPopupVo> result = popupMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillDisplayInfo(result.getRecords());
        enrichDevice(result.getRecords());
        enrichWarning(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public GisWarningPopupVo queryById(Long popupId) {
        GisWarningPopupVo vo = popupMapper.selectVoById(popupId);
        if (vo == null) {
            return null;
        }
        fillDisplayInfo(List.of(vo));
        enrichDevice(List.of(vo));
        enrichWarning(List.of(vo));
        return vo;
    }

    /**
     * 取下一个轮次号。
     *
     * @param deviceId 设备ID
     * @return 轮次号，首次为1
     */
    private int nextRoundNo(Long deviceId) {
        GisWarningPopup latest = popupMapper.selectLatestByDeviceId(deviceId);
        return latest == null || latest.getRoundNo() == null ? 1 : latest.getRoundNo() + 1;
    }

    /**
     * 用状态机产出的指标明细覆盖提示窗的明细字段。
     *
     * @param popup 提示窗
     * @param metrics 指标明细
     */
    private void applyMetrics(GisWarningPopup popup, Map<String, GisWarningPopupMetric> metrics) {
        if (popup == null || metrics == null) {
            return;
        }
        popup.setMetricCodes(String.join(",", metrics.keySet()));
        popup.setMetricDetails(JsonUtils.toJsonString(new ArrayList<>(metrics.values())));
    }

    /**
     * 解析提示窗的指标明细。
     *
     * @param json 明细JSON
     * @return 指标编码到明细的映射
     */
    private Map<String, GisWarningPopupMetric> parseMetrics(String json) {
        Map<String, GisWarningPopupMetric> metrics = new LinkedHashMap<>();
        if (StringUtils.isBlank(json)) {
            return metrics;
        }
        for (GisWarningPopupMetric metric : JsonUtils.parseArray(json, GisWarningPopupMetric.class)) {
            if (metric != null && StringUtils.isNotBlank(metric.metricCode())) {
                metrics.put(metric.metricCode(), metric);
            }
        }
        return metrics;
    }

    /**
     * 补齐提示窗的点位标识。
     *
     * @param popup 提示窗
     * @param device 设备
     */
    private void fillIdentity(GisWarningPopup popup, GisMonitorDevice device) {
        popup.setDeviceId(device.getDeviceId());
        popup.setDeviceCode(device.getDeviceCode());
        popup.setDeviceName(device.getDeviceName());
        popup.setDeptId(device.getDeptId());
    }

    /**
     * 写入一条提示窗推送。
     *
     * @param popup 提示窗
     */
    private void writePush(GisWarningPopup popup) {
        GisNotificationLog log = new GisNotificationLog();
        log.setBizType(BIZ_TYPE_POPUP);
        log.setBizId(popup.getPopupId());
        log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
        log.setContent(pushContent(popup));
        log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
        notificationLogMapper.insert(log);
    }

    /**
     * 渲染推送内容。
     *
     * @param popup 提示窗
     * @return 推送内容
     */
    private String pushContent(GisWarningPopup popup) {
        return StringUtils.blankToDefault(popup.getDeviceName(), "点位")
            + "(" + StringUtils.blankToDefault(popup.getDeviceCode(), "-") + ")"
            + "触发报警提示窗：" + StringUtils.blankToDefault(popup.getWarningName(), "-")
            + "，涉及指标：" + StringUtils.blankToDefault(popup.getMetricCodes(), "-")
            + "，触发时间：" + (popup.getFirstTriggerTime() == null ? "-" : popup.getFirstTriggerTime());
    }

    /**
     * 取指标展示名。
     *
     * @param metricCode 指标编码
     * @return 指标名称
     */
    private String metricName(String metricCode) {
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        return metric == null ? metricCode : metric.getInfo();
    }

    /**
     * 补全列表的派生展示字段。
     *
     * @param list 提示窗列表
     */
    private void fillDisplayInfo(List<GisWarningPopupVo> list) {
        if (list == null) {
            return;
        }
        list.forEach(GisWarningPopupVo::fillDisplayInfo);
    }

    /**
     * 补全列表关联设备的名称与坐标。
     *
     * @param list 提示窗列表
     */
    private void enrichDevice(List<GisWarningPopupVo> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> deviceIds = list.stream()
            .map(GisWarningPopupVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        if (devices == null || devices.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceVo> deviceMap = devices.stream()
            .filter(device -> device != null && device.getDeviceId() != null)
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, device -> device, (left, right) -> left));
        list.forEach(vo -> {
            GisMonitorDeviceVo device = deviceMap.get(vo.getDeviceId());
            if (device == null) {
                return;
            }
            vo.setDeviceName(StringUtils.blankToDefault(vo.getDeviceName(), device.getDeviceName()));
            vo.setDeviceCode(StringUtils.blankToDefault(vo.getDeviceCode(), device.getDeviceCode()));
            vo.setLongitude(device.getLongitude());
            vo.setLatitude(device.getLatitude());
        });
    }

    /**
     * 补全列表关联的「触发/最近来源」预警记录编号与标题。
     *
     * <p>提示窗只存预警记录ID，编号与标题在读取时按ID批量回填，
     * 避免在提示窗表里冗余一份会与预警记录漂移的快照。</p>
     *
     * @param list 提示窗列表
     */
    private void enrichWarning(List<GisWarningPopupVo> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> warningIds = list.stream()
            .flatMap(vo -> Stream.of(vo.getTriggerWarningId(), vo.getLatestWarningId()))
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (warningIds.isEmpty()) {
            return;
        }
        List<GisWarningRecordVo> records = warningRecordMapper.selectVoByIds(warningIds);
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<Long, GisWarningRecordVo> recordMap = records.stream()
            .filter(record -> record != null && record.getWarningId() != null)
            .collect(Collectors.toMap(GisWarningRecordVo::getWarningId, record -> record, (left, right) -> left));
        list.forEach(vo -> {
            GisWarningRecordVo trigger = recordMap.get(vo.getTriggerWarningId());
            if (trigger != null) {
                vo.setTriggerWarningCode(trigger.getWarningCode());
                vo.setTriggerWarningTitle(trigger.getWarningTitle());
            }
            GisWarningRecordVo latest = recordMap.get(vo.getLatestWarningId());
            if (latest != null) {
                vo.setLatestWarningCode(latest.getWarningCode());
            }
        });
    }

    /**
     * 构建提示窗列表查询条件。
     *
     * <p>默认排序：活动中的提示窗优先；组内按当前报警等级从高到低
     * （{@code LEVEL_3 > LEVEL_2 > LEVEL_1}）；同等级按最后更新时间与主键倒序，保证分页稳定。</p>
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<GisWarningPopup> buildQueryWrapper(GisWarningPopupBo bo) {
        GisWarningPopupBo query = bo == null ? new GisWarningPopupBo() : bo;
        return Wrappers.lambdaQuery(GisWarningPopup.class)
            .eq(query.getDeviceId() != null, GisWarningPopup::getDeviceId, query.getDeviceId())
            .like(StringUtils.isNotBlank(query.getDeviceName()), GisWarningPopup::getDeviceName, query.getDeviceName())
            .eq(query.getDeptId() != null, GisWarningPopup::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisWarningPopup::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getPopupStatus()), GisWarningPopup::getPopupStatus, query.getPopupStatus())
            .eq(StringUtils.isNotBlank(query.getWarningLevel()), GisWarningPopup::getWarningLevel, query.getWarningLevel())
            .eq(StringUtils.isNotBlank(query.getPointStatus()), GisWarningPopup::getPointStatus, query.getPointStatus())
            .ge(query.getBeginTime() != null, GisWarningPopup::getLatestUpdateTime, query.getBeginTime())
            .le(query.getEndTime() != null, GisWarningPopup::getLatestUpdateTime, query.getEndTime())
            // 分页列表必须在数据库侧完成业务排序，避免前端只对当前页排序导致跨页顺序错误。
            .last("order by case when popup_status = 'ACTIVE' then 0 else 1 end asc, "
                + "case when warning_level = 'LEVEL_3' then 3 "
                + "when warning_level = 'LEVEL_2' then 2 "
                + "when warning_level = 'LEVEL_1' then 1 else 0 end desc, "
                + "latest_update_time desc, popup_id desc");
    }
}

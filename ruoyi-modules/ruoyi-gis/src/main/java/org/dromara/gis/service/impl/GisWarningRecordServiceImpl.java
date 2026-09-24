package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisWarningProcessRecord;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisWarningBatchProcessBo;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.enums.GisWarningProcessActionEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWarningProcessRecordMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.IGisWarningRecordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * GIS预警记录Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningRecordServiceImpl implements IGisWarningRecordService {

    private final GisWarningRecordMapper recordMapper;
    private final GisWarningProcessRecordMapper processRecordMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;

    @Override
    public GisWarningRecordVo queryById(Long warningId) {
        return enrichDeviceName(recordMapper.selectVoById(warningId));
    }

    @Override
    public PageResult<GisWarningRecordVo> queryPageList(GisWarningRecordBo bo, PageQuery pageQuery) {
        Page<GisWarningRecordVo> result = recordMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        enrichDeviceNames(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisWarningRecordVo> queryList(GisWarningRecordBo bo) {
        List<GisWarningRecordVo> records = recordMapper.selectVoList(buildQueryWrapper(bo));
        enrichDeviceNames(records);
        return records;
    }

    /**
     * 补全单条预警记录关联的设备名称。
     *
     * @param record 预警记录
     * @return 补全后的预警记录，入参为空时返回空
     */
    private GisWarningRecordVo enrichDeviceName(GisWarningRecordVo record) {
        if (record == null) {
            return null;
        }
        enrichDeviceNames(List.of(record));
        return record;
    }

    /**
     * 批量补全预警记录关联的设备名称。
     *
     * <p>设备名称不是 {@code gis_warning_record} 的表字段，按 {@code deviceId} 批量回填，
     * 避免列表逐行查询设备表。</p>
     *
     * @param records 预警记录列表
     */
    private void enrichDeviceNames(List<GisWarningRecordVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisWarningRecordVo::getDeviceId)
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
        Map<Long, String> deviceNameMap = devices.stream()
            .filter(device -> device != null && device.getDeviceId() != null)
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId,
                device -> StringUtils.blankToDefault(device.getDeviceName(), ""),
                (left, right) -> left));
        records.forEach(item -> item.setDeviceName(deviceNameMap.get(item.getDeviceId())));
    }

    /**
     * 构建预警记录列表查询条件。
     *
     * <p>⚠️ 这里必须与前端搜索表单（{@code warning-record-search.vue}）的 {@code FormItem name}
     * 一一对应：表单上给出了输入框、这里却没有消费，查询会「点了没反应」——
     * 既不报错也不生效，只在运行期被人当成「没有符合条件的数据」。由
     * {@code GisWarningRecordQueryContractPolicyTest} 守住这条对应关系。</p>
     *
     * <p>编码/标题类条件用 {@code like}（与其它列表页一致）：前端给的是普通输入框，
     * 要求运维输入完整编号才匹配得上是不合理的预期。</p>
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<GisWarningRecord> buildQueryWrapper(GisWarningRecordBo bo) {
        GisWarningRecordBo query = bo == null ? new GisWarningRecordBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisWarningRecord.class)
            .eq(query.getDeviceId() != null, GisWarningRecord::getDeviceId, query.getDeviceId())
            .eq(query.getPopupId() != null, GisWarningRecord::getPopupId, query.getPopupId())
            .like(StringUtils.isNotBlank(query.getWarningCode()), GisWarningRecord::getWarningCode, query.getWarningCode())
            .like(StringUtils.isNotBlank(query.getWarningTitle()), GisWarningRecord::getWarningTitle, query.getWarningTitle())
            .like(StringUtils.isNotBlank(query.getMetricCode()), GisWarningRecord::getMetricCode, query.getMetricCode())
            .eq(query.getDeptId() != null, GisWarningRecord::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisWarningRecord::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisWarningRecord::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisWarningRecord::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getWarningLevel()), GisWarningRecord::getWarningLevel, query.getWarningLevel())
            .eq(StringUtils.isNotBlank(query.getWarningStatus()), GisWarningRecord::getWarningStatus, query.getWarningStatus())
            .ge(beginTime != null, GisWarningRecord::getTriggerTime, beginTime)
            .le(endTime != null, GisWarningRecord::getTriggerTime, endTime)
            .orderByDesc(GisWarningRecord::getTriggerTime)
            .orderByDesc(GisWarningRecord::getWarningId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean accept(Long warningId) {
        return transition(warningId, GisWarningProcessActionEnum.ACCEPT.getCode(), null, null,
            List.of(GisWarningStatusEnum.PENDING.getCode()), GisWarningStatusEnum.PROCESSING.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean process(Long warningId, String processContent, String attachmentIds) {
        return transition(warningId, GisWarningProcessActionEnum.PROCESS.getCode(), processContent, attachmentIds,
            List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode()),
            GisWarningStatusEnum.PROCESSED.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean close(Long warningId, String processContent) {
        return transition(warningId, GisWarningProcessActionEnum.CLOSE.getCode(), processContent, null,
            List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode(), GisWarningStatusEnum.PROCESSED.getCode()),
            GisWarningStatusEnum.CLOSED.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean markFalsePositive(Long warningId, String processContent) {
        return transition(warningId, GisWarningProcessActionEnum.FALSE_POSITIVE.getCode(), processContent, null,
            List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode(), GisWarningStatusEnum.PROCESSED.getCode()),
            GisWarningStatusEnum.FALSE_POSITIVE.getCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean batchProcess(GisWarningBatchProcessBo bo) {
        if (bo == null || bo.getWarningIds() == null || bo.getWarningIds().isEmpty()) {
            throw new ServiceException("预警ID不能为空");
        }
        String action = bo.getProcessAction();
        if (StringUtils.isBlank(action)) {
            throw new ServiceException("处置动作不能为空");
        }
        for (Long warningId : bo.getWarningIds()) {
            if (warningId == null) {
                throw new ServiceException("预警ID不能为空");
            }
            batchTransition(warningId, action, bo.getProcessContent(), bo.getAttachmentIds());
        }
        return true;
    }

    /**
     * 按处置动作执行单条预警状态流转。
     *
     * @param warningId 预警ID
     * @param action 处置动作
     * @param processContent 处置内容
     * @param attachmentIds 附件ID集合
     */
    private void batchTransition(Long warningId, String action, String processContent, String attachmentIds) {
        switch (action) {
            case "ACCEPT" -> transition(warningId, GisWarningProcessActionEnum.ACCEPT.getCode(), null, null,
                List.of(GisWarningStatusEnum.PENDING.getCode()), GisWarningStatusEnum.PROCESSING.getCode());
            case "PROCESS" -> transition(warningId, GisWarningProcessActionEnum.PROCESS.getCode(), processContent, attachmentIds,
                List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode()),
                GisWarningStatusEnum.PROCESSED.getCode());
            case "CLOSE" -> transition(warningId, GisWarningProcessActionEnum.CLOSE.getCode(), processContent, null,
                List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode(), GisWarningStatusEnum.PROCESSED.getCode()),
                GisWarningStatusEnum.CLOSED.getCode());
            case "FALSE_POSITIVE" -> transition(warningId, GisWarningProcessActionEnum.FALSE_POSITIVE.getCode(), processContent, null,
                List.of(GisWarningStatusEnum.PENDING.getCode(), GisWarningStatusEnum.PROCESSING.getCode(), GisWarningStatusEnum.PROCESSED.getCode()),
                GisWarningStatusEnum.FALSE_POSITIVE.getCode());
            default -> throw new ServiceException("预警处置动作不合法");
        }
    }

    private Boolean transition(Long warningId, String action, String content, String attachmentIds,
                               List<String> beforeStatuses, String afterStatus) {
        GisWarningRecord record = recordMapper.selectById(warningId);
        if (record == null) {
            throw new ServiceException("预警记录不存在");
        }
        String beforeStatus = record.getWarningStatus();
        if (!beforeStatuses.contains(beforeStatus)) {
            throw new ServiceException("预警状态不允许执行该操作");
        }
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(warningId);
        update.setWarningStatus(afterStatus);
        if (GisWarningStatusEnum.CLOSED.getCode().equals(afterStatus)
            || GisWarningStatusEnum.FALSE_POSITIVE.getCode().equals(afterStatus)) {
            update.setCloseTime(LocalDateTime.now());
        }
        boolean updated = recordMapper.updateById(update) > 0;
        if (updated) {
            GisWarningProcessRecord process = new GisWarningProcessRecord();
            process.setWarningId(warningId);
            process.setProcessTime(LocalDateTime.now());
            process.setProcessAction(action);
            process.setProcessContent(content);
            process.setBeforeStatus(beforeStatus);
            process.setAfterStatus(afterStatus);
            process.setAttachmentIds(attachmentIds);
            processRecordMapper.insert(process);
        }
        return updated;
    }
}

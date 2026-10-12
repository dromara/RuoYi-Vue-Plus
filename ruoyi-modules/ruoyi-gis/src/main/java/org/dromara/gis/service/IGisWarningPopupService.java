package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisWarningPopupBo;
import org.dromara.gis.domain.vo.GisWarningPopupVo;
import org.dromara.gis.domain.vo.GisWarningPopupRecordVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 报警提示窗Service接口。
 *
 * <p>承载《风险预警提示窗》口径：把点位的一/二/三级风险报警聚合为唯一的提示窗，
 * 负责开窗、升级刷新、一轮一次推送、业务确认与跨重置周期刷新。</p>
 *
 * @author Liu Hao
 */
public interface IGisWarningPopupService {

    /**
     * 按一条水质风险报警推进提示窗。
     *
     * <p>非入窗报警（水位较低、设备健康状况、超阈值）会被直接忽略。</p>
     *
     * @param device 监测设备（点位）
     * @param rule 触发的规则
     * @param metricValue 触发读数
     * @param triggerTime 触发时刻，为空时取当前时间
     * @param warningId 触发本条判定的预警记录ID，用于把提示窗关联到预警记录
     */
    void onRiskAlarm(GisMonitorDevice device, GisWarningRuleVo rule, String metricValue,
                     LocalDateTime triggerTime, Long warningId);

    /**
     * 同级风险持续时刷新提示窗的「最后更新时间」。
     *
     * <p>条件仍成立但没有产出新的预警记录时调用：只刷新活动窗的最后更新时间与指标明细，
     * <b>不推送、不重开轮</b>。当前没有活动窗（业务人员已确认或已跨周期刷新）时不做任何事——
     * 按需求 §5.5，确认后必须重新满足触发条件才能开启下一轮。</p>
     *
     * @param device 监测设备（点位）
     * @param rule 仍在持续的规则
     * @param metricValue 当前读数
     * @param triggerTime 当前采样时刻
     */
    void onRiskRefresh(GisMonitorDevice device, GisWarningRuleVo rule,
                       String metricValue, LocalDateTime triggerTime);

    /**
     * 业务人员确认提示窗。
     *
     * @param popupId 提示窗ID
     * @param remark 确认备注，可为空
     * @return 操作结果
     */
    boolean confirm(Long popupId, String remark);

    /**
     * 跨重置边界批量刷新活动提示窗为已过期。
     *
     * @param cutoff 重置边界时刻
     * @return 受影响的提示窗行数
     */
    int expireBefore(LocalDateTime cutoff);

    /**
     * 查询全部活动提示窗，供大屏/地图消费。
     *
     * @return 活动提示窗列表
     */
    List<GisWarningPopupVo> listActive();

    /**
     * 分页查询提示窗列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<GisWarningPopupVo> queryPageList(GisWarningPopupBo bo, PageQuery pageQuery);

    /**
     * 查询某提示窗本轮触发过的全部预警记录。
     *
     * @param popupId 提示窗ID
     * @return 本轮触发/升级/刷新的预警记录列表，按触发顺序升序
     */
    List<GisWarningPopupRecordVo> listWarnings(Long popupId);

    /**
     * 查询提示窗详情。
     *
     * @param popupId 提示窗ID
     * @return 提示窗详情
     */
    GisWarningPopupVo queryById(Long popupId);
}
